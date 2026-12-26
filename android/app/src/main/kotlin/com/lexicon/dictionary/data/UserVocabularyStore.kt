package com.lexicon.dictionary.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.lexicon.dictionary.model.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

/**
 * Persistent on-device SQLite store for personal vocabulary, custom collections,
 * notes, search/viewed history, SM-2 progress, and daily review streaks.
 */
class UserVocabularyStore(context: Context) {
    private val helper = UserDbHelper(context.applicationContext)
    private val db: SQLiteDatabase get() = helper.writableDatabase
    private val exportJson = Json { prettyPrint = true; encodeDefaults = true }

    private val _savedWords = MutableStateFlow<List<SavedWord>>(emptyList())
    val savedWords: StateFlow<List<SavedWord>> = _savedWords.asStateFlow()

    private val _collections = MutableStateFlow<List<WordCollection>>(emptyList())
    val collections: StateFlow<List<WordCollection>> = _collections.asStateFlow()

    private val _searchHistory = MutableStateFlow<List<HistoryItem>>(emptyList())
    val searchHistory: StateFlow<List<HistoryItem>> = _searchHistory.asStateFlow()

    private val _viewedHistory = MutableStateFlow<List<HistoryItem>>(emptyList())
    val viewedHistory: StateFlow<List<HistoryItem>> = _viewedHistory.asStateFlow()

    private val _progressByWordId = MutableStateFlow<Map<Int, FlashcardProgress>>(emptyMap())
    val progressByWordId: StateFlow<Map<Int, FlashcardProgress>> = _progressByWordId.asStateFlow()

    private val _reviewedToday = MutableStateFlow(0)
    val reviewedToday: StateFlow<Int> = _reviewedToday.asStateFlow()

    private val _currentStreak = MutableStateFlow(0)
    val currentStreak: StateFlow<Int> = _currentStreak.asStateFlow()

    init {
        reloadAll()
    }

    fun reloadAll() {
        loadCollections()
        loadSavedWords()
        loadSearchHistory()
        loadViewedHistory()
        loadLearningProgress()
        loadStreakAndToday()
    }

    fun isSaved(wordId: Int): Boolean = _savedWords.value.any { it.id == wordId }
    fun savedWord(wordId: Int): SavedWord? = _savedWords.value.firstOrNull { it.id == wordId }

    fun toggleSave(entry: WordEntry) {
        if (isSaved(entry.id)) removeSavedWord(entry.id)
        else saveWord(entry.summary)
    }

