package com.mab.f2mbox.scraper

import com.mab.f2mbox.data.remote.DownloadLink
import com.mab.f2mbox.data.remote.DownloadQuality
import com.mab.f2mbox.data.remote.DownloadVariant
import com.mab.f2mbox.data.remote.EpisodeLink
import com.mab.f2mbox.data.remote.Season
import com.mab.f2mbox.data.remote.SeriesQuality
import com.mab.f2mbox.data.remote.SeriesVariant
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.jsoup.nodes.Element

/**
 * Extracts the Film2Media "fdl" download box that replaced the legacy
 * `.download-list` / `.download-season` markup.
 */
object FdlDownloadExtractor {

    private val json = Json { ignoreUnknownKeys = true }

    internal fun appendCdnVerificationToken(url: String, verificationId: Long?): String {
        if (verificationId == null || verificationId <= 0) return url
        if (url.contains("?v=", ignoreCase = true)) return url
        val separator = if ('?' in url) '&' else '?'
        return "$url${separator}v=$verificationId"
    }

    private val VARIANT_TITLES = mapOf(
        "dub" to "دوبله فارسی",
        "sub" to "زیرنویس چسبیده",
        "more" to "صوت دوبله",
    )

    fun isAnubisChallenge(html: String): Boolean = AnubisBypass.isChallengeHtml(html)

    fun usesFdlBox(doc: Element): Boolean =
        doc.selectFirst("#downloads .fdl") != null

    fun isFdlSeries(doc: Element): Boolean {
        val downloads = doc.selectFirst("#downloads") ?: return false
        return downloads.selectFirst("script[type=application/json]") != null ||
            downloads.selectFirst("ul.fdl-eps") != null
    }

    fun movieDownloads(doc: Element, baseUrl: String): List<DownloadVariant> {
        val root = doc.selectFirst("#downloads .fdl") ?: return emptyList()
        val tabs = root.select("button.fdl-tab[data-type]")
        if (tabs.isEmpty()) {
            return listOf(
                DownloadVariant(
                    variant = root.attr("data-type").ifEmpty { null },
                    title = null,
                    qualities = qualitiesFromPanel(root.selectFirst(".fdl-list") ?: root, baseUrl),
                ),
            ).filter { it.qualities.isNotEmpty() }
        }
        return tabs.mapNotNull { tab ->
            val type = tab.attr("data-type").ifEmpty { return@mapNotNull null }
            val panelId = tab.attr("aria-controls").ifEmpty { "fdl-p-$type" }
            val panel = root.selectFirst("#$panelId")
                ?: root.select(".fdl-list").firstOrNull { it.attr("id") == panelId }
            val qualities = panel?.let { qualitiesFromPanel(it, baseUrl) } ?: emptyList()
            if (qualities.isEmpty()) return@mapNotNull null
            DownloadVariant(
                variant = type,
                title = HtmlUtils.cleanText(tab) ?: VARIANT_TITLES[type],
                qualities = qualities,
            )
        }
    }

    fun seriesDownloads(doc: Element, baseUrl: String): List<Season> {
        parseSeriesJson(doc, baseUrl)?.let { seasons ->
            if (seasons.isNotEmpty()) return seasons
        }
        return seriesDownloadsFromDom(doc, baseUrl)
    }

    private fun qualitiesFromPanel(panel: Element, baseUrl: String): List<DownloadQuality> =
        panel.select("section.fdl-q").flatMap { section ->
            val qualityName = HtmlUtils.cleanText(section.selectFirst("h3.fdl-qname"))
            section.select(".fdl-row").mapNotNull { row ->
                val encoder = HtmlUtils.cleanText(row.selectFirst(".fdl-spec"))
                val notes = HtmlUtils.cleanText(row.selectFirst(".fdl-sub"))
                val acts = row.selectFirst(".fdl-acts") ?: row
                val link = linksFromActions(acts, baseUrl) ?: return@mapNotNull null
                DownloadQuality(
                    quality = qualityName,
                    encoder = encoder,
                    notes = notes,
                    links = listOf(link),
                )
            }
        }

