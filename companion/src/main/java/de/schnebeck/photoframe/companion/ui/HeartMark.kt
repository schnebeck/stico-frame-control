// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.companion.ui

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import de.schnebeck.photoframe.companion.R
import de.schnebeck.photoframe.core.R as CoreR
import de.schnebeck.photoframe.ui.theme.FrameColors

private val HeartSize = 20.dp
private val HeartMargin = 4.dp

/** Marks a small picture as a favourite of the frame. */
@Composable
fun BoxScope.HeartMark() = Icon(
    painterResource(CoreR.drawable.ic_heart),
    stringResource(R.string.photo_is_favorite),
    Modifier.align(Alignment.BottomEnd).padding(HeartMargin).size(HeartSize),
    FrameColors.Brass,
)
