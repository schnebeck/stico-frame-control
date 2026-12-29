// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.companion.ui.frame

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import de.schnebeck.photoframe.companion.R

private val LightColor = Color(0xFF7BC67E)
private val LightSize = 10.dp
private val SymbolSize = 64.dp
private val TextPadding = 20.dp
private val Spacing = 6.dp
private val BadgeInset = 8.dp
private val BadgePadding = 10.dp

/** The display of a frame that shows nothing, with the reason. */
@Composable
fun DarkDisplay(status: FrameStatus) = Column(
    Modifier.padding(TextPadding),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(Spacing),
) {
    Icon(
        painter = painterResource(status.symbolId()),
        contentDescription = null,
        modifier = Modifier.size(SymbolSize),
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(status.title().resolve(), textAlign = TextAlign.Center, style = MaterialTheme.typography.titleLarge)
    Text(
        text = stringResource(status.hintId()),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        style = MaterialTheme.typography.bodyMedium,
    )
}

/** A small light, like that of a switched-on device. */
@Composable
fun OnBadge(modifier: Modifier = Modifier) = Row(
    modifier
        .padding(BadgeInset)
        .background(MaterialTheme.colorScheme.surface, CircleShape)
        .padding(horizontal = BadgePadding, vertical = Spacing),
    horizontalArrangement = Arrangement.spacedBy(Spacing),
    verticalAlignment = Alignment.CenterVertically,
) {
    Box(Modifier.size(LightSize).background(LightColor, CircleShape))
    Text(stringResource(R.string.status_on), style = MaterialTheme.typography.labelLarge)
}

@DrawableRes
private fun FrameStatus.symbolId(): Int = when (this) {
    FrameStatus.Dark, is FrameStatus.Night -> R.drawable.ic_rest
    FrameStatus.On, FrameStatus.Off -> R.drawable.ic_power
    FrameStatus.Lost -> R.drawable.ic_no_answer
}

private fun FrameStatus.title(): Message = when (this) {
    FrameStatus.On -> Message(R.string.status_on)
    FrameStatus.Dark -> Message(R.string.status_dark)
    is FrameStatus.Night -> Message(R.string.status_night, listOf(until))
    FrameStatus.Off -> Message(R.string.status_off)
    FrameStatus.Lost -> Message(R.string.status_lost)
}

@StringRes
private fun FrameStatus.hintId(): Int = when (this) {
    FrameStatus.On -> R.string.hero_empty
    FrameStatus.Dark -> R.string.status_dark_hint
    is FrameStatus.Night -> R.string.status_night_hint
    FrameStatus.Off -> R.string.status_off_hint
    FrameStatus.Lost -> R.string.status_lost_hint
}
