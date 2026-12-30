package com.ungker.ungkeh

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import android.util.Log
import androidx.core.content.edit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.FileOutputStream
import java.io.File
import kotlin.random.Random

data class Chapter(val id: Int, val name: String, val nameLatin: String, val content: String)

data class ChapterMeta(
    val id        : Int,
    val name      : String,
    val nameLatin : String,
    val verseCount: Int,
    /** Halaman mushaf tempat surat ini dimulai. */
    val halaman   : Int
)

/** [tajwid]: ruas berwarna "awal,akhir,kode" dipisah spasi; kodenya di [Tajwid]. Disusun oleh tools/buat_quran.py. */
data class Verse(val surahId: Int, val ayahId: Int, val text: String, val surahName: String, val tajwid: String = "")

class QuranDatabaseHelper(context: Context) : SQLiteOpenHelper(context.applicationContext, DATABASE_NAME, null, DATABASE_VERSION) {

    private val appContext = context.applicationContext

    companion object {
        private const val TAG = "QuranDBHelper"
        private const val DATABASE_NAME = "quran.sqlite"
        private const val DATABASE_VERSION = 3
        private const val LONG_VERSE_THRESHOLD = 12

        private val HARAKAT_REGEX     = Regex("[\u0640\u064B-\u0652\u0670\u06D6-\u06ED]")
        private val ALEF_REGEX        = Regex("[\u0623\u0625\u0622\u0623]") 
        private val YA_REGEX          = Regex("[\u0649\u064A]") 
        private val PUNCT_REGEX       = Regex("[\u060C\u061B\u061F,.!?;:]")
        private val STOP_MARKS_REGEX  = Regex("[\u06D6-\u06ED\u0615]")
        private val SPACES_REGEX      = Regex("\\s+")
        private val VERSE_SPLIT_REGEX = Regex("\\[\\d+\\]")

        private val MUQATTAAT_MAP = mapOf(
            "ألف" to "ا", "الف" to "ا", "لام" to "ل", "ميم" to "م", "صاد" to "ص", "ص" to "ص",
            "عين" to "ع", "قاف" to "ق", "كاف" to "ك", "هاء" to "ه", "ها" to "ه",
            "ياء" to "ي", "يا" to "ي", "طاء" to "ط", "طا" to "ط", "سين" to "س",
            "حاء" to "ح", "حا" to "ح", "راء" to "ر", "ra" to "ر"
        )

        val SURAH_JUZ_START = (78..114).associateWith { 1 }
    }

    @Synchronized
    private fun prepareAssets() {
        copyDb(DATABASE_NAME)
        appContext.deleteDatabase("quranpages.sqlite") // versi lama; halamannya kini ada di tabel ayat
    }

    override fun getReadableDatabase(): SQLiteDatabase {
        prepareAssets()
        return super.getReadableDatabase()
    }

    override fun getWritableDatabase(): SQLiteDatabase {
        prepareAssets()
        return super.getWritableDatabase()
    }

    private fun copyDb(dbName: String) {
        val dbPath = appContext.getDatabasePath(dbName)
        val sp = appContext.getSharedPreferences("quran_db_prefs", Context.MODE_PRIVATE)
        val lastVersion = sp.getInt("${dbName}_version", 0)

        if (!dbPath.exists() || lastVersion < DATABASE_VERSION) {
            try {
                dbPath.parentFile?.mkdirs()
                appContext.assets.open(dbName).use { inputStream ->
                    FileOutputStream(dbPath).use { outputStream ->
                        inputStream.copyTo(outputStream)
                    }
                }
                sp.edit { putInt("${dbName}_version", DATABASE_VERSION) }
                Log.d(TAG, "Database $dbName berhasil disalin.")
            } catch (e: Exception) {
                Log.e(TAG, "Gagal copy database $dbName: ${e.message}", e)
            }
        }
    }

    override fun onCreate(db: SQLiteDatabase?) {}
    override fun onUpgrade(db: SQLiteDatabase?, oldVersion: Int, newVersion: Int) {}

