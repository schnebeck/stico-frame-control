// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.companion.ui.manage

import de.schnebeck.photoframe.companion.data.FrameChannel
import de.schnebeck.photoframe.companion.ui.frame.RemoteControl
import de.schnebeck.photoframe.companion.ui.frame.Silence
import de.schnebeck.photoframe.domain.model.FrameSettings
import de.schnebeck.photoframe.link.FrameCommand
import de.schnebeck.photoframe.link.FrameControl
import de.schnebeck.photoframe.link.FrameFolder
import de.schnebeck.photoframe.link.Outcome
import de.schnebeck.photoframe.link.Reply
import de.schnebeck.photoframe.link.SettingsPatch
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FrameManagerTest {
    private val channel = mockk<FrameChannel>()
    private val completed = mutableListOf<JsonObject>()
    private val inCloud = sortedMapOf<String, FrameCommand>()
    private val before = FrameSettings()
    private val zoomOff = before.copy(slideshow = before.slideshow.copy(kenBurns = false))
    private val both = zoomOff.copy(slideshow = zoomOff.slideshow.copy(pairPortraits = true))

    private suspend fun manager(scope: CoroutineScope, silence: Silence? = null): FrameManager {
        coEvery { channel.waitingCommands() } answers { inCloud.keys.toList() }
        coEvery { channel.command(any()) } answers { inCloud[firstArg<String>()] }
        coEvery { channel.post(any()) } answers {
            "${inCloud.size}".also { inCloud[it] = firstArg<FrameCommand>() }
        }
        coEvery { channel.run(any(), any()) } coAnswers {
            delay(TRANSFER_TIME)
            (firstArg<FrameCommand>() as? FrameCommand.ChangeSettings)?.let { completed += it.changes }
            Reply(Outcome.DONE)
        }
        return FrameManager(scope, channel, RemoteControl(scope, channel) { silence }).apply {
            onControl(FrameControl(before, emptyList()))
        }
    }

    @Test
    fun `quick changes travel together`() = runTest {
        val manager = manager(this)
        manager.update { zoomOff }
        advanceTimeBy(SHORT_PAUSE)
        manager.update { both }
        advanceUntilIdle()
        assertEquals(listOf(SettingsPatch.between(before, both)), completed)
    }

    @Test
    fun `a change during a transmission does not break it off`() = runTest {
        val manager = manager(this)
        manager.update { zoomOff }
        advanceTimeBy(LONG_PAUSE)
        manager.update { both }
        advanceUntilIdle()
        val expected = listOf(SettingsPatch.between(before, zoomOff), SettingsPatch.between(zoomOff, both))
        assertEquals(expected, completed)
    }

    @Test
    fun `an outdated state of the frame does not undo a change`() = runTest {
        val manager = manager(this)
        manager.update { both }
        manager.onControl(FrameControl(before, emptyList()))
        assertEquals(both, manager.control.value?.settings)
        advanceUntilIdle()
        manager.onControl(FrameControl(zoomOff, emptyList()))
        assertEquals(zoomOff, manager.control.value?.settings)
    }

    @Test
    fun `the switch for subfolders does not jump back while the frame is at work`() = runTest {
        val folders = listOf(FrameFolder("/A", 1, withSubfolders = false), FrameFolder("/B", 1, withSubfolders = false))
        val manager = manager(this)
        manager.onControl(FrameControl(before, folders))
        manager.reachSubfolders("/A", isDeep = true)
        val depths = { manager.control.value?.folders?.map { it.withSubfolders } }
        assertEquals(listOf(true, false), depths())
        manager.onControl(FrameControl(before, folders))
        assertEquals(listOf(true, false), depths())
        advanceUntilIdle()
        coVerify { channel.run(FrameCommand.UseFolder("/A", isUsed = true, withSubfolders = true), any()) }
        manager.onControl(FrameControl(before, folders))
        assertEquals(listOf(false, false), depths())
    }

    @Test
    fun `a change stays visible until a silent frame has fetched it`() = runTest {
        val manager = manager(this, Silence.Unreported(30, gap = null))
        manager.update { zoomOff }
        advanceUntilIdle()
        assertTrue(manager.hasWaiting.value)
        manager.onControl(FrameControl(before, emptyList()))
        assertEquals(zoomOff, manager.control.value?.settings)
        // The frame has fetched the change, but not yet written its state
        inCloud.clear()
        manager.onControl(FrameControl(before, emptyList()))
        assertFalse(manager.hasWaiting.value)
        assertEquals(zoomOff, manager.control.value?.settings)
        // It has not accepted the change
        manager.onControl(FrameControl(before, emptyList()))
        assertEquals(before, manager.control.value?.settings)
    }

    @Test
    fun `the cloud remembers the changes when the app has been closed`() = runTest {
        inCloud["1"] = FrameCommand.ChangeSettings(SettingsPatch.between(before, both))
        inCloud["2"] = FrameCommand.ChangeSettings(SettingsPatch.between(both, zoomOff))
        val manager = manager(this)
        assertEquals(zoomOff, manager.control.value?.settings)
        assertTrue(manager.hasWaiting.value)
    }

    private companion object {
        const val SHORT_PAUSE = 300L
        const val LONG_PAUSE = 1_500L
        const val TRANSFER_TIME = 2_000L
    }
}
