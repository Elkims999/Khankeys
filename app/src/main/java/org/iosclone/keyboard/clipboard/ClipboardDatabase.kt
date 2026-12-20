package org.iosclone.keyboard.clipboard

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.io.File

class ClipboardDatabase(context: Context) : SQLiteOpenHelper(context, DATABASE_NAME, null, DATABASE_VERSION) {
    private val settings = context.applicationContext.getSharedPreferences("ios_keyboard_prefs", Context.MODE_PRIVATE)
    private val appContext = context.applicationContext

    /** Settings › Clipboard › Delete Old Items: removes unpinned clips older than that (0 = keep). */
    fun removeExpired(now: Long = System.currentTimeMillis()) {
        val minutes = settings.getInt("clipboard_expiry_minutes", 0)
        if (minutes <= 0) return
        try {
            val cutoff = (now - minutes * 60_000L).toString()
            val db = writableDatabase
            val stalePaths = queryImagePaths(db, "$COLUMN_PINNED = 0 AND $COLUMN_TIMESTAMP < ? AND $COLUMN_IMAGE_PATH IS NOT NULL", arrayOf(cutoff))
            db.delete(TABLE_NAME, "$COLUMN_PINNED = 0 AND $COLUMN_TIMESTAMP < ?", arrayOf(cutoff))
            deleteUnreferencedFiles(db, stalePaths)
        } catch (_: Exception) {}
    }

    companion object {
        private const val DATABASE_NAME = "ios_clipboard.db"
        private const val DATABASE_VERSION = 2
        private const val TABLE_NAME = "clips"
        private const val COLUMN_ID = "id"
        private const val COLUMN_TEXT = "text"
        private const val COLUMN_TIMESTAMP = "timestamp"
        private const val COLUMN_PINNED = "is_pinned"
        private const val COLUMN_IMAGE_PATH = "image_path"
        private const val COLUMN_MIME_TYPE = "mime_type"
        private const val MAX_UNPINNED_CLIPS = 50
        private const val MAX_UNPINNED_IMAGES = 20
    }

    override fun onCreate(db: SQLiteDatabase) {
        val sql = """
            CREATE TABLE $TABLE_NAME (
                $COLUMN_ID INTEGER PRIMARY KEY AUTOINCREMENT,
                $COLUMN_TEXT TEXT NOT NULL,
                $COLUMN_TIMESTAMP INTEGER,
                $COLUMN_PINNED INTEGER DEFAULT 0,
                $COLUMN_IMAGE_PATH TEXT,
                $COLUMN_MIME_TYPE TEXT
            )
        """.trimIndent()
        db.execSQL(sql)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        if (oldVersion < 2) {
            try {
                db.execSQL("ALTER TABLE $TABLE_NAME ADD COLUMN $COLUMN_IMAGE_PATH TEXT")
            } catch (_: Exception) {}
            try {
                db.execSQL("ALTER TABLE $TABLE_NAME ADD COLUMN $COLUMN_MIME_TYPE TEXT")
            } catch (_: Exception) {}
        }
    }

    fun addClip(text: String): Long {
        if (text.isBlank()) return -1
        val db = writableDatabase
        val cursor = db.query(
            TABLE_NAME,
            arrayOf(COLUMN_ID),
            "$COLUMN_TEXT = ? AND ($COLUMN_IMAGE_PATH IS NULL OR $COLUMN_IMAGE_PATH = '')",
            arrayOf(text),
            null,
            null,
            null
        )
        val id = cursor.use {
            if (it.moveToFirst()) {
                val existingId = it.getLong(0)
                val values = ContentValues().apply {
                    put(COLUMN_TIMESTAMP, System.currentTimeMillis())
                }
                db.update(TABLE_NAME, values, "$COLUMN_ID = ?", arrayOf(existingId.toString()))
                existingId
            } else {
                val values = ContentValues().apply {
                    put(COLUMN_TEXT, text)
                    put(COLUMN_TIMESTAMP, System.currentTimeMillis())
                    put(COLUMN_PINNED, 0)
                }
                db.insert(TABLE_NAME, null, values)
            }
        }
        pruneOldClips(db)
        return id
    }

