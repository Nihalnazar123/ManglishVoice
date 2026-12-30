package com.manglishvoice.history

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/**
 * Local SQLite implementation of [HistoryRepository] storing text conversions only (no raw audio).
 * Uses parameterized queries and safe upgrades.
 */
class SqliteHistoryRepository(
    context: Context
) : HistoryRepository {

    private val dbHelper = HistoryDbHelper(context.applicationContext)

    override fun getAll(): List<HistoryItem> {
        val db = dbHelper.readableDatabase
        val items = mutableListOf<HistoryItem>()
        db.query(
            TABLE_CONVERSIONS,
            arrayOf(
                COL_ID,
                COL_MALAYALAM,
                COL_RAW_MANGLISH,
                COL_FINAL_MANGLISH,
                COL_TIMESTAMP,
                COL_WAS_CORRECTED
            ),
            null,
            null,
            null,
            null,
            "$COL_TIMESTAMP DESC, $COL_ID DESC"
        ).use { cursor ->
            while (cursor.moveToNext()) {
                items.add(
                    HistoryItem(
                        id = cursor.getLong(0),
                        malayalamText = cursor.getString(1),
                        rawManglishText = cursor.getString(2),
                        finalManglishText = cursor.getString(3),
                        timestampMillis = cursor.getLong(4),
                        wasCorrected = cursor.getInt(5) != 0
                    )
                )
            }
        }
        return items
    }

    override fun insert(
        malayalamText: String,
        rawManglishText: String,
        finalManglishText: String,
        wasCorrected: Boolean,
        timestampMillis: Long
    ): Long {
        if (malayalamText.isBlank() || finalManglishText.isBlank()) return -1L
        val values = ContentValues().apply {
            put(COL_MALAYALAM, malayalamText.trim())
            put(COL_RAW_MANGLISH, rawManglishText.trim())
            put(COL_FINAL_MANGLISH, finalManglishText.trim())
            put(COL_TIMESTAMP, timestampMillis)
            put(COL_WAS_CORRECTED, if (wasCorrected) 1 else 0)
        }
        return dbHelper.writableDatabase.insert(TABLE_CONVERSIONS, null, values)
    }

    override fun updateFinalText(id: Long, newFinalText: String): Boolean {
        val cleaned = newFinalText.trim()
        if (cleaned.isEmpty()) return false
        val values = ContentValues().apply {
            put(COL_FINAL_MANGLISH, cleaned)
        }
        val rows = dbHelper.writableDatabase.update(
            TABLE_CONVERSIONS,
            values,
            "$COL_ID = ?",
            arrayOf(id.toString())
        )
        return rows > 0
    }

    override fun deleteById(id: Long): Boolean {
        val rows = dbHelper.writableDatabase.delete(
            TABLE_CONVERSIONS,
            "$COL_ID = ?",
            arrayOf(id.toString())
        )
        return rows > 0
    }

    override fun clearAll(): Int {
        return dbHelper.writableDatabase.delete(TABLE_CONVERSIONS, null, null)
    }

    private class HistoryDbHelper(context: Context) : SQLiteOpenHelper(
        context,
        DATABASE_NAME,
        null,
        DATABASE_VERSION
    ) {
        override fun onCreate(db: SQLiteDatabase) {
            db.execSQL(
                """
                CREATE TABLE $TABLE_CONVERSIONS (
                    $COL_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                    $COL_MALAYALAM TEXT NOT NULL,
                    $COL_RAW_MANGLISH TEXT NOT NULL,
                    $COL_FINAL_MANGLISH TEXT NOT NULL,
                    $COL_TIMESTAMP INTEGER NOT NULL,
                    $COL_WAS_CORRECTED INTEGER NOT NULL DEFAULT 0
                )
                """.trimIndent()
            )
        }

        override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
            // Preserve existing user history across future schema migrations.
        }
    }

    companion object {
        private const val DATABASE_NAME = "manglish_history.db"
        private const val DATABASE_VERSION = 1
        private const val TABLE_CONVERSIONS = "conversions"
        private const val COL_ID = "id"
        private const val COL_MALAYALAM = "malayalam_text"
        private const val COL_RAW_MANGLISH = "raw_manglish_text"
        private const val COL_FINAL_MANGLISH = "final_manglish_text"
        private const val COL_TIMESTAMP = "timestamp_millis"
        private const val COL_WAS_CORRECTED = "was_corrected"
    }
}
