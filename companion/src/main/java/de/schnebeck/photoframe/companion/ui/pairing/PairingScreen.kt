// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.companion.ui.pairing

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import de.schnebeck.photoframe.companion.CompanionApp
import de.schnebeck.photoframe.companion.Incoming
import de.schnebeck.photoframe.companion.R
import de.schnebeck.photoframe.companion.data.PairedFrame
import de.schnebeck.photoframe.companion.ui.AboutDialog
import de.schnebeck.photoframe.link.Invitation
import de.schnebeck.photoframe.ui.onboarding.CameraPane

private const val PANE_RATIO = 1.1f
private const val INPUT_LINES = 3
private val PagePadding = 24.dp
private val PartSpacing = 16.dp
private val PaneWidth = 420.dp

/** Connects this device with a frame by a QR code or by the text of an invitation. */
@Composable
fun PairingScreen(
    app: CompanionApp,
    received: Incoming.Text?,
    onPaired: (PairedFrame) -> Unit,
    onCancel: (() -> Unit)?,
) {
    val viewModel = viewModel { PairingViewModel(app) }
    val state by viewModel.state.collectAsStateWithLifecycle()
    var text by remember { mutableStateOf("") }
    var isAboutOpen by remember { mutableStateOf(false) }
    LaunchedEffect(received) {
        if (received != null) {
            viewModel.onInvitation(received.invitation, onPaired)
        }
    }
    BackHandler(enabled = onCancel != null) { onCancel?.invoke() }
    if (isAboutOpen) {
        AboutDialog { isAboutOpen = false }
    }
    Column(
        Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(PagePadding),
        verticalArrangement = Arrangement.spacedBy(PartSpacing),
    ) {
        Text(stringResource(R.string.pairing_title), style = MaterialTheme.typography.headlineMedium)
        Text(stringResource(R.string.pairing_scan))
        // An invitation that has come as a text needs no camera, and no permission for it
        if (received?.invitation == null || state.problem != null) {
            CameraPane(
                isScanning = !state.isChecking,
                onCode = { viewModel.onScanned(it, onPaired) },
                modifier = Modifier.widthIn(max = PaneWidth).fillMaxWidth().aspectRatio(PANE_RATIO),
            )
        }
        if (state.isChecking) {
            LinearProgressIndicator(Modifier.fillMaxWidth())
        }
        state.problem?.let { Text(stringResource(it), color = MaterialTheme.colorScheme.error) }
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.pairing_text)) },
            maxLines = INPUT_LINES,
        )
        Button(
            onClick = { viewModel.onInvitation(Invitation.find(text), onPaired) },
            enabled = text.isNotBlank() && !state.isChecking,
        ) { Text(stringResource(R.string.pairing_connect)) }
        if (onCancel != null) {
            TextButton(onClick = onCancel) { Text(stringResource(R.string.action_cancel)) }
        }
        TextButton(onClick = { isAboutOpen = true }) { Text(stringResource(R.string.about_open)) }
    }
}
