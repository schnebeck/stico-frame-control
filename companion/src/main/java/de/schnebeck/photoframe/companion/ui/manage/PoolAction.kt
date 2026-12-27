// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.companion.ui.manage

import androidx.annotation.StringRes
import de.schnebeck.photoframe.companion.R
import de.schnebeck.photoframe.link.Catalog
import de.schnebeck.photoframe.link.CatalogPhoto
import de.schnebeck.photoframe.link.FrameCommand
import de.schnebeck.photoframe.link.LinkLayout

/** Parts of the photos beside the folders. Real folders begin with a slash. */
object PoolView {
    const val ALL = "all"
    const val FAVORITES = LinkLayout.FAVORITES
    const val HIDDEN = "hidden"
    const val DELETED = "deleted"
}

/** What a manager can do with one or several photos. */
enum class PoolAction(@StringRes val title: Int, @StringRes val done: Int) {
    ADD_FAVORITE(R.string.photo_favorite_on, R.string.control_changed),
    DROP_FAVORITE(R.string.photo_favorite_off, R.string.control_changed),
    HIDE(R.string.photo_hide, R.string.control_hidden),
    SHOW_AGAIN(R.string.photo_show_again, R.string.control_shown_again),
    DELETE(R.string.photo_delete_everywhere, R.string.control_deleted),
    RESTORE(R.string.photo_restore, R.string.control_restored),
    ;

    fun commandFor(ids: Set<String>): FrameCommand = when (this) {
        ADD_FAVORITE -> FrameCommand.SetFavorites(ids, isFavorite = true)
        DROP_FAVORITE -> FrameCommand.SetFavorites(ids, isFavorite = false)
        HIDE -> FrameCommand.SetHidden(ids, isHidden = true)
        SHOW_AGAIN -> FrameCommand.SetHidden(ids, isHidden = false)
        DELETE -> FrameCommand.DeletePhotos(ids)
        RESTORE -> FrameCommand.RestorePhotos(ids)
    }

    companion object {
        /** Actions that change at least one of the [chosen] photos. */
        fun forPhotos(view: String, chosen: List<CatalogPhoto>): List<PoolAction> = when {
            chosen.isEmpty() -> emptyList()
            view == PoolView.DELETED -> listOf(RESTORE)
            view == PoolView.HIDDEN -> listOfNotNull(SHOW_AGAIN, DELETE.takeIf { chosen.any { it.isDeletable } })
            else -> listOfNotNull(
                ADD_FAVORITE.takeIf { chosen.any { !it.isFavorite } },
                DROP_FAVORITE.takeIf { chosen.any { it.isFavorite } },
                HIDE,
                DELETE.takeIf { chosen.any { it.isDeletable } },
            )
        }
    }
}

/** The frame only reads the folders of the account; the photos of the clients are its own. */
val CatalogPhoto.isDeletable: Boolean
    get() = sender != null

fun Catalog.photosOf(view: String): List<CatalogPhoto> = when (view) {
    PoolView.ALL -> photos
    PoolView.FAVORITES -> photos.filter { it.isFavorite }
    PoolView.HIDDEN -> hidden
    PoolView.DELETED -> deleted
    else -> photos.filter { it.folder == view }
}

/** The catalogue as the frame will write it after the [action]. */
fun Catalog.after(action: PoolAction, ids: Set<String>): Catalog {
    fun marked(isFavorite: Boolean) = copy(
        photos = photos.map { if (it.id in ids) it.copy(isFavorite = isFavorite) else it },
    )
    fun List<CatalogPhoto>.chosen() = filter { it.id in ids }
    fun List<CatalogPhoto>.others() = filter { it.id !in ids }
    return when (action) {
        PoolAction.ADD_FAVORITE -> marked(isFavorite = true)
        PoolAction.DROP_FAVORITE -> marked(isFavorite = false)
        PoolAction.HIDE -> copy(photos = photos.others(), hidden = photos.chosen() + hidden)
        PoolAction.SHOW_AGAIN -> copy(photos = photos + hidden.chosen(), hidden = hidden.others())
        PoolAction.DELETE -> copy(
            photos = photos.others(),
            hidden = hidden.others(),
            deleted = photos.chosen() + hidden.chosen() + deleted,
        )
        PoolAction.RESTORE -> copy(photos = photos + deleted.chosen(), deleted = deleted.others())
    }
}
