// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.companion.ui.frame

import android.net.Uri
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import de.schnebeck.photoframe.companion.CompanionApp
import de.schnebeck.photoframe.companion.R
import de.schnebeck.photoframe.companion.data.PairedFrame
import de.schnebeck.photoframe.companion.ui.manage.FoldersPage
import de.schnebeck.photoframe.companion.ui.manage.PoolPage
import de.schnebeck.photoframe.companion.ui.manage.RemoteSettingsPage
import de.schnebeck.photoframe.core.R as CoreR
import de.schnebeck.photoframe.link.ClientRole
import java.time.Instant

private val LinePadding = 14.dp

private enum class FramePageKind(@StringRes val title: Int, @DrawableRes val icon: Int) {
    OWN(R.string.tab_own, CoreR.drawable.ic_photo),
    POOL(R.string.tab_pool, CoreR.drawable.ic_pictures),
    FOLDERS(R.string.tab_folders, R.drawable.ic_folder),
    SETTINGS(R.string.tab_settings, CoreR.drawable.ic_settings),
}

/** One frame. A participant sees one page, a manager has further ones. */
@Composable
fun FrameScreen(
    app: CompanionApp,
    frame: PairedFrame,
    all: List<PairedFrame>,
    onSelect: (PairedFrame) -> Unit,
    onPair: () -> Unit,
    onRemove: () -> Unit,
    onPicked: (List<Uri>) -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        FrameTitle(frame, all, onSelect, onPair, onRemove)
        if (frame.isLockedOut) {
            LockedOut(onRemove)
            Recheck(app, frame)
        } else {
            OpenFrame(app, frame, onPicked)
        }
    }
}

/**
 * A refusal can also come from a server under maintenance. One question each time the page opens is
 * enough, because the server slows down everybody who often comes with a wrong password.
 */
@Composable
private fun Recheck(app: CompanionApp, frame: PairedFrame) {
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(frame.id, owner) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) { app.recheck(frame) }
    }
}

@Composable
private fun OpenFrame(app: CompanionApp, frame: PairedFrame, onPicked: (List<Uri>) -> Unit) {
    val viewModel = viewModel(key = frame.id) { FrameViewModel(app, frame) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    val isReachable by viewModel.isReachable.collectAsStateWithLifecycle()
    val hasWaiting by viewModel.manager.hasWaiting.collectAsStateWithLifecycle()
    var page by rememberSaveable(frame.id) { mutableStateOf(FramePageKind.OWN) }
    val owner = LocalLifecycleOwner.current
    LaunchedEffect(viewModel, owner) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) { viewModel.watch() }
    }
    val isManager = state?.role == ClientRole.MANAGER
    Column(Modifier.fillMaxSize()) {
        if (!isReachable) {
            StatusLine(stringResource(R.string.frame_unreachable), isProblem = true)
        }
        state?.silence(Instant.now())?.let { StatusLine(it.notice().resolve(), isProblem = false) }
        Box(Modifier.weight(1f)) {
            when (page) {
                FramePageKind.OWN -> OwnPhotosPage(viewModel, onPicked)
                FramePageKind.POOL -> PoolPage(viewModel)
                FramePageKind.FOLDERS -> FoldersPage(viewModel.manager)
                FramePageKind.SETTINGS -> RemoteSettingsPage(viewModel.manager, frame.invitation.frame)
            }
        }
        ControlLine(viewModel.control, hasWaiting)
        if (isManager) {
            NavigationBar {
                FramePageKind.entries.forEach { kind ->
                    NavigationBarItem(
                        selected = kind == page,
                        onClick = { page = kind },
                        icon = { Icon(painterResource(kind.icon), null) },
                        label = { Text(stringResource(kind.title)) },
                    )
                }
            }
        }
    }
}

/** Tells below every page what the frame does with the last command, and then what it still has to fetch. */
@Composable
private fun ControlLine(control: RemoteControl, hasWaiting: Boolean) {
    val status by control.status.collectAsStateWithLifecycle()
    when (val current = status) {
        ControlStatus.Idle -> if (hasWaiting) {
            StatusLine(stringResource(R.string.changes_waiting), isProblem = false)
        }
        ControlStatus.Waiting -> Column {
            LinearProgressIndicator(Modifier.fillMaxWidth())
            StatusLine(stringResource(R.string.control_waiting), isProblem = false)
        }
        is ControlStatus.Finished -> StatusLine(current.message.resolve(), current.isProblem)
    }
}

@Composable
private fun StatusLine(text: String, isProblem: Boolean) {
    val colors = MaterialTheme.colorScheme
    Text(
        text = text,
        modifier = Modifier
            .fillMaxWidth()
            .background(if (isProblem) colors.errorContainer else colors.surfaceContainerHigh)
            .padding(LinePadding),
        color = if (isProblem) colors.onErrorContainer else colors.onSurface,
    )
}
