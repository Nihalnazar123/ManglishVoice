package com.manglishvoice.history

/**
 * Local conversion history entry.
 *
 * Privacy guarantee: never stores raw audio bytes or file paths.
 */
data class HistoryItem(
    val id: Long,
    val malayalamText: String,
    val rawManglishText: String,
    val finalManglishText: String,
    val timestampMillis: Long,
    val wasCorrected: Boolean
)

/**
 * Repository contract for local conversion history.
 * Backed by [SqliteHistoryRepository] (zero-dependency SQLite) and swappable for Room if needed.
 */
interface HistoryRepository {
    fun getAll(): List<HistoryItem>
    fun insert(
        malayalamText: String,
        rawManglishText: String,
        finalManglishText: String,
        wasCorrected: Boolean,
        timestampMillis: Long = System.currentTimeMillis()
    ): Long
    fun updateFinalText(id: Long, newFinalText: String): Boolean
    fun deleteById(id: Long): Boolean
    fun clearAll(): Int
}
