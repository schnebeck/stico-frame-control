// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.companion.ui.frame

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import de.schnebeck.photoframe.companion.R
import de.schnebeck.photoframe.ui.common.rememberClockFormats
import de.schnebeck.photoframe.ui.settings.rows.GroupTitle
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

private const val SHORT_LIST = 3
private const val SHORT_TEXT_LINES = 2
private val RowPadding = 10.dp
private val LineSpacing = 2.dp

/**
 * The notes of this device with their way to the frame and the time at which somebody has read them. A note
 * that has been read can be shown once more with [onRepeat], which is null if the frame does not offer it.
 */
@Composable
fun NotesSection(notes: List<SentNote>, onRepeat: ((String) -> Unit)?) {
    var isOpen by rememberSaveable { mutableStateOf(false) }
    val shown = if (isOpen) notes else notes.take(SHORT_LIST)
    Column {
        GroupTitle(stringResource(R.string.notes_title))
        shown.forEach { note ->
            NoteRow(note, isWhole = isOpen, onRepeat)
            HorizontalDivider()
        }
        if (notes.size > SHORT_LIST) {
            val label = if (isOpen) R.string.notes_show_less else R.string.notes_show_all
            TextButton(onClick = { isOpen = !isOpen }) { Text(stringResource(label, notes.size)) }
        }
    }
}

@Composable
private fun NoteRow(note: SentNote, isWhole: Boolean, onRepeat: ((String) -> Unit)?) = Column(
    Modifier.fillMaxWidth().padding(vertical = RowPadding),
    verticalArrangement = Arrangement.spacedBy(LineSpacing),
) {
    Text(
        text = note.text,
        maxLines = if (isWhole) Int.MAX_VALUE else SHORT_TEXT_LINES,
        overflow = TextOverflow.Ellipsis,
    )
    val colors = MaterialTheme.colorScheme
    val isRead = note.readAt != null
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            text = progressOf(note),
            modifier = Modifier.weight(1f),
            color = if (isRead) colors.primary else colors.onSurfaceVariant,
            fontWeight = if (isRead) FontWeight.Bold else FontWeight.Normal,
            style = MaterialTheme.typography.bodyMedium,
        )
        if (isRead && onRepeat != null) {
            TextButton(onClick = { onRepeat(note.id) }) { Text(stringResource(R.string.note_repeat)) }
        }
    }
}

@Composable
private fun progressOf(note: SentNote): String = when {
    note.readAt != null -> stringResource(R.string.note_read, momentText(note.readAt))
    note.receivedAt != null -> stringResource(R.string.note_arrived, momentText(note.receivedAt))
    else -> stringResource(R.string.note_on_its_way)
}

/** Time of day, with the date in front of it unless it is today. */
@Composable
private fun momentText(moment: Instant): String {
    val formats = rememberClockFormats()
    val local = LocalDateTime.ofInstant(moment, ZoneId.systemDefault())
    val time = formats.time.format(local)
    val isToday = local.toLocalDate() == LocalDate.now()
    return if (isToday) stringResource(R.string.note_today, time) else "${formats.day.format(local)}, $time"
}
