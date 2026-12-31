package com.mab.f2mbox.subdl

/** Strip BOM and ensure SubRip blocks end cleanly for parsers. */
fun normalizeDownloadedSrt(raw: String): String =
    raw.removePrefix("\uFEFF").trimEnd() + "\n"

/** Label for CC menus: language plus release name when available. */
fun SubDlSubtitle.menuLabel(): String {
    val title = releaseName?.takeIf { it.isNotBlank() } ?: name.orEmpty()
    val languageLabel = lang?.trim()?.takeIf { it.isNotEmpty() }
        ?: language?.trim()?.takeIf { it.isNotEmpty() }
    return if (languageLabel != null) {
        "$languageLabel — $title"
    } else {
        title
    }
}