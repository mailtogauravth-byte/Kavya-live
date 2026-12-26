package com.kavya.live

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.kavya.live.bridge.ChatTurn

/**
 * Private, device-local conversation memory. Nothing in this database is uploaded
 * except the recent turns explicitly included in a request to the selected provider.
 */
class ConversationMemoryStore(context: Context) :
    SQLiteOpenHelper(context.applicationContext, "kavya_memory.db", null, 1) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            "CREATE TABLE conversation (id INTEGER PRIMARY KEY AUTOINCREMENT, role TEXT NOT NULL, content TEXT NOT NULL, created_at INTEGER NOT NULL)"
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Version 1 has no previous schema to migrate.
    }

    fun saveTurn(role: String, content: String) {
        if (content.isBlank() || role !in setOf("user", "assistant")) return
        val values = ContentValues().apply {
            put("role", role)
            put("content", content)
            put("created_at", System.currentTimeMillis())
        }
        writableDatabase.insert("conversation", null, values)
    }

    fun recentTurns(limit: Int = 30): List<ChatTurn> {
        val result = mutableListOf<ChatTurn>()
        readableDatabase.query(
            "conversation",
            arrayOf("role", "content"),
            null, null, null, null,
            "id DESC",
            limit.coerceIn(1, 100).toString()
        ).use { cursor ->
            while (cursor.moveToNext()) {
                result.add(ChatTurn(cursor.getString(0), cursor.getString(1)))
            }
        }
        return result.asReversed()
    }

    fun clear() {
        writableDatabase.delete("conversation", null, null)
    }

    fun closeStore() = close()
}
