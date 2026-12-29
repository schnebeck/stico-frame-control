// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.companion.ui.frame

import de.schnebeck.photoframe.link.DisplayMode
import de.schnebeck.photoframe.link.FrameState
import java.time.Instant

/** What somebody in front of the frame sees, as far as this device can tell. */
sealed interface FrameStatus {
    data object On : FrameStatus

    /** The display is dark, but the frame follows its clients. */
    data object Dark : FrameStatus

    data class Night(val until: Instant) : FrameStatus

    /** The frame has signed off. */
    data object Off : FrameStatus

    /** The frame should answer but does not, for instance without power. */
    data object Lost : FrameStatus
}

/** Whether a greeting makes sense: a frame that is off or hears nothing from its cloud cannot answer in time. */
fun FrameState.shouldAnswer(now: Instant): Boolean = display != DisplayMode.OFF && silence(now) == null

/**
 * Null while nothing is certain. [hasAnswered] is the result of the latest greeting, null without one.
 * Only an answer proves that the last word of the frame still holds.
 */
fun FrameState.status(hasAnswered: Boolean?, now: Instant): FrameStatus? {
    val silence = silence(now)
    return when {
        silence is Silence.Night -> FrameStatus.Night(silence.until)
        display == DisplayMode.OFF -> FrameStatus.Off
        silence != null || hasAnswered == null -> null
        !hasAnswered -> FrameStatus.Lost
        display == DisplayMode.ON -> FrameStatus.On
        display == DisplayMode.DARK -> FrameStatus.Dark
        else -> null
    }
}
