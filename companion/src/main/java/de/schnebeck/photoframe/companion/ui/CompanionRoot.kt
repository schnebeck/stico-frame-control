// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.companion.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.schnebeck.photoframe.companion.CompanionApp
import de.schnebeck.photoframe.companion.Incoming
import de.schnebeck.photoframe.companion.data.PairedFrame
import de.schnebeck.photoframe.companion.ui.frame.FrameScreen
import de.schnebeck.photoframe.companion.ui.pairing.PairingScreen
import de.schnebeck.photoframe.companion.ui.send.SendScreen
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

/** Chooses between pairing, sending and the view of a frame. */
@Composable
fun CompanionRoot(app: CompanionApp, incoming: MutableStateFlow<Incoming?>) {
    val frames by app.frames.frames.collectAsStateWithLifecycle()
    val received by incoming.collectAsStateWithLifecycle()
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    var isPairing by rememberSaveable { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) { app.frames.current() }

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).safeDrawingPadding()) {
        val list = frames ?: return@Box
        val photos = received as? Incoming.Photos
        val selected = list.firstOrNull { it.id == selectedId } ?: list.lastOrNull()
        when {
            selected == null || isPairing || received is Incoming.Text -> PairingScreen(
                app = app,
                received = received as? Incoming.Text,
                onPaired = { frame ->
                    selectedId = frame.id
                    isPairing = false
                    // Shared photos wait until the first frame is connected
                    if (received is Incoming.Text) {
                        incoming.value = null
                    }
                },
                onCancel = if (selected == null) {
                    null
                } else {
                    {
                        isPairing = false
                        incoming.value = null
                    }
                },
            )
            photos != null -> SendScreen(app, photos.uris, list.filter { !it.isLockedOut }, selected) { target ->
                target?.let { selectedId = it.id }
                incoming.value = null
            }
            else -> FrameScreen(
                app = app,
                frame = selected,
                all = list,
                onSelect = { selectedId = it.id },
                onPair = { isPairing = true },
                onRemove = { scope.launch { app.forget(selected) } },
                onPicked = { incoming.value = Incoming.Photos(it) },
            )
        }
    }
}

/** Removes everything this device keeps about [frame]. The photos stay on the frame. */
private suspend fun CompanionApp.forget(frame: PairedFrame) {
    frames.remove(frame.id)
    outbox.clear(frame.id)
    thumbs.clear(frame.id)
    pendingNotes.clear(frame.id)
}
