package com.mab.f2mbox.desktop.ui.navigation

import androidx.compose.runtime.Composable
import com.mab.f2mbox.desktop.ui.player.PlayerScreen
import com.mab.f2mbox.navigation.PlayerRouteContent

fun desktopPlayerRouteContent(): PlayerRouteContent = PlayerRouteContent {
    url, title, subtitleUrl, contentKey, subtitleSearch, scraper, onNavigateBack, registerEsc ->
    PlayerScreen(
        url = url,
        title = title,
        contentKey = contentKey,
        subtitleUrl = subtitleUrl,
        subtitleSearch = subtitleSearch,
        scraper = scraper,
        onNavigateBack = onNavigateBack,
        registerEsc = registerEsc,
    )
}