package com.lexicon.dictionary.data

import com.lexicon.dictionary.model.*
import java.util.UUID
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Pure, unit-testable SM-2 spaced repetition scheduler & offline quiz builder.
 */
object LearningEngine {
    private const val DAY_MS = 86_400_000L

    fun applyReview(
        rating: ReviewRating,
        current: FlashcardProgress,
        nowMillis: Long = System.currentTimeMillis()
    ): FlashcardProgress {
        val quality = when (rating) {
            ReviewRating.AGAIN -> 1.0
            ReviewRating.HARD -> 3.0
            ReviewRating.GOOD -> 4.0
            ReviewRating.EASY -> 5.0
        }

        val nextReps: Int
        val nextInterval: Int
        val nextReviewMillis: Long
        val nextCorrect = if (rating == ReviewRating.AGAIN) current.totalCorrect else current.totalCorrect + 1

        if (rating == ReviewRating.AGAIN) {
            nextReps = 0
            nextInterval = 0
            nextReviewMillis = nowMillis
        } else {
            nextInterval = when (current.repetitions) {
                0 -> if (rating == ReviewRating.EASY) 3 else 1
                1 -> when (rating) {
                    ReviewRating.HARD -> 3
                    ReviewRating.EASY -> 8
                    else -> 6
                }
                else -> {
                    val mult = when (rating) {
                        ReviewRating.HARD -> 1.2
                        ReviewRating.GOOD -> current.easeFactor
                        ReviewRating.EASY -> current.easeFactor * 1.3
                        ReviewRating.AGAIN -> 1.0
                    }
                    max(1, (current.intervalDays * mult).roundToInt())
                }
            }
            nextReps = current.repetitions + 1
            nextReviewMillis = nowMillis + nextInterval * DAY_MS
        }

        val delta = 0.1 - (5.0 - quality) * (0.08 + (5.0 - quality) * 0.02)
        val nextEase = max(1.3, current.easeFactor + delta)

        return current.copy(
            repetitions = nextReps,
            intervalDays = nextInterval,
            easeFactor = nextEase,
            nextReviewMillis = nextReviewMillis,
            lastReviewedMillis = nowMillis,
            totalCorrect = nextCorrect,
            totalAttempts = current.totalAttempts + 1
        )
    }

    fun intervalPreview(rating: ReviewRating, current: FlashcardProgress): String {
        val next = applyReview(rating, current)
        return when (next.intervalDays) {
            0 -> "Now"
            1 -> "1 day"
            else -> "${next.intervalDays} days"
        }
    }

    suspend fun buildQuiz(
        targets: List<WordSummary>,
        mode: StudyMode,
        database: DictionaryDatabase
    ): List<QuizQuestion> {
        val questions = ArrayList<QuizQuestion>()
        val targetIds = targets.mapTo(HashSet()) { it.id }

        for ((index, target) in targets.withIndex()) {
            val kind = when (mode) {
                StudyMode.WORD_TO_MEANING -> QuizQuestionKind.WORD_TO_MEANING
                StudyMode.MEANING_TO_WORD -> QuizQuestionKind.MEANING_TO_WORD
                else -> if (index % 2 == 0) QuizQuestionKind.WORD_TO_MEANING else QuizQuestionKind.MEANING_TO_WORD
            }

            val distractors = database.quizDistractors(target.primaryPOS, targetIds, 3)
            if (distractors.size < 3) continue

            val promptTitle: String
            val promptDetail: String?
            val options: List<QuizOption>

            when (kind) {
                QuizQuestionKind.WORD_TO_MEANING -> {
                    promptTitle = target.word
                    promptDetail = target.ipaUS ?: target.primaryPOS.displayName
                    options = (listOf(QuizOption(target.id, target.primaryDefinition, null, true)) +
                        distractors.map { QuizOption(it.id, it.primaryDefinition, null, false) }).shuffled()
                }
                QuizQuestionKind.MEANING_TO_WORD -> {
                    promptTitle = target.primaryDefinition
                    promptDetail = target.primaryPOS.displayName
                    options = (listOf(QuizOption(target.id, target.word, target.ipaUS, true)) +
                        distractors.map { QuizOption(it.id, it.word, it.ipaUS, false) }).shuffled()
                }
            }

            questions.add(
                QuizQuestion(
                    id = UUID.randomUUID().toString(),
                    target = target,
                    kind = kind,
                    promptTitle = promptTitle,
                    promptDetail = promptDetail,
                    options = options
                )
            )
        }
        return questions
    }

    fun maskWordInExample(target: String, example: String): String {
        if (target.isBlank()) return example
        val escaped = Regex.escape(target)
        return Regex("\\b$escaped\\w*\\b", RegexOption.IGNORE_CASE).replace(example, "_____")
    }
}
