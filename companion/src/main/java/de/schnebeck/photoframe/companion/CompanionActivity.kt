// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.companion

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.core.content.IntentCompat
import de.schnebeck.photoframe.companion.ui.CompanionRoot
import de.schnebeck.photoframe.link.Invitation
import de.schnebeck.photoframe.ui.theme.PhotoFrameTheme
import kotlinx.coroutines.flow.MutableStateFlow

/** Something another app has shared with this one. */
sealed interface Incoming {
    data class Photos(val uris: List<Uri>) : Incoming

    /** Null if the shared text contains no invitation. */
    data class Text(val invitation: Invitation?) : Incoming
}

/** The only window of the app. */
class CompanionActivity : ComponentActivity() {
    private val incoming = MutableStateFlow<Incoming?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null) {
            incoming.value = read(intent)
        }
        setContent {
            PhotoFrameTheme {
                CompanionRoot(application as CompanionApp, incoming)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        read(intent)?.let { incoming.value = it }
    }

    private fun read(intent: Intent): Incoming? {
        val uris = when (intent.action) {
            Intent.ACTION_SEND ->
                listOfNotNull(IntentCompat.getParcelableExtra(intent, Intent.EXTRA_STREAM, Uri::class.java))
            Intent.ACTION_SEND_MULTIPLE ->
                IntentCompat.getParcelableArrayListExtra(intent, Intent.EXTRA_STREAM, Uri::class.java).orEmpty()
            else -> return null
        }
        // Other apps may only hand over what they can read themselves, not files of this app
        val foreign = uris.filter { it.scheme == "content" }
        if (foreign.isNotEmpty()) {
            return Incoming.Photos(foreign)
        }
        return intent.getStringExtra(Intent.EXTRA_TEXT)?.let { Incoming.Text(Invitation.find(it)) }
    }
}
