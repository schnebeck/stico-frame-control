// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.companion.ui.frame

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import de.schnebeck.photoframe.companion.R
import de.schnebeck.photoframe.companion.ui.RemotePicture
import de.schnebeck.photoframe.domain.model.Interlude
import de.schnebeck.photoframe.ui.theme.FrameColors
import java.io.File

private const val FRAME_RATIO = 1.6f
private val MouldingWidth = 10.dp
private val BevelWidth = 1.dp
private val TextPadding = 28.dp
private val IconSize = 56.dp

/** The frame at home, with whatever this device has last put on it. */
@Composable
fun FrameHero(wish: Showable?, load: suspend (Showable) -> File?, modifier: Modifier = Modifier) {
    Box(
        modifier
            .fillMaxWidth()
            .aspectRatio(FRAME_RATIO)
            .background(FrameColors.Brass)
            .padding(MouldingWidth)
            .border(BevelWidth, FrameColors.BrassDim)
            .background(FrameColors.Panel),
        contentAlignment = Alignment.Center,
    ) {
        when (wish) {
            null -> Text(
                text = stringResource(R.string.hero_empty),
                modifier = Modifier.padding(TextPadding),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyLarge,
            )
            is Showable.Page -> PageSign(wish.kind)
            else -> RemotePicture(
                key = wish,
                description = stringResource(R.string.hero_photo),
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit,
                isVideo = wish.isVideo,
            ) { load(wish) }
        }
    }
}

@Composable
private fun PageSign(kind: Interlude) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(MouldingWidth),
    ) {
        Icon(painterResource(kind.iconId()), null, Modifier.size(IconSize), FrameColors.Brass)
        Text(stringResource(kind.titleId()), style = MaterialTheme.typography.titleLarge)
    }
}
