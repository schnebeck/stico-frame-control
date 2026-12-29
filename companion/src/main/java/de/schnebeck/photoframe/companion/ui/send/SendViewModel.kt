// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.companion.ui.send

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.schnebeck.photoframe.companion.CompanionApp
import de.schnebeck.photoframe.companion.data.PairedFrame
import de.schnebeck.photoframe.companion.data.UnreadablePhotoException
import de.schnebeck.photoframe.companion.data.UploadWorker
import java.io.File
import java.io.IOException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface SendState {
    data object Editing : SendState

    /** [part] is the finished share of the current one, between 0 and 1. */
    data class Preparing(val done: Int, val total: Int, val part: Float = 0f) : SendState {
        val progress: Float get() = (done + part) / total
    }

    /**
     * [unreadable] photos and videos could not be opened, and [unwanted] videos meet a frame that shows
     * none; the others are on their way.
     */
    data class Finished(val unreadable: Int, val unwanted: Int) : SendState {
        val isComplete: Boolean get() = unreadable == 0 && unwanted == 0
    }
}

/** Prepares the chosen photos and videos. The app may be closed as soon as they are in the outbox. */
class SendViewModel(private val app: CompanionApp) : ViewModel() {
    private val mutableState = MutableStateFlow<SendState>(SendState.Editing)

    val state: StateFlow<SendState> = mutableState.asStateFlow()

    fun onSend(chosen: List<Uri>, caption: String, frame: PairedFrame, isShownAtOnce: Boolean) {
        if (mutableState.value is SendState.Preparing) {
            return
        }
        mutableState.value = SendState.Preparing(0, chosen.size)
        viewModelScope.launch {
            val videos = chosen.filter(app.inspector::isVideo).toSet()
            val wanted = if (videos.isEmpty() || showsVideos(frame)) chosen else chosen - videos
            var unreadable = 0
            wanted.forEachIndexed { index, item ->
                val begin = SendState.Preparing(index, wanted.size)
                mutableState.value = begin
                // Of several photos the frame shows the last one; the others follow in the slideshow
                val isShown = isShownAtOnce && index == wanted.lastIndex
                try {
                    if (item in videos) {
                        sendVideo(item, caption, frame, isShown) { mutableState.value = begin.copy(part = it) }
                    } else {
                        sendPhoto(item, caption, frame, isShown)
                    }
                    UploadWorker.start(app)
                } catch (e: IOException) {
                    Log.w(TAG, "A file is left out: ${e.javaClass.simpleName}")
                    unreadable++
                }
            }
            mutableState.value = SendState.Finished(unreadable, unwanted = chosen.size - wanted.size)
        }
    }

    /** Without an answer the videos go on their way; a frame that shows none leaves them out. */
    private suspend fun showsVideos(frame: PairedFrame): Boolean = try {
        app.channel(frame).state().showsVideos
    } catch (_: IOException) {
        true
    }

    private suspend fun sendPhoto(photo: Uri, caption: String, frame: PairedFrame, isShown: Boolean) {
        val file = app.preparer.prepare(photo, caption)
        post(file, file.copyTo(File(file.path + ".thumb"), overwrite = true), frame, isShown)
    }

    private suspend fun sendVideo(
        video: Uri,
        caption: String,
        frame: PairedFrame,
        isShown: Boolean,
        onProgress: (Float) -> Unit,
    ) {
        val file = app.videoPreparer.prepare(video, caption, onProgress)
        post(file, app.inspector.writeStill(file) ?: throw UnreadablePhotoException(), frame, isShown)
    }

    /** The [picture] stays on this device for the list of what has been sent. */
    private suspend fun post(file: File, picture: File, frame: PairedFrame, isShown: Boolean) {
        try {
            val name = app.outbox.add(frame.id, file, isShown)
            app.thumbs.keep(frame.id, name, picture)
        } finally {
            picture.delete()
        }
    }

    fun onClosed() {
        mutableState.value = SendState.Editing
    }

    private companion object {
        const val TAG = "SendViewModel"
    }
}
