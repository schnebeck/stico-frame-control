// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.companion.ui.frame

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import de.schnebeck.photoframe.companion.R
import de.schnebeck.photoframe.companion.ui.RemotePicture
import java.io.File

private const val PICTURE_RATIO = 1.5f
private val SheetPadding = 20.dp
private val PartSpacing = 12.dp

/**
 * One photo in large, with what can be done with it. [actions] stand below the main one, which is
 * missing if the frame cannot show the photo.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotoSheet(
    wish: Showable,
    lines: List<String>,
    load: suspend (Showable) -> File?,
    onShow: (() -> Unit)?,
    onClose: () -> Unit,
    actions: @Composable () -> Unit,
) {
    ModalBottomSheet(onClose, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier.padding(horizontal = SheetPadding).navigationBarsPadding().padding(bottom = SheetPadding),
            verticalArrangement = Arrangement.spacedBy(PartSpacing),
        ) {
            RemotePicture(
                key = wish,
                description = lines.firstOrNull(),
                modifier = Modifier.fillMaxWidth().aspectRatio(PICTURE_RATIO),
                contentScale = ContentScale.Fit,
                isVideo = wish.isVideo,
            ) { load(wish) }
            lines.forEachIndexed { index, line ->
                val fonts = MaterialTheme.typography
                val style = if (index == 0) fonts.titleMedium else fonts.bodyMedium
                Text(line, style = style)
            }
            onShow?.let { show ->
                Button(onClick = show, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.photo_show_now))
                }
            }
            actions()
        }
    }
}
