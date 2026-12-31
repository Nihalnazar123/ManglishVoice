package com.manglishvoice.suggestions

import android.content.Context
import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader
import java.util.zip.GZIPInputStream
import kotlin.math.abs

/**
 * Fast, offline, prefix-bucketed English dictionary index with frequency-rank ordering.
 *
 * Words in `en_words.txt` are ordered by priority/frequency (lower index = higher frequency).
 * Bucketing by the first 2 characters keeps prefix queries sub-millisecond even with 45k+ words.
 */
class EnglishDictionaryIndex(
    words: List<String>
) {
    private val wordList: Array<String> = words.toTypedArray()
    private val rankByWord: HashMap<String, Int> = HashMap(words.size * 2)
    private val bucketsByPrefix2: HashMap<String, MutableList<Int>> = HashMap(1024)
    private val bucketsByChar1: HashMap<Char, MutableList<Int>> = HashMap(32)

    init {
        for (i in wordList.indices) {
            val w = wordList[i]
            if (!rankByWord.containsKey(w)) {
                rankByWord[w] = i
            }
            val c1 = w[0]
            bucketsByChar1.getOrPut(c1) { ArrayList() }.add(i)
            if (w.length >= 2) {
                val p2 = w.substring(0, 2)
                bucketsByPrefix2.getOrPut(p2) { ArrayList() }.add(i)
            }
        }
    }

    val size: Int get() = wordList.size

    fun contains(word: String): Boolean = rankByWord.containsKey(word.lowercase())

    /**
     * Returns up to [limit] prefix matches ordered by frequency rank (and shorter length on ties).
     */
    fun lookupPrefix(prefix: String, limit: Int): List<Pair<String, Int>> {
        if (prefix.isEmpty() || limit <= 0) return emptyList()
        val lower = prefix.lowercase()
        val candidates = if (lower.length >= 2) {
            bucketsByPrefix2[lower.substring(0, 2)] ?: return emptyList()
        } else {
            bucketsByChar1[lower[0]] ?: return emptyList()
        }

        val matches = ArrayList<Pair<String, Int>>(limit * 2)
        // Scan priority/frequency-ordered bucket; cap scan work once we have plenty of matches.
        for (idx in candidates) {
            val word = wordList[idx]
            if (word.startsWith(lower)) {
                matches.add(word to idx)
                if (matches.size >= limit * 6 && idx >= PRIORITY_TIER_END) {
                    break
                }
            }
        }

        matches.sortWith(
            compareBy<Pair<String, Int>>(
                { it.second >= PRIORITY_TIER_END }, // Priority everyday/technical tier first
                { if (it.first == lower) 0 else 1 }, // Exact match first
                { it.second }, // Frequency rank
                { it.first.length }
            )
        )
        return matches.take(limit)
    }

    /**
     * Light edit-distance-1 typo fallback for misspelled prefixes/words (length >= 4).
     * Searches only the same first-letter bucket to remain fast on every keystroke.
     */
    fun lookupNearMatches(query: String, limit: Int): List<Pair<String, Int>> {
        if (query.length < 4 || limit <= 0) return emptyList()
        val lower = query.lowercase()
        val bucket = bucketsByChar1[lower[0]] ?: return emptyList()

        val found = ArrayList<Pair<String, Int>>(limit)
        // Restrict fuzzy scan to the top high-frequency entries in the bucket for speed.
        val scanLimit = minOf(bucket.size, 600)
        for (i in 0 until scanLimit) {
            val idx = bucket[i]
            val candidate = wordList[idx]
            if (candidate == lower) continue
            if (abs(candidate.length - lower.length) > 1) continue
            if (isEditDistanceOne(lower, candidate)) {
                found.add(candidate to idx)
                if (found.size >= limit) break
            }
        }
        return found
    }

    private fun isEditDistanceOne(a: String, b: String): Boolean {
        val lenA = a.length
        val lenB = b.length
        if (abs(lenA - lenB) > 1) return false

        var i = 0
        var j = 0
        var diffs = 0
        while (i < lenA && j < lenB) {
            if (a[i] == b[j]) {
                i++
                j++
            } else {
                if (++diffs > 1) return false
                when {
                    lenA > lenB -> i++
                    lenB > lenA -> j++
                    else -> {
                        // Also allow adjacent transposition (e.g., "teh" -> "the", "form" -> "from").
                        if (i + 1 < lenA && j + 1 < lenB && a[i] == b[j + 1] && a[i + 1] == b[j]) {
                            i += 2
                            j += 2
                        } else {
                            i++
                            j++
                        }
                    }
                }
            }
        }
        if (i < lenA || j < lenB) diffs++
        return diffs == 1
    }

    companion object {
        const val ASSET_FILE_NAME = "en_words.bin"
        const val PRIORITY_TIER_END = 800

        fun fromStream(input: InputStream): EnglishDictionaryIndex {
            val words = ArrayList<String>(375_000)
            BufferedReader(InputStreamReader(input, Charsets.UTF_8)).useLines { lines ->
                lines.forEach { raw ->
                    val w = raw.trim().lowercase()
                    if (w.isNotEmpty()) words.add(w)
                }
            }
            return EnglishDictionaryIndex(words)
        }

        fun fromGzipStream(input: InputStream): EnglishDictionaryIndex {
            return GZIPInputStream(input).use { fromStream(it) }
        }

        fun loadFromAssets(context: Context): EnglishDictionaryIndex? {
            return runCatching {
                context.assets.open(ASSET_FILE_NAME).use { fromGzipStream(it) }
            }.getOrNull()
        }
    }
}
