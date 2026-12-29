// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.companion.ui.frame

import de.schnebeck.photoframe.companion.R
import de.schnebeck.photoframe.companion.data.PendingNote
import de.schnebeck.photoframe.companion.data.PendingNotes
import de.schnebeck.photoframe.link.FrameCommand
import de.schnebeck.photoframe.link.FrameState
import de.schnebeck.photoframe.link.LinkLayout
import de.schnebeck.photoframe.link.NoteText
import de.schnebeck.photoframe.link.Outcome
import java.time.Instant
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** A note of this device and what has become of it. Without [receivedAt] it is still on its way. */
data class SentNote(val id: String, val text: String, val receivedAt: Instant?, val readAt: Instant?)

/** Sends notes to the frame and tells when somebody has read them. */
class NoteBoard(
    private val scope: CoroutineScope,
    private val frame: String,
    private val pending: PendingNotes,
    private val control: RemoteControl,
    state: Flow<FrameState?>,
) {
    /** The latest first. */
    val notes: StateFlow<List<SentNote>> = combine(pending.of(frame), state) { waiting, current ->
        val arrived = current?.notes.orEmpty().map { note ->
            SentNote(
                note.id, note.text, Instant.ofEpochSecond(note.receivedAt), note.readAt?.let(Instant::ofEpochSecond),
            )
        }
        val ids = arrived.map { it.id }.toSet()
        waiting.filter { it.id !in ids }.map(::notYetListed) + arrived
    }.stateIn(scope, SharingStarted.Eagerly, emptyList())

    /** The frame takes no further note before somebody has read some of them. */
    val isFull: Boolean
        get() = notes.value.count { it.readAt == null } >= NoteText.MAX_UNREAD

    /** Returns as soon as the note lies in the cloud, or false if it does not get there. */
    suspend fun send(text: String): Boolean {
        val command = FrameCommand.LeaveNote(LinkLayout.newId(), NoteText.clean(text))
        val name = control.post(command) ?: return false
        pending.add(PendingNote(frame, command.id, command.text))
        scope.launch {
            control.follow(name, command, R.string.control_note) { reply ->
                if (reply.outcome == Outcome.DONE) {
                    pending.arrive(frame, command.id, Instant.now())
                } else {
                    pending.remove(frame, setOf(command.id))
                }
            }
        }
        return true
    }

    /** Asks the frame to show a note that somebody has read once more. */
    fun repeat(id: String) {
        scope.launch { control.run(FrameCommand.ShowNote(id), R.string.control_shown) }
    }

    /** What the frame lists itself no longer has to be remembered here. */
    suspend fun onState(state: FrameState) = pending.remove(frame, state.notes.map { it.id }.toSet())

    private fun notYetListed(note: PendingNote) =
        SentNote(note.id, note.text, note.arrivedAt?.let(Instant::ofEpochSecond), readAt = null)
}
