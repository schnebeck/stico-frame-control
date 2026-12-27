// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.companion.data

import android.content.Context
import androidx.core.content.edit
import de.schnebeck.photoframe.data.secure.SecurePreferences
import de.schnebeck.photoframe.link.Invitation
import de.schnebeck.photoframe.link.LinkJson
import de.schnebeck.photoframe.link.LinkLayout
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer

/** A frame that has invited this device. */
@Serializable
data class PairedFrame(
    /** Known only to this device. */
    val id: String,
    val invitation: Invitation,
    /** The frame has excluded this device. */
    val isLockedOut: Boolean = false,
)

/** Keeps the invitations encrypted, because each one opens the door to a frame. */
class PairedFrames(context: Context) {
    private val file = SecurePreferences(context, "frames")
    private val mutex = Mutex()
    private val serializer = ListSerializer(PairedFrame.serializer())
    private val mutableFrames = MutableStateFlow<List<PairedFrame>?>(null)

    /** Null until the encrypted file has been read. */
    val frames: StateFlow<List<PairedFrame>?> = mutableFrames.asStateFlow()

    suspend fun current(): List<PairedFrame> = change { it }

    /** A new invitation to the same folder replaces the old one. */
    suspend fun add(invitation: Invitation): PairedFrame {
        val frame = PairedFrame(LinkLayout.newId(), invitation)
        change { list -> list.filter { it.invitation.token != invitation.token } + frame }
        return frame
    }

    suspend fun remove(id: String) {
        change { list -> list.filter { it.id != id } }
    }

    suspend fun setLockedOut(id: String, isLockedOut: Boolean) {
        change { list -> list.map { if (it.id == id) it.copy(isLockedOut = isLockedOut) else it } }
    }

    /** The owner can give the frame another name at any time. */
    suspend fun setName(id: String, name: String) {
        change { list ->
            list.map { if (it.id == id) it.copy(invitation = it.invitation.copy(frame = name)) else it }
        }
    }

    private suspend fun change(edit: (List<PairedFrame>) -> List<PairedFrame>): List<PairedFrame> =
        withContext(Dispatchers.IO) {
            mutex.withLock {
                val before = mutableFrames.value ?: read()
                val after = edit(before)
                if (after != before) {
                    file.open().edit(commit = true) { putString(KEY, LinkJson.encode(serializer, after)) }
                }
                mutableFrames.value = after
                after
            }
        }

    private fun read(): List<PairedFrame> =
        file.open().getString(KEY, null)?.let { LinkJson.decode(serializer, it) }.orEmpty()

    private companion object {
        const val KEY = "frames"
    }
}