    fun saveWord(summary: WordSummary, note: String = "") {
        val now = System.currentTimeMillis()
        val existing = savedWord(summary.id)
        val cv = ContentValues().apply {
            put("word_id", summary.id)
            put("word", summary.word)
            put("ipa_us", summary.ipaUS)
            put("ipa_uk", summary.ipaUK)
            put("primary_pos", summary.primaryPOS.code)
            put("primary_def", summary.primaryDefinition)
            put("note", if (note.isNotEmpty() || existing == null) note else existing.note)
            put("saved_at", existing?.savedAtMillis ?: now)
        }
        db.insertWithOnConflict("saved_words", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
        if (!_progressByWordId.value.containsKey(summary.id)) {
            upsertProgress(FlashcardProgress.initial(summary.id, now))
        }
        loadSavedWords()
        loadCollections()
        loadLearningProgress()
    }

    fun removeSavedWord(wordId: Int) {
        db.delete("saved_words", "word_id = ?", arrayOf(wordId.toString()))
        loadSavedWords()
        loadCollections()
    }

    fun updateNote(wordId: Int, note: String) {
        val cv = ContentValues().apply { put("note", note.trim()) }
        db.update("saved_words", cv, "word_id = ?", arrayOf(wordId.toString()))
        loadSavedWords()
    }

    fun createCollection(name: String, iconKey: String = "folder"): WordCollection? {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return null
        val id = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        val cv = ContentValues().apply {
            put("id", id)
            put("name", trimmed)
            put("icon_key", iconKey)
            put("created_at", now)
        }
        db.insert("collections", null, cv)
        loadCollections()
        return WordCollection(id, trimmed, iconKey, now, 0)
    }

    fun deleteCollection(id: String) {
        db.delete("collections", "id = ?", arrayOf(id))
        loadCollections()
        loadSavedWords()
    }

    fun setMembership(word: WordSummary, collectionId: String, isMember: Boolean) {
        if (isMember) {
            if (!isSaved(word.id)) saveWord(word)
            val cv = ContentValues().apply {
                put("collection_id", collectionId)
                put("word_id", word.id)
            }
            db.insertWithOnConflict("collection_words", null, cv, SQLiteDatabase.CONFLICT_IGNORE)
        } else {
            db.delete(
                "collection_words",
                "collection_id = ? AND word_id = ?",
                arrayOf(collectionId, word.id.toString())
            )
        }
        loadSavedWords()
        loadCollections()
    }

    fun recordSearch(rawQuery: String) {
        val trimmed = rawQuery.trim()
        if (trimmed.length < 2) return
        val cv = ContentValues().apply {
            put("query", trimmed)
            put("timestamp", System.currentTimeMillis())
        }
        db.insertWithOnConflict("search_history", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
        db.execSQL("DELETE FROM search_history WHERE query NOT IN (SELECT query FROM search_history ORDER BY timestamp DESC LIMIT 50)")
        loadSearchHistory()
    }

    fun recordView(entry: WordEntry) {
        val s = entry.summary
        val cv = ContentValues().apply {
            put("word_id", s.id)
            put("word", s.word)
            put("primary_pos", s.primaryPOS.code)
            put("primary_def", s.primaryDefinition)
            put("timestamp", System.currentTimeMillis())
        }
        db.insertWithOnConflict("viewed_history", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
        db.execSQL("DELETE FROM viewed_history WHERE word_id NOT IN (SELECT word_id FROM viewed_history ORDER BY timestamp DESC LIMIT 100)")
        loadViewedHistory()
    }

    fun removeSearchHistoryItem(query: String) {
        db.delete("search_history", "query = ?", arrayOf(query))
        loadSearchHistory()
    }

    fun clearSearchHistory() {
        db.delete("search_history", null, null)
        loadSearchHistory()
    }

    fun clearViewedHistory() {
        db.delete("viewed_history", null, null)
        loadViewedHistory()
    }

    fun recordReview(wordId: Int, rating: ReviewRating, nowMillis: Long = System.currentTimeMillis()) {
        val current = _progressByWordId.value[wordId] ?: FlashcardProgress.initial(wordId, nowMillis)
        val updated = LearningEngine.applyReview(rating, current, nowMillis)
        upsertProgress(updated)
        val key = dayKey(nowMillis)
        db.execSQL(
            """
            INSERT INTO review_days (day_key, count) VALUES (?, 1)
            ON CONFLICT(day_key) DO UPDATE SET count = count + 1
            """.trimIndent(),
            arrayOf(key)
        )
        loadLearningProgress()
        loadStreakAndToday()
    }

    fun stats(dailyGoal: Int): LearningStats {
        val savedIds = _savedWords.value.mapTo(HashSet()) { it.id }
        val tracked = _progressByWordId.value.values.filter { savedIds.isEmpty() || savedIds.contains(it.wordID) }
        val now = System.currentTimeMillis()
        return LearningStats(
            totalReviewedToday = _reviewedToday.value,
            dailyGoal = dailyGoal,
            currentStreak = _currentStreak.value,
            dueCount = tracked.count { it.isDue(now) },
            masteredCount = tracked.count { it.isMastered },
            trackedCount = tracked.size
        )
    }

    fun resetLearningProgress() {
        db.delete("learning_progress", null, null)
        db.delete("review_days", null, null)
        loadLearningProgress()
        loadStreakAndToday()
    }

    fun exportVocabulary(format: VocabularyExportFormat, collectionId: String? = null): String {
        val items = if (collectionId != null) {
            _savedWords.value.filter { it.collectionIDs.contains(collectionId) }
        } else _savedWords.value
        val colMap = _collections.value.associate { it.id to it.name }
        val iso = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }

        return when (format) {
            VocabularyExportFormat.CSV -> {
                val lines = mutableListOf("Word,Part of Speech,IPA (US),IPA (UK),Definition,Note,Collections,Saved At")
                for (item in items) {
                    val cols = item.collectionIDs.mapNotNull { colMap[it] }.joinToString("; ")
                    lines.add(
                        listOf(
                            item.word,
                            item.primaryPOS.displayName,
                            item.ipaUS ?: "",
                            item.ipaUK ?: "",
                            item.primaryDefinition,
                            item.note,
                            cols,
                            iso.format(Date(item.savedAtMillis))
                        ).joinToString(",") { csvEscape(it) }
                    )
                }
                lines.joinToString("\n")
            }
            VocabularyExportFormat.JSON -> {
                val records = items.map { item ->
                    VocabularyExportRecord(
                        word = item.word,
                        partOfSpeech = item.primaryPOS.displayName,
                        ipaUS = item.ipaUS,
                        ipaUK = item.ipaUK,
                        definition = item.primaryDefinition,
                        note = item.note,
                        collections = item.collectionIDs.mapNotNull { colMap[it] },
                        savedAt = iso.format(Date(item.savedAtMillis))
                    )
                }
                exportJson.encodeToString(records)
            }
            VocabularyExportFormat.TEXT -> {
                if (items.isEmpty()) "Lexicon — No saved words."
                else items.joinToString("\n\n---\n\n") { item ->
                    buildString {
                        append(item.word)
                        (item.ipaUS ?: item.ipaUK)?.let { append("  $it") }
                        append("  (${item.primaryPOS.shortLabel})\n")
                        append(item.primaryDefinition)
                        if (item.note.isNotEmpty()) append("\nNote: ${item.note}")
                    }
                }
            }
        }
    }

    private fun csvEscape(field: String): String =
        if (field.contains(',') || field.contains('"') || field.contains('\n')) {
            "\"" + field.replace("\"", "\"\"") + "\""
        } else field

    private fun upsertProgress(p: FlashcardProgress) {
        val cv = ContentValues().apply {
            put("word_id", p.wordID)
            put("repetitions", p.repetitions)
            put("interval_days", p.intervalDays)
            put("ease_factor", p.easeFactor)
            put("next_review_at", p.nextReviewMillis)
            if (p.lastReviewedMillis != null) put("last_reviewed_at", p.lastReviewedMillis)
            else putNull("last_reviewed_at")
            put("total_correct", p.totalCorrect)
            put("total_attempts", p.totalAttempts)
        }
        db.insertWithOnConflict("learning_progress", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
    }

    private fun loadCollections() {
        val list = ArrayList<WordCollection>()
        db.rawQuery(
            """
            SELECT c.id, c.name, c.icon_key, c.created_at, COUNT(cw.word_id)
            FROM collections c LEFT JOIN collection_words cw ON cw.collection_id = c.id
            GROUP BY c.id ORDER BY c.created_at ASC
            """.trimIndent(),
            null
        ).use { c ->
            while (c.moveToNext()) {
                list.add(WordCollection(c.getString(0), c.getString(1), c.getString(2), c.getLong(3), c.getInt(4)))
            }
        }
        _collections.value = list
    }

    private fun loadSavedWords() {
        val memberships = HashMap<Int, MutableList<String>>()
        db.rawQuery("SELECT collection_id, word_id FROM collection_words", null).use { c ->
            while (c.moveToNext()) {
                memberships.getOrPut(c.getInt(1)) { ArrayList() }.add(c.getString(0))
            }
        }
        val list = ArrayList<SavedWord>()
        db.rawQuery(
            "SELECT word_id, word, ipa_us, ipa_uk, primary_pos, primary_def, note, saved_at FROM saved_words ORDER BY saved_at DESC",
            null
        ).use { c ->
            while (c.moveToNext()) {
                val wid = c.getInt(0)
                list.add(
                    SavedWord(
                        id = wid,
                        word = c.getString(1),
                        ipaUS = if (c.isNull(2)) null else c.getString(2),
                        ipaUK = if (c.isNull(3)) null else c.getString(3),
                        primaryPOS = PartOfSpeech.fromCode(c.getString(4)),
                        primaryDefinition = c.getString(5),
                        note = c.getString(6),
                        savedAtMillis = c.getLong(7),
                        collectionIDs = memberships[wid].orEmpty()
                    )
                )
            }
        }
        _savedWords.value = list
    }

    private fun loadSearchHistory() {
        val list = ArrayList<HistoryItem>()
        db.rawQuery("SELECT query, timestamp FROM search_history ORDER BY timestamp DESC LIMIT 50", null).use { c ->
            while (c.moveToNext()) {
                val q = c.getString(0)
                list.add(HistoryItem("q-$q", null, q, null, null, c.getLong(1)))
            }
        }
        _searchHistory.value = list
    }

    private fun loadViewedHistory() {
        val list = ArrayList<HistoryItem>()
        db.rawQuery(
            "SELECT word_id, word, primary_pos, primary_def, timestamp FROM viewed_history ORDER BY timestamp DESC LIMIT 100",
            null
        ).use { c ->
            while (c.moveToNext()) {
                val wid = c.getInt(0)
                list.add(
                    HistoryItem(
                        id = "w-$wid",
                        wordID = wid,
                        query = c.getString(1),
                        primaryPOS = PartOfSpeech.fromCode(c.getString(2)),
                        primaryDefinition = c.getString(3),
                        timestampMillis = c.getLong(4)
                    )
                )
            }
        }
        _viewedHistory.value = list
    }

    private fun loadLearningProgress() {
        val map = HashMap<Int, FlashcardProgress>()
        db.rawQuery(
            "SELECT word_id, repetitions, interval_days, ease_factor, next_review_at, last_reviewed_at, total_correct, total_attempts FROM learning_progress",
            null
        ).use { c ->
            while (c.moveToNext()) {
                val wid = c.getInt(0)
                map[wid] = FlashcardProgress(
                    wordID = wid,
                    repetitions = c.getInt(1),
                    intervalDays = c.getInt(2),
                    easeFactor = c.getDouble(3),
                    nextReviewMillis = c.getLong(4),
                    lastReviewedMillis = if (c.isNull(5)) null else c.getLong(5),
                    totalCorrect = c.getInt(6),
                    totalAttempts = c.getInt(7)
                )
            }
        }
        _progressByWordId.value = map
    }

    private fun loadStreakAndToday() {
        val dayCounts = HashMap<String, Int>()
        db.rawQuery("SELECT day_key, count FROM review_days ORDER BY day_key DESC LIMIT 365", null).use { c ->
            while (c.moveToNext()) dayCounts[c.getString(0)] = c.getInt(1)
        }
        val today = dayKey(System.currentTimeMillis())
        _reviewedToday.value = dayCounts[today] ?: 0

        val cal = Calendar.getInstance()
        if (!dayCounts.containsKey(today)) cal.add(Calendar.DAY_OF_YEAR, -1)
        var streak = 0
        while (true) {
            val k = dayKey(cal.timeInMillis)
            if ((dayCounts[k] ?: 0) > 0) {
                streak++
                cal.add(Calendar.DAY_OF_YEAR, -1)
            } else break
        }
        _currentStreak.value = streak
    }

    private fun dayKey(millis: Long): String {
        val c = Calendar.getInstance().apply { timeInMillis = millis }
        return String.format(
            Locale.US,
            "%04d-%02d-%02d",
            c.get(Calendar.YEAR),
            c.get(Calendar.MONTH) + 1,
            c.get(Calendar.DAY_OF_MONTH)
        )
    }

    private class UserDbHelper(context: Context) : SQLiteOpenHelper(context, "user_data.sqlite", null, 1) {
        override fun onConfigure(db: SQLiteDatabase) {
            super.onConfigure(db)
            db.setForeignKeyConstraintsEnabled(true)
        }

        override fun onCreate(db: SQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE saved_words (
                    word_id INTEGER PRIMARY KEY,
                    word TEXT NOT NULL,
                    ipa_us TEXT,
                    ipa_uk TEXT,
                    primary_pos TEXT NOT NULL,
                    primary_def TEXT NOT NULL,
                    note TEXT NOT NULL DEFAULT '',
                    saved_at INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                CREATE TABLE collections (
                    id TEXT PRIMARY KEY,
                    name TEXT NOT NULL,
                    icon_key TEXT NOT NULL,
                    created_at INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                CREATE TABLE collection_words (
                    collection_id TEXT NOT NULL,
                    word_id INTEGER NOT NULL,
                    PRIMARY KEY (collection_id, word_id),
                    FOREIGN KEY (collection_id) REFERENCES collections(id) ON DELETE CASCADE,
                    FOREIGN KEY (word_id) REFERENCES saved_words(word_id) ON DELETE CASCADE
                )
                """.trimIndent()
            )
            db.execSQL("CREATE TABLE search_history (query TEXT PRIMARY KEY, timestamp INTEGER NOT NULL)")
            db.execSQL(
                """
                CREATE TABLE viewed_history (
                    word_id INTEGER PRIMARY KEY,
                    word TEXT NOT NULL,
                    primary_pos TEXT NOT NULL,
                    primary_def TEXT NOT NULL,
                    timestamp INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL(
                """
                CREATE TABLE learning_progress (
                    word_id INTEGER PRIMARY KEY,
                    repetitions INTEGER NOT NULL,
                    interval_days INTEGER NOT NULL,
                    ease_factor REAL NOT NULL,
                    next_review_at INTEGER NOT NULL,
                    last_reviewed_at INTEGER,
                    total_correct INTEGER NOT NULL,
                    total_attempts INTEGER NOT NULL
                )
                """.trimIndent()
            )
            db.execSQL("CREATE TABLE review_days (day_key TEXT PRIMARY KEY, count INTEGER NOT NULL)")
        }

        override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
    }
}
