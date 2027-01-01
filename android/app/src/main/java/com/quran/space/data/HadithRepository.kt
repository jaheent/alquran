package com.quran.space.data

import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File

data class HadithCollection(
    val id: String,
    val nameEn: String,
    val nameAr: String,
    val hadithCount: Int,
    val bookCount: Int,
)

data class HadithBook(
    val collection: String,
    val bookNumber: Int,
    val nameEn: String,
    val hadithCount: Int,
)

data class Hadith(
    val collection: String,
    val hadithNumber: Double,
    val bookNumber: Int,
    val bookNameEn: String,
    val hadithInBook: Int?,
    val textEn: String,
    val textAr: String,
) {
    val numberLabel: String
        get() = formatHadithNumber(hadithNumber)

    val collectionNameEn: String
        get() = HadithRepository.collectionNameEn(collection)

    val collectionNameAr: String
        get() = HadithRepository.collectionNameAr(collection)
}

fun formatHadithNumber(number: Double): String =
    if (number % 1.0 == 0.0) number.toLong().toString() else number.toString()

/**
 * Direct read-only SQLite repository for bundled Sahih al-Bukhari & Sahih Muslim,
 * pinned to Dispatchers.IO so the UI thread never blocks on asset copy or FTS5 search.
 */
class HadithRepository(context: Context) {

    private val appContext = context.applicationContext
    private val dbFile: File
        get() = File(appContext.noBackupFilesDir, DB_NAME)

    private val packMutex = Mutex()

    @Volatile
    private var db: SQLiteDatabase? = null

    fun isInstalled(): Boolean = dbFile.exists() && dbFile.length() > MIN_DB_BYTES

    private fun closeDbLocked() {
        synchronized(this) {
            runCatching { db?.close() }
            db = null
        }
    }

    private fun openDbLocked(): SQLiteDatabase? {
        if (!isInstalled()) return null
        db?.let { if (it.isOpen) return it }
        synchronized(this) {
            if (!isInstalled()) return null
            db?.let { if (it.isOpen) return it }
            val candidate = runCatching {
                SQLiteDatabase.openDatabase(
                    dbFile.absolutePath,
                    null,
                    SQLiteDatabase.OPEN_READONLY,
                )
            }.onFailure {
                Log.w(TAG, "Failed opening $DB_NAME", it)
            }.getOrNull() ?: return null
            if (candidate.version < DB_VERSION) {
                candidate.close()
                return null
            }
            return candidate.also { db = it }
        }
    }

    suspend fun downloadPack(
        onProgress: (downloaded: Long, total: Long) -> Unit = { _, _ -> },
    ): Boolean = withContext(Dispatchers.IO) {
        packMutex.withLock {
            closeDbLocked()
            val ok = HttpCache.downloadGzipToFile(
                urlStr = PACK_URL,
                dest = dbFile,
                minBytes = MIN_DB_BYTES,
                readTimeoutMs = 90_000,
                expectedSha256 = PACK_SHA256,
                onProgress = onProgress,
            )
            if (ok) {
                openDbLocked() != null
            } else {
                false
            }
        }
    }

    suspend fun deletePack() = withContext(Dispatchers.IO) {
        packMutex.withLock {
            closeDbLocked()
            if (dbFile.exists()) dbFile.delete()
        }
    }

    suspend fun getCollections(): List<HadithCollection> = withContext(Dispatchers.IO) {
        val database = openDbLocked() ?: return@withContext emptyList()
        val sql = """
            SELECT collection, COUNT(*) AS total, COUNT(DISTINCT book_number) AS books
            FROM hadiths
            GROUP BY collection
            ORDER BY CASE collection WHEN 'bukhari' THEN 0 WHEN 'muslim' THEN 1 ELSE 2 END
        """.trimIndent()
        database.rawQuery(sql, null).use { c ->
            buildList {
                while (c.moveToNext()) {
                    val id = c.getString(0)
                    add(
                        HadithCollection(
                            id = id,
                            nameEn = collectionNameEn(id),
                            nameAr = collectionNameAr(id),
                            hadithCount = c.getInt(1),
                            bookCount = c.getInt(2),
                        ),
                    )
                }
            }
        }
    }

    suspend fun getBooks(collection: String): List<HadithBook> = withContext(Dispatchers.IO) {
        val database = openDbLocked() ?: return@withContext emptyList()
        val sql = """
            SELECT book_number, book_name_en, COUNT(*) AS cnt
            FROM hadiths
            WHERE collection = ?
            GROUP BY book_number, book_name_en
            ORDER BY book_number
        """.trimIndent()
        database.rawQuery(sql, arrayOf(collection)).use { c ->
            buildList {
                while (c.moveToNext()) {
                    val bookNum = c.getInt(0)
                    val rawName = c.getString(1)?.trim().orEmpty()
                    add(
                        HadithBook(
                            collection = collection,
                            bookNumber = bookNum,
                            nameEn = rawName.ifBlank { if (collection == "bukhari" && bookNum == 0) "Uncategorized" else "Book $bookNum" },
                            hadithCount = c.getInt(2),
                        ),
                    )
                }
            }
        }
    }

