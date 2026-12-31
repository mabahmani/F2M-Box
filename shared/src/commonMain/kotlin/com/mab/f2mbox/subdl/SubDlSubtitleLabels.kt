package com.mab.f2mbox.subdl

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