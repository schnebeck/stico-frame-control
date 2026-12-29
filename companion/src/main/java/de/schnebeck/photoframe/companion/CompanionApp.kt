// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.companion

import android.app.Application
import android.util.Xml
import de.schnebeck.photoframe.companion.data.FrameChannel
import de.schnebeck.photoframe.companion.data.Outbox
import de.schnebeck.photoframe.companion.data.PairedFrame
import de.schnebeck.photoframe.companion.data.PairedFrames
import de.schnebeck.photoframe.companion.data.PendingNotes
import de.schnebeck.photoframe.companion.data.PhotoPreparer
import de.schnebeck.photoframe.companion.data.ThumbStore
import de.schnebeck.photoframe.companion.data.UploadWorker
import de.schnebeck.photoframe.companion.data.VideoInspector
import de.schnebeck.photoframe.companion.data.VideoPreparer
import de.schnebeck.photoframe.data.metadata.XmpCaptionParser
import de.schnebeck.photoframe.data.net.HttpClients
import de.schnebeck.photoframe.data.webdav.PropfindParser
import java.io.File
import java.io.IOException

/** Owns the object graph of the app. */
class CompanionApp : Application() {
    val frames by lazy { PairedFrames(this) }
    val outbox by lazy { Outbox(this) }
    val thumbs by lazy { ThumbStore(this) }
    val pendingNotes by lazy { PendingNotes(File(noBackupFilesDir, "notes.json")) }
    val preparer by lazy { PhotoPreparer(this, XmpCaptionParser { Xml.newPullParser() }) }
    val inspector by lazy { VideoInspector(this) }
    val videoPreparer by lazy { VideoPreparer(this, inspector) }
    private val http by lazy { HttpClients.create("PhotoFrameCompanion/" + BuildConfig.VERSION_NAME) }
    private val parser = PropfindParser { Xml.newPullParser() }

    fun channel(frame: PairedFrame): FrameChannel = FrameChannel.open(http, parser, frame.invitation)

    /** Opens a frame again that answers in spite of an earlier refusal. */
    suspend fun recheck(frame: PairedFrame) {
        try {
            channel(frame).state()
        } catch (_: IOException) {
            return
        }
        frames.setLockedOut(frame.id, isLockedOut = false)
        UploadWorker.start(this)
    }
}
