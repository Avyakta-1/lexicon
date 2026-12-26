package com.lexicon.dictionary.data

import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import com.lexicon.dictionary.model.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.File
import java.util.Calendar
import kotlin.math.abs

/**
 * Read-only offline dictionary engine backed by bundled SQLite (`lexicon.sqlite`).
 * Runtime-probes FTS5 and trigram tokenizer support so it stays sub-millisecond on
 * modern Android while gracefully falling back to indexed LIKE queries on older OEM builds.
 */
class DictionaryDatabase(private val dbFile: File) {
    private val db: SQLiteDatabase = SQLiteDatabase.openDatabase(
        dbFile.absolutePath,
        null,
        SQLiteDatabase.OPEN_READONLY or SQLiteDatabase.NO_LOCALIZED_COLLATORS
    )

    private val json = Json { ignoreUnknownKeys = true }
    private val supportsFts: Boolean = probeQuery("SELECT rowid FROM words_fts WHERE words_fts MATCH 'definitions: \"good\"' LIMIT 1")
    private val supportsTrigram: Boolean = probeQuery("SELECT rowid FROM words_trigram WHERE words_trigram MATCH '\"gra\"' LIMIT 1")

    private fun probeQuery(sql: String): Boolean = try {
        db.rawQuery(sql, null).use { it.moveToFirst() }
        true
    } catch (_: Throwable) {
        false
    }

    suspend fun metadata(): DatabaseMetadata = withContext(Dispatchers.IO) {
        val map = HashMap<String, String>()
        db.rawQuery("SELECT key, value FROM meta", null).use { c ->
            while (c.moveToNext()) map[c.getString(0)] = c.getString(1)
        }
        DatabaseMetadata(
            wordCount = map["word_count"]?.toIntOrNull() ?: 0,
            senseCount = map["sense_count"]?.toIntOrNull() ?: 0,
            ipaUSCount = map["ipa_us_count"]?.toIntOrNull() ?: 0,
            ipaUKCount = map["ipa_uk_count"]?.toIntOrNull() ?: 0,
            etymologyCount = map["etymology_count"]?.toIntOrNull() ?: 0,
            exampleWordCount = map["example_word_count"]?.toIntOrNull() ?: 0,
            wotdPoolCount = map["wotd_pool_count"]?.toIntOrNull() ?: 0,
            builtAt = map["built_at"] ?: "",
            fileSizeBytes = dbFile.length()
        )
    }

    suspend fun entry(id: Int): WordEntry? = withContext(Dispatchers.IO) {
        val row = fetchWordRowById(id) ?: return@withContext null
        buildEntry(row)
    }

    suspend fun entry(word: String): WordEntry? = withContext(Dispatchers.IO) {
        val normalized = word.trim().lowercase()
        if (normalized.isEmpty()) return@withContext null
        fetchWordRowByNormalized(normalized, word)?.let { return@withContext buildEntry(it) }
        val formId = lookupFormWordId(normalized) ?: return@withContext null
        fetchWordRowById(formId)?.let { buildEntry(it) }
    }

    suspend fun search(
        rawQuery: String,
        scope: SearchScope = SearchScope.ALL,
        limit: Int = 50
    ): SearchResponse = withContext(Dispatchers.IO) {
        val startNs = System.nanoTime()
        val trimmed = rawQuery.trim()
        if (trimmed.isEmpty()) return@withContext SearchResponse.EMPTY
        val normalized = trimmed.lowercase()

        val results = ArrayList<WordSummary>()
        val seenIds = HashSet<Int>()
        var suggestions: List<WordSummary> = emptyList()

        fun appendUnique(items: List<WordSummary>) {
            for (item in items) {
                if (results.size >= limit) break
                if (seenIds.add(item.id)) results.add(item)
            }
        }

        when (scope) {
            SearchScope.ALL -> {
                appendUnique(exactMatches(normalized))
                appendUnique(inflectionMatches(normalized))
                if (results.size < limit) {
                    appendUnique(prefixMatches(normalized, limit - results.size + 10))
                }
                if (normalized.length >= 3 && results.size < 12) {
                    appendUnique(substringMatches(normalized, 20))
                }
                if (results.size < 5 && normalized.length >= 3) {
                    appendUnique(definitionMatches(normalized, 15))
                }
                val hasExact = results.any { it.word.equals(normalized, ignoreCase = true) }
                if (!hasExact && normalized.length >= 2) {
                    suggestions = typoSuggestions(normalized, seenIds, 6)
                }
            }
            SearchScope.DEFINITIONS -> appendUnique(definitionMatches(normalized, limit))
            SearchScope.CONTAINS -> {
                if (normalized.length >= 3) appendUnique(substringMatches(normalized, limit))
                else appendUnique(prefixMatches(normalized, limit))
            }
        }

        val elapsedMs = (System.nanoTime() - startNs) / 1_000_000.0
        SearchResponse(trimmed, results, suggestions, elapsedMs)
    }

