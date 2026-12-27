package com.lexicon.dictionary.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lexicon.dictionary.data.*
import com.lexicon.dictionary.model.SearchResponse
import com.lexicon.dictionary.model.SearchScope
import com.lexicon.dictionary.ui.theme.*
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
fun SearchScreen(
    database: DictionaryDatabase,
    vocabulary: UserVocabularyStore,
    settings: SettingsState,
    onOpenWord: (Int) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var scope by remember { mutableStateOf(SearchScope.ALL) }
    var response by remember { mutableStateOf(SearchResponse.EMPTY) }
    var searching by remember { mutableStateOf(false) }

    val searchHistory by vocabulary.searchHistory.collectAsState()
    val viewedHistory by vocabulary.viewedHistory.collectAsState()

    LaunchedEffect(query, scope) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            response = SearchResponse.EMPTY
            searching = false
            return@LaunchedEffect
        }
        searching = true
        delay(45)
        response = database.search(trimmed, scope, limit = 50)
        searching = false
    }

    val palette = LocalIosPalette.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(start = 16.dp, end = 16.dp, top = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Search",
            style = MaterialTheme.typography.headlineLarge,
            fontWeight = FontWeight.Bold,
            color = palette.label,
            modifier = Modifier.padding(horizontal = 4.dp)
        )

        // iOS-style soft-filled search bar (no harsh outline box)
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = palette.card,
            modifier = Modifier.fillMaxWidth()
        ) {
            TextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier.fillMaxWidth(),
                placeholder = {
                    Text(
                        if (scope == SearchScope.DEFINITIONS) "Search inside definitions…"
                        else "Word, partial, or meaning…",
                        color = palette.secondaryLabel
                    )
                },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = palette.secondaryLabel) },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search", tint = palette.secondaryLabel)
                        }
                    }
                },
                singleLine = true,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = palette.card,
                    unfocusedContainerColor = palette.card,
                    focusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
                    unfocusedIndicatorColor = androidx.compose.ui.graphics.Color.Transparent,
                    disabledIndicatorColor = androidx.compose.ui.graphics.Color.Transparent
                )
            )
        }

        if (query.isNotBlank()) {
            IosSegmentedControl(
                items = SearchScope.entries,
                selected = scope,
                label = { it.label },
                onSelect = { scope = it }
            )
        }

        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(18.dp),
                contentPadding = PaddingValues(bottom = FloatingTabBarBottomPadding)
            ) {
                if (searchHistory.isNotEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SectionHeader("Recent Searches", actionTitle = "Clear") {
                                vocabulary.clearSearchHistory()
                            }
                            LexiconCard {
                                searchHistory.take(12).forEachIndexed { idx, item ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { query = item.query }
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.History,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(item.query, modifier = Modifier.weight(1f))
                                        IconButton(
                                            onClick = { vocabulary.removeSearchHistoryItem(item.query) },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(
                                                Icons.Rounded.Close,
                                                contentDescription = "Delete",
                                                modifier = Modifier.size(16.dp),
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    if (idx < minOf(12, searchHistory.size) - 1) {
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                    }
                                }
                            }
                        }
                    }
                }

                if (viewedHistory.isNotEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SectionHeader("Recently Viewed")
                            LexiconCard {
                                viewedHistory.take(5).forEachIndexed { idx, item ->
                                    val wid = item.wordID ?: return@forEachIndexed
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onOpenWord(wid) }
                                            .padding(horizontal = 14.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            text = item.query,
                                            fontFamily = LexiconColors.headwordFamily(settings.useSerifHeadwords),
                                            fontWeight = FontWeight.Medium
                                        )
                                        item.primaryPOS?.let { PosBadge(it, compact = true) }
                                    }
                                    if (idx < minOf(5, viewedHistory.size) - 1) {
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionHeader("Search Tips")
                        LexiconCard {
                            TipRow(Icons.Rounded.Search, "Instant Prefix Search", "Type a few letters like “eloq” for immediate matches.")
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            TipRow(Icons.Rounded.AutoFixHigh, "Typo Tolerance", "Try “beautifull”, “recieve”, or “definately”.")
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            TipRow(Icons.Rounded.Description, "Definition Search", "Switch to Definitions and search “unexpected fortune”.")
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            TipRow(Icons.Rounded.TextFields, "Partial Word Match", "Switch to Contains and try “graph” or “chron”.")
                        }
                    }
                }
            }
        } else if (response.results.isEmpty() && response.suggestions.isEmpty() && !searching) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "No results for “$trimmed”",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                contentPadding = PaddingValues(bottom = FloatingTabBarBottomPadding)
            ) {
                if (response.suggestions.isNotEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "DID YOU MEAN…",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 4.dp)
                            )
                            LexiconCard {
                                response.suggestions.forEachIndexed { idx, suggestion ->
                                    WordRow(
                                        summary = suggestion,
                                        settings = settings,
                                        onClick = {
                                            if (settings.saveSearchHistory) vocabulary.recordSearch(suggestion.word)
                                            onOpenWord(suggestion.id)
                                        }
                                    )
                                    if (idx < response.suggestions.lastIndex) {
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                    }
                                }
                            }
                        }
                    }
                }

                if (response.results.isNotEmpty()) {
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = if (response.results.size == 1) "1 RESULT" else "${response.results.size} RESULTS",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = String.format(Locale.US, "%.1f ms", response.elapsedMilliseconds),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            LexiconCard {
                                response.results.forEachIndexed { idx, item ->
                                    WordRow(
                                        summary = item,
                                        settings = settings,
                                        showMatchBadge = true,
                                        onClick = {
                                            if (settings.saveSearchHistory) vocabulary.recordSearch(item.word)
                                            onOpenWord(item.id)
                                        }
                                    )
                                    if (idx < response.results.lastIndex) {
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TipRow(icon: ImageVector, title: String, detail: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
            Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}
