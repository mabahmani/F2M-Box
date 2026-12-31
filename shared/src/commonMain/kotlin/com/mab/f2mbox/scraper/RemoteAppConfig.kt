package com.mab.f2mbox.scraper

/**
 * JSON payload of [ScraperDefaults.CONFIG_URL]. Extra keys are ignored so the
 * endpoint can grow without a client update.
 */
data class RemoteAppConfig(
    val bootstrapUrl: String?,
    val subdlApiKey: String?,
)