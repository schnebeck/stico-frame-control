// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.companion.ui.frame

import de.schnebeck.photoframe.companion.data.FrameChannel
import de.schnebeck.photoframe.link.FrameState
import java.io.IOException
import java.time.Instant
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Finds out whether the frame is running. Its state document cannot tell, because a frame without
 * power leaves the last one behind.
 */
class FramePulse(
    private val channel: FrameChannel,
    private val control: RemoteControl,
    private val now: () -> Instant = Instant::now,
) {
    private val mutableAnswered = MutableStateFlow<Boolean?>(null)

    /** Result of the latest greeting; null while it is open. */
    val hasAnswered: StateFlow<Boolean?> = mutableAnswered.asStateFlow()

    /** Greets the frame at once, after every change of its display, and from time to time. */
    suspend fun watch(state: Flow<FrameState?>) = coroutineScope {
        mutableAnswered.value = null
        launch { control.completed.drop(1).collect { mutableAnswered.value = true } }
        state.filterNotNull()
            .distinctUntilChangedBy { Triple(it.display, it.restsUntil, it.looksEveryMinutes) }
            .collectLatest { current ->
                while (true) {
                    if (current.shouldAnswer(now())) {
                        greet()
                    } else {
                        mutableAnswered.value = null
                    }
                    delay(if (mutableAnswered.value == true) INTERVAL else INTERVAL_WITHOUT_ANSWER)
                }
            }
    }

    /** The doubt comes early, and a late answer still removes it. */
    private suspend fun greet() = coroutineScope {
        // The frame carries out the commands of one client in turn
        control.status.first { it != ControlStatus.Waiting }
        val doubt = launch {
            delay(DOUBT_TIME)
            mutableAnswered.value = false
        }
        val answer = try {
            channel.greet()
        } catch (_: IOException) {
            null
        }
        doubt.cancel()
        mutableAnswered.value = answer
    }

    private companion object {
        val INTERVAL = 5.minutes
        val INTERVAL_WITHOUT_ANSWER = 30.seconds
        val DOUBT_TIME = 20.seconds
    }
}
