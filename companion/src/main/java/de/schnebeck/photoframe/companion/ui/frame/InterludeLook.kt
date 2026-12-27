// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.companion.ui.frame

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import de.schnebeck.photoframe.companion.R
import de.schnebeck.photoframe.core.R as CoreR
import de.schnebeck.photoframe.domain.model.Interlude

@StringRes
fun Interlude.titleId(): Int = when (this) {
    Interlude.OVERVIEW -> R.string.page_overview
    Interlude.WEATHER -> R.string.page_weather
    Interlude.NEWS -> CoreR.string.news_title
    Interlude.QUOTE -> R.string.page_quote
}

@DrawableRes
fun Interlude.iconId(): Int = when (this) {
    Interlude.OVERVIEW -> CoreR.drawable.ic_calendar
    Interlude.WEATHER -> CoreR.drawable.ic_weather_partly_cloudy
    Interlude.NEWS -> CoreR.drawable.ic_news
    Interlude.QUOTE -> CoreR.drawable.ic_quote
}