    suspend fun wordOfTheDay(calendar: Calendar = Calendar.getInstance()): WordEntry? =
        withContext(Dispatchers.IO) {
            val dayKey = calendar.get(Calendar.YEAR) * 10000 +
                (calendar.get(Calendar.MONTH) + 1) * 100 +
                calendar.get(Calendar.DAY_OF_MONTH)
            val hash = abs((dayKey * 2654435761L + 1013904223L).toInt())

            var count = 0
            db.rawQuery("SELECT COUNT(*) FROM words WHERE is_wotd_eligible = 1", null).use { c ->
                if (c.moveToFirst()) count = c.getInt(0)
            }
            if (count <= 0) return@withContext null
            val offset = hash % count

            var wordId: Int? = null
            db.rawQuery(
                "SELECT id FROM words WHERE is_wotd_eligible = 1 ORDER BY id LIMIT 1 OFFSET ?",
                arrayOf(offset.toString())
            ).use { c ->
                if (c.moveToFirst()) wordId = c.getInt(0)
            }
            wordId?.let { id -> fetchWordRowById(id)?.let { buildEntry(it) } }
        }

    suspend fun randomWord(): WordEntry? = withContext(Dispatchers.IO) {
        var wordId: Int? = null
        db.rawQuery("SELECT id FROM words WHERE is_wotd_eligible = 1 ORDER BY RANDOM() LIMIT 1", null).use { c ->
            if (c.moveToFirst()) wordId = c.getInt(0)
        }
        wordId?.let { id -> fetchWordRowById(id)?.let { buildEntry(it) } }
    }

    suspend fun exploreWords(topic: ExploreTopic? = null, limit: Int = 20): List<WordSummary> =
        withContext(Dispatchers.IO) {
            if (topic != null && topic.dbTopics.isNotEmpty()) {
                val placeholders = topic.dbTopics.joinToString(",") { "?" }
                val sql = """
                    SELECT DISTINCT w.id, w.word, w.ipa_us, w.ipa_uk, w.primary_pos, w.primary_def, w.sense_count, w.freq_rank
                    FROM senses s
                    JOIN words w ON w.id = s.word_id
                    WHERE s.topic IN ($placeholders)
                      AND w.freq_rank IS NOT NULL
                      AND w.freq_rank BETWEEN 800 AND 35000
                      AND w.has_example = 1
                    ORDER BY RANDOM()
                    LIMIT ?
                """.trimIndent()
                val args = (topic.dbTopics + limit.toString()).toTypedArray()
                val list = querySummaries(sql, args) { null }
                if (list.isNotEmpty()) return@withContext list
            }
            querySummaries(
                """
                SELECT id, word, ipa_us, ipa_uk, primary_pos, primary_def, sense_count, freq_rank
                FROM words WHERE is_wotd_eligible = 1 ORDER BY RANDOM() LIMIT ?
                """.trimIndent(),
                arrayOf(limit.toString())
            ) { null }
        }

    suspend fun quizDistractors(
        pos: PartOfSpeech?,
        excluding: Set<Int>,
        count: Int
    ): List<WordSummary> = withContext(Dispatchers.IO) {
        val args = ArrayList<String>()
        val posClause = if (pos != null) {
            args.add(pos.code)
            "AND primary_pos = ?"
        } else ""
        val notInClause = if (excluding.isNotEmpty()) {
            val ph = excluding.joinToString(",") { "?" }
            excluding.forEach { args.add(it.toString()) }
            "AND id NOT IN ($ph)"
        } else ""
        args.add(count.toString())
        querySummaries(
            """
            SELECT id, word, ipa_us, ipa_uk, primary_pos, primary_def, sense_count, freq_rank
            FROM words
            WHERE is_wotd_eligible = 1 $posClause $notInClause
            ORDER BY RANDOM() LIMIT ?
            """.trimIndent(),
            args.toTypedArray()
        ) { null }
    }

    fun close() {
        db.close()
    }

    // MARK: - Private Query Helpers

