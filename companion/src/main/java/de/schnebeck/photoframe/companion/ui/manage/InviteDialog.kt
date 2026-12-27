// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.companion.ui.manage

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.SecureFlagPolicy
import de.schnebeck.photoframe.companion.R
import de.schnebeck.photoframe.ui.settings.QrCode
import kotlinx.coroutines.launch

private const val MAX_NAME_LENGTH = 40
private val PartSpacing = 12.dp

/** Has the frame create an access for somebody and passes it on as a QR code or a message. */
@Composable
fun InviteDialog(manager: FrameManager, frameName: String, onClose: () -> Unit) {
    var name by remember { mutableStateOf("") }
    var code by remember { mutableStateOf<String?>(null) }
    var isWaiting by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val message = stringResource(R.string.invite_message, name, frameName, code.orEmpty())
    AlertDialog(
        onDismissRequest = onClose,
        properties = DialogProperties(dismissOnClickOutside = false, securePolicy = SecureFlagPolicy.SecureOn),
        title = { Text(stringResource(R.string.invite_title)) },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(PartSpacing),
            ) {
                val ready = code
                if (ready != null) {
                    InvitationCode(ready, name)
                } else {
                    NameField(name, isEnabled = !isWaiting) { name = it }
                }
                if (isWaiting) {
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                }
            }
        },
        confirmButton = {
            if (code != null) {
                TextButton(onClick = { share(context, message) }) { Text(stringResource(R.string.invite_share)) }
            } else {
                TextButton(
                    onClick = {
                        isWaiting = true
                        scope.launch {
                            code = manager.invite(name.trim())
                            isWaiting = false
                        }
                    },
                    enabled = name.isNotBlank() && !isWaiting,
                ) { Text(stringResource(R.string.invite_action)) }
            }
        },
        dismissButton = {
            val text = if (code == null) R.string.action_cancel else R.string.action_close
            TextButton(onClick = onClose) { Text(stringResource(text)) }
        },
    )
}

@Composable
private fun NameField(name: String, isEnabled: Boolean, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = name,
        onValueChange = { onChange(it.take(MAX_NAME_LENGTH)) },
        modifier = Modifier.fillMaxWidth(),
        enabled = isEnabled,
        label = { Text(stringResource(R.string.invite_name)) },
        singleLine = true,
    )
    Text(stringResource(R.string.invite_rights))
}

@Composable
private fun InvitationCode(code: String, name: String) {
    val picture = remember(code) { QrCode.bitmap(code)?.asImageBitmap() }
    Text(stringResource(R.string.invite_steps, name))
    if (picture != null) {
        Image(
            bitmap = picture,
            contentDescription = stringResource(R.string.invite_code),
            modifier = Modifier.fillMaxWidth().aspectRatio(1f).background(Color.White).padding(PartSpacing),
            filterQuality = FilterQuality.None,
        )
    }
    Text(stringResource(R.string.invite_warning, name))
}

private fun share(context: Context, message: String) {
    val intent = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, message)
    context.startActivity(Intent.createChooser(intent, null))
}
