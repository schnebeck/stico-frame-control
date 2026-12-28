// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.companion.ui.frame

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import de.schnebeck.photoframe.companion.R
import de.schnebeck.photoframe.link.FrameCommand
import de.schnebeck.photoframe.link.FrameState
import de.schnebeck.photoframe.link.ReportGap
import java.time.Instant
import java.util.Date

/** Reason why the frame does not answer now although nothing is wrong. */
sealed interface Silence {
    /** The frame sleeps until the morning. */
    data class Night(val until: Instant) : Silence

    /** The cloud of the frame does not report changes, so the frame only looks from time to time. */
    data class Unreported(val minutes: Int, val gap: ReportGap?) : Silence
}

fun FrameState.silence(now: Instant): Silence? {
    val end = restsUntil?.let(Instant::ofEpochSecond)
    val interval = looksEveryMinutes
    return when {
        end != null && end > now -> Silence.Night(end)
        interval != null -> Silence.Unreported(interval, reportGap)
        else -> null
    }
}

/** A text with its arguments; a moment appears as the time of day. */
data class Message(@StringRes val id: Int, val arguments: List<Any> = emptyList()) {
    @Composable
    fun resolve(): String {
        val format = android.text.format.DateFormat.getTimeFormat(LocalContext.current)
        val values = arguments.map { if (it is Instant) format.format(Date.from(it)) else it }
        return stringResource(id, *values.toTypedArray())
    }
}

/** What the silence means for all that is still to come. */
fun Silence.notice(): Message = when (this) {
    is Silence.Night -> Message(R.string.silence_night, listOf(until))
    is Silence.Unreported -> Message(gap.noticeId(), listOf(minutes))
}

/** The frame does not always tell the reason. */
@StringRes
private fun ReportGap?.noticeId(): Int = when (this) {
    ReportGap.MISSING -> R.string.silence_missing
    ReportGap.UNANSWERED -> R.string.silence_unanswered
    ReportGap.MUTE -> R.string.silence_mute
    null -> R.string.silence_unreported
}

/** What becomes of a [command] during the silence. */
fun Silence.effectOn(command: FrameCommand, isJustSent: Boolean): Message = when (this) {
    is Silence.Night -> {
        val text = when {
            command is FrameCommand.LeaveNote -> R.string.control_night_note
            isJustSent -> R.string.control_night_sent
            command.validity == null -> R.string.control_night_change
            else -> R.string.control_night
        }
        Message(text, listOf(until))
    }
    is Silence.Unreported -> when {
        command is FrameCommand.LeaveNote -> Message(R.string.control_unreported_note, listOf(minutes))
        isJustSent -> Message(R.string.control_unreported_sent, listOf(minutes))
        command.validity == null -> Message(R.string.control_unreported_change, listOf(minutes))
        else -> Message(R.string.control_unreported)
    }
}
