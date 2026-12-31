package com.quran.space.data

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

data class SurahMeta(
    val number: Int,
    val nameAr: String,
    val nameEn: String,
    val revelationLabel: String, // Makki / Madani
    val ayahCount: Int,
    val juzStart: Int,
    val juzEnd: Int,
) {
    val juzSpanLabel: String
        get() = if (juzStart == juzEnd) "Juz $juzStart" else "Juz $juzStart–$juzEnd"
}

data class SurahAyah(
    val ayah: Int,
    val key: String,
    val arabicUthmani: String,
    val tajweedText: String,
    val englishSahih: String = "",
)

data class Ayah(
    val id: Int,
    val surah: Int,
    val ayah: Int,
    val key: String,
    val surahNameEn: String,
    val surahNameAr: String,
    val arabicUthmani: String,
    val englishSahih: String,
    val roots: List<String>,
)

/**
 * Direct read-only SQLite repository pinned to Dispatchers.IO so the UI thread
 * never blocks on asset copy, surah loading, or FTS5 search.
 */
class QuranRepository(context: Context) {

    private val appContext = context.applicationContext
    private val dbFile: File
        get() = File(appContext.noBackupFilesDir, DB_NAME)

    @Volatile
    private var db: SQLiteDatabase? = null

    private fun copyAssetDb() {
        dbFile.parentFile?.mkdirs()
        val tmp = File(dbFile.parentFile, "$DB_NAME.tmp")
        appContext.assets.open(DB_NAME).use { input ->
            tmp.outputStream().use { output -> input.copyTo(output) }
        }
        if (!tmp.renameTo(dbFile)) {
            tmp.delete()
            error("Failed to install $DB_NAME")
        }
    }

    private fun openDbLocked(): SQLiteDatabase {
        db?.let { if (it.isOpen) return it }
        synchronized(this) {
            db?.let { if (it.isOpen) return it }
            if (!dbFile.exists()) {
                copyAssetDb()
            }
            var candidate = SQLiteDatabase.openDatabase(
                dbFile.absolutePath,
                null,
                SQLiteDatabase.OPEN_READONLY,
            )
            // Refresh bundled DB when schema/content version bumps (e.g. v2 adds tajweed_text)
            if (candidate.version < DB_VERSION) {
                candidate.close()
                copyAssetDb()
                candidate = SQLiteDatabase.openDatabase(
                    dbFile.absolutePath,
                    null,
                    SQLiteDatabase.OPEN_READONLY,
                )
            }
            return candidate.also { db = it }
        }
    }

    suspend fun warmUp() = withContext(Dispatchers.IO) {
        openDbLocked()
    }

    suspend fun getAllSurahsWithJuz(): List<SurahMeta> = withContext(Dispatchers.IO) {
        val sql = """
            SELECT s.number, s.name_ar, s.name_en, s.revelation_type, s.ayah_count,
                   MIN(a.juz) AS juz_start, MAX(a.juz) AS juz_end
            FROM surahs s
            JOIN ayahs a ON a.surah = s.number
            GROUP BY s.number
            ORDER BY s.number
        """.trimIndent()
        openDbLocked().rawQuery(sql, null).use { c ->
            buildList {
                while (c.moveToNext()) {
                    val rev = c.getString(3)
                    add(
                        SurahMeta(
                            number = c.getInt(0),
                            nameAr = c.getString(1),
                            nameEn = c.getString(2),
                            revelationLabel = if (rev.equals("Meccan", ignoreCase = true)) "Makki" else "Madani",
                            ayahCount = c.getInt(4),
                            juzStart = c.getInt(5),
                            juzEnd = c.getInt(6),
                        ),
                    )
                }
            }
        }
    }

    suspend fun getSurahPages(surahNumber: Int): List<Int> = withContext(Dispatchers.IO) {
        val sql = "SELECT DISTINCT page FROM ayahs WHERE surah = ? ORDER BY page"
        val base = openDbLocked().rawQuery(sql, arrayOf(surahNumber.toString())).use { c ->
            buildList {
                while (c.moveToNext()) add(c.getInt(0))
            }
        }
        val extra = MADANI_1441_EXTRA_SURAH_PAGES[surahNumber]
        if (extra != null && extra !in base) (base + extra).sorted() else base
    }

    suspend fun getSharedPages(): Set<Int> = withContext(Dispatchers.IO) {
        val sql = "SELECT page FROM ayahs GROUP BY page HAVING COUNT(DISTINCT surah) > 1"
        val base = openDbLocked().rawQuery(sql, null).use { c ->
            buildSet {
                while (c.moveToNext()) add(c.getInt(0))
            }
        }
        base + MADANI_1441_EXTRA_SHARED_PAGES
    }

