package com.mab.f2mbox.ui.navigation

import androidx.compose.runtime.Composable
import com.mab.f2mbox.navigation.PlayerRouteContent
import com.mab.f2mbox.ui.player.PlayerScreen

fun tvPlayerRouteContent(): PlayerRouteContent = PlayerRouteContent {
    url, title, _, contentKey, subtitleSearch, scraper, onNavigateBack, _ ->
    PlayerScreen(
        url = url,
        title = title,
        contentKey = contentKey,
        subtitleSearch = subtitleSearch,
        scraper = scraper,
        onNavigateBack = onNavigateBack,
    )
}