    private fun linksFromActions(acts: Element, baseUrl: String): DownloadLink? {
        var downloadUrl: String? = null
        var playUrl: String? = null
        var label: String? = null
        for (anchor in acts.select("a")) {
            val classes = anchor.classNames()
            when {
                "fdl-main" in classes || "fdl-dl" in classes -> {
                    HtmlUtils.downloadUrlFromAnchor(anchor)?.let { downloadUrl = it }
                    label = HtmlUtils.cleanText(anchor)?.takeIf { it.isNotBlank() } ?: label
                }
                "fdl-line" in classes || "fdl-play" in classes -> {
                    playUrl = HtmlUtils.playUrlFromAnchor(anchor, baseUrl)
                }
            }
        }
        if (downloadUrl == null) {
            for (button in acts.select("button[data-copy], button[data-km]")) {
                val candidate = button.attr("data-copy").ifEmpty { button.attr("data-km") }
                HtmlUtils.absoluteUrl(baseUrl, candidate)?.let {
                    downloadUrl = it
                    break
                }
            }
        }
        if (label == null) {
            label = acts.selectFirst("a.fdl-dl")?.attr("aria-label")?.takeIf { it.isNotBlank() }
        }
        if (downloadUrl == null && playUrl == null) return null
        return DownloadLink(
            label = label ?: "دانلود",
            downloadUrl = downloadUrl,
            playUrl = playUrl,
        )
    }

    private fun parseSeriesJson(doc: Element, pageUrl: String): List<Season>? {
        val script = doc.selectFirst("#downloads script[type=application/json]") ?: return null
        val raw = script.data().trim()
        if (raw.isEmpty()) return null
        val root = runCatching { json.parseToJsonElement(raw).jsonObject }.getOrNull() ?: return null
        val seasons = root["seasons"]?.jsonArray ?: return null
        if (seasons.isEmpty()) return null

        val base = root["base"]?.jsonObject?.mapValues { it.value.jsonPrimitive.contentOrNull.orEmpty() }
            ?.filterValues { it.isNotEmpty() }
            .orEmpty()
        val playBase = root["play"]?.jsonPrimitive?.contentOrNull

        val fdlRoot = doc.selectFirst("#downloads .fdl")
        val tabTitles = fdlRoot?.select("button.fdl-tab[data-type]")?.associate {
            it.attr("data-type") to HtmlUtils.cleanText(it)
        }.orEmpty()
        val seasonLabels = fdlRoot?.select("button.fdl-season[data-season]")?.mapNotNull { button ->
            val index = button.attr("data-season").toIntOrNull() ?: return@mapNotNull null
            val label = HtmlUtils.cleanText(button) ?: return@mapNotNull null
            index to label
        }?.toMap().orEmpty()

        return seasons.mapIndexed { seasonIndex, seasonEl ->
            val seasonObj = seasonEl.jsonObject
            val types = seasonObj["types"]?.jsonObject ?: JsonObject(emptyMap())
            val noteObj = seasonObj["note"]?.jsonObject
            val variants = types.mapNotNull { (type, qualitiesEl) ->
                val qualitiesArr = qualitiesEl.jsonArray
                val seriesQualities = qualitiesArr.mapNotNull { qEl ->
                    val qObj = qEl.jsonObject
                    val qName = qObj["q"]?.jsonPrimitive?.contentOrNull.orEmpty()
                    val spec = qObj["spec"]?.jsonPrimitive?.contentOrNull.orEmpty()
                    val eps = qObj["eps"]?.jsonArray ?: JsonArray(emptyList())
                    val episodes = eps.mapNotNull { tupleEl ->
                        episodeFromTuple(tupleEl.jsonArray, base, playBase, pageUrl)
                    }
                    if (episodes.isEmpty()) return@mapNotNull null
                    val qualityLabel = listOfNotNull(
                        qName.takeIf { it.isNotBlank() },
                        spec.takeIf { it.isNotBlank() },
                    ).joinToString(" · ")
                    SeriesQuality(
                        quality = qualityLabel.ifEmpty { null },
                        episodeCount = episodes.size,
                        episodes = episodes,
                    )
                }
                if (seriesQualities.isEmpty()) return@mapNotNull null
                SeriesVariant(
                    variant = type,
                    title = tabTitles[type] ?: VARIANT_TITLES[type],
                    qualities = seriesQualities,
                )
            }
            Season(
                name = seasonLabels[seasonIndex] ?: seasonName(seasonIndex),
                status = noteObj?.values?.flatMap { noteValue ->
                    noteValue.jsonArray.mapNotNull { it.jsonPrimitive.contentOrNull }
                }?.firstOrNull { it.isNotBlank() },
                variants = variants,
                episodeLinksCount = variants.sumOf { v ->
                    v.qualities.sumOf { it.episodes.size }
                },
            )
        }.filter { it.variants.isNotEmpty() }
    }

