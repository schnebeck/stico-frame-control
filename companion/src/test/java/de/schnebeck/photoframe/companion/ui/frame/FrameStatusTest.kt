// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.companion.ui.frame

import de.schnebeck.photoframe.link.ClientRole
import de.schnebeck.photoframe.link.DisplayMode
import de.schnebeck.photoframe.link.FrameState
import java.time.Instant
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class FrameStatusTest {
    private val now = Instant.ofEpochSecond(1_000)
    private val on = FrameState("Frame", "Anna", ClientRole.PARTICIPANT, display = DisplayMode.ON)
    private val dark = on.copy(display = DisplayMode.DARK)
    private val off = on.copy(display = DisplayMode.OFF)

    @Test
    fun `only an answer proves that the frame is on`() {
        assertNull(on.status(hasAnswered = null, now))
        assertEquals(FrameStatus.On, on.status(hasAnswered = true, now))
        assertEquals(FrameStatus.Dark, dark.status(hasAnswered = true, now))
        assertEquals(FrameStatus.Lost, on.status(hasAnswered = false, now))
        assertEquals(FrameStatus.Lost, dark.status(hasAnswered = false, now))
    }

    @Test
    fun `a frame that has signed off is not asked`() {
        assertFalse(off.shouldAnswer(now))
        assertEquals(FrameStatus.Off, off.status(hasAnswered = null, now))
        val night = off.copy(restsUntil = 2_000)
        assertFalse(night.shouldAnswer(now))
        assertEquals(FrameStatus.Night(Instant.ofEpochSecond(2_000)), night.status(hasAnswered = null, now))
        // It should be back by now
        assertEquals(FrameStatus.Off, night.status(hasAnswered = null, Instant.ofEpochSecond(3_000)))
    }

    @Test
    fun `without reports from the cloud nothing is claimed`() {
        val slow = on.copy(looksEveryMinutes = 30)
        assertFalse(slow.shouldAnswer(now))
        assertNull(slow.status(hasAnswered = null, now))
        assertEquals(FrameStatus.Off, off.copy(looksEveryMinutes = 30).status(hasAnswered = null, now))
    }

    @Test
    fun `a frame that does not mention its display can still be missing`() {
        val silent = on.copy(display = null)
        assertTrue(silent.shouldAnswer(now))
        assertNull(silent.status(hasAnswered = true, now))
        assertEquals(FrameStatus.Lost, silent.status(hasAnswered = false, now))
    }
}
