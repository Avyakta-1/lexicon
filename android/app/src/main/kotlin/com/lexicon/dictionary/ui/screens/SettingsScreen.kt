package com.lexicon.dictionary.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lexicon.dictionary.data.*
import com.lexicon.dictionary.model.*
import com.lexicon.dictionary.ui.theme.*
import java.text.NumberFormat

@Composable
fun SettingsScreen(
    database: DictionaryDatabase,
    vocabulary: UserVocabularyStore,
    speech: SpeechService,
    settingsStore: AppSettings,
    onOpenLicenses: () -> Unit
) {
    val settings by settingsStore.state.collectAsState()
    val savedWords by vocabulary.savedWords.collectAsState()
    var metadata by remember { mutableStateOf<DatabaseMetadata?>(null) }
    var showExport by remember { mutableStateOf(false) }
    var showClearHistory by remember { mutableStateOf(false) }
    var showResetProgress by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { metadata = database.metadata() }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            Text("Settings", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
        }

        // Appearance
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader("Appearance & Typography")
                LexiconCard {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Theme", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AppAppearance.entries.forEach { item ->
                                FilterChip(
                                    selected = settings.appearance == item,
                                    onClick = { settingsStore.setAppearance(item) },
                                    label = { Text(item.label) }
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    SwitchRow("Serif Headwords", settings.useSerifHeadwords) { settingsStore.setUseSerifHeadwords(it) }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    SwitchRow("Expand Examples by Default", settings.showExamplesExpanded) { settingsStore.setShowExamplesExpanded(it) }
                }
            }
        }

        // Pronunciation
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader("Pronunciation")
                LexiconCard {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Preferred Accent", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            PronunciationAccent.entries.forEach { accent ->
                                FilterChip(
                                    selected = settings.accent == accent,
                                    onClick = { settingsStore.setAccent(accent) },
                                    label = { Text(accent.raw) }
                                )
                            }
                        }
                        Text("Speaking Speed", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            SpeechRatePreset.entries.forEach { preset ->
                                FilterChip(
                                    selected = settings.speechRatePreset == preset,
                                    onClick = { settingsStore.setSpeechRatePreset(preset) },
                                    label = { Text(preset.label) }
                                )
                            }
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { speech.speak("serendipity", settings.accent, settings.speechRatePreset) }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.VolumeUp, null, tint = MaterialTheme.colorScheme.primary)
                        Text("Preview Pronunciation (“serendipity”)", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }

        // Learning & Interaction
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader("Learning & Interaction")
                LexiconCard {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Daily Goal: ${settings.dailyGoal} words", style = MaterialTheme.typography.bodyMedium)
                        Row {
                            IconButton(onClick = { settingsStore.setDailyGoal(settings.dailyGoal - 5) }) {
                                Icon(Icons.Rounded.Remove, "Decrease goal")
                            }
                            IconButton(onClick = { settingsStore.setDailyGoal(settings.dailyGoal + 5) }) {
                                Icon(Icons.Rounded.Add, "Increase goal")
                            }
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    SwitchRow("Haptic Feedback", settings.hapticsEnabled) { settingsStore.setHapticsEnabled(it) }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    SwitchRow("Save Search History", settings.saveSearchHistory) { settingsStore.setSaveSearchHistory(it) }
                }
            }
        }

        // Personal Data
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader("Personal Data")
                LexiconCard {
                    ActionRow("Export Vocabulary", Icons.Rounded.Share, enabled = savedWords.isNotEmpty()) { showExport = true }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    ActionRow("Clear Search & View History", Icons.Rounded.History, destructive = true) { showClearHistory = true }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    ActionRow("Reset Learning Progress", Icons.Rounded.RestartAlt, destructive = true) { showResetProgress = true }
                }
            }
        }

        // Offline Database Stats
        metadata?.let { meta ->
            item {
                val nf = remember { NumberFormat.getIntegerInstance() }
                val mb = String.format("%.1f MB", meta.fileSizeBytes / (1024.0 * 1024.0))
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeader("Offline Dictionary")
                    LexiconCard {
                        StatRow("Headwords", nf.format(meta.wordCount))
                        StatRow("Definitions / Senses", nf.format(meta.senseCount))
                        StatRow("IPA (US / UK)", "${nf.format(meta.ipaUSCount)} / ${nf.format(meta.ipaUKCount)}")
                        StatRow("Etymology Lineages", nf.format(meta.etymologyCount))
                        StatRow("Words with Examples", nf.format(meta.exampleWordCount))
                        StatRow("Local Database Size", mb)
                    }
                }
            }
        }

        // Privacy
        item {
            LexiconCard {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(Icons.Rounded.VerifiedUser, null, tint = MaterialTheme.colorScheme.primary)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("100% On-Device Privacy", fontWeight = FontWeight.SemiBold)
                        Text(
                            "Lexicon does not even request the Android INTERNET permission. There are no ads, no tracking, no analytics SDKs, and no network calls.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // About & Licenses
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SectionHeader("About")
                LexiconCard {
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenLicenses).padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Description, null, tint = MaterialTheme.colorScheme.primary)
                            Text("Data Sources & Licenses")
                        }
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    StatRow("Version", "1.0.0")
                }
            }
        }
    }

    if (showExport) ExportVocabularyDialog(vocabulary = vocabulary, onDismiss = { showExport = false })

    if (showClearHistory) {
        AlertDialog(
            onDismissRequest = { showClearHistory = false },
            title = { Text("Clear History?") },
            text = { Text("This removes your on-device search and recently viewed word history.") },
            confirmButton = {
                TextButton(onClick = {
                    vocabulary.clearSearchHistory()
                    vocabulary.clearViewedHistory()
                    showClearHistory = false
                }) { Text("Clear", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { showClearHistory = false }) { Text("Cancel") } }
        )
    }

    if (showResetProgress) {
        AlertDialog(
            onDismissRequest = { showResetProgress = false },
            title = { Text("Reset Learning Progress?") },
            text = { Text("Your saved words remain, but spaced repetition intervals and streaks will reset.") },
            confirmButton = {
                TextButton(onClick = {
                    vocabulary.resetLearningProgress()
                    showResetProgress = false
                }) { Text("Reset", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { showResetProgress = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun SwitchRow(title: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(title, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun ActionRow(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    enabled: Boolean = true,
    destructive: Boolean = false,
    onClick: () -> Unit
) {
    val color = when {
        !enabled -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
        destructive -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.primary
    }
    Row(
        modifier = Modifier.fillMaxWidth().clickable(enabled = enabled, onClick = onClick).padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, null, tint = color)
        Text(title, color = color, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun StatRow(title: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(title, style = MaterialTheme.typography.bodyMedium)
        Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LicensesScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val sources = remember {
        listOf(
            Triple("Open English WordNet 2026", "CC BY 4.0 / Princeton WordNet License", "oewn-LICENSE.txt"),
            Triple("US English IPA (ipa-dict / cmudict-ipa)", "MIT License", "ipa-dict-LICENSE.txt"),
            Triple("FrequencyWords (en_50k)", "CC BY-SA 4.0 (content) / MIT (code)", "frequency-words-LICENSE.txt"),
            Triple("Etymological WordNet (2013-02-08)", "CC BY-SA 3.0", "etymwn-LICENSE.txt")
        )
    }
    var selectedLicense by remember { mutableStateOf<Pair<String, String>?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Sources & Licenses") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    "Lexicon bundles open, redistributable linguistic datasets directly inside the app so every feature works offline.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            sources.forEach { (title, license, file) ->
                item {
                    LexiconCard {
                        Column(
                            modifier = Modifier.fillMaxWidth().clickable {
                                val text = try {
                                    context.assets.open("licenses/$file").bufferedReader().use { it.readText() }
                                } catch (_: Exception) {
                                    "License file bundled at assets/licenses/$file"
                                }
                                selectedLicense = title to text
                            }.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(license, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            Text("Tap to view license notice", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }

    selectedLicense?.let { (title, text) ->
        AlertDialog(
            onDismissRequest = { selectedLicense = null },
            title = { Text(title) },
            text = {
                LazyColumn(Modifier.heightIn(max = 360.dp)) {
                    item {
                        Text(text, fontFamily = FontFamily.Monospace, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = { TextButton(onClick = { selectedLicense = null }) { Text("Close") } }
        )
    }
}
