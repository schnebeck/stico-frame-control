// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.companion.ui.frame

import androidx.annotation.StringRes
import de.schnebeck.photoframe.companion.R
import de.schnebeck.photoframe.companion.data.FrameChannel
import de.schnebeck.photoframe.data.net.HttpStatusException
import de.schnebeck.photoframe.link.FrameCommand
import de.schnebeck.photoframe.link.Outcome
import de.schnebeck.photoframe.link.Reply
import java.io.IOException
import java.util.concurrent.atomic.AtomicInteger
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** What has become of the last command. */
sealed interface ControlStatus {
    data object Idle : ControlStatus

    data object Waiting : ControlStatus

    data class Finished(val message: Message, val isProblem: Boolean) : ControlStatus
}

/** Sends commands to the frame and tells what has become of them. */
class RemoteControl(
    private val scope: CoroutineScope,
    private val channel: FrameChannel,
    private val silence: () -> Silence? = { null },
) {
    private val mutableStatus = MutableStateFlow<ControlStatus>(ControlStatus.Idle)
    private val counter = AtomicInteger()

    private val mutableCompleted = MutableStateFlow(0)

    val status: StateFlow<ControlStatus> = mutableStatus.asStateFlow()

    /** Number of commands the frame has carried out. */
    val completed: StateFlow<Int> = mutableCompleted.asStateFlow()

    /** Whether the frame will not answer for a while. */
    val isSilent: Boolean
        get() = silence() != null

    /**
     * Null if the frame has not carried out the command; the status then shows the reason. Without
     * a text for [done] the result has to speak for itself. A silent frame finds only those commands
     * later that do not lose their meaning with time.
     */
    suspend fun run(command: FrameCommand, @StringRes done: Int?): Reply? =
        if (silence() == null) {
            report(command, done, isJustSent = false) { channel.run(command) }
        } else {
            report(command, done, isJustSent = false) {
                if (command.validity == null) {
                    channel.post(command)
                }
                null
            }
        }

    /**
     * Leaves [command] in the cloud and returns its name there, for [follow]. Null if it does not
     * get there; the status then shows the reason.
     */
    suspend fun post(command: FrameCommand): String? {
        val number = counter.incrementAndGet()
        mutableStatus.value = ControlStatus.Waiting
        return try {
            channel.post(command)
        } catch (e: CancellationException) {
            release(number)
            throw e
        } catch (e: IOException) {
            finish(number, problemOf(e), isProblem = true)
            null
        }
    }

    /**
     * Like [run] for a photo or a note that has just been sent with its [command], posted as [name].
     * Every answer of the frame also goes to [onReply].
     */
    suspend fun follow(
        name: String,
        command: FrameCommand,
        @StringRes done: Int?,
        onReply: suspend (Reply) -> Unit = {},
    ): Reply? = report(command, done, isJustSent = true) {
        if (silence() == null) channel.follow(name, command)?.also { onReply(it) } else null
    }

    private suspend fun report(
        command: FrameCommand,
        @StringRes done: Int?,
        isJustSent: Boolean,
        awaitReply: suspend () -> Reply?,
    ): Reply? {
        val number = counter.incrementAndGet()
        val reason = silence()
        mutableStatus.value = ControlStatus.Waiting
        val reply = try {
            awaitReply()
        } catch (e: CancellationException) {
            release(number)
            throw e
        } catch (e: IOException) {
            finish(number, problemOf(e), isProblem = true)
            return null
        }
        if (reply == null && reason != null) {
            val isLost = command.validity != null && !isJustSent
            finish(number, reason.effectOn(command, isJustSent), isProblem = isLost)
            return null
        }
        val isDone = reply?.outcome == Outcome.DONE
        if (!isDone) {
            finish(number, Message(textFor(reply?.outcome, command)), isProblem = true)
        } else if (done != null) {
            finish(number, Message(done), isProblem = false)
        } else {
            release(number)
        }
        if (isDone) {
            mutableCompleted.update { it + 1 }
        }
        return reply.takeIf { isDone }
    }

    private fun problemOf(e: IOException): Message =
        Message(if (e is HttpStatusException) R.string.control_refused else R.string.control_no_network)

    /** Ends the waiting without a text, also for somebody who closes a dialog before the answer. */
    private fun release(number: Int) {
        if (number == counter.get()) {
            mutableStatus.value = ControlStatus.Idle
        }
    }

    /** Only the latest command may write the status, and its result disappears after a while. */
    private fun finish(number: Int, message: Message, isProblem: Boolean) {
        if (number != counter.get()) {
            return
        }
        val result = ControlStatus.Finished(message, isProblem)
        mutableStatus.value = result
        scope.launch {
            delay(if (isProblem) PROBLEM_TIME else RESULT_TIME)
            mutableStatus.compareAndSet(result, ControlStatus.Idle)
        }
    }

    @StringRes
    private fun textFor(outcome: Outcome?, command: FrameCommand): Int = when (outcome) {
        null -> when {
            command is FrameCommand.LeaveNote -> R.string.control_note_later
            command.validity == null -> R.string.control_later
            else -> R.string.control_no_answer
        }
        Outcome.ASLEEP -> R.string.control_asleep
        Outcome.BUSY -> R.string.control_busy
        Outcome.NOT_FOUND ->
            if (command is FrameCommand.RestorePhotos) R.string.control_not_in_bin else R.string.control_not_found
        Outcome.NOT_ALLOWED -> R.string.control_not_allowed
        Outcome.FULL -> R.string.control_note_full
        Outcome.EXPIRED -> R.string.control_no_answer
        Outcome.FAILED, Outcome.DONE -> R.string.control_failed
    }

    private companion object {
        val RESULT_TIME = 5.seconds
        val PROBLEM_TIME = 12.seconds
    }
}
