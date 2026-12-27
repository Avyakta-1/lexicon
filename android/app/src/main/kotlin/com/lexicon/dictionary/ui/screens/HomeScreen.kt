package com.lexicon.dictionary.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lexicon.dictionary.data.*
import com.lexicon.dictionary.model.ExploreTopic
import com.lexicon.dictionary.model.WordEntry
import com.lexicon.dictionary.model.WordSummary
import com.lexicon.dictionary.ui.theme.*
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun topicIcon(id: String): ImageVector = when (id) {
    "cognition" -> Icons.Rounded.Psychology
    "emotion" -> Icons.Rounded.Favorite
    "communication" -> Icons.Rounded.Forum
    "nature" -> Icons.Rounded.Eco
    "arts" -> Icons.Rounded.Palette
    "time" -> Icons.Rounded.Schedule
    else -> Icons.Rounded.Explore
}

@Composable
fun HomeScreen(
    database: DictionaryDatabase,
    vocabulary: UserVocabularyStore,
    speech: SpeechService,
    settings: SettingsState,
    onOpenWord: (Int) -> Unit,
    onOpenTopic: (ExploreTopic) -> Unit,
    onJumpToSearch: () -> Unit,
    onJumpToLearn: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val savedWords by vocabulary.savedWords.collectAsState()
    val viewedHistory by vocabulary.viewedHistory.collectAsState()
    val reviewedToday by vocabulary.reviewedToday.collectAsState()
    val streak by vocabulary.currentStreak.collectAsState()
    val progressMap by vocabulary.progressByWordId.collectAsState()

    var wordOfTheDay by remember { mutableStateOf<WordEntry?>(null) }
    var discoverWords by remember { mutableStateOf<List<WordSummary>>(emptyList()) }

    LaunchedEffect(Unit) {
        wordOfTheDay = database.wordOfTheDay()
        discoverWords = database.exploreWords(limit = 6)
    }

    val stats = remember(savedWords, reviewedToday, streak, progressMap, settings.dailyGoal) {
        vocabulary.stats(settings.dailyGoal)
    }
    val dateHeader = remember {
        SimpleDateFormat("EEEE, MMM d", Locale.getDefault()).format(Date()).uppercase()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = FloatingTabBarBottomPadding),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        // iOS 26 Navigation Header: floating glass Offline badge row + Large Title
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    OfflineBadge()
                }
                Text(
                    text = "Lexicon",
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                    color = LocalIosPalette.current.label
                )
            }
        }

        // Prominent Search Trigger
        item {
            val palette = LocalIosPalette.current
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = palette.card,
                border = BorderStroke(0.6.dp, palette.separator),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onJumpToSearch)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 13.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                        tint = palette.secondaryLabel
                    )
                    Text(
                        text = "Search 128,000+ English words",
                        style = MaterialTheme.typography.bodyLarge,
                        color = palette.secondaryLabel
                    )
                }
            }
        }

        // Word of the Day
        wordOfTheDay?.let { wotd ->
            item {
                val featured = wotd.senses.firstOrNull { it.examples.isNotEmpty() } ?: wotd.senses.firstOrNull()
                val isSaved = savedWords.any { it.id == wotd.id }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader("Word of the Day")
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, LexiconColors.Gold.copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenWord(wotd.id) }
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = dateHeader,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 0.8.sp,
                                    color = LexiconColors.Gold
                                )
                                AudioButton(wotd.word, settings.accent, speech, settings, compact = true)
                            }
                            Text(
                                text = wotd.word,
                                fontFamily = LexiconColors.headwordFamily(settings.useSerifHeadwords),
                                fontSize = 36.sp,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                featured?.let { PosBadge(it.pos, compact = true) }
                                wotd.preferredIPA(settings.accent)?.let { ipa ->
                                    Text(
                                        text = ipa,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            featured?.let { sense ->
                                Text(
                                    text = sense.definition,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                                sense.examples.firstOrNull()?.let { ex ->
                                    Text(
                                        text = "“$ex”",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontStyle = FontStyle.Italic,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = "Read full entry",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                                IconButton(onClick = { vocabulary.toggleSave(wotd) }) {
                                    Icon(
                                        imageVector = if (isSaved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                                        contentDescription = if (isSaved) "Remove favourite" else "Save favourite",
                                        tint = if (isSaved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Continue Learning
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader("Continue Learning", actionTitle = "Open", onAction = onJumpToLearn)
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onJumpToLearn)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(58.dp)) {
                            CircularProgressIndicator(
                                progress = { stats.dailyProgress },
                                modifier = Modifier.fillMaxSize(),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                strokeWidth = 5.dp
                            )
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "${stats.totalReviewedToday}",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "/${stats.dailyGoal}",
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = if (stats.dueCount > 0) "${stats.dueCount} words due for review"
                                else "Practice vocabulary offline",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = if (stats.currentStreak > 0)
                                    "${stats.currentStreak}-day streak · ${stats.masteredCount} mastered"
                                else "Flashcards, active recall & quizzes",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Recently Viewed
        if (viewedHistory.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader("Recently Viewed")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(viewedHistory.take(12), key = { it.id }) { item ->
                            val wid = item.wordID ?: return@items
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface,
                                modifier = Modifier.clickable { onOpenWord(wid) }
                            ) {
                                Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                                    Text(
                                        text = item.query,
                                        fontFamily = LexiconColors.headwordFamily(settings.useSerifHeadwords),
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1
                                    )
                                    item.primaryPOS?.let { pos ->
                                        Text(
                                            text = pos.shortLabel,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = LexiconColors.posColor(pos)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Explore Vocabulary Topics (2-column vertical cards — zero truncation)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionHeader(
                    title = "Explore Vocabulary",
                    actionTitle = "Random Word",
                    onAction = {
                        scope.launch {
                            database.randomWord()?.let { onOpenWord(it.id) }
                        }
                    }
                )
                val rows = ExploreTopic.curated.chunked(2)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    for (pair in rows) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            for (topic in pair) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { onOpenTopic(topic) }
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = topicIcon(topic.id),
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = topic.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = topic.subtitle,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 2
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Discover New Words
        if (discoverWords.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionHeader(
                        title = "Discover New Words",
                        actionTitle = "Refresh",
                        onAction = {
                            scope.launch { discoverWords = database.exploreWords(limit = 6) }
                        }
                    )
                    LexiconCard {
                        discoverWords.forEachIndexed { idx, word ->
                            WordRow(
                                summary = word,
                                settings = settings,
                                onClick = { onOpenWord(word.id) }
                            )
                            if (idx < discoverWords.lastIndex) {
                                HorizontalDivider(
                                    modifier = Modifier.padding(start = 16.dp),
                                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopicExploreScreen(
    topic: ExploreTopic,
    database: DictionaryDatabase,
    settings: SettingsState,
    onBack: () -> Unit,
    onOpenWord: (Int) -> Unit
) {
    val scope = rememberCoroutineScope()
    var words by remember(topic.id) { mutableStateOf<List<WordSummary>>(emptyList()) }

    LaunchedEffect(topic.id) {
        words = database.exploreWords(topic, limit = 30)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(topic.title) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { scope.launch { words = database.exploreWords(topic, limit = 30) } }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Shuffle words")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp)
        ) {
            item {
                LexiconCard {
                    words.forEachIndexed { idx, word ->
                        WordRow(summary = word, settings = settings, onClick = { onOpenWord(word.id) })
                        if (idx < words.lastIndex) {
                            HorizontalDivider(
                                modifier = Modifier.padding(start = 16.dp),
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                            )
                        }
                    }
                }
            }
        }
    }
}
