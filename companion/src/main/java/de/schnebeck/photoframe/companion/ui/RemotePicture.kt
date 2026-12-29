// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.companion.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import coil3.compose.AsyncImage
import de.schnebeck.photoframe.core.R as CoreR
import java.io.File

private const val SYMBOL_SHARE = 0.35f

/**
 * A picture that may first have to come from the cloud; until then only its place is visible. A symbol
 * marks the first picture of a video.
 */
@Composable
fun RemotePicture(
    key: Any,
    description: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    isVideo: Boolean = false,
    load: suspend () -> File?,
) {
    val file by produceState<File?>(null, key) { value = load() }
    Box(modifier.background(MaterialTheme.colorScheme.surfaceContainer), contentAlignment = Alignment.Center) {
        file?.let {
            AsyncImage(it, description, Modifier.fillMaxSize(), contentScale = contentScale)
        }
        if (isVideo) {
            Image(painterResource(CoreR.drawable.ic_video), null, Modifier.fillMaxSize(SYMBOL_SHARE))
        }
    }
}
