package com.lexicon.dictionary.model

import kotlinx.serialization.Serializable

enum class PartOfSpeech(
    val code: String,
    val displayName: String,
    val shortLabel: String,
    val sortOrder: Int
) {
    NOUN("n", "Noun", "n.", 0),
    VERB("v", "Verb", "v.", 1),
    ADJECTIVE("a", "Adjective", "adj.", 2),
    ADVERB("r", "Adverb", "adv.", 3);

    companion object {
        fun fromCode(code: String): PartOfSpeech =
            entries.firstOrNull { it.code == code } ?: NOUN
    }
}

enum class PronunciationAccent(
    val raw: String,
    val label: String,
    val localeTag: String
) {
    US("US", "American English (US)", "en-US"),
    UK("UK", "British English (UK)", "en-GB")
}

enum class AppAppearance(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark")
}

enum class SpeechRatePreset(val label: String, val rate: Float) {
    SLOW("Slow", 0.72f),
    CLEAR("Clear", 0.88f),
    NATURAL("Natural", 1.0f)
}

enum class SearchScope(val label: String) {
    ALL("All"),
    DEFINITIONS("Definitions"),
    CONTAINS("Contains")
}

sealed interface MatchReason {
    val label: String?

    data object Exact : MatchReason { override val label: String? = null }
    data class Inflection(val form: String) : MatchReason { override val label: String = "Form: $form" }
    data object Prefix : MatchReason { override val label: String? = null }
    data object Contains : MatchReason { override val label: String = "Contains match" }
    data object Definition : MatchReason { override val label: String = "Definition match" }
    data class Suggestion(val distance: Int) : MatchReason { override val label: String = "Did you mean?" }
}

data class WordSummary(
    val id: Int,
    val word: String,
    val ipaUS: String?,
    val ipaUK: String?,
    val primaryPOS: PartOfSpeech,
    val primaryDefinition: String,
    val senseCount: Int,
    val freqRank: Int?,
    val matchReason: MatchReason? = null
) {
    fun preferredIPA(accent: PronunciationAccent): String? = when (accent) {
        PronunciationAccent.US -> ipaUS ?: ipaUK
        PronunciationAccent.UK -> ipaUK ?: ipaUS
    }
}

@Serializable
data class RelatedWord(
    val word: String,
    val relation: String
)

@Serializable
data class EtymologyStep(
    val lang: String,
    val code: String,
    val term: String
)

@Serializable
data class EtymologyOrigin(
    val lang: String,
    val code: String,
    val term: String,
    val chain: List<EtymologyStep>? = null
) {
    val formattedLineage: String
        get() = buildList {
            add("$lang “$term”")
            chain?.forEach { add("${it.lang} “${it.term}”") }
        }.joinToString("  ←  ")
}

data class SenseEntry(
    val id: Int,
    val synsetID: String,
    val pos: PartOfSpeech,
    val order: Int,
    val definition: String,
    val examples: List<String>,
    val synonyms: List<String>,
    val antonyms: List<String>,
    val related: List<RelatedWord>,
    val topic: String?
)

data class SenseGroup(
    val pos: PartOfSpeech,
    val senses: List<SenseEntry>
)

data class WordEntry(
    val id: Int,
    val word: String,
    val ipaUS: String?,
    val ipaUK: String?,
    val forms: List<String>,
    val etymologies: List<EtymologyOrigin>,
    val freqRank: Int?,
    val senses: List<SenseEntry>
) {
    val summary: WordSummary
        get() = WordSummary(
            id = id,
            word = word,
            ipaUS = ipaUS,
            ipaUK = ipaUK,
            primaryPOS = senses.firstOrNull()?.pos ?: PartOfSpeech.NOUN,
            primaryDefinition = senses.firstOrNull()?.definition ?: "",
            senseCount = senses.size,
            freqRank = freqRank
        )

    val groupedSenses: List<SenseGroup>
        get() {
            val grouped = senses.groupBy { it.pos }
            return PartOfSpeech.entries.mapNotNull { pos ->
                val list = grouped[pos]
                if (list.isNullOrEmpty()) null else SenseGroup(pos, list)
            }
        }

    val allSynonyms: List<String>
        get() {
            val seen = HashSet<String>()
            val out = ArrayList<String>()
            for (s in senses) {
                for (syn in s.synonyms) {
                    if (seen.add(syn.lowercase())) out.add(syn)
                }
            }
            return out
        }

    val allAntonyms: List<String>
        get() {
            val seen = HashSet<String>()
            val out = ArrayList<String>()
            for (s in senses) {
                for (ant in s.antonyms) {
                    if (seen.add(ant.lowercase())) out.add(ant)
                }
            }
            return out
        }

    val allRelated: List<RelatedWord>
        get() {
            val seen = HashSet<String>()
            val out = ArrayList<RelatedWord>()
            for (s in senses) {
                for (rel in s.related) {
                    if (seen.add(rel.word.lowercase())) out.add(rel)
                }
            }
            return out
        }

    fun preferredIPA(accent: PronunciationAccent): String? = when (accent) {
        PronunciationAccent.US -> ipaUS ?: ipaUK
        PronunciationAccent.UK -> ipaUK ?: ipaUS
    }
}