    suspend fun getSurahArabicAyahs(surahNumber: Int): List<SurahAyah> = withContext(Dispatchers.IO) {
        val sql = """
            SELECT ayah, key, arabic_uthmani, tajweed_text, english_sahih
            FROM ayahs
            WHERE surah = ?
            ORDER BY ayah
        """.trimIndent()
        openDbLocked().rawQuery(sql, arrayOf(surahNumber.toString())).use { c ->
            buildList {
                while (c.moveToNext()) {
                    add(
                        SurahAyah(
                            ayah = c.getInt(0),
                            key = c.getString(1),
                            arabicUthmani = c.getString(2),
                            tajweedText = c.getString(3),
                            englishSahih = c.getString(4) ?: "",
                        ),
                    )
                }
            }
        }
    }

    suspend fun getAyahsByKeys(keys: List<String>): Map<String, Ayah> = withContext(Dispatchers.IO) {
        if (keys.isEmpty()) return@withContext emptyMap()
        val placeholders = keys.joinToString(",") { "?" }
        val sql = """
            SELECT a.id, a.surah, a.ayah, a.key, s.name_en, s.name_ar,
                   a.arabic_uthmani, a.english_sahih, COALESCE(r.roots, '')
            FROM ayahs a
            JOIN surahs s ON a.surah = s.number
            LEFT JOIN ayah_roots r ON r.ayah_key = a.key
            WHERE a.key IN ($placeholders)
        """.trimIndent()
        openDbLocked().rawQuery(sql, keys.toTypedArray()).use { c ->
            buildMap {
                while (c.moveToNext()) {
                    val ayah = readAyah(c)
                    put(ayah.key, ayah)
                }
            }
        }
    }

    suspend fun search(query: String, limit: Int = 12): List<Ayah> = withContext(Dispatchers.IO) {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return@withContext emptyList()

        if (trimmed.matches(Regex("""^\d{1,3}:\d{1,3}$"""))) {
            return@withContext getAyahsByKeys(listOf(trimmed)).values.toList()
        }

        val safeFts = normalizeArabic(trimmed)
            .replace(Regex("""["'*^:()\-]"""), " ")
            .split(Regex("""\s+"""))
            .filter { it.isNotBlank() }
            .joinToString(" ") { "\"$it\"*" }

        if (safeFts.isEmpty()) return@withContext emptyList()

        val sql = """
            SELECT a.id, a.surah, a.ayah, a.key, s.name_en, s.name_ar,
                   a.arabic_uthmani, a.english_sahih, COALESCE(r.roots, '')
            FROM ayahs_fts
            JOIN ayahs a ON a.key = ayahs_fts.key
            JOIN surahs s ON a.surah = s.number
            LEFT JOIN ayah_roots r ON r.ayah_key = a.key
            WHERE ayahs_fts MATCH ?
            LIMIT ?
        """.trimIndent()

        val ftsHits = runCatching {
            openDbLocked().rawQuery(sql, arrayOf(safeFts, limit.toString())).use { c ->
                buildList {
                    while (c.moveToNext()) add(readAyah(c))
                }
            }
        }.getOrDefault(emptyList())

        if (ftsHits.isNotEmpty()) return@withContext ftsHits

        // Safe fallback when FTS5 isn't available or misses unindexed Arabic forms
        val like = "%${normalizeArabic(trimmed)}%"
        val fallbackSql = """
            SELECT a.id, a.surah, a.ayah, a.key, s.name_en, s.name_ar,
                   a.arabic_uthmani, a.english_sahih, COALESCE(r.roots, '')
            FROM ayahs a
            JOIN surahs s ON a.surah = s.number
            LEFT JOIN ayah_roots r ON r.ayah_key = a.key
            WHERE a.arabic_clean LIKE ? OR a.english_sahih LIKE ? OR a.key = ?
            LIMIT ?
        """.trimIndent()

        runCatching {
            openDbLocked().rawQuery(fallbackSql, arrayOf(like, "%$trimmed%", trimmed, limit.toString())).use { c ->
                buildList {
                    while (c.moveToNext()) add(readAyah(c))
                }
            }
        }.getOrDefault(emptyList())
    }

    private fun readAyah(c: android.database.Cursor): Ayah {
        val rawRoots = c.getString(8)
        return Ayah(
            id = c.getInt(0),
            surah = c.getInt(1),
            ayah = c.getInt(2),
            key = c.getString(3),
            surahNameEn = c.getString(4),
            surahNameAr = c.getString(5),
            arabicUthmani = c.getString(6),
            englishSahih = c.getString(7),
            roots = if (rawRoots.isBlank()) emptyList() else rawRoots.split(",").filter { it.isNotBlank() },
        )
    }

    companion object {
        const val DB_NAME = "quran_core.db"
        const val DB_VERSION = 2
        const val BISMILLAH_PREFIX = "بِسْمِ ٱللَّهِ ٱلرَّحْمَٰنِ ٱلرَّحِيمِ "

        // Verified against all 198 boundary pages of kfgqpc-1441/json:
        // These 6 surahs spill onto the next page in Madani 1441H vs older 1405H DB pagination.
        private val MADANI_1441_EXTRA_SURAH_PAGES = mapOf(
            80 to 586,
            84 to 590,
            88 to 593,
            90 to 595,
            94 to 597,
            96 to 598,
        )
        private val MADANI_1441_EXTRA_SHARED_PAGES = setOf(586, 590, 593)
    }
}
