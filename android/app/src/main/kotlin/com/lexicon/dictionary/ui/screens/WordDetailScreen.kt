package com.lexicon.dictionary.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lexicon.dictionary.data.*
import com.lexicon.dictionary.model.*
import com.lexicon.dictionary.ui.theme.*
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun WordDetailScreen(
    wordId: Int,
    database: DictionaryDatabase,
    vocabulary: UserVocabularyStore,
    speech: SpeechService,
    settings: SettingsState,
    onBack: () -> Unit,
    onOpenWord: (Int) -> Unit
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    val savedWords by vocabulary.savedWords.collectAsState()
    val collections by vocabulary.collections.collectAsState()

    var entry by remember(wordId) { mutableStateOf<WordEntry?>(null) }
    var loading by remember(wordId) { mutableStateOf(true) }
    var selectedAccent by remember(wordId) { mutableStateOf<PronunciationAccent?>(null) }
    var showMenu by remember { mutableStateOf(false) }
    var showNoteDialog by remember { mutableStateOf(false) }
    var showCollectionsDialog by remember { mutableStateOf(false) }
    var missingWord by remember { mutableStateOf<String?>(null) }

    val activeAccent = selectedAccent ?: settings.accent

    LaunchedEffect(wordId) {
        loading = true
        val loaded = database.entry(wordId)
        entry = loaded
        loading = false
        if (loaded != null) vocabulary.recordView(loaded)
    }

    val isSaved = entry?.let { e -> savedWords.any { it.id == e.id } } ?: false
    val savedRecord = entry?.let { e -> savedWords.firstOrNull { it.id == e.id } }

    val palette = LocalIosPalette.current
    Scaffold(
        containerColor = palette.background,
        topBar = {
            TopAppBar(
                title = {},
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = palette.background,
                    scrolledContainerColor = palette.background
                ),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    entry?.let { e ->
                        IconButton(onClick = { vocabulary.toggleSave(e) }) {
                            Icon(
                                imageVector = if (isSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                contentDescription = if (isSaved) "Remove favourite" else "Save favourite",
                                tint = if (isSaved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Box {
                            IconButton(onClick = { showMenu = true }) {
                                Icon(Icons.Rounded.MoreVert, contentDescription = "More actions")
                            }
                            DropdownMenu(expanded = showMenu, onDismissRequest = { showMenu = false }) {
                                DropdownMenuItem(
                                    text = { Text("Add to Collection…") },
                                    leadingIcon = { Icon(Icons.Rounded.CreateNewFolder, null) },
                                    onClick = { showMenu = false; showCollectionsDialog = true }
                                )
                                DropdownMenuItem(
                                    text = { Text("Edit Personal Note") },
                                    leadingIcon = { Icon(Icons.Rounded.EditNote, null) },
                                    onClick = {
                                        showMenu = false
                                        if (!isSaved) vocabulary.saveWord(e.summary)
                                        showNoteDialog = true
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Copy Word") },
                                    leadingIcon = { Icon(Icons.Rounded.ContentCopy, null) },
                                    onClick = {
                                        showMenu = false
                                        clipboard.setText(AnnotatedString(e.word))
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Share Entry") },
                                    leadingIcon = { Icon(Icons.Rounded.Share, null) },
                                    onClick = {
                                        showMenu = false
                                        val shareText = buildShareText(e, activeAccent)
                                        val intent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_TEXT, shareText)
                                        }
                                        context.startActivity(Intent.createChooser(intent, "Share entry"))
                                    }
                                )
                            }
                        }
                    }
                }
            )
        }
    ) { padding ->
        when {
            loading -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            entry == null -> Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("Entry not found in local dictionary.")
            }
            else -> {
                val e = entry!!
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(padding),
                    contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(22.dp)
                ) {
                    // Header
                    item {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                text = e.word,
                                fontFamily = LexiconColors.headwordFamily(settings.useSerifHeadwords),
                                fontSize = 40.sp,
                                lineHeight = 46.sp,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                AudioButton(e.word, activeAccent, speech, settings)
                                Text(
                                    text = e.preferredIPA(activeAccent) ?: "IPA unavailable",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (e.ipaUS != null || e.ipaUK != null) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    e.ipaUS?.let { ipa ->
                                        AccentChip("US", ipa, activeAccent == PronunciationAccent.US) {
                                            selectedAccent = PronunciationAccent.US
                                        }
                                    }
                                    e.ipaUK?.let { ipa ->
                                        AccentChip("UK", ipa, activeAccent == PronunciationAccent.UK) {
                                            selectedAccent = PronunciationAccent.UK
                                        }
                                    }
                                }
                            }
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }

                    // Personal Note preview
                    savedRecord?.note?.takeIf { it.isNotBlank() }?.let { note ->
                        item {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.09f),
                                modifier = Modifier.fillMaxWidth().clickable { showNoteDialog = true }
                            ) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text(
                                        text = "YOUR NOTE",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(note, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }

                    // Forms
                    if (e.forms.isNotEmpty()) {
                        item {
                            Text(
                                text = "Forms: ${e.forms.joinToString(", ")}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Senses grouped by POS
                    e.groupedSenses.forEach { group ->
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    PosBadge(group.pos)
                                    Text(
                                        text = if (group.senses.size == 1) "1 sense" else "${group.senses.size} senses",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                LexiconCard {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(16.dp)
                                    ) {
                                        group.senses.forEachIndexed { idx, sense ->
                                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                                Text(
                                                    text = "${idx + 1}.",
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    Text(
                                                        text = sense.definition,
                                                        style = MaterialTheme.typography.bodyLarge,
                                                        color = MaterialTheme.colorScheme.onSurface
                                                    )
                                                    if (settings.showExamplesExpanded && sense.examples.isNotEmpty()) {
                                                        Column(
                                                            modifier = Modifier
                                                                .padding(start = 2.dp)
                                                                .height(IntrinsicSize.Min)
                                                        ) {
                                                            Row(Modifier.fillMaxWidth()) {
                                                                Box(
                                                                    modifier = Modifier
                                                                        .width(2.dp)
                                                                        .fillMaxHeight()
                                                                        .background(LexiconColors.posColor(group.pos).copy(alpha = 0.45f))
                                                                )
                                                                Spacer(Modifier.width(10.dp))
                                                                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                                    sense.examples.take(3).forEach { ex ->
                                                                        Text(
                                                                            text = "“$ex”",
                                                                            style = MaterialTheme.typography.bodyMedium,
                                                                            fontStyle = FontStyle.Italic,
                                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                                        )
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                    if (sense.synonyms.isNotEmpty()) {
                                                        Text(
                                                            text = "SYN  ${sense.synonyms.take(6).joinToString(", ")}",
                                                            style = MaterialTheme.typography.bodySmall,
                                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Synonyms & Antonyms
                    if (e.allSynonyms.isNotEmpty()) {
                        item {
                            LinkedChipSection("Synonyms", e.allSynonyms.take(20)) { term ->
                                scope.launch {
                                    database.entry(term)?.let { onOpenWord(it.id) } ?: run { missingWord = term }
                                }
                            }
                        }
                    }
                    if (e.allAntonyms.isNotEmpty()) {
                        item {
                            LinkedChipSection("Antonyms", e.allAntonyms.take(20)) { term ->
                                scope.launch {
                                    database.entry(term)?.let { onOpenWord(it.id) } ?: run { missingWord = term }
                                }
                            }
                        }
                    }

                    // Related Words
                    if (e.allRelated.isNotEmpty()) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                SectionHeader("Related Words")
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    e.allRelated.take(18).forEach { rel ->
                                        Surface(
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                                            modifier = Modifier
                                                .clip(CircleShape)
                                                .clickable {
                                                    scope.launch {
                                                        database.entry(rel.word)?.let { onOpenWord(it.id) }
                                                            ?: run { missingWord = rel.word }
                                                    }
                                                }
                                        ) {
                                            Column(Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                                                Text(
                                                    text = rel.word,
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    fontWeight = FontWeight.Medium,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                Text(
                                                    text = rel.relation,
                                                    fontSize = 10.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Etymology
                    if (e.etymologies.isNotEmpty()) {
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                SectionHeader("Etymology & Origin")
                                LexiconCard {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        e.etymologies.forEach { origin ->
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Text("←", color = LexiconColors.Gold, fontWeight = FontWeight.Bold)
                                                Text(origin.formattedLineage, style = MaterialTheme.typography.bodyMedium)
                                            }
                                        }
                                        Text(
                                            text = "Source: Etymological WordNet (CC BY-SA 3.0)",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Note Editor Dialog
                if (showNoteDialog) {
                    var noteText by remember { mutableStateOf(savedRecord?.note.orEmpty()) }
                    AlertDialog(
                        onDismissRequest = { showNoteDialog = false },
                        title = { Text("Personal Note") },
                        text = {
                            OutlinedTextField(
                                value = noteText,
                                onValueChange = { noteText = it },
                                label = { Text("Note for “${e.word}”") },
                                minLines = 3,
                                modifier = Modifier.fillMaxWidth()
                            )
                        },
                        confirmButton = {
                            TextButton(onClick = {
                                vocabulary.updateNote(e.id, noteText)
                                showNoteDialog = false
                            }) { Text("Save") }
                        },
                        dismissButton = {
                            TextButton(onClick = { showNoteDialog = false }) { Text("Cancel") }
                        }
                    )
                }

                // Collections Dialog
                if (showCollectionsDialog) {
                    AlertDialog(
                        onDismissRequest = { showCollectionsDialog = false },
                        title = { Text("Collections") },
                        text = {
                            if (collections.isEmpty()) {
                                Text("No collections yet. Create one in the Favourites tab.")
                            } else {
                                Column {
                                    collections.forEach { col ->
                                        val checked = savedRecord?.collectionIDs?.contains(col.id) == true
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable { vocabulary.setMembership(e.summary, col.id, !checked) }
                                                .padding(vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Checkbox(
                                                checked = checked,
                                                onCheckedChange = { vocabulary.setMembership(e.summary, col.id, it) }
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(col.name, style = MaterialTheme.typography.bodyLarge)
                                        }
                                    }
                                }
                            }
                        },
                        confirmButton = {
                            TextButton(onClick = { showCollectionsDialog = false }) { Text("Done") }
                        }
                    )
                }
            }
        }
    }

    missingWord?.let { term ->
        AlertDialog(
            onDismissRequest = { missingWord = null },
            title = { Text("Not in Dictionary") },
            text = { Text("“$term” does not have a standalone entry in this dictionary.") },
            confirmButton = { TextButton(onClick = { missingWord = null }) { Text("OK") } }
        )
    }
}

@Composable
private fun AccentChip(code: String, ipa: String, active: Boolean, onClick: () -> Unit) {
    Surface(
        shape = CircleShape,
        color = if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
        else MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.clip(CircleShape).clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                code,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                ipa,
                style = MaterialTheme.typography.bodySmall,
                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LinkedChipSection(title: String, words: List<String>, onTap: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        SectionHeader(title)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            words.forEach { term ->
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.clip(CircleShape).clickable { onTap(term) }
                ) {
                    Text(
                        text = term,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

private fun buildShareText(entry: WordEntry, accent: PronunciationAccent): String = buildString {
    append(entry.word)
    entry.preferredIPA(accent)?.let { append(" $it") }
    entry.groupedSenses.forEach { group ->
        append("\n\n${group.pos.displayName}")
        group.senses.take(3).forEachIndexed { idx, s ->
            append("\n${idx + 1}. ${s.definition}")
        }
    }
    append("\n\n— Shared from Lexicon (Offline Dictionary)")
}
