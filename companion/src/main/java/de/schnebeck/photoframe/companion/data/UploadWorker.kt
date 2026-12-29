// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.companion.data

import android.content.Context
import android.util.Log
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import de.schnebeck.photoframe.companion.CompanionApp
import de.schnebeck.photoframe.data.net.HttpStatusException
import de.schnebeck.photoframe.link.FrameCommand
import java.io.IOException
import java.net.HttpURLConnection
import java.util.concurrent.TimeUnit

/** Brings the waiting photos to the frames, even if the app has been closed in the meantime. */
class UploadWorker(context: Context, parameters: WorkerParameters) : CoroutineWorker(context, parameters) {
    private val app = applicationContext as CompanionApp

    override suspend fun doWork(): Result {
        var isComplete = true
        for (frame in app.frames.current().filter { !it.isLockedOut }) {
            isComplete = send(frame) && isComplete
        }
        return if (isComplete) Result.success() else Result.retry()
    }

    /** Returns false if another attempt makes sense. */
    private suspend fun send(frame: PairedFrame): Boolean {
        val channel = app.channel(frame)
        return try {
            sendAll(frame, channel)
            true
        } catch (e: HttpStatusException) {
            Log.w(TAG, "The server answers ${e.code}")
            onRefused(frame, e.code)
        } catch (e: IOException) {
            Log.i(TAG, "The photos have to wait: ${e.javaClass.simpleName}")
            false
        }
    }

    private suspend fun sendAll(frame: PairedFrame, channel: FrameChannel) {
        while (true) {
            val item = app.outbox.next(frame.id) ?: return
            val isSent = send(item, channel)
            app.outbox.onSent(item)
            app.outbox.onProblem(if (isSent) null else SendProblem.TOO_LARGE)
            if (isSent && item.isShownAtOnce) {
                val file = channel.post(FrameCommand.ShowOwnPhoto(item.name))
                app.outbox.onAnnounced(Announcement(frame.id, item.name, file, System.currentTimeMillis()))
            }
        }
    }

    /** Returns false for a file that this server will never take, so that it does not hold up the others. */
    private suspend fun send(item: OutboxItem, channel: FrameChannel): Boolean = try {
        channel.sendPhoto(item.file, item.name)
        true
    } catch (e: HttpStatusException) {
        if (e.code != HttpURLConnection.HTTP_ENTITY_TOO_LARGE) {
            throw e
        }
        false
    }

    private suspend fun onRefused(frame: PairedFrame, code: Int): Boolean {
        when (code) {
            HttpURLConnection.HTTP_UNAUTHORIZED, HttpURLConnection.HTTP_NOT_FOUND ->
                app.frames.setLockedOut(frame.id, isLockedOut = true)
            HTTP_INSUFFICIENT_STORAGE -> app.outbox.onProblem(SendProblem.CLOUD_FULL)
            HttpURLConnection.HTTP_FORBIDDEN -> app.outbox.onProblem(SendProblem.REFUSED)
            else -> return false
        }
        return true
    }

    companion object {
        private const val TAG = "UploadWorker"
        private const val NAME = "upload"
        private const val BACKOFF_SECONDS = 20L
        private const val HTTP_INSUFFICIENT_STORAGE = 507

        fun start(context: Context) {
            val request = OneTimeWorkRequestBuilder<UploadWorker>()
                .setConstraints(Constraints(requiredNetworkType = NetworkType.CONNECTED))
                .setBackoffCriteria(BackoffPolicy.LINEAR, BACKOFF_SECONDS, TimeUnit.SECONDS)
                .build()
            WorkManager.getInstance(context).enqueueUniqueWork(NAME, ExistingWorkPolicy.APPEND_OR_REPLACE, request)
        }
    }
}