    suspend fun getHadithsByBook(collection: String, bookNumber: Int): List<Hadith> = withContext(Dispatchers.IO) {
        val database = openDbLocked() ?: return@withContext emptyList()
        val sql = """
            SELECT collection, hadith_number, book_number, book_name_en, hadith_in_book, text_en, text_ar
            FROM hadiths
            WHERE collection = ? AND book_number = ?
            ORDER BY hadith_number
        """.trimIndent()
        database.rawQuery(sql, arrayOf(collection, bookNumber.toString())).use { c ->
            buildList {
                while (c.moveToNext()) add(readHadith(c))
            }
        }
    }

    suspend fun getHadith(collection: String, hadithNumber: Double): Hadith? = withContext(Dispatchers.IO) {
        val database = openDbLocked() ?: return@withContext null
        val sql = """
            SELECT collection, hadith_number, book_number, book_name_en, hadith_in_book, text_en, text_ar
            FROM hadiths
            WHERE collection = ? AND hadith_number = ?
            LIMIT 1
        """.trimIndent()
        database.rawQuery(sql, arrayOf(collection, hadithNumber.toString())).use { c ->
            if (c.moveToFirst()) readHadith(c) else null
        }
    }

    suspend fun search(query: String, collection: String? = null, limit: Int = 20): List<Hadith> = withContext(Dispatchers.IO) {
        val database = openDbLocked() ?: return@withContext emptyList()
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return@withContext emptyList()

        // Direct numeric lookup (e.g. "1" or "196")
        val asNumber = trimmed.toDoubleOrNull()
        if (asNumber != null && asNumber > 0) {
            val sql = if (collection != null) {
                """
                SELECT collection, hadith_number, book_number, book_name_en, hadith_in_book, text_en, text_ar
                FROM hadiths
                WHERE collection = ? AND hadith_number = ?
                LIMIT ?
                """.trimIndent()
            } else {
                """
                SELECT collection, hadith_number, book_number, book_name_en, hadith_in_book, text_en, text_ar
                FROM hadiths
                WHERE hadith_number = ?
                ORDER BY CASE collection WHEN 'bukhari' THEN 0 ELSE 1 END
                LIMIT ?
                """.trimIndent()
            }
            val args = if (collection != null) {
                arrayOf(collection, asNumber.toString(), limit.toString())
            } else {
                arrayOf(asNumber.toString(), limit.toString())
            }
            return@withContext runCatching {
                database.rawQuery(sql, args).use { c ->
                    buildList { while (c.moveToNext()) add(readHadith(c)) }
                }
            }.getOrDefault(emptyList())
        }

        val safeFts = normalizeArabic(trimmed)
            .replace(Regex("""["'*^:()\-]"""), " ")
            .split(Regex("""\s+"""))
            .filter { it.isNotBlank() }
            .joinToString(" ") { "\"$it\"*" }

        if (safeFts.isEmpty()) return@withContext emptyList()

        val filter = if (collection != null) "AND h.collection = ?" else ""
        val sql = """
            SELECT h.collection, h.hadith_number, h.book_number, h.book_name_en, h.hadith_in_book, h.text_en, h.text_ar
            FROM hadiths_fts
            JOIN hadiths h ON h.rowid = hadiths_fts.rowid
            WHERE hadiths_fts MATCH ? $filter
            ORDER BY bm25(hadiths_fts)
            LIMIT ?
        """.trimIndent()

        val args = if (collection != null) {
            arrayOf(safeFts, collection, limit.toString())
        } else {
            arrayOf(safeFts, limit.toString())
        }

        runCatching {
            database.rawQuery(sql, args).use { c ->
                buildList { while (c.moveToNext()) add(readHadith(c)) }
            }
        }.onFailure {
            Log.w(TAG, "Hadith FTS search failed for query=$safeFts", it)
        }.getOrDefault(emptyList())
    }

    private fun readHadith(c: Cursor): Hadith {
        val collection = c.getString(0)
        val bookNumber = c.getInt(2)
        val rawBookName = c.getString(3)?.trim().orEmpty()
        return Hadith(
            collection = collection,
            hadithNumber = c.getDouble(1),
            bookNumber = bookNumber,
            bookNameEn = rawBookName.ifBlank { if (collection == "bukhari" && bookNumber == 0) "Uncategorized" else "Book $bookNumber" },
            hadithInBook = if (c.isNull(4)) null else c.getInt(4),
            textEn = c.getString(5),
            textAr = c.getString(6),
        )
    }

    companion object {
        const val DB_NAME = "hadith_core.db"
        const val DB_VERSION = 1
        const val PACK_SIZE_LABEL = "13.6 MB"
        private const val MIN_DB_BYTES = 1_000_000L
        private const val PACK_URL =
            "https://github.com/jaheent/alqurandata/releases/download/data-v1/hadith_core.db.gz"
        private const val PACK_SHA256 =
            "a1eb109e4c5cd74321996c6afcfc10f57fb9970d82ea37c8ffb1282d90ddec8b"
        private const val TAG = "HadithRepository"

        fun collectionNameEn(id: String): String = when (id) {
            "bukhari" -> "Sahih al-Bukhari"
            "muslim" -> "Sahih Muslim"
            else -> id.replaceFirstChar { it.uppercase() }
        }

        fun collectionNameAr(id: String): String = when (id) {
            "bukhari" -> "صحيح البخاري"
            "muslim" -> "صحيح مسلم"
            else -> id
        }
    }
}
