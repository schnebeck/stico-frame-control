// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.companion.data

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.Log
import de.schnebeck.photoframe.data.image.ImageScaler
import de.schnebeck.photoframe.data.metadata.VideoDate
import java.io.File
import java.time.Instant
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runInterruptible

/** What a video tells about itself. */
class VideoFacts(val shortSide: Int, val takenAt: Instant?, val hasPlace: Boolean)

/** Looks into videos with the means of the platform. */
class VideoInspector(private val context: Context) {
    private val scaler = ImageScaler { STILL_EDGE }

    fun isVideo(uri: Uri): Boolean = context.contentResolver.getType(uri).orEmpty().startsWith("video/")

    /** Null if this device cannot read the video. */
    suspend fun facts(uri: Uri): VideoFacts? = ask({ it.setDataSource(context, uri) }, ::factsFrom)

    suspend fun facts(file: File): VideoFacts? = ask({ it.setDataSource(file.path) }, ::factsFrom)

    /** The first picture, small enough for a list. */
    suspend fun still(uri: Uri): Bitmap? = ask({ it.setDataSource(context, uri) }, ::stillFrom)

    /** Stores the first picture of a [video] and returns its file. */
    suspend fun writeStill(video: File): File? = ask({ it.setDataSource(video.path) }) { retriever ->
        stillFrom(retriever)?.let { still ->
            File(video.path + ".still").also { scaler.write(still, it) }
        }
    }

    private fun factsFrom(retriever: MediaMetadataRetriever): VideoFacts? {
        val width = retriever.number(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
        val height = retriever.number(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
        if (width == null || height == null) {
            return null
        }
        return VideoFacts(
            shortSide = minOf(width, height),
            takenAt = VideoDate.instant(retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DATE)),
            hasPlace = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_LOCATION) != null,
        )
    }

    private fun stillFrom(retriever: MediaMetadataRetriever): Bitmap? =
        retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)?.let(scaler::fit)

    private fun MediaMetadataRetriever.number(key: Int): Int? = extractMetadata(key)?.toIntOrNull()

    private suspend fun <T : Any> ask(
        open: (MediaMetadataRetriever) -> Unit,
        read: (MediaMetadataRetriever) -> T?,
    ): T? = runInterruptible(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        try {
            open(retriever)
            read(retriever)
        } catch (e: RuntimeException) {
            // The platform reports unreadable videos and missing access with several unchecked types
            Log.w(TAG, "The video cannot be read: ${e.javaClass.simpleName}")
            null
        } finally {
            retriever.release()
        }
    }

    private companion object {
        const val TAG = "VideoInspector"
        const val STILL_EDGE = 720
    }
}