    fun addImageClip(label: String, imagePath: String, mimeType: String): ClipboardEntry? {
        if (imagePath.isBlank()) return null
        val now = System.currentTimeMillis()
        val db = writableDatabase
        val safeLabel = label.ifBlank { "Image" }
        val safeMime = mimeType.ifBlank { "image/png" }
        var isPinned = false

        val cursor = db.query(
            TABLE_NAME,
            arrayOf(COLUMN_ID, COLUMN_PINNED),
            "$COLUMN_IMAGE_PATH = ?",
            arrayOf(imagePath),
            null,
            null,
            null
        )
        val id = cursor.use {
            if (it.moveToFirst()) {
                val existingId = it.getLong(0)
                isPinned = it.getInt(1) == 1
                val values = ContentValues().apply {
                    put(COLUMN_TEXT, safeLabel)
                    put(COLUMN_TIMESTAMP, now)
                    put(COLUMN_MIME_TYPE, safeMime)
                }
                db.update(TABLE_NAME, values, "$COLUMN_ID = ?", arrayOf(existingId.toString()))
                existingId
            } else {
                val values = ContentValues().apply {
                    put(COLUMN_TEXT, safeLabel)
                    put(COLUMN_TIMESTAMP, now)
                    put(COLUMN_PINNED, 0)
                    put(COLUMN_IMAGE_PATH, imagePath)
                    put(COLUMN_MIME_TYPE, safeMime)
                }
                db.insert(TABLE_NAME, null, values)
            }
        }
        if (id < 0L) return null
        pruneOldClips(db)
        return ClipboardEntry(
            id = id,
            text = safeLabel,
            timestamp = now,
            isPinned = isPinned,
            imagePath = imagePath,
            mimeType = safeMime
        )
    }

    private fun pruneOldClips(db: SQLiteDatabase) {
        // Keep max 20 unpinned images first so large image caches stay bounded.
        val overflowImages = queryImagePaths(
            db,
            """
                $COLUMN_PINNED = 0
                AND $COLUMN_IMAGE_PATH IS NOT NULL
                AND $COLUMN_ID NOT IN (
                    SELECT $COLUMN_ID FROM $TABLE_NAME
                    WHERE $COLUMN_PINNED = 0 AND $COLUMN_IMAGE_PATH IS NOT NULL
                    ORDER BY $COLUMN_TIMESTAMP DESC
                    LIMIT $MAX_UNPINNED_IMAGES
                )
            """.trimIndent(),
            null
        )
        db.execSQL(
            """
                DELETE FROM $TABLE_NAME
                WHERE $COLUMN_PINNED = 0
                AND $COLUMN_IMAGE_PATH IS NOT NULL
                AND $COLUMN_ID NOT IN (
                    SELECT $COLUMN_ID FROM $TABLE_NAME
                    WHERE $COLUMN_PINNED = 0 AND $COLUMN_IMAGE_PATH IS NOT NULL
                    ORDER BY $COLUMN_TIMESTAMP DESC
                    LIMIT $MAX_UNPINNED_IMAGES
                )
            """.trimIndent()
        )
        val overflowAll = queryImagePaths(
            db,
            """
                $COLUMN_PINNED = 0
                AND $COLUMN_IMAGE_PATH IS NOT NULL
                AND $COLUMN_ID NOT IN (
                    SELECT $COLUMN_ID FROM $TABLE_NAME
                    WHERE $COLUMN_PINNED = 0
                    ORDER BY $COLUMN_TIMESTAMP DESC
                    LIMIT $MAX_UNPINNED_CLIPS
                )
            """.trimIndent(),
            null
        )
        db.execSQL(
            """
                DELETE FROM $TABLE_NAME
                WHERE $COLUMN_PINNED = 0
                AND $COLUMN_ID NOT IN (
                    SELECT $COLUMN_ID FROM $TABLE_NAME
                    WHERE $COLUMN_PINNED = 0
                    ORDER BY $COLUMN_TIMESTAMP DESC
                    LIMIT $MAX_UNPINNED_CLIPS
                )
            """.trimIndent()
        )
        deleteUnreferencedFiles(db, overflowImages + overflowAll)
    }

