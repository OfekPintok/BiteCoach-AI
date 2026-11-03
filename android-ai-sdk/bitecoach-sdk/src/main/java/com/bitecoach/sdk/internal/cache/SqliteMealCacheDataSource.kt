package com.bitecoach.sdk.internal.cache

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.io.File

internal class MealCacheDbHelper(
    context: Context,
    dbFilePath: String = File(context.noBackupFilesDir, MealCacheConstants.DB_NAME).absolutePath
) : SQLiteOpenHelper(context, dbFilePath, null, MealCacheConstants.VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_NAME (
                $COL_CACHE_KEY TEXT PRIMARY KEY NOT NULL,
                $COL_PROMPT TEXT NOT NULL,
                $COL_PAYLOAD_JSON TEXT NOT NULL,
                $COL_CREATED_AT INTEGER NOT NULL,
                $COL_LAST_ACCESSED_AT INTEGER NOT NULL,
                $COL_HIT_COUNT INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL(
            "CREATE INDEX IF NOT EXISTS idx_${TABLE_NAME}_last_accessed ON $TABLE_NAME ($COL_LAST_ACCESSED_AT)"
        )
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        db.execSQL("DROP TABLE IF EXISTS $TABLE_NAME")
        onCreate(db)
    }

    override fun onDowngrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        onUpgrade(db, oldVersion, newVersion)
    }

    internal companion object {
        const val TABLE_NAME = "meal_cache"
        const val COL_CACHE_KEY = "cache_key"
        const val COL_PROMPT = "prompt"
        const val COL_PAYLOAD_JSON = "payload_json"
        const val COL_CREATED_AT = "created_at"
        const val COL_LAST_ACCESSED_AT = "last_accessed_at"
        const val COL_HIT_COUNT = "hit_count"
    }
}

internal class SqliteMealCacheDataSource(
    private val dbHelper: MealCacheDbHelper
) : MealCacheDataSource {

    override fun get(cacheKey: String): CachedMealEntity? {
        val db = dbHelper.readableDatabase
        db.query(
            MealCacheDbHelper.TABLE_NAME,
            arrayOf(
                MealCacheDbHelper.COL_CACHE_KEY,
                MealCacheDbHelper.COL_PROMPT,
                MealCacheDbHelper.COL_PAYLOAD_JSON,
                MealCacheDbHelper.COL_CREATED_AT,
                MealCacheDbHelper.COL_LAST_ACCESSED_AT,
                MealCacheDbHelper.COL_HIT_COUNT
            ),
            "${MealCacheDbHelper.COL_CACHE_KEY} = ?",
            arrayOf(cacheKey),
            null,
            null,
            null
        ).use { cursor ->
            if (!cursor.moveToFirst()) return null
            return CachedMealEntity(
                cacheKey = cursor.getString(0),
                prompt = cursor.getString(1),
                payloadJson = cursor.getString(2),
                createdAt = cursor.getLong(3),
                lastAccessedAt = cursor.getLong(4),
                hitCount = cursor.getInt(5)
            )
        }
    }

    override fun upsert(entity: CachedMealEntity) {
        val values = ContentValues().apply {
            put(MealCacheDbHelper.COL_CACHE_KEY, entity.cacheKey)
            put(MealCacheDbHelper.COL_PROMPT, entity.prompt)
            put(MealCacheDbHelper.COL_PAYLOAD_JSON, entity.payloadJson)
            put(MealCacheDbHelper.COL_CREATED_AT, entity.createdAt)
            put(MealCacheDbHelper.COL_LAST_ACCESSED_AT, entity.lastAccessedAt)
            put(MealCacheDbHelper.COL_HIT_COUNT, entity.hitCount)
        }
        dbHelper.writableDatabase.insertWithOnConflict(
            MealCacheDbHelper.TABLE_NAME,
            null,
            values,
            SQLiteDatabase.CONFLICT_REPLACE
        )
    }

    override fun touch(cacheKey: String, accessedAt: Long) {
        dbHelper.writableDatabase.execSQL(
            """
            UPDATE ${MealCacheDbHelper.TABLE_NAME}
            SET ${MealCacheDbHelper.COL_LAST_ACCESSED_AT} = ?,
                ${MealCacheDbHelper.COL_HIT_COUNT} = ${MealCacheDbHelper.COL_HIT_COUNT} + 1
            WHERE ${MealCacheDbHelper.COL_CACHE_KEY} = ?
            """.trimIndent(),
            arrayOf<Any>(accessedAt, cacheKey)
        )
    }

    override fun delete(cacheKey: String) {
        dbHelper.writableDatabase.delete(
            MealCacheDbHelper.TABLE_NAME,
            "${MealCacheDbHelper.COL_CACHE_KEY} = ?",
            arrayOf(cacheKey)
        )
    }

    override fun deleteOlderThan(cutoffMillis: Long) {
        dbHelper.writableDatabase.delete(
            MealCacheDbHelper.TABLE_NAME,
            "${MealCacheDbHelper.COL_LAST_ACCESSED_AT} < ?",
            arrayOf(cutoffMillis.toString())
        )
    }

    override fun trimToSize(maxEntries: Int) {
        if (maxEntries <= 0) {
            clear()
            return
        }
        dbHelper.writableDatabase.execSQL(
            """
            DELETE FROM ${MealCacheDbHelper.TABLE_NAME}
            WHERE ${MealCacheDbHelper.COL_CACHE_KEY} NOT IN (
                SELECT ${MealCacheDbHelper.COL_CACHE_KEY}
                FROM ${MealCacheDbHelper.TABLE_NAME}
                ORDER BY ${MealCacheDbHelper.COL_LAST_ACCESSED_AT} DESC
                LIMIT ?
            )
            """.trimIndent(),
            arrayOf<Any>(maxEntries)
        )
    }

    override fun count(): Int {
        dbHelper.readableDatabase.rawQuery(
            "SELECT COUNT(*) FROM ${MealCacheDbHelper.TABLE_NAME}",
            null
        ).use { cursor ->
            return if (cursor.moveToFirst()) cursor.getInt(0) else 0
        }
    }

    override fun clear() {
        dbHelper.writableDatabase.delete(MealCacheDbHelper.TABLE_NAME, null, null)
    }
}