    private fun exactMatches(normalized: String): List<WordSummary> = querySummaries(
        """
        SELECT id, word, ipa_us, ipa_uk, primary_pos, primary_def, sense_count, freq_rank
        FROM words WHERE normalized = ?
        ORDER BY COALESCE(freq_rank, 999999), word LIMIT 5
        """.trimIndent(),
        arrayOf(normalized)
    ) { MatchReason.Exact }

    private fun inflectionMatches(normalized: String): List<WordSummary> = querySummaries(
        """
        SELECT w.id, w.word, w.ipa_us, w.ipa_uk, w.primary_pos, w.primary_def, w.sense_count, w.freq_rank
        FROM word_forms f JOIN words w ON w.id = f.word_id
        WHERE f.form_normalized = ?
        ORDER BY COALESCE(w.freq_rank, 999999) LIMIT 5
        """.trimIndent(),
        arrayOf(normalized)
    ) { MatchReason.Inflection(normalized) }

    private fun lookupFormWordId(normalized: String): Int? =
        db.rawQuery("SELECT word_id FROM word_forms WHERE form_normalized = ? LIMIT 1", arrayOf(normalized)).use { c ->
            if (c.moveToFirst()) c.getInt(0) else null
        }

    private fun prefixMatches(normalized: String, limit: Int): List<WordSummary> {
        val last = normalized.lastOrNull() ?: return emptyList()
        val upper = normalized.dropLast(1) + (last.code + 1).toChar()
        return querySummaries(
            """
            SELECT id, word, ipa_us, ipa_uk, primary_pos, primary_def, sense_count, freq_rank
            FROM words
            WHERE normalized >= ? AND normalized < ?
            ORDER BY
                CASE WHEN normalized = ? THEN 0 ELSE 1 END,
                CASE WHEN freq_rank IS NOT NULL THEN 0 ELSE 1 END,
                COALESCE(freq_rank, 999999),
                length(normalized),
                word
            LIMIT ?
            """.trimIndent(),
            arrayOf(normalized, upper, normalized, limit.toString())
        ) { word -> if (word.equals(normalized, ignoreCase = true)) MatchReason.Exact else MatchReason.Prefix }
    }

    private fun substringMatches(normalized: String, limit: Int): List<WordSummary> {
        if (supportsTrigram) {
            val escaped = normalized.replace("\"", "\"\"")
            return querySummaries(
                """
                SELECT w.id, w.word, w.ipa_us, w.ipa_uk, w.primary_pos, w.primary_def, w.sense_count, w.freq_rank
                FROM words_trigram t JOIN words w ON w.id = t.rowid
                WHERE words_trigram MATCH ?
                ORDER BY
                    CASE WHEN w.freq_rank IS NOT NULL THEN 0 ELSE 1 END,
                    COALESCE(w.freq_rank, 999999),
                    length(w.normalized)
                LIMIT ?
                """.trimIndent(),
                arrayOf("\"$escaped\"", limit.toString())
            ) { MatchReason.Contains }
        }
        return querySummaries(
            """
            SELECT id, word, ipa_us, ipa_uk, primary_pos, primary_def, sense_count, freq_rank
            FROM words
            WHERE normalized LIKE ?
            ORDER BY
                CASE WHEN freq_rank IS NOT NULL THEN 0 ELSE 1 END,
                COALESCE(freq_rank, 999999),
                length(normalized)
            LIMIT ?
            """.trimIndent(),
            arrayOf("%$normalized%", limit.toString())
        ) { MatchReason.Contains }
    }

    private fun definitionMatches(query: String, limit: Int): List<WordSummary> {
        val tokens = query.split(Regex("[^a-zA-Z0-9]+")).filter { it.length >= 2 }
        if (tokens.isEmpty()) return emptyList()

        if (supportsFts) {
            val expr = "definitions: " + tokens.joinToString(" AND ") { "\"$it\"*" }
            return querySummaries(
                """
                SELECT w.id, w.word, w.ipa_us, w.ipa_uk, w.primary_pos, w.primary_def, w.sense_count, w.freq_rank
                FROM words_fts f JOIN words w ON w.id = f.rowid
                WHERE words_fts MATCH ?
                ORDER BY
                    CASE WHEN w.freq_rank IS NOT NULL THEN 0 ELSE 1 END,
                    COALESCE(w.freq_rank, 999999),
                    bm25(words_fts)
                LIMIT ?
                """.trimIndent(),
                arrayOf(expr, limit.toString())
            ) { MatchReason.Definition }
        }
        val where = tokens.joinToString(" AND ") { "LOWER(primary_def) LIKE ?" }
        val args = (tokens.map { "%${it.lowercase()}%" } + limit.toString()).toTypedArray()
        return querySummaries(
            """
            SELECT id, word, ipa_us, ipa_uk, primary_pos, primary_def, sense_count, freq_rank
            FROM words WHERE $where
            ORDER BY CASE WHEN freq_rank IS NOT NULL THEN 0 ELSE 1 END, COALESCE(freq_rank, 999999)
            LIMIT ?
            """.trimIndent(),
            args
        ) { MatchReason.Definition }
    }

