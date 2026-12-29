// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.companion.ui.manage

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import de.schnebeck.photoframe.companion.R
import de.schnebeck.photoframe.companion.ui.frame.FrameViewModel
import de.schnebeck.photoframe.companion.ui.frame.PhotoSheet
import de.schnebeck.photoframe.companion.ui.frame.Showable
import de.schnebeck.photoframe.link.CatalogPhoto
import de.schnebeck.photoframe.ui.common.rememberTextLocale
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.format.FormatStyle
import java.util.Locale

private val PagePadding = 20.dp
private val HintSpacing = 8.dp
private val PartSpacing = 8.dp

/**
 * Number of photos, or of the selected ones. [onSelect] starts with no photo or takes all of them;
 * null ends the selection. [count] is null until the photos are known.
 */
@Composable
fun PoolHeader(
    view: String,
    count: Int?,
    selected: Int?,
    isExcerpt: Boolean,
    onSelect: (areAll: Boolean?) -> Unit,
) {
    val hint = hintFor(view, count) ?: R.string.pool_excerpt.takeIf { isExcerpt }
    Column(Modifier.fillMaxWidth().padding(horizontal = PagePadding)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            val title = when {
                selected != null -> stringResource(R.string.pool_selected, selected)
                count == null || count == 0 -> ""
                else -> pluralStringResource(R.plurals.folders_photos, count, count)
            }
            Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            if (selected != null) {
                TextButton({ onSelect(true) }) { Text(stringResource(R.string.pool_select_all)) }
                TextButton({ onSelect(null) }) { Text(stringResource(R.string.action_cancel)) }
            } else if (count != null && count > 0) {
                TextButton({ onSelect(false) }) { Text(stringResource(R.string.pool_select)) }
            }
        }
        hint?.let {
            Text(
                stringResource(it),
                Modifier.padding(bottom = HintSpacing),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@StringRes
private fun hintFor(view: String, count: Int?): Int? = when {
    count == null -> null
    view == PoolView.HIDDEN -> if (count == 0) R.string.pool_hidden_none else R.string.pool_hidden_hint
    view == PoolView.DELETED -> if (count == 0) R.string.pool_deleted_none else R.string.pool_deleted_hint
    view == PoolView.FAVORITES && count == 0 -> R.string.pool_favorites_none
    count == 0 -> R.string.pool_none
    else -> null
}

/** What can be done with the selected photos. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PoolActions(actions: List<PoolAction>, onAction: (PoolAction) -> Unit) {
    if (actions.isEmpty()) {
        return
    }
    FlowRow(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(horizontal = PagePadding, vertical = PartSpacing),
        horizontalArrangement = Arrangement.spacedBy(PartSpacing),
    ) {
        actions.forEach { action ->
            FilledTonalButton({ onAction(action) }) { Text(stringResource(action.title)) }
        }
    }
}

/** One photo with the same actions as a selection. */
@Composable
fun PoolSheet(
    photo: CatalogPhoto,
    view: String,
    viewModel: FrameViewModel,
    onAction: (PoolAction) -> Unit,
    onClose: () -> Unit,
) {
    val wish = Showable.PoolPhoto(photo)
    val isRunning = view != PoolView.HIDDEN && view != PoolView.DELETED
    val origin = photo.sender?.let { stringResource(R.string.folders_from, it) } ?: photo.path
    PhotoSheet(
        wish = wish,
        lines = listOfNotNull(photo.caption, dateText(photo.takenAt, rememberTextLocale()), origin),
        load = viewModel::thumb,
        onShow = {
            onClose()
            viewModel.show(wish)
        }.takeIf { isRunning },
        onClose = onClose,
    ) {
        PoolAction.forPhotos(view, listOf(photo)).forEach { action ->
            TextButton(
                onClick = {
                    onClose()
                    onAction(action)
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text(stringResource(action.title)) }
        }
    }
}

/** Photos of the account stay in any case, which the question says before somebody wonders. */
@Composable
fun DeleteQuestion(photos: List<CatalogPhoto>, onDelete: () -> Unit, onClose: () -> Unit) {
    val count = photos.count { it.isDeletable }
    val others = photos.size - count
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(pluralStringResource(R.plurals.delete_question, count, count)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(PartSpacing)) {
                Text(stringResource(R.string.delete_hint))
                if (others > 0) {
                    Text(pluralStringResource(R.plurals.delete_others, others, others))
                }
            }
        },
        confirmButton = { TextButton(onDelete) { Text(stringResource(R.string.photo_delete_everywhere)) } },
        dismissButton = { TextButton(onClose) { Text(stringResource(R.string.action_cancel)) } },
    )
}

private fun dateText(takenAt: String?, locale: Locale): String? = try {
    val format = DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(locale)
    takenAt?.let { format.format(LocalDateTime.parse(it)) }
} catch (_: DateTimeParseException) {
    null
}
