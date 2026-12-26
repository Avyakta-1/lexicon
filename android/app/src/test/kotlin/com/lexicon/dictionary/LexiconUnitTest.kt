package com.lexicon.dictionary

import com.lexicon.dictionary.data.DictionaryDatabase
import com.lexicon.dictionary.data.LearningEngine
import com.lexicon.dictionary.model.*
import org.junit.Assert.*
import org.junit.Test

class LexiconUnitTest {
    @Test
    fun soundexMatchesCommonMisspellings() {
        assertEquals(DictionaryDatabase.soundex("beautiful"), DictionaryDatabase.soundex("beautifull"))
        assertEquals(DictionaryDatabase.soundex("definitely"), DictionaryDatabase.soundex("definately"))
        assertEquals(DictionaryDatabase.soundex("receive"), DictionaryDatabase.soundex("recieve"))
        assertEquals(DictionaryDatabase.soundex("separate"), DictionaryDatabase.soundex("seperate"))
        assertEquals(DictionaryDatabase.soundex("serendipity"), DictionaryDatabase.soundex("serendipiti"))
    }

    @Test
    fun damerauLevenshteinTreatsTranspositionAsOneEdit() {
        assertEquals(1, DictionaryDatabase.damerauLevenshtein("recieve", "receive"))
        assertEquals(1, DictionaryDatabase.damerauLevenshtein("beautifull", "beautiful"))
        assertEquals(1, DictionaryDatabase.damerauLevenshtein("definately", "definitely"))
        assertEquals(0, DictionaryDatabase.damerauLevenshtein("lexicon", "lexicon"))
    }

    @Test
    fun sm2SpacedRepetitionProgression() {
        val now = 1_700_000_000_000L
        var p = FlashcardProgress.initial(wordID = 1, nowMillis = now)

        p = LearningEngine.applyReview(ReviewRating.GOOD, p, now)
        assertEquals(1, p.repetitions)
        assertEquals(1, p.intervalDays)

        p = LearningEngine.applyReview(ReviewRating.GOOD, p, now)
        assertEquals(2, p.repetitions)
        assertEquals(6, p.intervalDays)

        p = LearningEngine.applyReview(ReviewRating.GOOD, p, now)
        assertEquals(3, p.repetitions)
        assertTrue(p.isMastered)

        p = LearningEngine.applyReview(ReviewRating.AGAIN, p, now)
        assertEquals(0, p.repetitions)
        assertEquals(0, p.intervalDays)
        assertFalse(p.isMastered)
    }

    @Test
    fun activeRecallMasksTargetWordAndInflections() {
        val masked = LearningEngine.maskWordInExample(
            "ephemeral",
            "The ephemeral joys of childhood pass quickly."
        )
        assertFalse(masked.contains("ephemeral", ignoreCase = true))
        assertTrue(masked.contains("_____"))
    }

    @Test
    fun exploreTopicsMatchVerifiedOewnCategories() {
        assertEquals(6, ExploreTopic.curated.size)
        val allDbTopics = ExploreTopic.curated.flatMap { it.dbTopics }
        assertTrue(allDbTopics.contains("object"))
        assertFalse(allDbTopics.contains("natural object"))
        assertTrue(allDbTopics.contains("emotion"))
        assertTrue(allDbTopics.contains("perception"))
    }

    @Test
    fun studyModesAreDistinctAndNonRedundant() {
        assertEquals(4, StudyMode.entries.size)
        assertEquals(4, StudyMode.entries.map { it.title }.toSet().size)
    }

    @Test
    fun wordSummaryPrefersMatchingAccentWithFallback() {
        val s = WordSummary(1, "telephone", "/us/", "/uk/", PartOfSpeech.NOUN, "def", 1, 100)
        assertEquals("/us/", s.preferredIPA(PronunciationAccent.US))
        assertEquals("/uk/", s.preferredIPA(PronunciationAccent.UK))

        val usOnly = s.copy(ipaUK = null)
        assertEquals("/us/", usOnly.preferredIPA(PronunciationAccent.UK))
    }
}
