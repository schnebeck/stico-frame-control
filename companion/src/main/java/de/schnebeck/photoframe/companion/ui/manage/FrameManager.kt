// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.companion.ui.manage

import de.schnebeck.photoframe.companion.R
import de.schnebeck.photoframe.companion.data.FrameChannel
import de.schnebeck.photoframe.companion.ui.frame.RemoteControl
import de.schnebeck.photoframe.domain.model.FrameSettings
import de.schnebeck.photoframe.link.FrameCommand
import de.schnebeck.photoframe.link.FrameControl
import de.schnebeck.photoframe.link.SettingsPatch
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
    private var unsent = JsonObject(emptyMap())
    private var restJob: Job? = null
    private var underway = 0

    /** Settings and folders of the frame, with the changes made here. */
    val control: StateFlow<FrameControl?> = mutableControl.asStateFlow()

    /** The frame does not know the latest changes yet, so its state would undo them on this display. */
    fun onControl(current: FrameControl) {
        if (unsent.isEmpty() && underway == 0) {
            mutableControl.value = current
        }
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
    private fun send(patch: JsonObject) = scope.launch {
        underway++
        try {
            remote.run(FrameCommand.ChangeSettings(patch), R.string.control_changed)
            delay(STATE_DELAY)
        } finally {
            underway--
        }
    }

    fun useFolder(path: String, isUsed: Boolean) {
        scope.launch {
            val done = if (isUsed) R.string.control_folder_added else R.string.control_folder_removed
            remote.run(FrameCommand.UseFolder(path, isUsed), done)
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