data class SearchResponse(
    val query: String,
    val results: List<WordSummary>,
    val suggestions: List<WordSummary>,
    val elapsedMilliseconds: Double
) {
    companion object {
        val EMPTY = SearchResponse("", emptyList(), emptyList(), 0.0)
    }
}

data class DatabaseMetadata(
    val wordCount: Int,
    val senseCount: Int,
    val ipaUSCount: Int,
    val ipaUKCount: Int,
    val etymologyCount: Int,
    val exampleWordCount: Int,
    val wotdPoolCount: Int,
    val builtAt: String,
    val fileSizeBytes: Long
)

data class ExploreTopic(
    val id: String,
    val title: String,
    val subtitle: String,
    val dbTopics: List<String>
) {
    companion object {
        val curated: List<ExploreTopic> = listOf(
            ExploreTopic("cognition", "Mind & Thought", "Ideas, perception & reasoning", listOf("cognition", "perception")),
            ExploreTopic("emotion", "Feelings", "Nuanced emotions & states", listOf("feeling", "emotion")),
            ExploreTopic("communication", "Expression", "Language, rhetoric & writing", listOf("communication")),
            ExploreTopic("nature", "Nature", "Phenomena, flora & earth", listOf("phenomenon", "plant", "object")),
            ExploreTopic("arts", "Arts & Craft", "Creation, design & skill", listOf("creation", "artifact", "act")),
            ExploreTopic("time", "Time & Change", "Intervals, rhythm & era", listOf("time", "change", "temporal"))
        )
    }
}

data class SavedWord(
    val id: Int,
    val word: String,
    val ipaUS: String?,
    val ipaUK: String?,
    val primaryPOS: PartOfSpeech,
    val primaryDefinition: String,
    val note: String,
    val savedAtMillis: Long,
    val collectionIDs: List<String>
) {
    val summary: WordSummary
        get() = WordSummary(
            id = id,
            word = word,
            ipaUS = ipaUS,
            ipaUK = ipaUK,
            primaryPOS = primaryPOS,
            primaryDefinition = primaryDefinition,
            senseCount = 1,
            freqRank = null
        )
}

data class WordCollection(
    val id: String,
    val name: String,
    val iconKey: String,
    val createdAtMillis: Long,
    val wordCount: Int
)

data class HistoryItem(
    val id: String,
    val wordID: Int?,
    val query: String,
    val primaryPOS: PartOfSpeech?,
    val primaryDefinition: String?,
    val timestampMillis: Long
)

enum class VocabularyExportFormat(val label: String, val extension: String) {
    CSV("CSV", "csv"),
    JSON("JSON", "json"),
    TEXT("Plain Text", "txt")
}

@Serializable
data class VocabularyExportRecord(
    val word: String,
    val partOfSpeech: String,
    val ipaUS: String?,
    val ipaUK: String?,
    val definition: String,
    val note: String,
    val collections: List<String>,
    val savedAt: String
)

data class FlashcardProgress(
    val wordID: Int,
    val repetitions: Int,
    val intervalDays: Int,
    val easeFactor: Double,
    val nextReviewMillis: Long,
    val lastReviewedMillis: Long?,
    val totalCorrect: Int,
    val totalAttempts: Int
) {
    fun isDue(nowMillis: Long = System.currentTimeMillis()): Boolean = nextReviewMillis <= nowMillis
    val isMastered: Boolean get() = repetitions >= 3 && intervalDays >= 6

    companion object {
        fun initial(wordID: Int, nowMillis: Long = System.currentTimeMillis()) = FlashcardProgress(
            wordID = wordID,
            repetitions = 0,
            intervalDays = 0,
            easeFactor = 2.5,
            nextReviewMillis = nowMillis,
            lastReviewedMillis = null,
            totalCorrect = 0,
            totalAttempts = 0
        )
    }
}

enum class ReviewRating(val value: Int, val title: String) {
    AGAIN(1, "Again"),
    HARD(2, "Hard"),
    GOOD(3, "Good"),
    EASY(4, "Easy")
}

enum class StudyMode(val title: String, val subtitle: String) {
    FLASHCARDS("Flashcards", "Spaced repetition flip cards"),
    ACTIVE_RECALL("Active Recall", "Type the word from its meaning"),
    WORD_TO_MEANING("Word → Meaning", "Quiz: pick the right definition"),
    MEANING_TO_WORD("Meaning → Word", "Quiz: pick the matching word")
}

enum class QuizQuestionKind { WORD_TO_MEANING, MEANING_TO_WORD }

data class QuizOption(
    val id: Int,
    val label: String,
    val sublabel: String?,
    val isCorrect: Boolean
)

data class QuizQuestion(
    val id: String,
    val target: WordSummary,
    val kind: QuizQuestionKind,
    val promptTitle: String,
    val promptDetail: String?,
    val options: List<QuizOption>
)

data class LearningStats(
    val totalReviewedToday: Int,
    val dailyGoal: Int,
    val currentStreak: Int,
    val dueCount: Int,
    val masteredCount: Int,
    val trackedCount: Int
) {
    val dailyProgress: Float
        get() = if (dailyGoal <= 0) 0f else (totalReviewedToday.toFloat() / dailyGoal.toFloat()).coerceIn(0f, 1f)
}
