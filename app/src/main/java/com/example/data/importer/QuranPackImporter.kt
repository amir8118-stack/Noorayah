package com.example.data.importer

import android.content.Context
import android.net.Uri
import com.example.core.QuranMetadata
import com.example.core.QuranTextNormalizer
import com.example.core.Sha256Util
import com.example.data.db.AyahEntity
import com.example.data.db.QuranDao
import com.example.data.db.TranslationEntity
import com.example.data.db.TranslationTextEntity
import com.example.data.db.UserDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

sealed interface ImportResult {
    data class Success(val importedCount: Int, val sha256: String, val messageFa: String) : ImportResult
    data class Error(val messageFa: String) : ImportResult
}

/**
 * Imports verified Quran text or Persian translations supplied directly by the user/developer
 * via Android's zero-permission Storage Access Framework (OpenDocument).
 * Supports Tanzil pipe-delimited format (`surah|ayah|text`) and structured JSON arrays.
 * Validates 114 surahs / 6,236 ayahs integrity and computes SHA-256 checksum.
 */
class QuranPackImporter(
    private val context: Context,
    private val quranDao: QuranDao,
    private val userDao: UserDao
) {
    suspend fun importQuranFromUri(uri: Uri): ImportResult = withContext(Dispatchers.IO) {
        try {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return@withContext ImportResult.Error("خواندن فایل انتخاب‌شده ممکن نشد.")
            val sha = Sha256Util.sha256Hex(bytes)
            val content = bytes.toString(Charsets.UTF_8).trimStart('\uFEFF')
            val ayahs = if (content.trimStart().startsWith("[") || content.trimStart().startsWith("{")) {
                parseQuranJson(content)
            } else {
                parseTanzilPipeText(content)
            }

            if (ayahs.isEmpty()) {
                return@withContext ImportResult.Error("قالب فایل شناسایی نشد. فرمت مجاز: متن ساده Tanzil (surah|ayah|text) یا JSON.")
            }

            val distinctSurahs = ayahs.map { it.surahNumber }.toSet().size
            if (distinctSurahs != QuranMetadata.TOTAL_SURAHS || ayahs.size != QuranMetadata.TOTAL_AYAHS) {
                return@withContext ImportResult.Error(
                    "فایل ناقص است: $distinctSurahs سوره و ${ayahs.size} آیه یافت شد. نسخه معتبر باید ۱۱۴ سوره و ۶۲۳۶ آیه داشته باشد."
                )
            }

            val wrongStructure = ayahs.map { it.surahNumber to it.ayahNumber }.toSet().size != ayahs.size ||
                ayahs.groupBy { it.surahNumber }.any { (surah, list) ->
                    list.size != QuranMetadata.surahByNumber(surah).ayahCount ||
                        list.any { it.ayahNumber > list.size }
                }
            if (wrongStructure) {
                return@withContext ImportResult.Error("ساختار فایل درست نیست: آیه تکراری یا تعداد آیات یک سوره اشتباه است.")
            }

            QuranDatabaseSeedHelper.ensureSurahsAndInsert(quranDao, ayahs)
            ImportResult.Success(
                importedCount = ayahs.size,
                sha256 = sha,
                messageFa = "متن کامل قرآن (۱۱۴ سوره، ۶۲۳۶ آیه) با موفقیت وارد و راستی‌آزمایی شد."
            )
        } catch (e: Exception) {
            ImportResult.Error("خطا در وارد کردن فایل قرآن: ${e.localizedMessage ?: "نامشخص"}")
        }
    }

    suspend fun importTranslationFromUri(
        uri: Uri,
        translationId: String,
        translationName: String,
        type: String = "translation"
    ): ImportResult = withContext(Dispatchers.IO) {
        try {
            val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: return@withContext ImportResult.Error("خواندن فایل ترجمه ممکن نشد.")
            val sha = Sha256Util.sha256Hex(bytes)
            val content = bytes.toString(Charsets.UTF_8).trimStart('\uFEFF')
            val rows = parseTranslationContent(content, translationId)
            if (rows.map { it.ayahId }.toSet().size != QuranMetadata.TOTAL_AYAHS) {
                return@withContext ImportResult.Error("فایل ترجمه ناقص است؛ باید هر ۶۲۳۶ آیه را داشته باشد.")
            }
            userDao.insertTranslations(
                listOf(TranslationEntity(translationId, translationName, type, 1, true))
            )
            userDao.insertTranslationTexts(rows)
            ImportResult.Success(
                importedCount = rows.size,
                sha256 = sha,
                messageFa = "ترجمه «$translationName» (${rows.size} آیه) با موفقیت ذخیره شد."
            )
        } catch (e: Exception) {
            ImportResult.Error("خطا در وارد کردن ترجمه: ${e.localizedMessage ?: "نامشخص"}")
        }
    }

    internal fun parseTanzilPipeText(content: String): List<AyahEntity> {
        val result = ArrayList<AyahEntity>(QuranMetadata.TOTAL_AYAHS)
        content.lineSequence().forEach { line ->
            val trimmed = line.trim()
            if (trimmed.isEmpty() || trimmed.startsWith("#")) return@forEach
            val parts = trimmed.split('|', limit = 3)
            if (parts.size != 3) return@forEach
            val surah = parts[0].toIntOrNull() ?: return@forEach
            val ayah = parts[1].toIntOrNull() ?: return@forEach
            val text = parts[2].trim()
            if (surah !in 1..QuranMetadata.TOTAL_SURAHS || ayah < 1 || text.isEmpty()) return@forEach
            val globalId = QuranMetadata.globalAyahId(surah, ayah)
            result.add(
                AyahEntity(
                    id = globalId,
                    surahNumber = surah,
                    ayahNumber = ayah,
                    juzNumber = QuranMetadata.juzForGlobalId(globalId),
                    pageNumber = QuranMetadata.approxPageForGlobalId(globalId),
                    textUthmani = text,
                    textSearch = QuranTextNormalizer.normalizeForSearch(text)
                )
            )
        }
        return result
    }

    private fun parseQuranJson(content: String): List<AyahEntity> {
        val trimmed = content.trim()
        val array = if (trimmed.startsWith("[")) JSONArray(trimmed)
        else JSONObject(trimmed).optJSONArray("ayahs") ?: JSONArray()
        val result = ArrayList<AyahEntity>(array.length())
        for (i in 0 until array.length()) {
            val obj = array.getJSONObject(i)
            val surah = obj.optInt("surah_number", obj.optInt("surah", 0))
            val ayah = obj.optInt("ayah_number", obj.optInt("ayah", 0))
            val text = obj.optString("text_uthmani", obj.optString("text", "")).trim()
            if (surah !in 1..QuranMetadata.TOTAL_SURAHS || ayah < 1 || text.isEmpty()) continue
            val globalId = QuranMetadata.globalAyahId(surah, ayah)
            result.add(
                AyahEntity(
                    id = globalId,
                    surahNumber = surah,
                    ayahNumber = ayah,
                    juzNumber = obj.optInt("juz_number", QuranMetadata.juzForGlobalId(globalId)),
                    pageNumber = obj.optInt("page_number", QuranMetadata.approxPageForGlobalId(globalId)),
                    textUthmani = text,
                    textSearch = QuranTextNormalizer.normalizeForSearch(text)
                )
            )
        }
        return result
    }

    private fun parseTranslationContent(content: String, translationId: String): List<TranslationTextEntity> {
        val rows = ArrayList<TranslationTextEntity>(QuranMetadata.TOTAL_AYAHS)
        val trimmed = content.trim()
        if (trimmed.startsWith("[") || trimmed.startsWith("{")) {
            val array = if (trimmed.startsWith("[")) JSONArray(trimmed)
            else JSONObject(trimmed).optJSONArray("ayahs") ?: JSONArray()
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val id = if (obj.has("ayah_id")) obj.getInt("ayah_id")
                else if (obj.has("id")) obj.getInt("id")
                else {
                    val s = obj.optInt("surah", 0)
                    val a = obj.optInt("ayah", 0)
                    if (s > 0 && a > 0) QuranMetadata.globalAyahId(s, a) else 0
                }
                val text = obj.optString("text", "").trim()
                if (id in 1..QuranMetadata.TOTAL_AYAHS && text.isNotEmpty()) {
                    rows.add(TranslationTextEntity(translationId, id, text))
                }
            }
        } else {
            content.lineSequence().forEach { line ->
                val t = line.trim()
                if (t.isEmpty() || t.startsWith("#")) return@forEach
                val parts = t.split('|', limit = 3)
                if (parts.size != 3) return@forEach
                val surah = parts[0].toIntOrNull() ?: return@forEach
                val ayah = parts[1].toIntOrNull() ?: return@forEach
                val text = parts[2].trim()
                if (surah in 1..QuranMetadata.TOTAL_SURAHS && ayah >= 1 && text.isNotEmpty()) {
                    rows.add(
                        TranslationTextEntity(
                            translationId,
                            QuranMetadata.globalAyahId(surah, ayah),
                            text
                        )
                    )
                }
            }
        }
        return rows
    }
}

private object QuranDatabaseSeedHelper {
    suspend fun ensureSurahsAndInsert(dao: QuranDao, ayahs: List<AyahEntity>) {
        com.example.data.db.QuranDatabase.seedSurahs(dao)
        dao.insertAyahs(ayahs)
    }
}
