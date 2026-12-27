// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.companion.ui.frame

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import de.schnebeck.photoframe.companion.R
import de.schnebeck.photoframe.link.NoteText
import kotlinx.coroutines.launch

private const val MIN_FIELD_LINES = 4
private val PartSpacing = 12.dp

/** Writing a note. The text stays in the field until it lies in the cloud of the frame. */
@Composable
fun NoteDialog(
    text: String,
    isFull: Boolean,
    onText: (String) -> Unit,
    send: suspend (String) -> Boolean,
    onClose: () -> Unit,
) {
    var isSending by remember { mutableStateOf(false) }
    var hasFailed by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { focus.requestFocus() }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(stringResource(R.string.note_write)) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(PartSpacing),
            ) {
                Text(stringResource(R.string.note_hint))
                OutlinedTextField(
                    value = text,
                    onValueChange = { onText(limited(it)) },
                    modifier = Modifier.fillMaxWidth().focusRequester(focus),
                    enabled = !isSending,
                    minLines = MIN_FIELD_LINES,
                    maxLines = NoteText.MAX_LINES,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    supportingText = {
                        Text(stringResource(R.string.note_length, text.length, NoteText.MAX_LENGTH))
                    },
                )
                val problem = when {
                    isFull -> stringResource(R.string.control_note_full)
                    hasFailed -> stringResource(R.string.note_not_sent)
                    else -> null
                }
                problem?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !isSending && !isFull && NoteText.clean(text).isNotEmpty(),
                onClick = {
                    isSending = true
                    scope.launch {
                        hasFailed = !send(text)
                        isSending = false
                        if (!hasFailed) {
                            onText("")
                            onClose()
                        }
                    }
                },
            ) { Text(stringResource(R.string.send_action)) }
        },
        dismissButton = { TextButton(onClick = onClose) { Text(stringResource(R.string.action_cancel)) } },
    )
}

/** Longer text is cut while it is typed or pasted, so that the counter and the frame agree. */
private fun limited(text: String): String =
    text.lineSequence().take(NoteText.MAX_LINES).joinToString("\n").take(NoteText.MAX_LENGTH)
