// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.companion.data

import android.content.Context
import android.util.Log
import de.schnebeck.photoframe.data.image.ImageScaler
import de.schnebeck.photoframe.link.LinkLayout
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runInterruptible
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

/** Small pictures on this device, so that a list does not load everything again each time. */
class ThumbStore(context: Context) {
    private val root = File(context.cacheDir, "thumbs")
    private val scaler = ImageScaler { THUMB_EDGE }
    private val permits = Semaphore(MAX_PARALLEL)

    /**
     * Picture of a photo this device has sent. For the sake of a small picture no whole video is loaded
     * again, so there may be none of a video.
     */
    suspend fun ofOwn(frame: String, name: String, channel: FrameChannel): File? = load(frame, name) { target ->
        if (LinkLayout.isVideo(name)) {
            throw IOException("Only the first picture is kept here")
        }
        val original = File(target.path + ".full")
        try {
            channel.loadPhoto(name, original)
            scale(original, target)
        } finally {
            original.delete()
        }
    }

    /** Picture of a photo in the catalogue. */
    suspend fun ofCatalog(frame: String, id: String, channel: FrameChannel): File? =
        load(frame, id) { target -> channel.loadThumb(id, target) }

    /** Saves the later way over the network for a photo that is still here. */
    suspend fun keep(frame: String, name: String, photo: File) {
        val target = fileOf(frame, name)
        target.parentFile?.mkdirs()
        scale(photo, target)
    }

    fun clear(frame: String) {
        File(root, frame).deleteRecursively()
    }

    private suspend fun load(frame: String, name: String, fetch: suspend (File) -> Unit): File? {
        val target = fileOf(frame, name)
        if (target.exists()) {
            return target
        }
        target.parentFile?.mkdirs()
        val partial = File(target.path + ".part")
        return try {
            permits.withPermit { fetch(partial) }
            target.takeIf { partial.renameTo(it) }
        } catch (e: IOException) {
            Log.i(TAG, "No small picture: ${e.javaClass.simpleName}")
            null
        } finally {
            partial.delete()
        }
    }

    /** The names come from the cloud and must not lead to another directory. */
    private fun fileOf(frame: String, name: String): File = File(File(root, frame), name.replace('/', '_'))

    private suspend fun scale(from: File, to: File) = runInterruptible(Dispatchers.Default) {
        val bitmap = scaler.load(from, null) ?: throw UnreadablePhotoException()
        scaler.write(bitmap, to)
        bitmap.recycle()
    }

    private companion object {
        const val TAG = "ThumbStore"
        const val THUMB_EDGE = 480
        const val MAX_PARALLEL = 4
    }
}