    private fun seasonName(index: Int): String = "فصل ${index + 1}"

    private fun episodeFromTuple(
        tuple: JsonArray,
        base: Map<String, String>,
        playBase: String?,
        pageUrl: String,
    ): EpisodeLink? {
        val items = tuple.toList()
        if (items.size < 7) return null
        val epNum = items[0].jsonPrimitive.intOrNull ?: items[1].jsonPrimitive.intOrNull
        val baseKey = items.getOrNull(5)?.jsonPrimitive?.contentOrNull
        val path = items.getOrNull(6)?.jsonPrimitive?.contentOrNull ?: return null
        val playit = items.getOrNull(7)?.jsonPrimitive?.intOrNull

        val cdnBase = baseKey?.let { base[it] } ?: base.values.firstOrNull() ?: return null
        val combined = cdnBase.trimEnd('/') + "/" + path.trimStart('/')
        val absolute = HtmlUtils.absoluteUrl(pageUrl, combined) ?: combined
        val downloadUrl = appendCdnVerificationToken(absolute, playit?.toLong())

        val playUrl = if (playit != null && !playBase.isNullOrBlank()) {
            val separator = if ('?' in playBase) "&" else "?"
            HtmlUtils.absoluteUrl(pageUrl, "$playBase${separator}playit=f$playit")
        } else {
            null
        }

        return EpisodeLink(
            label = epNum?.let { "قسمت $it" },
            filename = path.substringAfterLast('/').ifEmpty { null },
            downloadUrl = downloadUrl,
            playUrl = playUrl,
        )
    }

    private fun seriesDownloadsFromDom(doc: Element, baseUrl: String): List<Season> {
        val episodes = doc.select("#downloads ul.fdl-eps li.fdl-ep").mapNotNull { row ->
            parseEpisodeRow(row, baseUrl)
        }
        if (episodes.isEmpty()) return emptyList()
        val qualityButtons = doc.select("#downloads button.fdl-qual[aria-pressed=true]")
        val quality = qualityButtons.firstOrNull()?.let { btn ->
            val res = HtmlUtils.cleanText(btn.selectFirst("b.fdl-ltr"))
            val spec = HtmlUtils.cleanText(btn.selectFirst("span.fdl-ltr"))
            listOfNotNull(res, spec).joinToString(" · ").ifEmpty { null }
        }
        val fdlRoot = doc.selectFirst("#downloads .fdl")
        val type = fdlRoot?.attr("data-type")?.ifEmpty { "sub" } ?: "sub"
        val title = fdlRoot?.selectFirst("button.fdl-tab[aria-selected=true]")
            ?.let { HtmlUtils.cleanText(it) }
            ?: VARIANT_TITLES[type]

        return listOf(
            Season(
                name = "فصل ۱",
                status = null,
                variants = listOf(
                    SeriesVariant(
                        variant = type,
                        title = title,
                        qualities = listOf(
                            SeriesQuality(
                                quality = quality,
                                episodeCount = episodes.size,
                                episodes = episodes,
                            ),
                        ),
                    ),
                ),
                episodeLinksCount = episodes.size,
            ),
        )
    }

    private fun parseEpisodeRow(row: Element, baseUrl: String): EpisodeLink? {
        var downloadUrl: String? = null
        var playUrl: String? = null
        var label: String? = null

        for (anchor in row.select("a")) {
            val classes = anchor.classNames()
            when {
                "fdl-main" in classes || "fdl-dl" in classes -> {
                    downloadUrl = HtmlUtils.downloadUrlFromAnchor(anchor)
                    label = HtmlUtils.cleanText(anchor.selectFirst("b"))
                        ?: anchor.attr("aria-label").removePrefix("دانلود ").trim()
                            .takeIf { it.isNotBlank() }
                }
                "fdl-play" in classes -> {
                    playUrl = HtmlUtils.playUrlFromAnchor(anchor, baseUrl)
                }
            }
        }
        if (label == null) {
            label = HtmlUtils.cleanText(row.selectFirst("b"))
        }
        if (downloadUrl == null && playUrl == null) return null
        val filename = downloadUrl?.substringAfterLast('/')?.substringBefore('?')?.ifEmpty { null }
        return EpisodeLink(
            label = label,
            filename = filename,
            downloadUrl = downloadUrl,
            playUrl = playUrl,
        )
    }
}