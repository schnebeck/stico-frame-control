// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.companion.data

import android.content.Context
import de.schnebeck.photoframe.link.LinkLayout
import java.io.File
import java.io.IOException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** A photo or a video that is ready for its way to the frame. */
data class OutboxItem(
    val file: File,
    /** Name of the photo in the shared folder. */
    val name: String,
    /** Whether the frame shows it as soon as it arrives. */
    val isShownAtOnce: Boolean,
)

/** The frame has been asked to show a photo that has just arrived. */
data class Announcement(val frame: String, val photo: String, val commandFile: String, val time: Long)

enum class SendProblem {
    /** The Nextcloud has no space left. */
    CLOUD_FULL,
    REFUSED,

    /** The server does not take files of this size. The file has been given up. */
    TOO_LARGE,
}

/** Photos that wait for their transfer. They survive the end of the app and a time without network. */
class Outbox(context: Context) {
    private val root = File(context.noBackupFilesDir, "outbox")
    private val mutableWaiting = MutableStateFlow(countAll())
    private val mutableProblem = MutableStateFlow<SendProblem?>(null)
    private val mutableAnnounced = MutableStateFlow<Announcement?>(null)

    /** Number of waiting photos by the id of the frame. */
    val waiting: StateFlow<Map<String, Int>> = mutableWaiting.asStateFlow()
    val problem: StateFlow<SendProblem?> = mutableProblem.asStateFlow()

    /** The latest announcement whose reply nobody has read yet. */
    val announced: StateFlow<Announcement?> = mutableAnnounced.asStateFlow()

    /** Takes over the finished file [prepared] and returns the name of the photo. */
    fun add(frame: String, prepared: File, isShownAtOnce: Boolean): String {
        val directory = File(root, frame)
        directory.mkdirs()
        val id = LinkLayout.newId()
        val suffix = if (LinkLayout.isVideo(prepared.name)) LinkLayout.VIDEO_SUFFIX else SUFFIX
        val file = File(directory, id + (if (isShownAtOnce) SHOW_MARK else "") + suffix)
        if (!prepared.renameTo(file)) {
            prepared.copyTo(file, overwrite = true)
            prepared.delete()
        }
        mutableProblem.value = null
        mutableWaiting.value = countAll()
        return id + suffix
    }

    /** The oldest waiting photo. */
    fun next(frame: String): OutboxItem? {
        val file = File(root, frame).listFiles()?.minByOrNull { it.lastModified() } ?: return null
        val id = file.name.substringBefore('.')
        return OutboxItem(file, "$id.${file.extension}", SHOW_MARK in file.name)
    }

    fun onSent(item: OutboxItem) {
        if (!item.file.delete()) {
            throw IOException("A sent photo cannot be removed")
        }
        mutableWaiting.value = countAll()
    }

    fun onProblem(problem: SendProblem?) {
        mutableProblem.value = problem
    }

    fun onAnnounced(announcement: Announcement) {
        mutableAnnounced.value = announcement
    }

    fun onAnswered(announcement: Announcement) {
        mutableAnnounced.compareAndSet(announcement, null)
    }

    fun clear(frame: String) {
        File(root, frame).deleteRecursively()
        mutableProblem.value = null
        mutableWaiting.value = countAll()
    }

    private fun countAll(): Map<String, Int> =
        root.listFiles().orEmpty().associate { it.name to it.list().orEmpty().size }.filterValues { it > 0 }

    private companion object {
        const val SUFFIX = ".jpg"
        const val SHOW_MARK = ".show"
    }
}
