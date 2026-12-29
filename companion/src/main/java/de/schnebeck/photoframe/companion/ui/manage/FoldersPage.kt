// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.companion.ui.manage

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.schnebeck.photoframe.companion.R
import de.schnebeck.photoframe.link.FrameFolder
import de.schnebeck.photoframe.link.LinkLayout
import de.schnebeck.photoframe.ui.settings.rows.ActionRow
import de.schnebeck.photoframe.ui.settings.rows.GroupTitle
import de.schnebeck.photoframe.ui.settings.rows.RowLabel
import de.schnebeck.photoframe.ui.settings.rows.SwitchRow

private val PagePadding = 20.dp
private val RowPadding = 8.dp

/** Chooses the folder that runs, and which folders of the Nextcloud belong to the slideshow. */
@Composable
fun FoldersPage(manager: FrameManager) {
    val control by manager.control.collectAsStateWithLifecycle()
    var isBrowsing by remember { mutableStateOf(false) }
    val current = control ?: return
    val active = current.settings.slideshow.activeFolder.takeIf { path -> current.folders.any { it.path == path } }
    val fromAccount = current.folders.filter { it.isInAccount }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(PagePadding)) {
        GroupTitle(stringResource(R.string.folders_running))
        FolderRow(stringResource(R.string.folders_all), stringResource(R.string.folders_all_hint), active == null) {
            manager.choose(null)
        }
        current.folders.filter { it.photoCount > 0 }.forEach { folder ->
            val hint = if (folder.path == LinkLayout.FAVORITES) R.plurals.folders_hearts else R.plurals.folders_photos
            val count = pluralStringResource(hint, folder.photoCount, folder.photoCount)
            FolderRow(folder.title(), count, active == folder.path) { manager.choose(folder.path) }
        }
        GroupTitle(stringResource(R.string.folders_cloud))
        fromAccount.forEach { folder ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                RowLabel(folder.title(), folder.path, Modifier.weight(1f).padding(vertical = RowPadding))
                if (fromAccount.size > 1) {
                    TextButton({ manager.useFolder(folder.path, isUsed = false) }) {
                        Text(stringResource(R.string.folders_remove))
                    }
                }
            }
            folder.withSubfolders?.let { isDeep ->
                Box(Modifier.padding(start = PagePadding)) {
                    SwitchRow(stringResource(R.string.folders_deep), isDeep) {
                        manager.reachSubfolders(folder.path, it)
                    }
                }
            }
        }
        ActionRow(stringResource(R.string.folders_add), stringResource(R.string.folders_add_hint)) { isBrowsing = true }
    }
    if (isBrowsing) {
        val canReachDeep = fromAccount.any { it.withSubfolders != null }
        FolderBrowser(manager, used = fromAccount.map { it.path }.toSet(), canReachDeep) { isBrowsing = false }
    }
}

private fun FrameManager.choose(path: String?) =
    update { it.copy(slideshow = it.slideshow.copy(activeFolder = path)) }

private val FrameFolder.isInAccount: Boolean
    get() = client == null && path != LinkLayout.FAVORITES

/** Readable name of a folder. */
@Composable
fun FrameFolder.title(): String {
    client?.let { return stringResource(R.string.folders_from, it) }
    if (path == LinkLayout.FAVORITES) {
        return stringResource(R.string.folders_favorites)
    }
    return path.substringAfterLast('/').ifEmpty { stringResource(R.string.folders_root) }
}

@Composable
private fun FolderRow(title: String, hint: String, isSelected: Boolean, onSelect: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().selectable(isSelected, role = Role.RadioButton, onClick = onSelect).padding(RowPadding),
        horizontalArrangement = Arrangement.spacedBy(RowPadding * 2),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(isSelected, onClick = null)
        RowLabel(title, hint)
    }
}
