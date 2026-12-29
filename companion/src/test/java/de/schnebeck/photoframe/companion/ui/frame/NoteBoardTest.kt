// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.companion.ui.frame

import de.schnebeck.photoframe.companion.R
import de.schnebeck.photoframe.companion.data.FrameChannel
import de.schnebeck.photoframe.companion.data.PendingNotes
import de.schnebeck.photoframe.link.ClientRole
import de.schnebeck.photoframe.link.FrameCommand
import de.schnebeck.photoframe.link.FrameState
import de.schnebeck.photoframe.link.NoteState
import de.schnebeck.photoframe.link.NoteText
import de.schnebeck.photoframe.link.Outcome
import de.schnebeck.photoframe.link.Reply
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import java.io.File
import java.io.IOException
import java.time.Instant
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

class NoteBoardTest {
    @TempDir
    lateinit var directory: File

    private val channel = mockk<FrameChannel>()
    private val state = MutableStateFlow<FrameState?>(null)
    private val sent = mutableListOf<FrameCommand>()
    private val pending by lazy { PendingNotes(File(directory, "notes.json")) }

    /** The file is read on a real thread, so the test waits for results instead of moving the time. */
    private fun board(answer: Reply?, test: suspend (NoteBoard, RemoteControl) -> Unit) = runBlocking {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        coEvery { channel.post(capture(sent)) } returns "name"
        coEvery { channel.follow("name", any(), any()) } returns answer
        val control = RemoteControl(scope, channel)
        try {
            withTimeout(TEST_MILLIS) { test(NoteBoard(scope, "frame", pending, control, state), control) }
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun `a read note can be shown once more`() = board(answer = null) { board, control ->
        coEvery { channel.run(any()) } returns Reply(Outcome.DONE)
        board.repeat("7")
        control.completed.first { it == 1 }
        coVerify { channel.run(FrameCommand.ShowNote("7")) }
    }

    private fun stateWith(vararg notes: NoteState) =
        FrameState("Frame", "Anna", ClientRole.PARTICIPANT, notes = notes.toList())

    @Test
    fun `a note is on its way, then on the frame, then read`() = board(answer = null) { board, _ ->
        assertTrue(board.send(" Coffee\nat three "))
        val waiting = board.notes.first { it.isNotEmpty() }.single()
        assertEquals("Coffee\nat three", waiting.text)
        assertEquals(null, waiting.receivedAt)
        val id = (sent.single() as FrameCommand.LeaveNote).id
        assertEquals(id, waiting.id)
        val arrived = stateWith(NoteState(id, waiting.text, receivedAt = 10))
        state.value = arrived
        board.onState(arrived)
        val shown = board.notes.first { it.single().receivedAt != null }.single()
        assertEquals(Instant.ofEpochSecond(10), shown.receivedAt)
        assertTrue(pending.of("frame").first().isEmpty())
        state.value = stateWith(NoteState(id, waiting.text, receivedAt = 10, readAt = 20))
        assertEquals(Instant.ofEpochSecond(20), board.notes.first { it.single().readAt != null }.single().readAt)
    }

    @Test
    fun `a note that does not get to the cloud can be sent again`() = board(answer = null) { board, control ->
        coEvery { channel.post(any()) } throws IOException()
        assertFalse(board.send("Text"))
        assertTrue(pending.of("frame").first().isEmpty())
        val message = (control.status.value as ControlStatus.Finished).message
        assertEquals(R.string.control_no_network, message.id)
    }

    @Test
    fun `the answer of the frame is enough for a note to have arrived`() = board(Reply(Outcome.DONE)) { board, _ ->
        assertTrue(board.send("Text"))
        val note = board.notes.first { list -> list.any { it.receivedAt != null } }.single()
        assertEquals(null, note.readAt)
    }

    @Test
    fun `a refused note is not on its way`() = board(Reply(Outcome.FULL)) { board, control ->
        assertTrue(board.send("Text"))
        pending.of("frame").first { it.isEmpty() }
        val finished = control.status.first { it is ControlStatus.Finished } as ControlStatus.Finished
        assertEquals(R.string.control_note_full, finished.message.id)
    }

    @Test
    fun `unread notes have a limit`() = board(answer = null) { board, _ ->
        val notes = Array(NoteText.MAX_UNREAD) { NoteState("$it", "Text", receivedAt = 10) }
        state.value = stateWith(*notes)
        board.notes.first { it.size == notes.size }
        assertTrue(board.isFull)
        state.value = stateWith(*notes.drop(1).toTypedArray(), notes[0].copy(readAt = 20))
        board.notes.first { list -> list.any { it.readAt != null } }
        assertFalse(board.isFull)
    }

    private companion object {
        const val TEST_MILLIS = 10_000L
    }
}
