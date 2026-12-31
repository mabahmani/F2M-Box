package com.mab.f2mbox.navigation

import com.mab.f2mbox.data.SubtitleSearchContext

/** Everything needed to open the in-app player from a detail or list screen. */
data class PlayerLaunch(
    val url: String,
    val title: String,
    val contentKey: String,
    val subtitleSearch: SubtitleSearchContext? = null,
) {
    fun toRoute(subtitleUrl: String? = null): Route.Player = Route.Player(
        url = url,
        title = title,
        contentKey = contentKey,
        subtitleUrl = subtitleUrl,
        subtitleSearch = subtitleSearch,
    )
}