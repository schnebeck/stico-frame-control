// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.companion.ui.manage

import de.schnebeck.photoframe.companion.data.FrameChannel
import de.schnebeck.photoframe.companion.ui.frame.RemoteControl
import de.schnebeck.photoframe.link.Catalog
import de.schnebeck.photoframe.link.CatalogPhoto
import de.schnebeck.photoframe.link.LinkLayout
import java.io.IOException
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** All photos of the frame, also the hidden and the deleted ones, and what a manager does with them. */
class PhotoPool(
    private val scope: CoroutineScope,
    private val channel: FrameChannel,
    private val remote: RemoteControl,
) {
    private val mutableCatalog = MutableStateFlow<Catalog?>(null)
    private var underway = 0

    /** Null until it is known. */
    val catalog: StateFlow<Catalog?> = mutableCatalog.asStateFlow()

    fun load() {
        scope.launch { fetch() }
    }

    /** The frame does not know the latest changes yet, so its catalogue would undo them on this display. */
    private suspend fun fetch() {
        try {
            val current = channel.catalog()
            if (underway == 0) {
                mutableCatalog.value = current
            }
        } catch (_: IOException) {
            mutableCatalog.update { it ?: Catalog(emptyList()) }
        }
    }

    /** Changes take effect here at once. */
    fun perform(action: PoolAction, photos: List<CatalogPhoto>) {
        val affected = if (action == PoolAction.DELETE) photos.filter { it.isDeletable } else photos
        val ids = affected.map { it.id }
        mutableCatalog.update { it?.after(action, ids.toSet()) }
        scope.launch {
            underway++
            try {
                val isDone = ids.chunked(LinkLayout.MAX_PHOTOS_AT_ONCE).all { part ->
                    remote.run(action.commandFor(part.toSet()), action.done) != null
                }
                if (isDone) {
                    delay(PUBLISHING_TIME)
                }
            } finally {
                underway--
            }
            // A silent frame carries the change out later, and until then its catalogue is outdated
            if (!remote.isSilent) {
                fetch()
            }
        }
    }

    private companion object {
        /** Time the frame takes to write its catalogue after a change. */
        val PUBLISHING_TIME = 8.seconds
    }
}
