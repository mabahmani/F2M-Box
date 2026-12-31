package com.mab.f2mbox.ui.player

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.unit.dp
import com.mab.f2mbox.data.SubtitleSearchContext
import com.mab.f2mbox.scraper.F2MScraper
import com.mab.f2mbox.subdl.SubDlSubtitle
import com.mab.f2mbox.subdl.menuLabel
import com.mab.f2mbox.ui.common.F2mLazyColumn
import com.mab.f2mbox.ui.common.LocalUsesTouchInput
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

data class OnlineSubtitleSearchStrings(
    val title: String,
    val languageEn: String,
    val languageFa: String,
    val search: String,
    val searching: String,
    val noResults: String,
    val searchFailed: String,
    val pickResult: String,
    val downloading: String,
)

val DefaultOnlineSubtitleSearchStrings = OnlineSubtitleSearchStrings(
    title = "Find subtitles online",
    languageEn = "English",
    languageFa = "Persian",
    search = "Search",
    searching = "Searching…",
    noResults = "No subtitles found.",
    searchFailed = "Subtitle search failed.",
    pickResult = "Pick a match",
    downloading = "Downloading subtitle…",
)

sealed interface OnlineSubtitleSearchUiState {
    data object Idle : OnlineSubtitleSearchUiState
    data object Loading : OnlineSubtitleSearchUiState
    data class Results(val items: List<SubDlSubtitle>) : OnlineSubtitleSearchUiState
    data class Error(val message: String) : OnlineSubtitleSearchUiState
}

private const val ROW_LANG_EN = 0
private const val ROW_LANG_FA = 1
private const val ROW_SEARCH = 2
private const val ROW_FIRST_RESULT = 3

/** Scroll viewport for subtitle results; all API rows are listed inside. */
private val ResultsListMaxHeight = 400.dp

/**
 * SubDL search UI: checkbox rows for EN/FA, search, then matches.
 * On TV the panel is one focus target; Up/Down moves between rows.
 */
@Composable
fun OnlineSubtitleSearchPanel(
    context: SubtitleSearchContext,
    scraper: F2MScraper,
    strings: OnlineSubtitleSearchStrings,
    onPicked: (SubDlSubtitle) -> Unit,
    isDownloading: Boolean = false,
    downloadError: String? = null,
    modifier: Modifier = Modifier,
) {
    var en by remember { mutableStateOf(true) }
    var fa by remember { mutableStateOf(true) }
    var state by remember { mutableStateOf<OnlineSubtitleSearchUiState>(OnlineSubtitleSearchUiState.Idle) }
    val scope = rememberCoroutineScope()
    val touch = LocalUsesTouchInput.current

    val resultItems = (state as? OnlineSubtitleSearchUiState.Results)?.items.orEmpty()
    val lastRow = if (resultItems.isEmpty()) ROW_SEARCH else ROW_FIRST_RESULT + resultItems.lastIndex

    var row by remember { mutableIntStateOf(ROW_LANG_EN) }
    val resultsListState = rememberLazyListState()

    LaunchedEffect(lastRow) {
        if (row > lastRow) row = lastRow
    }

    LaunchedEffect(row, resultItems.size) {
        if (row < ROW_FIRST_RESULT || resultItems.isEmpty()) return@LaunchedEffect
        val index = (row - ROW_FIRST_RESULT).coerceIn(0, resultItems.lastIndex)
        resultsListState.animateScrollToItem(index)
    }

    fun runSearch() {
        val languages = buildList {
            if (en) add("en")
            if (fa) add("fa")
        }
        if (languages.isEmpty()) {
            state = OnlineSubtitleSearchUiState.Error(strings.searchFailed)
            return
        }
        state = OnlineSubtitleSearchUiState.Loading
        scope.launch {
            state = scraper.searchSubtitles(context, languages).fold(
                onSuccess = { response ->
                    if (response.subtitles.isEmpty()) {
                        OnlineSubtitleSearchUiState.Error(strings.noResults)
                    } else {
                        OnlineSubtitleSearchUiState.Results(response.subtitles)
                    }
                },
                onFailure = { OnlineSubtitleSearchUiState.Error(it.message ?: strings.searchFailed) },
            )
        }
    }

    fun activateHighlighted() {
        if (isDownloading) return
        when (row) {
            ROW_LANG_EN -> en = !en
            ROW_LANG_FA -> fa = !fa
            ROW_SEARCH -> if (state !is OnlineSubtitleSearchUiState.Loading && (en || fa)) {
                runSearch()
            }
            else -> {
                val index = row - ROW_FIRST_RESULT
                resultItems.getOrNull(index)?.let { onPicked(it) }
            }
        }
    }

    val panelFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        if (touch) return@LaunchedEffect
        while (!panelFocus.requestFocus()) delay(50)
    }

    val searchEnabled = state !is OnlineSubtitleSearchUiState.Loading && (en || fa)
    val searchLabel =
        if (state is OnlineSubtitleSearchUiState.Loading) strings.searching else strings.search

    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color.Black.copy(alpha = 0.85f))
            .padding(16.dp)
            .then(
                if (touch) {
                    Modifier
                } else {
                    Modifier
                        .focusRequester(panelFocus)
                        .focusable()
                        .onKeyEvent { event ->
                            if (event.type != KeyEventType.KeyDown) return@onKeyEvent false
                            when (event.key) {
                                Key.DirectionUp -> {
                                    row = (row - 1).coerceAtLeast(ROW_LANG_EN)
                                    true
                                }
                                Key.DirectionDown -> {
                                    row = (row + 1).coerceAtMost(lastRow)
                                    true
                                }
                                Key.DirectionLeft, Key.DirectionRight -> true
                                Key.DirectionCenter, Key.Enter, Key.Spacebar -> {
                                    activateHighlighted()
                                    true
                                }
                                Key.Back -> false
                                else -> true
                            }
                        }
                },
            ),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = strings.title,
            style = MaterialTheme.typography.titleMedium,
            color = Color.White,
        )
        Text(
            text = context.fileName,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White.copy(alpha = 0.7f),
            maxLines = 2,
        )
        LanguageCheckboxRow(
            label = strings.languageEn,
            checked = en,
            highlighted = !touch && row == ROW_LANG_EN,
            touch = touch,
            onToggle = {
                row = ROW_LANG_EN
                en = !en
            },
        )
        LanguageCheckboxRow(
            label = strings.languageFa,
            checked = fa,
            highlighted = !touch && row == ROW_LANG_FA,
            touch = touch,
            onToggle = {
                row = ROW_LANG_FA
                fa = !fa
            },
        )
        ActionChip(
            text = searchLabel,
            highlighted = !touch && row == ROW_SEARCH,
            enabled = searchEnabled && !isDownloading,
            touch = touch,
            onActivate = {
                row = ROW_SEARCH
                runSearch()
            },
            modifier = Modifier.fillMaxWidth(),
        )
        if (isDownloading) {
            Text(
                text = strings.downloading,
                style = MaterialTheme.typography.bodySmall,
                color = Color.White.copy(alpha = 0.8f),
            )
        }
        downloadError?.let { message ->
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
        when (val current = state) {
            is OnlineSubtitleSearchUiState.Results -> {
                Text(
                    text = strings.pickResult,
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.7f),
                )
                F2mLazyColumn(
                    state = resultsListState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = ResultsListMaxHeight),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    userScrollEnabled = touch,
                ) {
                    items(current.items.size) { index ->
                        val item = current.items[index]
                        val resultRow = ROW_FIRST_RESULT + index
                        SubtitleResultRow(
                            text = item.menuLabel(),
                            highlighted = !touch && row == resultRow,
                            touch = touch,
                            enabled = !isDownloading,
                            onActivate = {
                                row = resultRow
                                onPicked(item)
                            },
                        )
                    }
                }
            }
            is OnlineSubtitleSearchUiState.Error -> {
                Text(
                    text = current.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            OnlineSubtitleSearchUiState.Idle,
            OnlineSubtitleSearchUiState.Loading,
            -> Unit
        }
    }
}

