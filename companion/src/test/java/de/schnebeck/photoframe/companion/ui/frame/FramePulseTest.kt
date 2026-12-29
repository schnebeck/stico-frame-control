// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.companion.ui.frame

import de.schnebeck.photoframe.companion.data.FrameChannel
import de.schnebeck.photoframe.link.ClientRole
import de.schnebeck.photoframe.link.DisplayMode
import de.schnebeck.photoframe.link.FrameState
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import java.io.IOException
import java.time.Instant
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FramePulseTest {
    private val channel = mockk<FrameChannel>()
    private val status = MutableStateFlow<ControlStatus>(ControlStatus.Idle)
    private val completed = MutableStateFlow(0)
    private val control = mockk<RemoteControl> {
        every { status } returns this@FramePulseTest.status
        every { completed } returns this@FramePulseTest.completed
    }
    private val on = FrameState("Frame", "Anna", ClientRole.PARTICIPANT, display = DisplayMode.ON)
    private val state = MutableStateFlow<FrameState?>(null)
    private val pulse = FramePulse(channel, control) { Instant.EPOCH }

    private fun TestScope.open() {
        backgroundScope.launch { pulse.watch(state) }
        runCurrent()
    }

    @Test
    fun `the frame is greeted at once and then from time to time`() = runTest {
        coEvery { channel.greet(any()) } returns true
        open()
        coVerify(exactly = 0) { channel.greet(any()) }
        state.value = on
        runCurrent()
        assertEquals(true, pulse.hasAnswered.value)
        // Another field does not matter
        state.value = on.copy(showsVideos = true)
        advanceTimeBy(4.minutes)
        coVerify(exactly = 1) { channel.greet(any()) }
        advanceTimeBy(2.minutes)
        coVerify(exactly = 2) { channel.greet(any()) }
    }

    @Test
    fun `the doubt comes early and a late answer removes it`() = runTest {
        val answer = CompletableDeferred<Boolean>()
        coEvery { channel.greet(any()) } coAnswers { answer.await() }
        state.value = on
        open()
        advanceTimeBy(19.seconds)
        assertNull(pulse.hasAnswered.value)
        advanceTimeBy(2.seconds)
        assertEquals(false, pulse.hasAnswered.value)
        answer.complete(true)
        runCurrent()
        assertEquals(true, pulse.hasAnswered.value)
    }

    @Test
    fun `a frame that is off is asked as soon as it is back`() = runTest {
        coEvery { channel.greet(any()) } returns true
        state.value = on.copy(display = DisplayMode.OFF)
        open()
        advanceTimeBy(10.minutes)
        coVerify(exactly = 0) { channel.greet(any()) }
        state.value = on
        runCurrent()
        assertEquals(true, pulse.hasAnswered.value)
    }

    @Test
    fun `a command in progress comes first and its result is an answer too`() = runTest {
        coEvery { channel.greet(any()) } returns false
        status.value = ControlStatus.Waiting
        state.value = on
        open()
        advanceTimeBy(1.minutes)
        coVerify(exactly = 0) { channel.greet(any()) }
        completed.value = 1
        runCurrent()
        assertEquals(true, pulse.hasAnswered.value)
    }

    @Test
    fun `without a network nothing is claimed`() = runTest {
        coEvery { channel.greet(any()) } throws IOException()
        state.value = on
        open()
        assertNull(pulse.hasAnswered.value)
        advanceTimeBy(31.seconds)
        coVerify(exactly = 2) { channel.greet(any()) }
    }
}
