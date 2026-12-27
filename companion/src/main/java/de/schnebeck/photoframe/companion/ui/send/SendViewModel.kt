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
import de.schnebeck.photoframe.companion.data.UploadWorker
import java.io.File
import java.io.IOException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed interface SendState {
    data object Editing : SendState

    data class Preparing(val done: Int, val total: Int) : SendState

    /** [unreadable] photos could not be opened; the others are on their way. */
    data class Finished(val unreadable: Int) : SendState
}

/** Prepares the chosen photos. The app may be closed as soon as they are in the outbox. */
class SendViewModel(private val app: CompanionApp) : ViewModel() {
    private val mutableState = MutableStateFlow<SendState>(SendState.Editing)

    val state: StateFlow<SendState> = mutableState.asStateFlow()

    fun onSend(photos: List<Uri>, caption: String, frame: PairedFrame, isShownAtOnce: Boolean) {
        if (mutableState.value is SendState.Preparing) {
            return
        }
        mutableState.value = SendState.Preparing(0, photos.size)
        viewModelScope.launch {
            var unreadable = 0
            photos.forEachIndexed { index, photo ->
                mutableState.value = SendState.Preparing(index, photos.size)
                // Of several photos the frame shows the last one; the others follow in the slideshow
                val isShown = isShownAtOnce && index == photos.lastIndex
                try {
                    val file = app.preparer.prepare(photo, caption)
                    val thumb = file.copyTo(File(file.path + ".thumb"), overwrite = true)
                    val name = app.outbox.add(frame.id, file, isShown)
                    app.thumbs.keep(frame.id, name, thumb)
                    thumb.delete()
                    UploadWorker.start(app)
                } catch (e: IOException) {
                    Log.w(TAG, "A photo is left out: ${e.javaClass.simpleName}")
                    unreadable++
                }
            }
            mutableState.value = SendState.Finished(unreadable)
        }
    }

    fun onClosed() {
        mutableState.value = SendState.Editing
    }

    private companion object {
        const val TAG = "SendViewModel"
    }
}
