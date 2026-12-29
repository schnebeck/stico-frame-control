// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.companion.ui.send

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import de.schnebeck.photoframe.companion.data.VideoInspector
import de.schnebeck.photoframe.core.R as CoreR

private val PreviewHeight = 220.dp
private val PreviewSpacing = 8.dp
private val SymbolSize = 64.dp

/** The chosen photos and videos in a row. */
@Composable
fun SendPreviews(chosen: List<Uri>, videos: Set<Uri>, inspector: VideoInspector) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(PreviewSpacing)) {
        items(chosen) { uri ->
            if (uri in videos) {
                VideoPreview(uri, inspector)
            } else {
                AsyncImage(uri, null, Modifier.height(PreviewHeight), contentScale = ContentScale.FillHeight)
            }
        }
    }
}

@Composable
private fun VideoPreview(uri: Uri, inspector: VideoInspector) {
    val still by produceState<Bitmap?>(null, uri) { value = inspector.still(uri) }
    Box(contentAlignment = Alignment.Center) {
        still?.let {
            Image(it.asImageBitmap(), null, Modifier.height(PreviewHeight), contentScale = ContentScale.FillHeight)
        }
        Image(painterResource(CoreR.drawable.ic_video), null, Modifier.size(SymbolSize))
    }
}
