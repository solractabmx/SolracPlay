package com.solractabmx.solracplay.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

data class HistoryEntry(
    val mediaId: String,
    val title: String,
    val category: String,
    val year: String,
    val sourceUrl: String?,
    val openedAt: Long
)

data class FavoriteEntry(
    val mediaId: String,
    val title: String,
    val category: String,
    val year: String,
    val sourceUrl: String?
)

/** Small local library. No account, cloud sync, or external database. */
class LocalLibraryDatabase private constructor(context: Context) :
    SQLiteOpenHelper(context.applicationContext, "solracplay_local.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL("""
            CREATE TABLE history (
                media_id TEXT PRIMARY KEY,
                title TEXT NOT NULL,
                category TEXT NOT NULL,
                year TEXT NOT NULL,
                source_url TEXT,
                opened_at INTEGER NOT NULL
            )
        """.trimIndent())
        db.execSQL("""
            CREATE TABLE favorites (
                media_id TEXT PRIMARY KEY,
                title TEXT NOT NULL,
                category TEXT NOT NULL,
                year TEXT NOT NULL,
                source_url TEXT
            )
        """.trimIndent())
        db.execSQL("CREATE INDEX history_opened_idx ON history(opened_at DESC)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

    fun recordHistory(mediaId: String, title: String, category: String, year: String, sourceUrl: String?) {
        val values = ContentValues().apply {
            put("media_id", mediaId); put("title", title); put("category", category)
            put("year", year); put("source_url", sourceUrl); put("opened_at", System.currentTimeMillis())
        }
        writableDatabase.insertWithOnConflict("history", null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun getHistory(limit: Int = 100): List<HistoryEntry> {
        val output = mutableListOf<HistoryEntry>()
        readableDatabase.query("history", null, null, null, null, null, "opened_at DESC", limit.coerceIn(1, 500).toString())
            .use { cursor ->
                while (cursor.moveToNext()) output += HistoryEntry(
                    cursor.getString(cursor.getColumnIndexOrThrow("media_id")),
                    cursor.getString(cursor.getColumnIndexOrThrow("title")),
                    cursor.getString(cursor.getColumnIndexOrThrow("category")),
                    cursor.getString(cursor.getColumnIndexOrThrow("year")),
                    cursor.getString(cursor.getColumnIndexOrThrow("source_url")),
                    cursor.getLong(cursor.getColumnIndexOrThrow("opened_at"))
                )
            }
        return output
    }

    fun toggleFavorite(mediaId: String, title: String, category: String, year: String, sourceUrl: String?): Boolean {
        val exists = readableDatabase.query("favorites", arrayOf("media_id"), "media_id=?", arrayOf(mediaId), null, null, null).use { it.moveToFirst() }
        if (exists) {
            writableDatabase.delete("favorites", "media_id=?", arrayOf(mediaId))
            return false
        }
        val values = ContentValues().apply {
            put("media_id", mediaId); put("title", title); put("category", category)
            put("year", year); put("source_url", sourceUrl)
        }
        writableDatabase.insertWithOnConflict("favorites", null, values, SQLiteDatabase.CONFLICT_REPLACE)
        return true
    }

    fun isFavorite(mediaId: String): Boolean =
        readableDatabase.query("favorites", arrayOf("media_id"), "media_id=?", arrayOf(mediaId), null, null, null)
            .use { it.moveToFirst() }

    fun clearHistory() {
        writableDatabase.delete("history", null, null)
    }

    fun removeFavorite(mediaId: String) {
        writableDatabase.delete("favorites", "media_id=?", arrayOf(mediaId))
    }

    fun getFavorites(): List<FavoriteEntry> {
        val output = mutableListOf<FavoriteEntry>()
        readableDatabase.query("favorites", null, null, null, null, null, "title COLLATE NOCASE").use { cursor ->
            while (cursor.moveToNext()) output += FavoriteEntry(
                cursor.getString(cursor.getColumnIndexOrThrow("media_id")),
                cursor.getString(cursor.getColumnIndexOrThrow("title")),
                cursor.getString(cursor.getColumnIndexOrThrow("category")),
                cursor.getString(cursor.getColumnIndexOrThrow("year")),
                cursor.getString(cursor.getColumnIndexOrThrow("source_url"))
            )
        }
        return output
    }

    companion object {
        @Volatile private var instance: LocalLibraryDatabase? = null
        fun get(context: Context): LocalLibraryDatabase = instance ?: synchronized(this) {
            instance ?: LocalLibraryDatabase(context).also { instance = it }
        }
    }
}