    private fun typoSuggestions(normalized: String, excluding: Set<Int>, limit: Int): List<WordSummary> {
        val maxDistance = when {
            normalized.length <= 4 -> 1
            normalized.length <= 7 -> 2
            else -> 3
        }
        val minLen = maxOf(2, normalized.length - maxDistance)
        val maxLen = normalized.length + maxDistance
        val sk = soundex(normalized)

        val candidates = HashMap<Int, Pair<WordSummary, Int>>()
        fun consider(s: WordSummary) {
            if (excluding.contains(s.id) || candidates.containsKey(s.id)) return
            val d = damerauLevenshtein(normalized, s.word.lowercase())
            if (d in 1..maxDistance) candidates[s.id] = s to d
        }

        if (sk.isNotEmpty()) {
            querySummaries(
                """
                SELECT id, word, ipa_us, ipa_uk, primary_pos, primary_def, sense_count, freq_rank
                FROM words
                WHERE skeleton = ? AND length(normalized) BETWEEN ? AND ? AND freq_rank IS NOT NULL
                ORDER BY freq_rank LIMIT 200
                """.trimIndent(),
                arrayOf(sk, minLen.toString(), maxLen.toString())
            ) { null }.forEach(::consider)
        }

        if (normalized.length >= 2) {
            val p2 = normalized.take(2)
            val p2Upper = p2.dropLast(1) + (p2.last().code + 1).toChar()
            querySummaries(
                """
                SELECT id, word, ipa_us, ipa_uk, primary_pos, primary_def, sense_count, freq_rank
                FROM words
                WHERE normalized >= ? AND normalized < ? AND length(normalized) BETWEEN ? AND ?
                ORDER BY CASE WHEN freq_rank IS NOT NULL THEN 0 ELSE 1 END, COALESCE(freq_rank, 999999)
                LIMIT 250
                """.trimIndent(),
                arrayOf(p2, p2Upper, minLen.toString(), maxLen.toString())
            ) { null }.forEach(::consider)
        }

        val firstChar = normalized.take(1)
        return candidates.values
            .sortedWith(
                compareBy<Pair<WordSummary, Int>>(
                    { it.second },
                    { if (it.first.word.lowercase().startsWith(firstChar)) 0 else 1 },
                    { it.first.freqRank ?: 999_999 }
                )
            )
            .take(limit)
            .map { (s, dist) -> s.copy(matchReason = MatchReason.Suggestion(dist)) }
    }

    private data class RawWordRow(
        val id: Int,
        val word: String,
        val ipaUS: String?,
        val ipaUK: String?,
        val formsJson: String?,
        val etymologyJson: String?,
        val freqRank: Int?
    )

    private fun fetchWordRowById(id: Int): RawWordRow? =
        db.rawQuery(
            "SELECT id, word, ipa_us, ipa_uk, forms_json, etymology_json, freq_rank FROM words WHERE id = ? LIMIT 1",
            arrayOf(id.toString())
        ).use { c -> if (c.moveToFirst()) readRawRow(c) else null }

    private fun fetchWordRowByNormalized(normalized: String, exact: String): RawWordRow? =
        db.rawQuery(
            """
            SELECT id, word, ipa_us, ipa_uk, forms_json, etymology_json, freq_rank
            FROM words WHERE normalized = ?
            ORDER BY CASE WHEN word = ? THEN 0 ELSE 1 END, COALESCE(freq_rank, 999999) LIMIT 1
            """.trimIndent(),
            arrayOf(normalized, exact)
        ).use { c -> if (c.moveToFirst()) readRawRow(c) else null }

    private fun readRawRow(c: Cursor) = RawWordRow(
        id = c.getInt(0),
        word = c.getString(1),
        ipaUS = c.optString(2),
        ipaUK = c.optString(3),
        formsJson = c.optString(4),
        etymologyJson = c.optString(5),
        freqRank = if (c.isNull(6)) null else c.getInt(6)
    )

