// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.companion.ui.frame

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import de.schnebeck.photoframe.companion.R
import de.schnebeck.photoframe.companion.data.PairedFrame
import de.schnebeck.photoframe.companion.ui.AboutDialog

private val TitlePadding = 20.dp
private val PartSpacing = 16.dp

/** Name of the frame. A tap opens the other frames, the way to connect or remove one, and the page about the app. */
@Composable
fun FrameTitle(
    frame: PairedFrame,
    all: List<PairedFrame>,
    onSelect: (PairedFrame) -> Unit,
    onPair: () -> Unit,
    onRemove: () -> Unit,
) {
    var isOpen by remember { mutableStateOf(false) }
    var isAsking by remember { mutableStateOf(false) }
    var isAboutOpen by remember { mutableStateOf(false) }
    val choose = { action: () -> Unit ->
        isOpen = false
        action()
    }
    Box {
        Row(
            Modifier
                .fillMaxWidth()
                .clickable(role = Role.DropdownList) { isOpen = true }
                .padding(horizontal = TitlePadding, vertical = PartSpacing),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = frame.invitation.frame,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.headlineSmall,
            )
            Icon(painterResource(R.drawable.ic_expand), stringResource(R.string.menu_open))
        }
        DropdownMenu(isOpen, onDismissRequest = { isOpen = false }) {
            all.filter { it.id != frame.id }.forEach { other ->
                DropdownMenuItem({ Text(other.invitation.frame) }, onClick = { choose { onSelect(other) } })
            }
            if (all.size > 1) {
                HorizontalDivider()
            }
            DropdownMenuItem({ Text(stringResource(R.string.menu_pair)) }, onClick = { choose(onPair) })
            DropdownMenuItem({ Text(stringResource(R.string.menu_remove)) }, onClick = { choose { isAsking = true } })
            HorizontalDivider()
            DropdownMenuItem({ Text(stringResource(R.string.about_open)) }, onClick = { choose { isAboutOpen = true } })
        }
    }
    if (isAsking) {
        RemoveDialog(frame.invitation.frame, onRemove) { isAsking = false }
    }
    if (isAboutOpen) {
        AboutDialog { isAboutOpen = false }
    }
}

@Composable
private fun RemoveDialog(name: String, onRemove: () -> Unit, onClose: () -> Unit) {
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(R.string.remove_question, name)) },
        text = { Text(stringResource(R.string.remove_hint)) },
        confirmButton = {
            TextButton(
                onClick = {
                    onClose()
                    onRemove()
                },
            ) { Text(stringResource(R.string.remove_action)) }
        },
        dismissButton = { TextButton(onClick = onClose) { Text(stringResource(R.string.action_cancel)) } },
    )
}

/** The frame has deleted the link of this device. */
@Composable
fun LockedOut(onRemove: () -> Unit) {
    Column(Modifier.padding(TitlePadding), verticalArrangement = Arrangement.spacedBy(PartSpacing)) {
        Text(stringResource(R.string.locked_title), style = MaterialTheme.typography.titleLarge)
        Text(stringResource(R.string.locked_hint))
        Button(onClick = onRemove) { Text(stringResource(R.string.remove_action)) }
    }
}