@Composable
private fun LanguageCheckboxRow(
    label: String,
    checked: Boolean,
    highlighted: Boolean,
    touch: Boolean,
    onToggle: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(
                if (highlighted) {
                    MaterialTheme.colorScheme.primary
                } else {
                    Color.White.copy(alpha = 0.08f)
                },
            )
            .then(
                if (touch) Modifier.clickable(onClick = onToggle) else Modifier,
            )
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        CheckboxIndicator(checked = checked)
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            color = Color.White,
            maxLines = 1,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun CheckboxIndicator(checked: Boolean) {
    val boxColor = Color.White
    val fillColor = MaterialTheme.colorScheme.primary
    Box(
        modifier = Modifier
            .size(22.dp)
            .clip(RoundedCornerShape(4.dp))
            .then(
                if (checked) {
                    Modifier.background(fillColor)
                } else {
                    Modifier
                        .background(Color.Transparent)
                        .border(2.dp, boxColor.copy(alpha = 0.85f), RoundedCornerShape(4.dp))
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (checked) {
            Text(
                text = "✓",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White,
            )
        }
    }
}

@Composable
private fun SubtitleResultRow(
    text: String,
    highlighted: Boolean,
    touch: Boolean,
    enabled: Boolean,
    onActivate: () -> Unit,
) {
    val alpha = when {
        !enabled -> 0.1f
        highlighted -> 1f
        else -> 0.15f
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(
                if (highlighted && enabled) {
                    MaterialTheme.colorScheme.primary
                } else {
                    Color.White.copy(alpha = alpha)
                },
            )
            .then(
                if (touch && enabled) Modifier.clickable(onClick = onActivate) else Modifier,
            )
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleSmall,
            color = Color.White,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun ActionChip(
    text: String,
    highlighted: Boolean,
    enabled: Boolean,
    touch: Boolean,
    onActivate: () -> Unit,
    modifier: Modifier = Modifier,
    maxLines: Int = 1,
) {
    val alpha = when {
        !enabled -> 0.35f
        highlighted -> 1f
        else -> 0.15f
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(
                if (highlighted && enabled) {
                    MaterialTheme.colorScheme.primary
                } else {
                    Color.White.copy(alpha = alpha)
                },
            )
            .then(
                if (touch && enabled) Modifier.clickable(onClick = onActivate) else Modifier,
            )
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleSmall,
            color = Color.White.copy(alpha = if (enabled) 1f else 0.5f),
            maxLines = maxLines,
        )
    }
}