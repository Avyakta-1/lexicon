package com.lexicon.dictionary.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lexicon.dictionary.data.*
import com.lexicon.dictionary.model.*
import com.lexicon.dictionary.ui.theme.*
import kotlinx.coroutines.launch

private fun modeIcon(mode: StudyMode): ImageVector = when (mode) {
    StudyMode.FLASHCARDS -> Icons.Rounded.Style
    StudyMode.ACTIVE_RECALL -> Icons.Rounded.Keyboard
    StudyMode.WORD_TO_MEANING -> Icons.Rounded.Subject
    StudyMode.MEANING_TO_WORD -> Icons.Rounded.TextFields
}

@Composable
fun LearnScreen(
    database: DictionaryDatabase,
    vocabulary: UserVocabularyStore,
    speech: SpeechService,
    settings: SettingsState
) {
    val scope = rememberCoroutineScope()
    val savedWords by vocabulary.savedWords.collectAsState()
    val reviewedToday by vocabulary.reviewedToday.collectAsState()
    val streak by vocabulary.currentStreak.collectAsState()
    val progressMap by vocabulary.progressByWordId.collectAsState()

    var activeMode by remember { mutableStateOf<StudyMode?>(null) }
    var sessionWords by remember { mutableStateOf<List<WordSummary>>(emptyList()) }
    var preparing by remember { mutableStateOf(false) }

    val stats = remember(savedWords, reviewedToday, streak, progressMap, settings.dailyGoal) {
        vocabulary.stats(settings.dailyGoal)
    }

    activeMode?.let { mode ->
        BackHandler { activeMode = null }
        when (mode) {
            StudyMode.FLASHCARDS -> FlashcardSessionScreen(
                words = sessionWords,
                database = database,
                vocabulary = vocabulary,
                speech = speech,
                settings = settings,
                onClose = { activeMode = null }
            )
            StudyMode.ACTIVE_RECALL -> ActiveRecallSessionScreen(
                words = sessionWords,
                database = database,
                vocabulary = vocabulary,
                speech = speech,
                settings = settings,
                onClose = { activeMode = null }
            )
            StudyMode.WORD_TO_MEANING, StudyMode.MEANING_TO_WORD -> QuizSessionScreen(
                words = sessionWords,
                mode = mode,
                database = database,
                vocabulary = vocabulary,
                settings = settings,
                onClose = { activeMode = null }
            )
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = FloatingTabBarBottomPadding),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            Text("Learn", style = MaterialTheme.typography.headlineLarge, fontWeight = FontWeight.Bold)
        }

        // Daily Goal & Stats Card
        item {
            LexiconCard {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(82.dp)) {
                            CircularProgressIndicator(
                                progress = { stats.dailyProgress },
                                modifier = Modifier.fillMaxSize(),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                                strokeWidth = 7.dp
                            )
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("${stats.totalReviewedToday}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Text("of ${stats.dailyGoal}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = if (stats.totalReviewedToday >= stats.dailyGoal) "Daily goal reached" else "Daily review goal",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Everything runs offline and stays private on your device.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        StatMetric("${stats.dueCount}", "Due")
                        StatMetric("${stats.masteredCount}", "Mastered")
                        StatMetric("${stats.currentStreak}", "Day Streak")
                        StatMetric("${savedWords.size}", "Saved")
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionHeader("Practice Modes")
                StudyMode.entries.forEach { mode ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !preparing) {
                                preparing = true
                                scope.launch {
                                    sessionWords = if (savedWords.size >= 4) {
                                        savedWords.sortedBy { progressMap[it.id]?.nextReviewMillis ?: 0L }
                                            .take(10)
                                            .map { it.summary }
                                    } else {
                                        val pool = savedWords.map { it.summary }.toMutableList()
                                        val needed = (8 - pool.size).coerceAtLeast(0)
                                        if (needed > 0) {
                                            val ids = pool.mapTo(HashSet()) { it.id }
                                            pool.addAll(database.exploreWords(limit = needed).filterNot { ids.contains(it.id) })
                                        }
                                        pool
                                    }
                                    preparing = false
                                    activeMode = mode
                                }
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.11f),
                                modifier = Modifier.size(42.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(modeIcon(mode), null, tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                            Column(Modifier.weight(1f)) {
                                Text(mode.title, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Medium)
                                Text(mode.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = if (savedWords.size >= 4)
                    "Sessions prioritise your ${savedWords.size} saved words due for spaced repetition."
                else
                    "Save words to study your own deck. Until then, sessions pull curated words directly from the offline dictionary.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun StatMetric(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FlashcardSessionScreen(
    words: List<WordSummary>,
    database: DictionaryDatabase,
    vocabulary: UserVocabularyStore,
    speech: SpeechService,
    settings: SettingsState,
    onClose: () -> Unit
) {
    val queue = remember { mutableStateListOf<WordSummary>().apply { addAll(words) } }
    val progressMap by vocabulary.progressByWordId.collectAsState()
    var idx by remember { mutableIntStateOf(0) }
    var revealed by remember { mutableStateOf(false) }
    var completed by remember { mutableIntStateOf(0) }
    var example by remember { mutableStateOf<String?>(null) }

    val current = queue.getOrNull(idx)
    LaunchedEffect(current?.id) {
        example = null
        current?.let { example = database.entry(it.id)?.senses?.firstOrNull()?.examples?.firstOrNull() }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Flashcards") },
                navigationIcon = { IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, "Close") } },
                actions = {
                    if (current != null) Text("${idx + 1}/${queue.size}", modifier = Modifier.padding(end = 16.dp))
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(20.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            if (current != null) {
                LinearProgressIndicator(
                    progress = { idx.toFloat() / queue.size.coerceAtLeast(1) },
                    modifier = Modifier.fillMaxWidth()
                )
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(0.75.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 320.dp)
                        .clickable { revealed = !revealed }
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            PosBadge(current.primaryPOS, compact = true)
                            AudioButton(current.word, settings.accent, speech, settings, compact = true)
                        }
                        Spacer(Modifier.height(20.dp))
                        Text(
                            current.word,
                            fontFamily = LexiconColors.headwordFamily(settings.useSerifHeadwords),
                            fontSize = 36.sp,
                            textAlign = TextAlign.Center
                        )
                        current.preferredIPA(settings.accent)?.let {
                            Text(it, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (revealed) {
                            HorizontalDivider(Modifier.padding(vertical = 8.dp))
                            Text(current.primaryDefinition, style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
                            example?.let {
                                Text("“$it”", style = MaterialTheme.typography.bodyMedium, fontStyle = FontStyle.Italic, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                            }
                        } else {
                            Spacer(Modifier.height(12.dp))
                            Text("Tap to reveal definition", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                if (!revealed) {
                    Button(onClick = { revealed = true }, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                        Text("Show Answer")
                    }
                } else {
                    val prog = progressMap[current.id] ?: FlashcardProgress.initial(current.id)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ReviewRating.entries.forEach { rating ->
                            val tint = when (rating) {
                                ReviewRating.AGAIN -> Color(0xFFDC2626)
                                ReviewRating.HARD -> Color(0xFFD97706)
                                ReviewRating.GOOD -> MaterialTheme.colorScheme.primary
                                ReviewRating.EASY -> Color(0xFF16A34A)
                            }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = tint.copy(alpha = 0.14f),
                                modifier = Modifier.weight(1f).clickable {
                                    vocabulary.recordReview(current.id, rating)
                                    completed++
                                    if (rating == ReviewRating.AGAIN) queue.add(current)
                                    revealed = false
                                    idx++
                                }
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(rating.title, color = tint, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        LearningEngine.intervalPreview(rating, prog),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                SessionComplete("Session Complete", "You reviewed $completed cards offline. SM-2 schedules are saved locally.", onClose)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ActiveRecallSessionScreen(
    words: List<WordSummary>,
    database: DictionaryDatabase,
    vocabulary: UserVocabularyStore,
    speech: SpeechService,
    settings: SettingsState,
    onClose: () -> Unit
) {
    var idx by remember { mutableIntStateOf(0) }
    var typed by remember { mutableStateOf("") }
    var hintLevel by remember { mutableIntStateOf(0) }
    var state by remember { mutableStateOf<String?>(null) } // null, correct, wrong, revealed
    var correctCount by remember { mutableIntStateOf(0) }
    var maskedExample by remember { mutableStateOf<String?>(null) }

    val current = words.getOrNull(idx)
    LaunchedEffect(current?.id) {
        maskedExample = null
        current?.let { w ->
            val full = database.entry(w.id)
            val ex = full?.senses?.firstOrNull()?.examples?.firstOrNull()
            if (ex != null) maskedExample = LearningEngine.maskWordInExample(w.word, ex)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Active Recall") },
                navigationIcon = { IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, "Close") } },
                actions = {
                    if (current != null) Text("${idx + 1}/${words.size}", modifier = Modifier.padding(end = 16.dp))
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (current != null) {
                LinearProgressIndicator(
                    progress = { idx.toFloat() / words.size.coerceAtLeast(1) },
                    modifier = Modifier.fillMaxWidth()
                )
                LexiconCard {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            PosBadge(current.primaryPOS)
                            if (hintLevel > 0) {
                                val reveal = if (hintLevel == 1) 1 else (current.word.length / 2).coerceIn(1, 3)
                                val hint = current.word.mapIndexed { i, c ->
                                    if (i < reveal || c == ' ' || c == '-') c.toString() else "_"
                                }.joinToString(" ")
                                Text(hint, fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold, color = LexiconColors.Gold)
                            }
                        }
                        Text(current.primaryDefinition, style = MaterialTheme.typography.titleMedium)
                        maskedExample?.let {
                            Text("“$it”", style = MaterialTheme.typography.bodyMedium, fontStyle = FontStyle.Italic, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                OutlinedTextField(
                    value = typed,
                    onValueChange = { typed = it },
                    placeholder = { Text("Type the word…") },
                    singleLine = true,
                    enabled = state == null,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
                if (state == null) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        TextButton(onClick = { hintLevel = (hintLevel + 1).coerceAtMost(2) }, enabled = hintLevel < 2) {
                            Text(if (hintLevel == 0) "Show Hint" else if (hintLevel == 1) "More Hint" else "Hint Shown")
                        }
                        TextButton(onClick = {
                            state = "revealed"
                            vocabulary.recordReview(current.id, ReviewRating.AGAIN)
                        }) { Text("Reveal Answer") }
                    }
                } else {
                    val ok = state == "correct"
                    val tint = if (ok) Color(0xFF16A34A) else Color(0xFFD97706)
                    Surface(shape = RoundedCornerShape(14.dp), color = tint.copy(alpha = 0.12f), modifier = Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    when (state) {
                                        "correct" -> "Exact match"
                                        "revealed" -> "Answer revealed"
                                        else -> "Not quite"
                                    },
                                    fontWeight = FontWeight.SemiBold,
                                    color = tint
                                )
                                Text(current.word, fontFamily = LexiconColors.headwordFamily(settings.useSerifHeadwords), fontSize = 20.sp)
                                current.preferredIPA(settings.accent)?.let {
                                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            AudioButton(current.word, settings.accent, speech, settings, compact = true)
                        }
                    }
                }
                Spacer(Modifier.weight(1f))
                if (state == null) {
                    Button(
                        enabled = typed.isNotBlank(),
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        onClick = {
                            if (typed.trim().equals(current.word, ignoreCase = true)) {
                                state = "correct"
                                correctCount++
                                vocabulary.recordReview(current.id, if (hintLevel == 0) ReviewRating.GOOD else ReviewRating.HARD)
                            } else {
                                state = "wrong"
                                vocabulary.recordReview(current.id, ReviewRating.AGAIN)
                            }
                        }
                    ) { Text("Check Answer") }
                } else {
                    Button(
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        onClick = {
                            typed = ""
                            hintLevel = 0
                            state = null
                            idx++
                        }
                    ) { Text(if (idx == words.lastIndex) "Finish Session" else "Next Word") }
                }
            } else {
                SessionComplete("Recalled $correctCount / ${words.size}", "Your spaced repetition schedule has been updated locally.", onClose)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuizSessionScreen(
    words: List<WordSummary>,
    mode: StudyMode,
    database: DictionaryDatabase,
    vocabulary: UserVocabularyStore,
    settings: SettingsState,
    onClose: () -> Unit
) {
    var questions by remember { mutableStateOf<List<QuizQuestion>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var idx by remember { mutableIntStateOf(0) }
    var pickedId by remember { mutableStateOf<Int?>(null) }
    var score by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        questions = LearningEngine.buildQuiz(words, mode, database)
        loading = false
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(mode.title) },
                navigationIcon = { IconButton(onClick = onClose) { Icon(Icons.Rounded.Close, "Close") } },
                actions = {
                    if (!loading && idx < questions.size) Text("${idx + 1}/${questions.size}", modifier = Modifier.padding(end = 16.dp))
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            when {
                loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                idx >= questions.size -> SessionComplete("Score: $score / ${questions.size}", "Progress updated locally in your spaced repetition deck.", onClose)
                else -> {
                    val q = questions[idx]
                    LinearProgressIndicator(progress = { idx.toFloat() / questions.size }, modifier = Modifier.fillMaxWidth())
                    LexiconCard {
                        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = if (q.kind == QuizQuestionKind.WORD_TO_MEANING) "CHOOSE THE BEST DEFINITION" else "CHOOSE THE MATCHING WORD",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = q.promptTitle,
                                fontFamily = if (q.kind == QuizQuestionKind.WORD_TO_MEANING) LexiconColors.headwordFamily(settings.useSerifHeadwords) else FontFamily.Default,
                                fontSize = if (q.kind == QuizQuestionKind.WORD_TO_MEANING) 32.sp else 18.sp
                            )
                            q.promptDetail?.let {
                                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    q.options.forEach { opt ->
                        val answered = pickedId != null
                        val isPicked = pickedId == opt.id
                        val border = when {
                            !answered -> MaterialTheme.colorScheme.outlineVariant
                            opt.isCorrect -> Color(0xFF16A34A)
                            isPicked -> Color(0xFFDC2626)
                            else -> MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                        }
                        val fill = when {
                            !answered -> MaterialTheme.colorScheme.surface
                            opt.isCorrect -> Color(0xFF16A34A).copy(alpha = 0.12f)
                            isPicked -> Color(0xFFDC2626).copy(alpha = 0.12f)
                            else -> MaterialTheme.colorScheme.surface
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = fill,
                            border = BorderStroke(if (answered && (opt.isCorrect || isPicked)) 1.5.dp else 0.75.dp, border),
                            modifier = Modifier.fillMaxWidth().clickable(enabled = !answered) {
                                pickedId = opt.id
                                if (opt.isCorrect) {
                                    score++
                                    vocabulary.recordReview(q.target.id, ReviewRating.GOOD)
                                } else {
                                    vocabulary.recordReview(q.target.id, ReviewRating.AGAIN)
                                }
                            }
                        ) {
                            Column(Modifier.padding(14.dp)) {
                                Text(
                                    opt.label,
                                    fontFamily = if (q.kind == QuizQuestionKind.MEANING_TO_WORD) LexiconColors.headwordFamily(settings.useSerifHeadwords) else FontFamily.Default,
                                    fontWeight = if (q.kind == QuizQuestionKind.MEANING_TO_WORD) FontWeight.Medium else FontWeight.Normal
                                )
                                opt.sublabel?.let {
                                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    if (pickedId != null) {
                        Button(
                            modifier = Modifier.fillMaxWidth().height(52.dp),
                            onClick = { pickedId = null; idx++ }
                        ) { Text(if (idx == questions.lastIndex) "Finish Quiz" else "Next Question") }
                    }
                }
            }
        }
    }
}

@Composable
private fun SessionComplete(title: String, message: String, onDone: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(Icons.Rounded.Verified, null, modifier = Modifier.size(64.dp), tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.height(14.dp))
        Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(8.dp))
        Text(message, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        Spacer(Modifier.height(20.dp))
        Button(onClick = onDone) { Text("Done") }
    }
}
