// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.companion.ui.manage

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.schnebeck.photoframe.companion.R
import de.schnebeck.photoframe.companion.ui.RemotePicture
import de.schnebeck.photoframe.companion.ui.frame.FrameViewModel
import de.schnebeck.photoframe.companion.ui.frame.Showable
import de.schnebeck.photoframe.core.R as CoreR
import de.schnebeck.photoframe.link.CatalogPhoto
import de.schnebeck.photoframe.link.FrameFolder
import de.schnebeck.photoframe.link.LinkLayout
import de.schnebeck.photoframe.ui.theme.FrameColors

private val CellSize = 104.dp
private val CellSpacing = 4.dp
private val PagePadding = 20.dp
private val HeartSize = 20.dp

/** All photos of the frame, one part of them at a time, and what can be done with one or several. */
@Composable
fun PoolPage(viewModel: FrameViewModel) {
    val pool = viewModel.pool
    val catalog by pool.catalog.collectAsStateWithLifecycle()
    val control by viewModel.manager.control.collectAsStateWithLifecycle()
    var view by rememberSaveable { mutableStateOf(PoolView.ALL) }
    var openedId by remember { mutableStateOf<String?>(null) }
    var question by remember { mutableStateOf<List<CatalogPhoto>?>(null) }
    // Null while no photos are being selected
    var selection by remember(view) { mutableStateOf<Set<String>?>(null) }
    LaunchedEffect(pool) { pool.load() }
    BackHandler(enabled = selection != null) { selection = null }
    val photos = catalog?.photosOf(view).orEmpty()
    val chosen = photos.filter { it.id in selection.orEmpty() }
    val perform = { action: PoolAction, targets: List<CatalogPhoto> ->
        if (action == PoolAction.DELETE) {
            question = targets
        } else {
            pool.perform(action, targets)
            selection = null
        }
    }
    Column(Modifier.fillMaxSize()) {
        ViewChips(control?.folders.orEmpty(), view) { view = it }
        val isExcerpt = catalog?.isExcerpt == true && control?.folders.orEmpty().hasMoreThan(photos.size, view)
        PoolHeader(view, photos.size.takeIf { catalog != null }, selection?.size, isExcerpt) { areAll ->
            selection = areAll?.let { if (it) photos.map(CatalogPhoto::id).toSet() else emptySet() }
        }
        LazyVerticalGrid(
            columns = GridCells.Adaptive(CellSize),
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(horizontal = PagePadding, vertical = CellSpacing),
            horizontalArrangement = Arrangement.spacedBy(CellSpacing),
            verticalArrangement = Arrangement.spacedBy(CellSpacing),
        ) {
            items(photos, key = { it.id }) { photo ->
                val current = selection
                PoolCell(
                    photo = photo,
                    isSelected = current?.contains(photo.id),
                    viewModel = viewModel,
                    onClick = { if (current == null) openedId = photo.id else selection = current.toggle(photo.id) },
                    onLongClick = { selection = current.orEmpty().toggle(photo.id) },
                )
            }
        }
        PoolActions(PoolAction.forPhotos(view, chosen)) { perform(it, chosen) }
    }
    photos.firstOrNull { it.id == openedId }?.let { photo ->
        PoolSheet(photo, view, viewModel, onAction = { perform(it, listOf(photo)) }) { openedId = null }
    }
    question?.let { targets ->
        DeleteQuestion(
            photos = targets,
            onDelete = {
                question = null
                selection = null
                pool.perform(PoolAction.DELETE, targets)
            },
            onClose = { question = null },
        )
    }
}

/** Whether the folder on display, or all of them together, hold more photos than the list shows. */
private fun List<FrameFolder>.hasMoreThan(count: Int, view: String): Boolean =
    if (view == PoolView.ALL) true else any { it.path == view && it.photoCount > count }

private fun Set<String>.toggle(id: String): Set<String> = if (id in this) this - id else this + id

/** The favourites stand at the front, the photos that do not run at the end. */
@Composable
private fun ViewChips(folders: List<FrameFolder>, selected: String, onSelect: (String) -> Unit) {
    Row(
        Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = PagePadding),
        horizontalArrangement = Arrangement.spacedBy(CellSpacing * 2),
    ) {
        val chip = @Composable { view: String, title: String ->
            FilterChip(selected == view, { onSelect(view) }, { Text(title) })
        }
        chip(PoolView.ALL, stringResource(R.string.folders_all))
        chip(PoolView.FAVORITES, stringResource(R.string.folders_favorites))
        folders.filter { it.path != LinkLayout.FAVORITES }.forEach { chip(it.path, it.title()) }
        chip(PoolView.HIDDEN, stringResource(R.string.pool_hidden))
        chip(PoolView.DELETED, stringResource(R.string.pool_deleted))
    }
}

/** [isSelected] is null while no photos are being selected. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PoolCell(
    photo: CatalogPhoto,
    isSelected: Boolean?,
    viewModel: FrameViewModel,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    Box(
        Modifier
            .aspectRatio(1f)
            .semantics { selected = isSelected == true }
            .combinedClickable(onClick = onClick, onLongClick = onLongClick),
    ) {
        val description = photo.caption
            ?: stringResource(if (photo.isVideo) R.string.pool_video else R.string.pool_photo)
        RemotePicture(photo.id, description, Modifier.fillMaxSize(), isVideo = photo.isVideo) {
            viewModel.thumb(Showable.PoolPhoto(photo))
        }
        if (photo.isFavorite) {
            Icon(
                painterResource(CoreR.drawable.ic_heart),
                stringResource(R.string.photo_is_favorite),
                Modifier.align(Alignment.BottomEnd).padding(CellSpacing).size(HeartSize),
                FrameColors.Brass,
            )
        }
        isSelected?.let { Checkbox(it, null, Modifier.align(Alignment.TopStart).padding(CellSpacing)) }
    }
}
