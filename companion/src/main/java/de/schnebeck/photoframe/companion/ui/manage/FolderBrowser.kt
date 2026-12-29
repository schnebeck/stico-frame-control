// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.companion.ui.manage

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import de.schnebeck.photoframe.companion.R
import de.schnebeck.photoframe.ui.settings.rows.ActionRow
import de.schnebeck.photoframe.ui.settings.rows.SwitchRow

private sealed interface Listing {
    data object Loading : Listing

    data object Failed : Listing

    data class Loaded(val names: List<String>) : Listing
}

/**
 * Walks through the folders of the account. Each step asks the frame, which alone has access to them.
 * [canReachDeep] offers to take the subfolders along.
 */
@Composable
fun FolderBrowser(manager: FrameManager, used: Set<String>, canReachDeep: Boolean, onClose: () -> Unit) {
    var path by remember { mutableStateOf("") }
    var isDeep by remember { mutableStateOf(false) }
    val listing by produceState<Listing>(Listing.Loading, path) {
        value = Listing.Loading
        value = manager.foldersIn(path)?.let { Listing.Loaded(it) } ?: Listing.Failed
    }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(path.ifEmpty { stringResource(R.string.folders_add) }) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (path.isNotEmpty() && canReachDeep) {
                    SwitchRow(stringResource(R.string.folders_deep), isDeep) { isDeep = it }
                }
                if (path.isNotEmpty()) {
                    ActionRow(stringResource(R.string.browser_up)) { path = path.substringBeforeLast('/') }
                }
                when (val current = listing) {
                    Listing.Loading -> {
                        Text(stringResource(R.string.browser_loading))
                        LinearProgressIndicator(Modifier.fillMaxWidth())
                    }
                    Listing.Failed -> Text(stringResource(R.string.browser_failed))
                    is Listing.Loaded -> {
                        if (current.names.isEmpty()) {
                            Text(stringResource(R.string.browser_empty))
                        }
                        current.names.forEach { name -> ActionRow(name) { path = "$path/$name" } }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onClose()
                    manager.useFolder(path, isUsed = true, isDeep.takeIf { canReachDeep })
                },
                enabled = path.isNotEmpty() && path !in used,
            ) { Text(stringResource(R.string.browser_take)) }
        },
        dismissButton = { TextButton(onClick = onClose) { Text(stringResource(R.string.action_cancel)) } },
    )
}
