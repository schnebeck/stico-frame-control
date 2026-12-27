// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.companion.ui.manage

import de.schnebeck.photoframe.companion.data.FrameChannel
import de.schnebeck.photoframe.companion.ui.frame.RemoteControl
import de.schnebeck.photoframe.domain.model.FrameSettings
import de.schnebeck.photoframe.link.FrameCommand
import de.schnebeck.photoframe.link.FrameControl
import de.schnebeck.photoframe.link.Outcome
import de.schnebeck.photoframe.link.Reply
import de.schnebeck.photoframe.link.SettingsPatch
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FrameManagerTest {
    private val channel = mockk<FrameChannel>()
    private val completed = mutableListOf<JsonObject>()
    private val before = FrameSettings()
    private val zoomOff = before.copy(slideshow = before.slideshow.copy(kenBurns = false))
    private val both = zoomOff.copy(slideshow = zoomOff.slideshow.copy(pairPortraits = true))

    private fun manager(scope: CoroutineScope): FrameManager {
        coEvery { channel.run(any(), any()) } coAnswers {
            delay(TRANSFER_TIME)
            completed += firstArg<FrameCommand.ChangeSettings>().changes
            Reply(Outcome.DONE)
        }
        return FrameManager(scope, channel, RemoteControl(scope, channel)).apply {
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

    private companion object {
        const val SHORT_PAUSE = 300L
        const val LONG_PAUSE = 1_500L
        const val TRANSFER_TIME = 2_000L
    }
}