    fun getAllClips(): List<ClipboardEntry> {
        val result = mutableListOf<ClipboardEntry>()
        val missingIds = mutableListOf<Long>()
        removeExpired()
        val db = readableDatabase
        val cursor = db.query(
            TABLE_NAME,
            null,
            null,
            null,
            null,
            null,
            "$COLUMN_PINNED DESC, $COLUMN_TIMESTAMP DESC"
        )
        cursor.use {
            val idCol = it.getColumnIndexOrThrow(COLUMN_ID)
            val textCol = it.getColumnIndexOrThrow(COLUMN_TEXT)
            val timeCol = it.getColumnIndexOrThrow(COLUMN_TIMESTAMP)
            val pinnedCol = it.getColumnIndexOrThrow(COLUMN_PINNED)
            val imageCol = it.getColumnIndex(COLUMN_IMAGE_PATH)
            val mimeCol = it.getColumnIndex(COLUMN_MIME_TYPE)

            while (it.moveToNext()) {
                val id = it.getLong(idCol)
                val imgPath = if (imageCol >= 0 && !it.isNull(imageCol)) it.getString(imageCol) else null
                if (!imgPath.isNullOrBlank() && !File(imgPath).exists()) {
                    missingIds.add(id)
                    continue
                }
                result.add(
                    ClipboardEntry(
                        id = id,
                        text = it.getString(textCol),
                        timestamp = it.getLong(timeCol),
                        isPinned = it.getInt(pinnedCol) == 1,
                        imagePath = imgPath,
                        mimeType = if (mimeCol >= 0 && !it.isNull(mimeCol)) it.getString(mimeCol) else null
                    )
                )
            }
        }
        if (missingIds.isNotEmpty()) {
            try {
                val wdb = writableDatabase
                for (id in missingIds) {
                    wdb.delete(TABLE_NAME, "$COLUMN_ID = ?", arrayOf(id.toString()))
                }
            } catch (_: Exception) {}
        }
        return result
    }

    fun hasAnyClips(): Boolean {
        return try {
            removeExpired()
            readableDatabase.rawQuery("SELECT 1 FROM $TABLE_NAME LIMIT 1", null).use { it.moveToFirst() }
        } catch (_: Exception) {
            false
        }
    }

    fun setPinned(id: Long, isPinned: Boolean) {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COLUMN_PINNED, if (isPinned) 1 else 0)
        }
        db.update(TABLE_NAME, values, "$COLUMN_ID = ?", arrayOf(id.toString()))
    }

    fun deleteClip(id: Long) {
        val db = writableDatabase
        val paths = queryImagePaths(db, "$COLUMN_ID = ? AND $COLUMN_IMAGE_PATH IS NOT NULL", arrayOf(id.toString()))
        db.delete(TABLE_NAME, "$COLUMN_ID = ?", arrayOf(id.toString()))
        deleteUnreferencedFiles(db, paths)
    }

    fun clearAll() {
        val db = writableDatabase
        val paths = queryImagePaths(db, "$COLUMN_PINNED = 0 AND $COLUMN_IMAGE_PATH IS NOT NULL", null)
        db.delete(TABLE_NAME, "$COLUMN_PINNED = 0", null)
        deleteUnreferencedFiles(db, paths)
    }

    private fun queryImagePaths(db: SQLiteDatabase, selection: String, args: Array<String>?): List<String> {
        val paths = mutableListOf<String>()
        try {
            db.query(TABLE_NAME, arrayOf(COLUMN_IMAGE_PATH), selection, args, null, null, null).use { c ->
                while (c.moveToNext()) {
                    val p = c.getString(0)
                    if (!p.isNullOrBlank()) paths.add(p)
                }
            }
        } catch (_: Exception) {}
        return paths
    }

    private fun deleteUnreferencedFiles(db: SQLiteDatabase, candidates: List<String>) {
        if (candidates.isEmpty()) return
        val cacheRoot = File(appContext.cacheDir, "clipboard_images").canonicalPath
        for (path in candidates.distinct()) {
            try {
                val stillUsed = db.query(
                    TABLE_NAME,
                    arrayOf(COLUMN_ID),
                    "$COLUMN_IMAGE_PATH = ?",
                    arrayOf(path),
                    null,
                    null,
                    null,
                    "1"
                ).use { it.moveToFirst() }
                if (!stillUsed) {
                    val file = File(path)
                    if (file.canonicalPath.startsWith(cacheRoot) && file.exists()) {
                        file.delete()
                    }
                }
            } catch (_: Exception) {}
        }
    }
}
