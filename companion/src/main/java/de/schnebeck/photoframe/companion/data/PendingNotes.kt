// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.companion.data

import de.schnebeck.photoframe.link.LinkJson
import java.io.File
import java.io.IOException
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer

/** A note that has been sent and that the state of the frame does not list yet. */
@Serializable
data class PendingNote(
    val frame: String,
    val id: String,
    val text: String,
    /** When the frame has confirmed the arrival, in seconds since 1970; null while the note is on its way. */
    val arrivedAt: Long? = null,
)

/** Remembers the notes that have been sent, so that they stay visible when the app is closed meanwhile. */
class PendingNotes(private val file: File) {
    private val mutex = Mutex()
    private val serializer = ListSerializer(PendingNote.serializer())
    private val known = MutableStateFlow<List<PendingNote>?>(null)

    /** Notes for [frame], the latest first. */
    fun of(frame: String): Flow<List<PendingNote>> = known
        .onStart { change { it } }
        .filterNotNull()
        .map { list -> list.filter { it.frame == frame }.asReversed() }

    suspend fun add(note: PendingNote) = change { (it + note).takeLast(MAX_NOTES) }

    /** The frame has taken in the note. It stays here until the state of the frame lists it. */
    suspend fun arrive(frame: String, id: String, now: Instant) = change { list ->
        list.map { if (it.frame == frame && it.id == id) it.copy(arrivedAt = now.epochSecond) else it }
    }

    /** To be called with the notes the frame lists or has refused. */
    suspend fun remove(frame: String, ids: Set<String>) =
        change { list -> list.filter { it.frame != frame || it.id !in ids } }

    suspend fun clear(frame: String) = change { list -> list.filter { it.frame != frame } }

    private suspend fun change(edit: (List<PendingNote>) -> List<PendingNote>) = withContext(Dispatchers.IO) {
        mutex.withLock {
            val before = known.value ?: read()
            val after = edit(before)
            if (after != before) {
                file.writeText(LinkJson.encode(serializer, after))
            }
            known.value = after
        }
    }

    private fun read(): List<PendingNote> = try {
        LinkJson.decode(serializer, file.readText()).orEmpty()
    } catch (_: IOException) {
        // No note has been sent yet
        emptyList()
    }

    private companion object {
        const val MAX_NOTES = 50
    }
}
