// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.companion.data

import de.schnebeck.photoframe.data.net.HttpStatusException
import de.schnebeck.photoframe.data.net.MalformedResponseException
import de.schnebeck.photoframe.data.webdav.PropfindParser
import de.schnebeck.photoframe.link.Catalog
import de.schnebeck.photoframe.link.CatalogAccess
import de.schnebeck.photoframe.link.DavFolder
import de.schnebeck.photoframe.link.FrameCommand
import de.schnebeck.photoframe.link.FrameState
import de.schnebeck.photoframe.link.Invitation
import de.schnebeck.photoframe.link.LinkJson
import de.schnebeck.photoframe.link.LinkLayout
import de.schnebeck.photoframe.link.Reply
import java.io.File
import java.net.HttpURLConnection
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.KSerializer
import okhttp3.OkHttpClient

/** Way of this device to one frame, through the folder that both of them share. */
class FrameChannel(
    private val folder: DavFolder,
    private val openCatalog: (CatalogAccess) -> DavFolder,
) {
    private var catalogFolder: DavFolder? = null

    suspend fun state(): FrameState = read(folder, LinkLayout.STATE_FILE, FrameState.serializer())

    /** Names of the photos this device has sent, the latest first. */
    suspend fun photos(): List<String> = folder.list(LinkLayout.PHOTOS).items
        .filter { !it.isFolder }
        .sortedByDescending { it.modified }
        .map { it.name }

    suspend fun sendPhoto(file: File, name: String) =
        folder.upload("${LinkLayout.PHOTOS}/$name", file, if (LinkLayout.isVideo(name)) "video/mp4" else "image/jpeg")

    suspend fun deletePhoto(name: String) = folder.delete("${LinkLayout.PHOTOS}/$name")

    suspend fun loadPhoto(name: String, target: File) =
        folder.download("${LinkLayout.PHOTOS}/$name", target, LinkLayout.MAX_PHOTO_BYTES)

    suspend fun catalog(): Catalog =
        read(catalogFolder(), LinkLayout.INDEX_FILE, Catalog.serializer(), LinkLayout.MAX_INDEX_BYTES)

    suspend fun loadThumb(id: String, target: File) =
        catalogFolder().download("${LinkLayout.THUMBS}/$id", target, LinkLayout.MAX_THUMB_BYTES)

    /** Leaves a command for the frame and returns the name under which the reply will appear. */
    suspend fun post(command: FrameCommand): String {
        val name = LinkLayout.newCommandFile(System.currentTimeMillis())
        folder.writeText("${LinkLayout.COMMANDS}/$name", LinkJson.encode(FrameCommand.serializer(), command))
        return name
    }

    /** Names of the commands the frame has not fetched yet, in the order in which they were left. */
    suspend fun waitingCommands(): List<String> = folder.list(LinkLayout.COMMANDS).items
        .map { it.name }
        .filter(LinkLayout::isCommandFile)
        .sorted()

    /** A command of this device that still lies in the cloud; null if the frame has just fetched it. */
    suspend fun command(name: String): FrameCommand? = try {
        read(folder, "${LinkLayout.COMMANDS}/$name", FrameCommand.serializer())
    } catch (e: HttpStatusException) {
        if (e.code == HttpURLConnection.HTTP_NOT_FOUND) null else throw e
    }

    /**
     * Waits until the frame has carried out [command]. Null means that it does not answer; it then
     * still finds those commands that do not lose their meaning with time.
     */
    suspend fun run(command: FrameCommand, patience: Duration = PATIENCE): Reply? =
        follow(post(command), command, patience)

    /** Whether the frame answers at all. Whatever it says, it is running. The greeting never stays behind. */
    suspend fun greet(patience: Duration = PATIENCE): Boolean {
        val name = post(FrameCommand.Greet)
        var hasAnswered = false
        try {
            hasAnswered = withTimeoutOrNull(patience) { awaitReply(name) } != null
        } finally {
            if (!hasAnswered) {
                withContext(NonCancellable) { folder.discard("${LinkLayout.COMMANDS}/$name") }
            }
        }
        return hasAnswered
    }

    /** Like [run] for a [command] that has already been posted as [name]. */
    suspend fun follow(name: String, command: FrameCommand, patience: Duration = PATIENCE): Reply? {
        val reply = withTimeoutOrNull(patience) { awaitReply(name) }
        if (reply == null && command.validity != null) {
            folder.discard("${LinkLayout.COMMANDS}/$name")
        }
        return reply
    }

    private suspend fun awaitReply(name: String): Reply {
        val path = "${LinkLayout.REPLIES}/$name"
        while (true) {
            delay(REPLY_INTERVAL)
            try {
                val reply = read(folder, path, Reply.serializer())
                folder.discard(path)
                return reply
            } catch (e: HttpStatusException) {
                if (e.code != HttpURLConnection.HTTP_NOT_FOUND) {
                    throw e
                }
            }
        }
    }

    private suspend fun catalogFolder(): DavFolder = catalogFolder
        ?: openCatalog(read(folder, LinkLayout.ACCESS_FILE, CatalogAccess.serializer())).also { catalogFolder = it }

    private suspend fun <T> read(
        source: DavFolder,
        path: String,
        serializer: KSerializer<T>,
        maxBytes: Long = LinkLayout.MAX_DOCUMENT_BYTES,
    ): T = LinkJson.decode(serializer, source.readText(path, maxBytes))
        ?: throw MalformedResponseException("Unreadable document")

    companion object {
        /** The frame looks every 15 seconds and may first have to fetch a photo. */
        private val PATIENCE = 90.seconds
        private val REPLY_INTERVAL = 2.seconds

        fun open(http: OkHttpClient, parser: PropfindParser, invitation: Invitation): FrameChannel {
            fun folderOf(token: String, password: String): DavFolder {
                val root = DavFolder.ofLink(invitation.copy(token = token))
                return DavFolder(http, parser, root, token, password)
            }
            return FrameChannel(folderOf(invitation.token, invitation.password)) { folderOf(it.token, it.password) }
        }
    }
}