    fun getAllChaptersMeta(): List<ChapterMeta> {
        val chapters = mutableListOf<ChapterMeta>()
        try {
            val db = readableDatabase
            db.rawQuery("SELECT id, name_ar, name_pron_en, verses_number, halaman FROM chapters JOIN ayat ON surat = id AND ayat = 1 ORDER BY id ASC", null).use { cursor ->
                while (cursor.moveToNext()) {
                    chapters.add(ChapterMeta(cursor.getInt(0), cursor.getString(1) ?: "", cursor.getString(2) ?: "", cursor.getInt(3).coerceAtLeast(1), cursor.getInt(4)))
                }
            }
        } catch (e: Exception) { Log.e(TAG, "getAllChaptersMeta error: ${e.message}", e) }
        return chapters
    }

    suspend fun getVersesByPage(pageNumber: Int): List<Verse> = bacaAyat("a.halaman = ?", pageNumber)

    /** Basmalah pembuka surat, yaitu Al-Fatihah ayat 1. */
    suspend fun getBismillah(): Verse? = bacaAyat("a.surat = 1 AND a.ayat = ?", 1).firstOrNull()

    private suspend fun bacaAyat(syarat: String, nilai: Int): List<Verse> = withContext(Dispatchers.IO) {
        readableDatabase.rawQuery(
            "SELECT a.surat, a.ayat, a.teks, c.name_ar, a.tajwid FROM ayat a JOIN chapters c ON c.id = a.surat WHERE $syarat ORDER BY a.surat, a.ayat",
            arrayOf(nilai.toString())
        ).use { k -> List(k.count) { k.moveToPosition(it); Verse(k.getInt(0), k.getInt(1), k.getString(2), k.getString(3), k.getString(4)) } }
    }

    fun getQuizVerses(surahId: Int, fromAyah: Int = 1, toAyah: Int = Int.MAX_VALUE, maxCount: Int = 10): Pair<String, List<String>> {
        return try {
            val (nameAr, allVerses) = getVersesFromSurah(surahId)
            if (allVerses.isEmpty()) return "Surah" to emptyList()
            val endIdx = minOf(toAyah, allVerses.size)
            if (endIdx < 1) return nameAr to emptyList()
            val startIdx = (fromAyah - 1).coerceIn(0, endIdx - 1)
            val rangeVerses = allVerses.subList(startIdx, endIdx)
            fun arabWordCount(verse: String): Int = verse.split(Regex("\\s+")).count { token -> token.any { c -> c.code in 0x0621..0x064A } }
            val selected = rangeVerses.filter { arabWordCount(it) in 2..15 }.shuffled().take(maxCount)
            nameAr to if (selected.isEmpty()) rangeVerses.take(maxCount) else selected
        } catch (e: Exception) { "Surah" to emptyList() }
    }

    fun getVersesFromSurah(surahId: Int): Pair<String, List<String>> {
        return try {
            val db = readableDatabase
            db.rawQuery("SELECT name_ar, content FROM chapters WHERE id = ?", arrayOf(surahId.toString())).use { cursor ->
                if (cursor.moveToFirst()) {
                    val verses = (cursor.getString(1) ?: "").split(VERSE_SPLIT_REGEX).filter { it.isNotBlank() }.map { it.trim() }
                    (cursor.getString(0) ?: "Surah") to verses
                } else "Surah" to emptyList()
            }
        } catch (e: Exception) { "Surah" to emptyList() }
    }

    fun normalizeArabic(text: String): String {
        return text.replace(HARAKAT_REGEX, "").replace(ALEF_REGEX, "ا").replace(YA_REGEX, "ي").replace("ة", "ه").replace("ک", "ك").replace(PUNCT_REGEX, "").replace(SPACES_REGEX, " ").trim()
    }

    fun cleanVerseForQuiz(text: String): String {
        return text.replace(STOP_MARKS_REGEX, "").replace(PUNCT_REGEX, "").replace(SPACES_REGEX, " ").trim()
    }

