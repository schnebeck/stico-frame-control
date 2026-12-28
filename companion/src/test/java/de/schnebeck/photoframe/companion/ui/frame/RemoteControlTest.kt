// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.companion.ui.frame

import de.schnebeck.photoframe.companion.R
import de.schnebeck.photoframe.companion.data.FrameChannel
import de.schnebeck.photoframe.link.ClientRole
import de.schnebeck.photoframe.link.FrameCommand
import de.schnebeck.photoframe.link.FrameState
import de.schnebeck.photoframe.link.Outcome
import de.schnebeck.photoframe.link.Reply
import de.schnebeck.photoframe.link.ReportGap
import io.mockk.coEvery
import io.mockk.mockk
import java.io.IOException
import java.time.Instant
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class RemoteControlTest {
    private val channel = mockk<FrameChannel>()
    private val command = FrameCommand.ListFolders("")

    private fun problem(text: Int) = ControlStatus.Finished(Message(text), isProblem = true)

    @Test
    fun `the result is shown for a while`() = runTest {
        coEvery { channel.run(command, any()) } returns Reply(Outcome.DONE)
        val control = RemoteControl(this, channel)
        control.run(command, R.string.control_shown)
        assertEquals(ControlStatus.Finished(Message(R.string.control_shown), isProblem = false), control.status.value)
        assertEquals(1, control.completed.value)
        advanceUntilIdle()
        assertEquals(ControlStatus.Idle, control.status.value)
    }

    @Test
    fun `a closed dialog no longer waits`() = runTest {
        coEvery { channel.run(command, any()) } coAnswers { CompletableDeferred<Reply>().await() }
        val control = RemoteControl(this, channel)
        val dialog = launch { control.run(command, done = null) }
        runCurrent()
        assertEquals(ControlStatus.Waiting, control.status.value)
        dialog.cancel()
        runCurrent()
        assertEquals(ControlStatus.Idle, control.status.value)
    }

    @Test
    fun `an earlier command does not cover the status of the latest`() = runTest {
        val earlier = CompletableDeferred<Reply?>()
        coEvery { channel.run(command, any()) } coAnswers { earlier.await() }
        val latest = FrameCommand.ShowPhoto("a")
        coEvery { channel.run(latest, any()) } returns Reply(Outcome.ASLEEP)
        val control = RemoteControl(backgroundScope, channel)
        val first = launch { control.run(command, done = null) }
        runCurrent()
        control.run(latest, R.string.control_shown)
        earlier.complete(Reply(Outcome.DONE))
        first.join()
        assertEquals(problem(R.string.control_asleep), control.status.value)
    }

    @Test
    fun `problems have a reason and no reply`() = runTest {
        val control = RemoteControl(backgroundScope, channel)
        coEvery { channel.run(any(), any()) } throws IOException()
        assertNull(control.run(command, done = null))
        assertEquals(problem(R.string.control_no_network), control.status.value)
        coEvery { channel.run(any(), any()) } returns null
        assertNull(control.run(command, done = null))
        assertEquals(problem(R.string.control_no_answer), control.status.value)
        control.run(FrameCommand.SetHidden(setOf("a"), true), done = null)
        assertEquals(problem(R.string.control_later), control.status.value)
        assertEquals(0, control.completed.value)
    }

    @Test
    fun `a silent frame gets only what does not lose its meaning`() = runTest {
        val end = Instant.ofEpochSecond(60)
        val posted = mutableListOf<FrameCommand>()
        coEvery { channel.post(capture(posted)) } returns "name"
        val control = RemoteControl(backgroundScope, channel) { Silence.Night(end) }
        assertNull(control.run(FrameCommand.ShowPhoto("a"), R.string.control_shown))
        val refused = ControlStatus.Finished(Message(R.string.control_night, listOf(end)), isProblem = true)
        assertEquals(refused, control.status.value)
        val change = FrameCommand.SetHidden(setOf("a"), true)
        assertNull(control.run(change, done = null))
        val later = ControlStatus.Finished(Message(R.string.control_night_change, listOf(end)), isProblem = false)
        assertEquals(later, control.status.value)
        control.follow("name", FrameCommand.ShowOwnPhoto("a"), R.string.control_shown)
        val sent = ControlStatus.Finished(Message(R.string.control_night_sent, listOf(end)), isProblem = false)
        assertEquals(sent, control.status.value)
        control.follow("name", FrameCommand.LeaveNote("a", "Text"), R.string.control_note)
        val note = ControlStatus.Finished(Message(R.string.control_night_note, listOf(end)), isProblem = false)
        assertEquals(note, control.status.value)
        assertEquals(listOf<FrameCommand>(change), posted)
    }

    @Test
    fun `the state of the frame tells why it is silent`() {
        val now = Instant.ofEpochSecond(100)
        val state = FrameState("Frame", "Anna", ClientRole.PARTICIPANT)
        assertNull(state.silence(now))
        assertNull(state.copy(restsUntil = 100).silence(now))
        assertEquals(Silence.Night(Instant.ofEpochSecond(101)), state.copy(restsUntil = 101).silence(now))
        val unreported = state.copy(looksEveryMinutes = 30)
        assertEquals(Silence.Unreported(30, gap = null), unreported.silence(now))
        val mute = unreported.copy(reportGap = ReportGap.MUTE).silence(now)
        assertEquals(Message(R.string.silence_mute, listOf(30)), mute?.notice())
    }
}
