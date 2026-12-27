// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.companion.ui.pairing

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import de.schnebeck.photoframe.companion.CompanionApp
import de.schnebeck.photoframe.companion.R
import de.schnebeck.photoframe.companion.data.PairedFrame
import de.schnebeck.photoframe.data.net.toConnectionError
import de.schnebeck.photoframe.domain.config.ConnectionError
import de.schnebeck.photoframe.link.Invitation
import de.schnebeck.photoframe.link.LinkLayout
import java.io.IOException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class PairingState(
    val isChecking: Boolean = false,
    @StringRes val problem: Int? = null,
)

/** Tries an invitation before it is stored. */
class PairingViewModel(private val app: CompanionApp) : ViewModel() {
    private val mutableState = MutableStateFlow(PairingState())
    private var lastTried: Invitation? = null

    val state: StateFlow<PairingState> = mutableState.asStateFlow()

    /** The camera reports the same code many times; only a new one is tried. */
    fun onScanned(text: String, onPaired: (PairedFrame) -> Unit) {
        val invitation = Invitation.find(text)
        if (invitation == null || invitation != lastTried) {
            onInvitation(invitation, onPaired)
        }
    }

    fun onInvitation(invitation: Invitation?, onPaired: (PairedFrame) -> Unit) {
        if (mutableState.value.isChecking) {
            return
        }
        lastTried = invitation
        if (invitation == null) {
            mutableState.value = PairingState(problem = R.string.pairing_no_invitation)
            return
        }
        mutableState.value = PairingState(isChecking = true)
        viewModelScope.launch {
            mutableState.value = try {
                val current = app.channel(PairedFrame(LinkLayout.newId(), invitation)).state()
                onPaired(app.frames.add(invitation.copy(frame = current.frame)))
                PairingState()
            } catch (e: IOException) {
                PairingState(problem = textFor(e.toConnectionError()))
            }
        }
    }

    @StringRes
    private fun textFor(error: ConnectionError): Int = when (error) {
        ConnectionError.UNAUTHORIZED, ConnectionError.FOLDER_NOT_FOUND -> R.string.pairing_invalid
        ConnectionError.UNREACHABLE -> R.string.pairing_unreachable
        ConnectionError.CERTIFICATE -> R.string.pairing_certificate
        ConnectionError.SERVER -> R.string.pairing_server
    }
}
