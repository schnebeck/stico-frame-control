// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.companion.ui.send

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import de.schnebeck.photoframe.companion.CompanionApp
import de.schnebeck.photoframe.companion.R
import de.schnebeck.photoframe.companion.data.PairedFrame
import de.schnebeck.photoframe.ui.settings.rows.ChoiceRow
import de.schnebeck.photoframe.ui.settings.rows.SwitchRow

private const val MAX_CAPTION_LENGTH = 200
private val PagePadding = 24.dp
private val PartSpacing = 16.dp

/** Asks for the frame and a caption before the chosen photos and videos go on their way. */
@Composable
fun SendScreen(
    app: CompanionApp,
    photos: List<Uri>,
    frames: List<PairedFrame>,
    preselected: PairedFrame,
    onClose: (PairedFrame?) -> Unit,
) {
    val viewModel = viewModel { SendViewModel(app) }
    val videos = remember(photos) { photos.filter(app.inspector::isVideo).toSet() }
    val state by viewModel.state.collectAsStateWithLifecycle()
    var targetId by rememberSaveable { mutableStateOf(preselected.id) }
    var caption by rememberSaveable { mutableStateOf("") }
    var isShownAtOnce by rememberSaveable { mutableStateOf(true) }
    val target = frames.firstOrNull { it.id == targetId } ?: frames.firstOrNull()
    val close = { frame: PairedFrame? ->
        viewModel.onClosed()
        onClose(frame)
    }
    val finished = state as? SendState.Finished
    LaunchedEffect(finished) {
        if (finished?.isComplete == true) {
            close(target)
        }
    }
    BackHandler { if (state !is SendState.Preparing) close(null) }
    Column(
        Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(PagePadding),
        verticalArrangement = Arrangement.spacedBy(PartSpacing),
    ) {
        Text(sendTitle(photos.size, videos.size), style = MaterialTheme.typography.headlineMedium)
        SendPreviews(photos, videos, app.inspector)
        if (videos.isNotEmpty()) {
            Text(stringResource(R.string.send_video_hint), color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (target == null) {
            Text(stringResource(R.string.locked_title), color = MaterialTheme.colorScheme.error)
        } else if (frames.size > 1) {
            ChoiceRow(
                title = stringResource(R.string.send_frame),
                options = frames.map { it to it.invitation.frame },
                selected = target,
            ) { targetId = it.id }
        }
        OutlinedTextField(
            value = caption,
            onValueChange = { caption = it.take(MAX_CAPTION_LENGTH) },
            modifier = Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.send_caption)) },
            supportingText = { Text(stringResource(R.string.send_caption_hint)) },
            singleLine = true,
        )
        SwitchRow(
            title = stringResource(R.string.send_show_at_once),
            isChecked = isShownAtOnce,
            hint = stringResource(R.string.send_show_at_once_hint),
        ) { isShownAtOnce = it }
        SendButtons(
            state = state,
            isEnabled = target != null,
            onSend = { target?.let { viewModel.onSend(photos, caption, it, isShownAtOnce) } },
            onCancel = { close(null) },
        )
    }
    if (finished != null && !finished.isComplete) {
        AlertDialog(
            onDismissRequest = { close(target) },
            text = { Text(finished.explanation()) },
            confirmButton = { TextButton(onClick = { close(target) }) { Text(stringResource(R.string.action_ok)) } },
        )
    }
}

@Composable
private fun sendTitle(count: Int, videos: Int): String = when (videos) {
    0 -> pluralStringResource(R.plurals.send_title, count, count)
    count -> pluralStringResource(R.plurals.send_title_videos, count, count)
    else -> stringResource(R.string.send_title_mixed, count)
}

/** Says what has been left out, and why. */
@Composable
private fun SendState.Finished.explanation(): String = listOfNotNull(
    if (unreadable > 0) pluralStringResource(R.plurals.send_unreadable, unreadable, unreadable) else null,
    if (unwanted > 0) stringResource(R.string.send_no_videos) else null,
).joinToString("\n\n")

@Composable
private fun SendButtons(state: SendState, isEnabled: Boolean, onSend: () -> Unit, onCancel: () -> Unit) {
    if (state is SendState.Preparing) {
        LinearProgressIndicator(progress = { state.progress }, Modifier.fillMaxWidth())
        Text(stringResource(R.string.send_preparing, state.done + 1, state.total))
        return
    }
    Button(onSend, Modifier.fillMaxWidth(), enabled = isEnabled) { Text(stringResource(R.string.send_action)) }
    TextButton(onCancel, Modifier.fillMaxWidth()) { Text(stringResource(R.string.action_cancel)) }
}
