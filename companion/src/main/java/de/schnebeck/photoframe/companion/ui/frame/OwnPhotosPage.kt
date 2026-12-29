// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.companion.ui.frame

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickMultipleVisualMedia
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.schnebeck.photoframe.companion.R
import de.schnebeck.photoframe.companion.data.SendProblem
import de.schnebeck.photoframe.companion.ui.HeartMark
import de.schnebeck.photoframe.companion.ui.RemotePicture
import de.schnebeck.photoframe.domain.model.Interlude
import de.schnebeck.photoframe.ui.settings.rows.GroupTitle

private const val MAX_PICKED = 30
private const val PAGES_PER_LINE = 2
private val CellSize = 104.dp
private val CellSpacing = 4.dp
private val PartSpacing = 14.dp
private val PagePadding = 20.dp
private val ButtonHeight = 56.dp

/** Sending photos and notes, the pages of the frame, and what has been sent so far. */
@Composable
fun OwnPhotosPage(viewModel: FrameViewModel, onPicked: (List<Uri>) -> Unit) {
    val photos by viewModel.photos.collectAsStateWithLifecycle()
    val onDisplay by viewModel.onDisplay.collectAsStateWithLifecycle()
    val state by viewModel.state.collectAsStateWithLifecycle()
    val status by viewModel.status.collectAsStateWithLifecycle(initialValue = null)
    val notes by viewModel.notes.notes.collectAsStateWithLifecycle()
    val favorites = state?.favorites.orEmpty()
    var opened by remember { mutableStateOf<Showable.OwnPhoto?>(null) }
    var isWriting by rememberSaveable { mutableStateOf(false) }
    var draft by rememberSaveable { mutableStateOf("") }
    val picker = rememberLauncherForActivityResult(PickMultipleVisualMedia(MAX_PICKED)) { chosen ->
        if (chosen.isNotEmpty()) {
            onPicked(chosen)
        }
    }
    LazyVerticalGrid(
        columns = GridCells.Adaptive(CellSize),
        contentPadding = PaddingValues(PagePadding),
        horizontalArrangement = Arrangement.spacedBy(CellSpacing),
        verticalArrangement = Arrangement.spacedBy(CellSpacing),
    ) {
        wide {
            Column(verticalArrangement = Arrangement.spacedBy(PartSpacing)) {
                FrameHero(onDisplay, status, viewModel::thumb)
                ChooseButton(showsVideos = state?.showsVideos == true) { picker.launch(PickVisualMediaRequest(it)) }
                SendingLine(viewModel)
                FilledTonalButton(
                    onClick = { isWriting = true },
                    modifier = Modifier.fillMaxWidth().heightIn(min = ButtonHeight),
                ) { Text(stringResource(R.string.note_write), style = MaterialTheme.typography.titleMedium) }
            }
        }
        wide {
            Column {
                GroupTitle(stringResource(R.string.pages_title))
                PageButtons { viewModel.show(Showable.Page(it)) }
                if (notes.isNotEmpty()) {
                    NotesSection(notes, viewModel.notes::repeat.takeIf { state?.repeatsNotes == true })
                }
                GroupTitle(stringResource(R.string.own_title))
            }
        }
        if (photos?.isEmpty() == true) {
            wide { Text(stringResource(R.string.own_none), color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        items(photos.orEmpty(), key = { it }) { name ->
            val wish = Showable.OwnPhoto(name)
            Box(Modifier.aspectRatio(1f).clickable { opened = wish }) {
                RemotePicture(
                    key = name,
                    description = stringResource(if (wish.isVideo) R.string.own_video else R.string.own_photo),
                    modifier = Modifier.fillMaxSize(),
                    isVideo = wish.isVideo,
                ) { viewModel.thumb(wish) }
                if (name in favorites) {
                    HeartMark()
                }
            }
        }
    }
    if (isWriting) {
        NoteDialog(draft, viewModel.notes.isFull, { draft = it }, viewModel.notes::send) { isWriting = false }
    }
    opened?.let { wish -> OwnPhotoSheet(wish, wish.name in favorites, viewModel) { opened = null } }
}

private fun LazyGridScope.wide(content: @Composable () -> Unit) =
    item(span = { GridItemSpan(maxLineSpan) }) { content() }

/** Only a frame that shows videos is offered some. */
@Composable
private fun ChooseButton(showsVideos: Boolean, onChoose: (PickVisualMedia.VisualMediaType) -> Unit) {
    val kinds = if (showsVideos) PickVisualMedia.ImageAndVideo else PickVisualMedia.ImageOnly
    val label = if (showsVideos) R.string.send_choose_videos else R.string.send_choose
    Button({ onChoose(kinds) }, Modifier.fillMaxWidth().heightIn(min = ButtonHeight)) {
        Text(stringResource(label), style = MaterialTheme.typography.titleMedium)
    }
}

@Composable
private fun SendingLine(viewModel: FrameViewModel) {
    val waiting by viewModel.waiting.collectAsStateWithLifecycle(initialValue = 0)
    val problem by viewModel.sendProblem.collectAsStateWithLifecycle()
    if (waiting == 0 && problem != SendProblem.TOO_LARGE) {
        return
    }
    val text = when (problem) {
        null -> pluralStringResource(R.plurals.send_waiting, waiting, waiting)
        SendProblem.CLOUD_FULL -> stringResource(R.string.send_cloud_full)
        SendProblem.REFUSED -> stringResource(R.string.send_refused)
        SendProblem.TOO_LARGE -> stringResource(R.string.send_too_large)
    }
    Text(text, Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
}

@Composable
private fun PageButtons(onShow: (Interlude) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(CellSpacing * 2)) {
        Interlude.entries.chunked(PAGES_PER_LINE).forEach { line ->
            Row(horizontalArrangement = Arrangement.spacedBy(CellSpacing * 2)) {
                line.forEach { PageButton(it, onShow, Modifier.weight(1f)) }
            }
        }
    }
}

@Composable
private fun PageButton(kind: Interlude, onShow: (Interlude) -> Unit, modifier: Modifier) = FilledTonalButton(
    onClick = { onShow(kind) },
    modifier = modifier,
    shape = MaterialTheme.shapes.medium,
    contentPadding = PaddingValues(vertical = PartSpacing, horizontal = CellSpacing),
) {
    Icon(painterResource(kind.iconId()), null)
    Text(stringResource(kind.titleId()), Modifier.padding(start = CellSpacing * 2), maxLines = 1)
}

@Composable
private fun OwnPhotoSheet(
    wish: Showable.OwnPhoto,
    isFavorite: Boolean,
    viewModel: FrameViewModel,
    onClose: () -> Unit,
) {
    PhotoSheet(
        wish = wish,
        lines = listOfNotNull(stringResource(R.string.own_favorite).takeIf { isFavorite }),
        load = viewModel::thumb,
        onShow = {
            onClose()
            viewModel.show(wish)
        },
        onClose = onClose,
    ) {
        TextButton(
            onClick = {
                onClose()
                viewModel.onDelete(wish.name)
            },
            modifier = Modifier.fillMaxWidth(),
        ) { Text(stringResource(R.string.photo_delete)) }
    }
}