    private fun buildEntry(row: RawWordRow): WordEntry {
        val senses = ArrayList<SenseEntry>()
        db.rawQuery(
            """
            SELECT id, synset_id, pos, sense_order, definition, examples_json, synonyms_json, antonyms_json, related_json, topic
            FROM senses WHERE word_id = ? ORDER BY sense_order
            """.trimIndent(),
            arrayOf(row.id.toString())
        ).use { c ->
            while (c.moveToNext()) {
                senses.add(
                    SenseEntry(
                        id = c.getInt(0),
                        synsetID = c.getString(1),
                        pos = PartOfSpeech.fromCode(c.getString(2)),
                        order = c.getInt(3),
                        definition = c.getString(4),
                        examples = decodeList(c.optString(5)),
                        synonyms = decodeList(c.optString(6)),
                        antonyms = decodeList(c.optString(7)),
                        related = decodeRelated(c.optString(8)),
                        topic = c.optString(9)
                    )
                )
            }
        }
        return WordEntry(
            id = row.id,
            word = row.word,
            ipaUS = row.ipaUS,
            ipaUK = row.ipaUK,
            forms = decodeList(row.formsJson),
            etymologies = decodeEtymologies(row.etymologyJson),
            freqRank = row.freqRank,
            senses = senses
        )
    }

    private fun querySummaries(
        sql: String,
        args: Array<String>,
        reasonProvider: (String) -> MatchReason?
    ): List<WordSummary> {
        val out = ArrayList<WordSummary>()
        db.rawQuery(sql, args).use { c ->
            while (c.moveToNext()) {
                val word = c.getString(1)
                out.add(
                    WordSummary(
                        id = c.getInt(0),
                        word = word,
                        ipaUS = c.optString(2),
                        ipaUK = c.optString(3),
                        primaryPOS = PartOfSpeech.fromCode(c.getString(4)),
                        primaryDefinition = c.getString(5),
                        senseCount = c.getInt(6),
                        freqRank = if (c.isNull(7)) null else c.getInt(7),
                        matchReason = reasonProvider(word)
                    )
                )
            }
        }
        return out
    }

    private fun Cursor.optString(col: Int): String? = if (isNull(col)) null else getString(col)

    private fun decodeList(raw: String?): List<String> =
        if (raw.isNullOrBlank()) emptyList() else try {
            json.decodeFromString<List<String>>(raw)
        } catch (_: Exception) {
            emptyList()
        }

    private fun decodeRelated(raw: String?): List<RelatedWord> =
        if (raw.isNullOrBlank()) emptyList() else try {
            json.decodeFromString<List<RelatedWord>>(raw)
        } catch (_: Exception) {
            emptyList()
        }

    private fun decodeEtymologies(raw: String?): List<EtymologyOrigin> =
        if (raw.isNullOrBlank()) emptyList() else try {
            json.decodeFromString<List<EtymologyOrigin>>(raw)
        } catch (_: Exception) {
            emptyList()
        }

    companion object {
        fun soundex(text: String): String {
            val letters = text.lowercase().filter { it in 'a'..'z' }
            if (letters.isEmpty()) return ""
            fun code(c: Char): Char? = when (c) {
                'b', 'f', 'p', 'v' -> '1'
                'c', 'g', 'j', 'k', 'q', 's', 'x', 'z' -> '2'
                'd', 't' -> '3'
                'l' -> '4'
                'm', 'n' -> '5'
                'r' -> '6'
                else -> null
            }
            val sb = StringBuilder()
            sb.append(letters[0].uppercaseChar())
            var prev = code(letters[0])
            for (i in 1 until letters.length) {
                val mapped = code(letters[i])
                if (mapped != null && mapped != prev) {
                    sb.append(mapped)
                    if (sb.length == 4) break
                }
                prev = mapped
            }
            while (sb.length < 4) sb.append('0')
            return sb.toString()
        }

        /** Optimal string alignment (Damerau-Levenshtein) distance with transposition cost 1. */
        fun damerauLevenshtein(a: String, b: String): Int {
            val m = a.length
            val n = b.length
            if (m == 0) return n
            if (n == 0) return m
            val d = Array(m + 1) { IntArray(n + 1) }
            for (i in 0..m) d[i][0] = i
            for (j in 0..n) d[0][j] = j
            for (i in 1..m) {
                for (j in 1..n) {
                    val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                    var best = minOf(d[i - 1][j] + 1, d[i][j - 1] + 1, d[i - 1][j - 1] + cost)
                    if (i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1]) {
                        best = minOf(best, d[i - 2][j - 2] + 1)
                    }
                    d[i][j] = best
                }
            }
            return d[m][n]
        }
    }
}
