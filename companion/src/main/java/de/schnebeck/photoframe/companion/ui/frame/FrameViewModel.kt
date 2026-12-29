// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.companion.ui.frame

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.schnebeck.photoframe.companion.CompanionApp
import de.schnebeck.photoframe.companion.R
import de.schnebeck.photoframe.companion.data.Announcement
import de.schnebeck.photoframe.companion.data.PairedFrame
import de.schnebeck.photoframe.companion.ui.manage.FrameManager
import de.schnebeck.photoframe.companion.ui.manage.PhotoPool
import de.schnebeck.photoframe.data.net.HttpStatusException
import de.schnebeck.photoframe.domain.model.Interlude
import de.schnebeck.photoframe.link.CatalogPhoto
import de.schnebeck.photoframe.link.FrameCommand
import de.schnebeck.photoframe.link.FrameState
import de.schnebeck.photoframe.link.LinkLayout
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.time.Instant
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Something the frame can show at once. */
sealed interface Showable {
    val isVideo: Boolean get() = false

    data class OwnPhoto(val name: String) : Showable {
        override val isVideo get() = LinkLayout.isVideo(name)
    }

    data class PoolPhoto(val photo: CatalogPhoto) : Showable {
        override val isVideo get() = photo.isVideo
    }

    data class Page(val kind: Interlude) : Showable
}

/** One frame, seen from this device. */
class FrameViewModel(private val app: CompanionApp, private val frame: PairedFrame) : ViewModel() {
    private val channel = app.channel(frame)
    private val mutableState = MutableStateFlow<FrameState?>(null)
    private val mutablePhotos = MutableStateFlow<List<String>?>(null)
    private val mutableReachable = MutableStateFlow(true)
    private val mutableOnDisplay = MutableStateFlow<Showable?>(null)

    val state: StateFlow<FrameState?> = mutableState.asStateFlow()

    /** Photos this device has sent, null until they are known. */
    val photos: StateFlow<List<String>?> = mutablePhotos.asStateFlow()
    val isReachable: StateFlow<Boolean> = mutableReachable.asStateFlow()

    /** What this device has last put on the display. */
    val onDisplay: StateFlow<Showable?> = mutableOnDisplay.asStateFlow()
    val waiting = app.outbox.waiting.map { it[frame.id] ?: 0 }.distinctUntilChanged()
    val sendProblem = app.outbox.problem
    val control = RemoteControl(viewModelScope, channel) { mutableState.value?.silence(Instant.now()) }
    private val pulse = FramePulse(channel, control)

    /** What the frame shows at the moment, null while that is not certain. */
    val status: Flow<FrameStatus?> = combine(state, pulse.hasAnswered, isReachable) { current, hasAnswered, reachable ->
        if (reachable) current?.status(hasAnswered, Instant.now()) else null
    }
    val manager = FrameManager(viewModelScope, channel, control)
    val pool = PhotoPool(viewModelScope, channel, control)
    val notes = NoteBoard(viewModelScope, frame.id, app.pendingNotes, control, mutableState)

    init {
        viewModelScope.launch {
            app.outbox.announced.filterNotNull().filter { it.frame == frame.id }.collectLatest { follow(it) }
        }
    }

    /** Tells whether the frame shows a photo that has just been sent. */
    private suspend fun follow(announcement: Announcement) {
        val command = FrameCommand.ShowOwnPhoto(announcement.photo)
        val age = (System.currentTimeMillis() - announcement.time).milliseconds
        if (age < command.validity) {
            if (control.follow(announcement.commandFile, command, R.string.control_shown) != null) {
                mutableOnDisplay.value = Showable.OwnPhoto(announcement.photo)
            }
        }
        app.outbox.onAnswered(announcement)
    }

    /**
     * Keeps the view up to date while the caller is on display. After a transfer or a command it
     * looks at once and again as soon as the frame has written its state.
     */
    suspend fun watch() = coroutineScope {
        launch { pulse.watch(state) }
        combine(waiting, control.completed, ::Pair).collectLatest {
            refresh()
            delay(SETTLING_TIME)
            while (true) {
                refresh()
                delay(REFRESH_INTERVAL)
            }
        }
    }

    private suspend fun refresh() {
        try {
            val current = channel.state()
            mutableState.value = current
            current.control?.let { manager.onControl(it) }
            notes.onState(current)
            mutablePhotos.value = channel.photos()
            mutableReachable.value = true
            app.frames.setName(frame.id, current.frame)
        } catch (e: HttpStatusException) {
            if (e.code == HttpURLConnection.HTTP_UNAUTHORIZED || e.code == HttpURLConnection.HTTP_NOT_FOUND) {
                app.frames.setLockedOut(frame.id, isLockedOut = true)
            }
            mutableReachable.value = false
        } catch (_: IOException) {
            mutableReachable.value = false
        }
    }

    fun show(wish: Showable) {
        viewModelScope.launch {
            val command = when (wish) {
                is Showable.OwnPhoto -> FrameCommand.ShowOwnPhoto(wish.name)
                is Showable.PoolPhoto -> FrameCommand.ShowPhoto(wish.photo.id)
                is Showable.Page -> FrameCommand.ShowPage(wish.kind)
            }
            if (control.run(command, R.string.control_shown) != null) {
                mutableOnDisplay.value = wish
            }
        }
    }

    fun onDelete(name: String) {
        viewModelScope.launch {
            try {
                channel.deletePhoto(name)
                mutablePhotos.update { list -> list?.minus(name) }
            } catch (_: IOException) {
                mutableReachable.value = false
            }
        }
    }

    suspend fun thumb(wish: Showable): File? = when (wish) {
        is Showable.OwnPhoto -> app.thumbs.ofOwn(frame.id, wish.name, channel)
        is Showable.PoolPhoto -> app.thumbs.ofCatalog(frame.id, wish.photo.id, channel)
        is Showable.Page -> null
    }

    private companion object {
        val REFRESH_INTERVAL = 20.seconds
        val SETTLING_TIME = 5.seconds
    }
}
