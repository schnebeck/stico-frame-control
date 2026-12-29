// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.companion.data

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.container.Mp4TimestampData
import androidx.media3.effect.Presentation
import androidx.media3.transformer.Composition
import androidx.media3.transformer.DefaultEncoderFactory
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.InAppMp4Muxer
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import androidx.media3.transformer.VideoEncoderSettings
import de.schnebeck.photoframe.data.metadata.Mp4Xmp
import de.schnebeck.photoframe.link.LinkLayout
import java.io.File
import java.io.IOException
import java.time.Instant
import kotlin.time.Duration.Companion.milliseconds
import kotlin.time.Duration.Companion.minutes
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Makes a copy of a video for the frame: in a format that every frame can play, small enough for the
 * way, and not longer than [MAX_LENGTH]. Of the data in the original it only keeps the date.
 */
@OptIn(UnstableApi::class)
class VideoPreparer(private val context: Context, private val inspector: VideoInspector) {
    /** Returns a temporary file. [onProgress] hears a number between 0 and 1. */
    suspend fun prepare(video: Uri, caption: String, onProgress: (Float) -> Unit): File {
        val facts = inspector.facts(video) ?: throw UnreadablePhotoException()
        val target = context.temporaryFile(LinkLayout.VIDEO_SUFFIX)
        var isComplete = false
        try {
            transform(video, facts, target, onProgress)
            check(target)
            if (caption.isNotBlank()) {
                runInterruptible(Dispatchers.IO) { Mp4Xmp.append(target, caption) }
            }
            isComplete = true
            return target
        } finally {
            if (!isComplete) {
                target.delete()
            }
        }
    }

    /** The place of a recording must not leave this device, whatever the library copies. */
    private suspend fun check(copy: File) {
        val facts = inspector.facts(copy) ?: throw UnreadablePhotoException()
        if (facts.hasPlace || copy.length() > LinkLayout.MAX_VIDEO_BYTES) {
            throw IOException("The copy of the video cannot be sent")
        }
    }

    /** The library wants to be called on a thread with a message queue and does its work on others. */
    private suspend fun transform(video: Uri, facts: VideoFacts, target: File, onProgress: (Float) -> Unit) =
        withContext(Dispatchers.Main) {
            val end = CompletableDeferred<Unit>()
            val transformer = transformer(facts.takenAt, end)
            transformer.start(composition(video, facts), target.path)
            try {
                val progress = ProgressHolder()
                while (withTimeoutOrNull(PROGRESS_INTERVAL) { end.await() } == null) {
                    if (transformer.getProgress(progress) == Transformer.PROGRESS_STATE_AVAILABLE) {
                        onProgress(progress.progress / PERCENT)
                    }
                }
            } finally {
                if (!end.isCompleted) {
                    transformer.cancel()
                }
            }
        }

    private fun composition(video: Uri, facts: VideoFacts): Composition {
        val clipping = MediaItem.ClippingConfiguration.Builder().setEndPositionMs(MAX_LENGTH.inWholeMilliseconds)
        val item = MediaItem.Builder().setUri(video).setClippingConfiguration(clipping.build()).build()
        val size = listOfNotNull<Effect>(
            Presentation.createForShortSide(SHORT_SIDE).takeIf { facts.shortSide > SHORT_SIDE },
        )
        val edited = EditedMediaItem.Builder(item).setEffects(Effects(emptyList(), size)).build()
        return Composition.Builder(EditedMediaItemSequence.withAudioAndVideoFrom(listOf(edited)))
            .setHdrMode(Composition.HDR_MODE_TONE_MAP_HDR_TO_SDR_USING_OPEN_GL)
            .build()
    }

    private fun transformer(takenAt: Instant?, end: CompletableDeferred<Unit>): Transformer {
        val quality = VideoEncoderSettings.Builder().setBitrate(BITS_PER_SECOND).build()
        val encoders = DefaultEncoderFactory.Builder(context).setRequestedVideoEncoderSettings(quality).build()
        val muxers = InAppMp4Muxer.Factory { entries ->
            entries.clear()
            takenAt?.let { entries.add(it.toTimestamp()) }
        }
        return Transformer.Builder(context)
            .setVideoMimeType(MimeTypes.VIDEO_H264)
            .setAudioMimeType(MimeTypes.AUDIO_AAC)
            .setEncoderFactory(encoders)
            .setMuxerFactory(muxers)
            .setUsePlatformDiagnostics(false)
            .addListener(EndListener(end))
            .build()
    }

    private fun Instant.toTimestamp(): Mp4TimestampData {
        val time = Mp4TimestampData.unixTimeToMp4TimeSeconds(toEpochMilli())
        return Mp4TimestampData(time, time)
    }

    private class EndListener(private val end: CompletableDeferred<Unit>) : Transformer.Listener {
        override fun onCompleted(composition: Composition, exportResult: ExportResult) {
            end.complete(Unit)
        }

        override fun onError(composition: Composition, exportResult: ExportResult, exportException: ExportException) {
            end.completeExceptionally(IOException("The video cannot be converted", exportException))
        }
    }

    companion object {
        val MAX_LENGTH = 1.minutes
        private const val SHORT_SIDE = 720
        private const val BITS_PER_SECOND = 4_000_000
        private const val PERCENT = 100f
        private val PROGRESS_INTERVAL = 300.milliseconds
    }
}