    suspend fun getRandomShortVerseJuz30(): Pair<String, String> = withContext(Dispatchers.IO) {
        val allVersesInJuz30 = mutableListOf<Pair<String, String>>()
        for (surahId in SURAH_JUZ_START.keys) {
            val (surahName, verses) = getVersesFromSurah(surahId)
            verses.forEach { verseText ->
                if (verseText.split(SPACES_REGEX).count { it.isNotBlank() } < LONG_VERSE_THRESHOLD) {
                    allVersesInJuz30.add(surahName to verseText)
                }
            }
        }
        return@withContext allVersesInJuz30.randomOrNull() ?: getRandomVerse()
    }

    suspend fun getRandomVerseSet(): Pair<String, List<String>> = withContext(Dispatchers.IO) {
        val allChapters = getAllChaptersMeta()
        if (allChapters.isEmpty()) return@withContext Pair("Surah", emptyList())
        
        var randomSurahMeta = allChapters.random()
        var (surahName, allVerses) = getVersesFromSurah(randomSurahMeta.id)
        
        // Filter verses that are too long (> 30 words)
        var filteredVerses = allVerses.filter { it.split(Regex("\\s+")).size <= 30 }
        
        // If the surah has no short verses, try another surah (max 10 attempts to avoid infinite loop)
        var attempts = 0
        while (filteredVerses.isEmpty() && attempts < 10) {
            randomSurahMeta = allChapters.random()
            val nextData = getVersesFromSurah(randomSurahMeta.id)
            surahName = nextData.first
            allVerses = nextData.second
            filteredVerses = allVerses.filter { it.split(Regex("\\s+")).size <= 30 }
            attempts++
        }

        if (filteredVerses.isEmpty()) return@withContext Pair(surahName, emptyList())
        
        val targetCount = Random.nextInt(3, 6)
        val startIndex = Random.nextInt(0, filteredVerses.size)
        
        val resultVerses = mutableListOf<String>()
        val takeFromFirst = minOf(targetCount, filteredVerses.size - startIndex)
        resultVerses.addAll(filteredVerses.subList(startIndex, startIndex + takeFromFirst))
        
        var finalSurahName = surahName
        
        // For the next surah in a set, also apply the 30-word limit
        if (resultVerses.size < targetCount && randomSurahMeta.id < 114) {
            val (nextSurahName, nextVerses) = getVersesFromSurah(randomSurahMeta.id + 1)
            val filteredNext = nextVerses.filter { it.split(Regex("\\s+")).size <= 30 }
            if (filteredNext.isNotEmpty()) {
                finalSurahName = "$surahName & $nextSurahName"
                if (randomSurahMeta.id + 1 != 9) { // Next surah is not At-Tawbah
                    resultVerses.add("بِسْمِ اللَّهِ الرَّحْمَنِ الرَّحِيمِ")
                }
                val remainingNeeded = targetCount - resultVerses.size
                if (remainingNeeded > 0) {
                    resultVerses.addAll(filteredNext.take(remainingNeeded))
                }
            }
        }
        
        return@withContext Pair(finalSurahName, resultVerses)
    }

    suspend fun getRandomVerse(): Pair<String, String> = withContext(Dispatchers.IO) {
        val allChapters = getAllChaptersMeta()
        if (allChapters.isEmpty()) return@withContext Pair("Al-Fatihah", "الحمد لله رب العالمين")
        
        var randomSurah = allChapters.random()
        var (surahName, allVerses) = getVersesFromSurah(randomSurah.id)
        var filteredVerses = allVerses.filter { it.split(Regex("\\s+")).size <= 30 }
        
        var attempts = 0
        while (filteredVerses.isEmpty() && attempts < 10) {
            randomSurah = allChapters.random()
            val nextData = getVersesFromSurah(randomSurah.id)
            surahName = nextData.first
            allVerses = nextData.second
            filteredVerses = allVerses.filter { it.split(Regex("\\s+")).size <= 30 }
            attempts++
        }
        
        if (filteredVerses.isEmpty()) return@withContext Pair("Al-Fatihah", "الحمد لله رب العالمين")
        return@withContext Pair(surahName, filteredVerses.random())
    }
}
