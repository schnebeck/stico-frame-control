// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.companion.ui

import android.util.Log
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import de.schnebeck.photoframe.companion.BuildConfig
import de.schnebeck.photoframe.companion.R
import de.schnebeck.photoframe.ui.about.AboutApp
import de.schnebeck.photoframe.ui.about.AboutRows
import de.schnebeck.photoframe.ui.about.PageDialog

private const val TAG = "AboutDialog"
private const val SOURCE = "https://github.com/schnebeck/stico-frame-control"
private val PagePadding = 24.dp

/** Version, licence and privacy of the app; addresses open in the browser. */
@Composable
fun AboutDialog(onClose: () -> Unit) {
    val browser = LocalUriHandler.current
    val app = AboutApp(stringResource(R.string.app_name), BuildConfig.VERSION_NAME, SOURCE, R.raw.aboutlibraries)
    PageDialog(stringResource(R.string.about_open), onClose) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(PagePadding)) {
            AboutRows(app) { address ->
                try {
                    browser.openUri(address)
                } catch (e: IllegalArgumentException) {
                    Log.w(TAG, "No app opens the address", e)
                }
            }
        }
    }
}
