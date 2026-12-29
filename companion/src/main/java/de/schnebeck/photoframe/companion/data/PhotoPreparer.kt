// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.companion.data

import android.content.Context
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import de.schnebeck.photoframe.data.image.ImageScaler
import de.schnebeck.photoframe.data.metadata.JpegXmpWriter
import de.schnebeck.photoframe.data.metadata.XmpCaptionParser
import de.schnebeck.photoframe.data.metadata.XmpExtractor
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runInterruptible

/** The chosen file is no picture this device can read. */
class UnreadablePhotoException : IOException("Unreadable photo")

/**
 * Makes a copy for the frame. The copy has the size a frame can use, and of the data in the
 * original it only keeps the date and the caption, not the place or the device.
 */
class PhotoPreparer(private val context: Context, private val captions: XmpCaptionParser) {
    private val scaler = ImageScaler { MAX_EDGE }

    /** Returns a temporary file. An empty [caption] leaves the one of the original. */
    suspend fun prepare(photo: Uri, caption: String): File = runInterruptible(Dispatchers.IO) {
        val original = context.temporaryFile(SUFFIX)
        val scaled = context.temporaryFile(SUFFIX)
        try {
            copy(photo, original)
            val exif = readExif(original)
            val bitmap = scaler.load(original, exif) ?: throw UnreadablePhotoException()
            scaler.write(bitmap, scaled)
            bitmap.recycle()
            copyDate(exif, scaled)
            val text = caption.ifBlank { XmpExtractor.extract(original)?.let(captions::parse).orEmpty() }
            if (text.isBlank()) scaled else withCaption(scaled, text)
        } finally {
            original.delete()
        }
    }

    private fun withCaption(scaled: File, caption: String): File {
        val target = context.temporaryFile(SUFFIX)
        JpegXmpWriter.write(scaled, caption, target)
        scaled.delete()
        return target
    }

    private fun copyDate(from: ExifInterface?, to: File) {
        val date = from?.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL) ?: return
        val exif = ExifInterface(to)
        exif.setAttribute(ExifInterface.TAG_DATETIME_ORIGINAL, date)
        exif.saveAttributes()
    }

    private fun copy(photo: Uri, target: File) {
        val stream = try {
            context.contentResolver.openInputStream(photo)
        } catch (e: SecurityException) {
            throw IOException("The other app does not allow access", e)
        } ?: throw UnreadablePhotoException()
        stream.use { input -> target.outputStream().use { input.copyTo(it) } }
    }

    private fun readExif(file: File): ExifInterface? = try {
        ExifInterface(file)
    } catch (_: IOException) {
        null
    }

    private companion object {
        /** Long edge of the largest usual tablet display. */
        const val MAX_EDGE = 2_560
        const val SUFFIX = ".jpg"
    }
}

/** Place for a file on its way from another app to the outbox. */
internal fun Context.temporaryFile(suffix: String): File {
    val directory = File(cacheDir, "prepared")
    directory.mkdirs()
    return File.createTempFile("copy", suffix, directory)
}
