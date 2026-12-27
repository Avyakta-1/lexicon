package com.lexicon.dictionary.ui.screens

import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lexicon.dictionary.data.SettingsState
import com.lexicon.dictionary.data.UserVocabularyStore
import com.lexicon.dictionary.model.SavedWord
import com.lexicon.dictionary.model.VocabularyExportFormat
import com.lexicon.dictionary.ui.theme.*

private enum class FavSegment(val label: String) { SAVED("Saved"), COLLECTIONS("Collections"), HISTORY("History") }

@Composable
fun FavouritesScreen(
    vocabulary: UserVocabularyStore,
    settings: SettingsState,
    onOpenWord: (Int) -> Unit,
    onOpenCollection: (String) -> Unit
) {
    val savedWords by vocabulary.savedWords.collectAsState()
    val collections by vocabulary.collections.collectAsState()
    val viewedHistory by vocabulary.viewedHistory.collectAsState()
    val searchHistory by vocabulary.searchHistory.collectAsState()

    var segment by remember { mutableStateOf(FavSegment.SAVED) }
    var filter by remember { mutableStateOf("") }
    var showCreateDialog by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var noteTarget by remember { mutableStateOf<SavedWord?>(null) }

    val filtered = remember(savedWords, filter) {
        val q = filter.trim().lowercase()
        if (q.isEmpty()) savedWords
        else savedWords.filter {
            it.word.lowercase().contains(q) ||
                it.primaryDefinition.lowercase().contains(q) ||
                it.note.lowercase().contains(q)
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().padding(start = 16.dp, end = 16.dp, top = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Favourites", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
            Row {
                if (segment == FavSegment.COLLECTIONS) {
                    IconButton(onClick = { showCreateDialog = true }) {
                        Icon(Icons.Rounded.Add, contentDescription = "New collection")
                    }
                }
                if (savedWords.isNotEmpty()) {
                    IconButton(onClick = { showExportDialog = true }) {
                        Icon(Icons.Rounded.Share, contentDescription = "Export vocabulary")
                    }
                }
            }
        }

        IosSegmentedControl(
            items = FavSegment.entries,
            selected = segment,
            label = { it.label },
            onSelect = { segment = it }
        )

        when (segment) {
            FavSegment.SAVED -> {
                if (savedWords.isNotEmpty()) {
                    OutlinedTextField(
                        value = filter,
                        onValueChange = { filter = it },
                        placeholder = { Text("Filter saved words…") },
                        leadingIcon = { Icon(Icons.Rounded.Search, null) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (savedWords.isEmpty()) {
                    EmptyMessage(Icons.Rounded.BookmarkBorder, "No Saved Words", "Tap the bookmark icon on any entry to build your offline vocabulary.")
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = FloatingTabBarBottomPadding)
                    ) {
                        item {
                            LexiconCard {
                                filtered.forEachIndexed { idx, saved ->
                                    Column {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(Modifier.weight(1f)) {
                                                WordRow(saved.summary, settings, onClick = { onOpenWord(saved.id) })
                                            }
                                            IconButton(onClick = { noteTarget = saved }) {
                                                Icon(Icons.Rounded.EditNote, contentDescription = "Edit note")
                                            }
                                            IconButton(onClick = { vocabulary.removeSavedWord(saved.id) }) {
                                                Icon(
                                                    Icons.Rounded.DeleteOutline,
                                                    contentDescription = "Remove",
                                                    tint = MaterialTheme.colorScheme.error
                                                )
                                            }
                                        }
                                        if (saved.note.isNotBlank()) {
                                            Text(
                                                text = "Note: ${saved.note}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.primary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 10.dp)
                                            )
                                        }
                                    }
                                    if (idx < filtered.lastIndex) {
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
            FavSegment.COLLECTIONS -> {
                if (collections.isEmpty()) {
                    EmptyMessage(Icons.Rounded.FolderOpen, "No Collections", "Organise vocabulary by topic, book, or exam.") {
                        Button(onClick = { showCreateDialog = true }) { Text("New Collection") }
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(bottom = FloatingTabBarBottomPadding)
                    ) {
                        item {
                            LexiconCard {
                                collections.forEachIndexed { idx, col ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { onOpenCollection(col.id) }
                                            .padding(horizontal = 16.dp, vertical = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Icon(Icons.Rounded.Folder, null, tint = MaterialTheme.colorScheme.primary)
                                        Column(Modifier.weight(1f)) {
                                            Text(col.name, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                                            Text(
                                                "${col.wordCount} ${if (col.wordCount == 1) "word" else "words"}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(onClick = { vocabulary.deleteCollection(col.id) }) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                                        }
                                    }
                                    if (idx < collections.lastIndex) {
                                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                    }
                                }
                            }
                        }
                    }
                }
            }
            FavSegment.HISTORY -> {
                if (viewedHistory.isEmpty() && searchHistory.isEmpty()) {
                    EmptyMessage(Icons.Rounded.History, "No History Yet", "Looked-up words and searches stay strictly on-device.")
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(18.dp),
                        contentPadding = PaddingValues(bottom = FloatingTabBarBottomPadding)
                    ) {
                        if (viewedHistory.isNotEmpty()) {
                            item {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    SectionHeader("Viewed Words", actionTitle = "Clear") { vocabulary.clearViewedHistory() }
                                    LexiconCard {
                                        viewedHistory.forEachIndexed { idx, item ->
                                            val wid = item.wordID ?: return@forEachIndexed
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable { onOpenWord(wid) }
                                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Text(
                                                    item.query,
                                                    fontFamily = LexiconColors.headwordFamily(settings.useSerifHeadwords),
                                                    fontWeight = FontWeight.Medium
                                                )
                                                item.primaryPOS?.let { PosBadge(it, compact = true) }
                                            }
                                            if (idx < viewedHistory.lastIndex) {
                                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        if (searchHistory.isNotEmpty()) {
                            item {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    SectionHeader("Search Queries", actionTitle = "Clear") { vocabulary.clearSearchHistory() }
                                    LexiconCard {
                                        searchHistory.forEachIndexed { idx, item ->
                                            Row(
                                                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                                            ) {
                                                Icon(Icons.Rounded.Search, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                                Text(item.query)
                                            }
                                            if (idx < searchHistory.lastIndex) {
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
    }

    if (showCreateDialog) {
        var name by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("New Collection") },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    placeholder = { Text("e.g., Literature, Exam Prep") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    enabled = name.isNotBlank(),
                    onClick = { vocabulary.createCollection(name); showCreateDialog = false }
                ) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") }
            }
        )
    }

    noteTarget?.let { target ->
        var text by remember(target.id) { mutableStateOf(target.note) }
        AlertDialog(
            onDismissRequest = { noteTarget = null },
            title = { Text("Note for “${target.word}”") },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = { vocabulary.updateNote(target.id, text); noteTarget = null }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { noteTarget = null }) { Text("Cancel") }
            }
        )
    }

    if (showExportDialog) {
        ExportVocabularyDialog(vocabulary = vocabulary, onDismiss = { showExportDialog = false })
    }
}

@Composable
fun ExportVocabularyDialog(vocabulary: UserVocabularyStore, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val savedWords by vocabulary.savedWords.collectAsState()
    var format by remember { mutableStateOf(VocabularyExportFormat.CSV) }
    val content = remember(format, savedWords) { vocabulary.exportVocabulary(format) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Export Vocabulary") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                IosSegmentedControl(
                    items = VocabularyExportFormat.entries,
                    selected = format,
                    label = { it.label },
                    onSelect = { format = it }
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth().heightIn(max = 180.dp)
                ) {
                    Text(
                        text = content.take(900),
                        fontFamily = FontFamily.Monospace,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_SUBJECT, "Lexicon Vocabulary (${format.label})")
                    putExtra(Intent.EXTRA_TEXT, content)
                }
                context.startActivity(Intent.createChooser(intent, "Export ${format.label}"))
            }) { Text("Share") }
        },
        dismissButton = {
            Row {
                TextButton(onClick = { clipboard.setText(AnnotatedString(content)) }) { Text("Copy") }
                TextButton(onClick = onDismiss) { Text("Close") }
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CollectionDetailScreen(
    collectionId: String,
    vocabulary: UserVocabularyStore,
    settings: SettingsState,
    onBack: () -> Unit,
    onOpenWord: (Int) -> Unit
) {
    val collections by vocabulary.collections.collectAsState()
    val savedWords by vocabulary.savedWords.collectAsState()
    val collection = collections.firstOrNull { it.id == collectionId }
    val members = savedWords.filter { it.collectionIDs.contains(collectionId) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(collection?.name ?: "Collection") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        if (members.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("Add words from any entry's ⋯ menu.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        } else {
            LazyColumn(modifier = Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(16.dp)) {
                item {
                    LexiconCard {
                        members.forEachIndexed { idx, saved ->
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.weight(1f)) {
                                    WordRow(saved.summary, settings, onClick = { onOpenWord(saved.id) })
                                }
                                IconButton(onClick = { vocabulary.setMembership(saved.summary, collectionId, false) }) {
                                    Icon(Icons.Rounded.RemoveCircleOutline, contentDescription = "Remove from collection")
                                }
                            }
                            if (idx < members.lastIndex) {
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyMessage(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    subtitle: String,
    action: (@Composable () -> Unit)? = null
) {
    Column(
        modifier = Modifier.fillMaxSize().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(icon, null, modifier = Modifier.size(48.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(12.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(6.dp))
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (action != null) {
            Spacer(Modifier.height(16.dp))
            action()
        }
    }
}
