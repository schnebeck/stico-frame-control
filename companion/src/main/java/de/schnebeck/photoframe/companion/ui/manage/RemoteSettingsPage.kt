// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.companion.ui.manage

import androidx.activity.compose.BackHandler
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.schnebeck.photoframe.companion.R
import de.schnebeck.photoframe.link.FrameControl
import de.schnebeck.photoframe.ui.settings.AppearancePage
import de.schnebeck.photoframe.ui.settings.OverlaysPage
import de.schnebeck.photoframe.ui.settings.SlideshowPage
import de.schnebeck.photoframe.ui.settings.StandbyPage
import de.schnebeck.photoframe.ui.settings.rows.ActionRow
import de.schnebeck.photoframe.ui.settings.rows.GroupTitle

private val PagePadding = 20.dp

private enum class RemotePage(@StringRes val title: Int, @StringRes val hint: Int) {
    SLIDESHOW(R.string.settings_slideshow, R.string.settings_slideshow_hint),
    APPEARANCE(R.string.settings_appearance, R.string.settings_appearance_hint),
    OVERLAYS(R.string.settings_overlays, R.string.settings_overlays_hint),
    STANDBY(R.string.settings_standby, R.string.settings_standby_hint),
}

/** The settings of the frame, with the same pages as on the frame itself, and invitations. */
@Composable
fun RemoteSettingsPage(manager: FrameManager, frameName: String) {
    val control by manager.control.collectAsStateWithLifecycle()
    var page by rememberSaveable { mutableStateOf<RemotePage?>(null) }
    var isInviting by rememberSaveable { mutableStateOf(false) }
    val current = control ?: return
    BackHandler(enabled = page != null) { page = null }
    key(page) {
        Column(
            Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(PagePadding),
        ) {
            val opened = page
            if (opened == null) {
                ActionRow(stringResource(R.string.invite_title), stringResource(R.string.invite_hint)) {
                    isInviting = true
                }
                RemotePage.entries.forEach { entry ->
                    ActionRow(stringResource(entry.title), stringResource(entry.hint)) { page = entry }
                }
            } else {
                ActionRow(stringResource(R.string.settings_back)) { page = null }
                GroupTitle(stringResource(opened.title))
                PageRows(opened, current, manager)
            }
        }
    }
    if (isInviting) {
        InviteDialog(manager, frameName) { isInviting = false }
    }
}

@Composable
private fun PageRows(page: RemotePage, control: FrameControl, manager: FrameManager) = when (page) {
    RemotePage.SLIDESHOW -> SlideshowPage(control.settings, manager::update)
    RemotePage.APPEARANCE -> AppearancePage(control.settings, manager::update)
    RemotePage.OVERLAYS -> OverlaysPage(control.settings, manager::update)
    RemotePage.STANDBY ->
        StandbyPage(control.settings, manager::update, control.hasLightSensor, control.canSwitchOff)
}
