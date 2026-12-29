// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.companion.ui.manage

import de.schnebeck.photoframe.companion.R
import de.schnebeck.photoframe.companion.data.FrameChannel
import de.schnebeck.photoframe.companion.data.WaitingChanges
import de.schnebeck.photoframe.companion.ui.frame.ControlStatus
import de.schnebeck.photoframe.companion.ui.frame.RemoteControl
import de.schnebeck.photoframe.domain.model.FrameSettings
import de.schnebeck.photoframe.link.FrameCommand
import de.schnebeck.photoframe.link.FrameControl
import de.schnebeck.photoframe.link.SettingsPatch
import java.io.IOException
import kotlin.time.Duration.Companion.milliseconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject

/** Folders, settings and invitations, which only a manager can change. */
class FrameManager(
    private val scope: CoroutineScope,
    private val channel: FrameChannel,
    private val remote: RemoteControl,
) {
    private val mutableControl = MutableStateFlow<FrameControl?>(null)
    private val mutableWaiting = MutableStateFlow(false)
    private val waiting = WaitingChanges(channel)
    private val underway = mutableListOf<JsonObject>()
    private val underwayDepths = mutableMapOf<String, Boolean>()
    private var unsent = JsonObject(emptyMap())
    private var restJob: Job? = null

    /** Settings and folders of the frame, with the changes made here. */
    val control: StateFlow<FrameControl?> = mutableControl.asStateFlow()

    /** Whether changes of this device lie in the cloud and the frame has not fetched them yet. */
    val hasWaiting: StateFlow<Boolean> = mutableWaiting.asStateFlow()

    /** Changes that [current] does not contain yet stay visible, because the frame will apply them. */
    suspend fun onControl(current: FrameControl) {
        lookForWaiting()
        val changes = (listOf(waiting.settings) + underway + unsent).reduce(SettingsPatch::merge)
        val settings = SettingsPatch.apply(changes, current.settings) ?: current.settings
        mutableControl.value = current.copy(settings = settings).withDepths()
    }

    private fun FrameControl.withDepths(): FrameControl = copy(
        folders = folders.map { folder ->
            underwayDepths[folder.path]?.let { folder.copy(withSubfolders = it) } ?: folder
        },
    )

    /** While this device still waits for an answer, the status of the command says enough. */
    private suspend fun lookForWaiting() {
        waiting.look()
        mutableWaiting.value = !waiting.isEmpty && remote.status.value != ControlStatus.Waiting
    }

    /** Changes take effect here at once and travel together as soon as the hand rests. */
    fun update(change: (FrameSettings) -> FrameSettings) {
        val current = mutableControl.value ?: return
        val changed = change(current.settings)
        unsent = SettingsPatch.merge(unsent, SettingsPatch.between(current.settings, changed))
        mutableControl.value = current.copy(settings = changed)
        if (unsent.isEmpty()) {
            return
        }
        restJob?.cancel()
        restJob = scope.launch {
            delay(REST)
            val patch = unsent
            unsent = JsonObject(emptyMap())
            send(patch)
        }
    }

    /** Runs on its own, so that the next change cannot break off a transmission. */
    private fun send(patch: JsonObject) {
        underway += patch
        scope.launch {
            try {
                val reply = remote.run(FrameCommand.ChangeSettings(patch), R.string.control_changed)
                if (reply != null) {
                    delay(STATE_DELAY)
                } else {
                    lookForWaiting()
                }
            } catch (_: IOException) {
                // The next look at the frame shows what has become of the change
            } finally {
                underway -= patch
            }
        }
    }

    /** Takes a folder of the Nextcloud into the slideshow, with or without its subfolders, or out of it. */
    fun useFolder(path: String, isUsed: Boolean, withSubfolders: Boolean? = null) {
        scope.launch {
            val done = if (isUsed) R.string.control_folder_added else R.string.control_folder_removed
            remote.run(FrameCommand.UseFolder(path, isUsed, withSubfolders), done)
        }
    }

    /** Takes the subfolders of a used folder in or leaves them out. The switch moves at once. */
    fun reachSubfolders(path: String, isDeep: Boolean) {
        underwayDepths[path] = isDeep
        mutableControl.update { it?.withDepths() }
        scope.launch {
            try {
                val done = if (isDeep) R.string.control_subfolders_added else R.string.control_subfolders_removed
                val reply = remote.run(FrameCommand.UseFolder(path, isUsed = true, withSubfolders = isDeep), done)
                if (reply != null) {
                    delay(STATE_DELAY)
                }
            } finally {
                underwayDepths.remove(path, isDeep)
            }
        }
    }

    /** Names of the folders inside [path], null if the frame does not answer. */
    suspend fun foldersIn(path: String): List<String>? =
        remote.run(FrameCommand.ListFolders(path), done = null)?.folders

    /** Code of the invitation, null if the frame does not issue one. */
    suspend fun invite(name: String): String? =
        remote.run(FrameCommand.Invite(name), R.string.control_invited)?.invitation

    private companion object {
        val REST = 900.milliseconds

        /** Time the frame takes to write its state after a change. */
        val STATE_DELAY = 6_000.milliseconds
    }
}
