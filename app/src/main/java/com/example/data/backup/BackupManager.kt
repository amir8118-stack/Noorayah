package com.example.data.backup

import android.content.Context
import android.net.Uri
import com.example.data.db.BookmarkEntity
import com.example.data.db.KhatmaEntity
import com.example.data.db.ReadingHistoryEntity
import com.example.data.db.UserDao
import com.example.data.prefs.FontScalePreset
import com.example.data.prefs.ThemeMode
import com.example.data.prefs.UserPreferencesRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

sealed interface BackupResult {
    data class Success(val messageFa: String) : BackupResult
    data class Error(val messageFa: String) : BackupResult
}

/**
 * Portable JSON backup export/restore for khatmas, reading history, bookmarks, and preferences.
 * Works completely offline with no account required via Android SAF.
 */
class BackupManager(
    private val context: Context,
    private val userDao: UserDao,
    private val prefsRepo: UserPreferencesRepository
) {
    suspend fun exportToUri(uri: Uri): BackupResult = withContext(Dispatchers.IO) {
        try {
            val prefs = prefsRepo.getCurrent()
            val khatmas = userDao.getAllKhatmas()
            val history = userDao.getAllHistory()
            val bookmarks = userDao.getAllBookmarks()

            val root = JSONObject().apply {
                put("backup_version", 1)
                put("exported_at_epoch_ms", System.currentTimeMillis())
                put("prefs", JSONObject().apply {
                    put("cooldown_minutes", prefs.cooldownMinutes)
                    put("quiet_hours_enabled", prefs.quietHoursEnabled)
                    put("quiet_start_min", prefs.quietStartMin)
                    put("quiet_end_min", prefs.quietEndMin)
                    put("font_scale", prefs.fontScale.name)
                    put("translation_font_scale", prefs.translationFontScale.name)
                    put("theme_mode", prefs.themeMode.name)
                    put("show_translation_in_card", prefs.showTranslationInCard)
                    put("selected_text_tr_id", prefs.selectedTextTrId)
                    put("selected_reciter_id", prefs.selectedReciterId)
                    put("selected_audio_tr_id", prefs.selectedAudioTrId)
                    put("auto_play_audio", prefs.autoPlayAudio)
                    put("continuous_recitation", prefs.continuousRecitation)
                    put("wifi_only_download", prefs.wifiOnlyDownload)
                    put("daily_goal", prefs.dailyGoal)
                })
                put("khatmas", JSONArray().apply {
                    khatmas.forEach { k ->
                        put(JSONObject().apply {
                            put("uuid", k.uuid)
                            put("number", k.number)
                            put("start_ayah_id", k.startAyahId)
                            put("current_ayah_id", k.currentAyahId)
                            put("dedication", k.dedication ?: JSONObject.NULL)
                            put("started_at", k.startedAt)
                            put("completed_at", k.completedAt ?: JSONObject.NULL)
                            put("updated_at", k.updatedAt)
                        })
                    }
                })
                put("reading_history", JSONArray().apply {
                    history.forEach { h ->
                        put(JSONObject().apply {
                            put("uuid", h.uuid)
                            put("ayah_id", h.ayahId)
                            put("khatma_uuid", h.khatmaUuid)
                            put("read_at_epoch_ms", h.readAtEpochMs)
                            put("jalali_date", h.jalaliDate)
                        })
                    }
                })
                put("bookmarks", JSONArray().apply {
                    bookmarks.forEach { b ->
                        put(JSONObject().apply {
                            put("ayah_id", b.ayahId)
                            put("note", b.note ?: JSONObject.NULL)
                            put("created_at", b.createdAt)
                            put("updated_at", b.updatedAt)
                            put("deleted_at", b.deletedAt ?: JSONObject.NULL)
                        })
                    }
                })
            }

            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(root.toString(2).toByteArray(Charsets.UTF_8))
            } ?: return@withContext BackupResult.Error("ذخیره فایل پشتیبان ممکن نشد.")

            BackupResult.Success("پشتیبان‌گیری با موفقیت انجام شد (${history.size} سابقه قرائت، ${bookmarks.count { it.deletedAt == null }} نشان).")
        } catch (e: Exception) {
            BackupResult.Error("خطا در تهیه فایل پشتیبان: ${e.localizedMessage ?: "نامشخص"}")
        }
    }

    suspend fun importFromUri(uri: Uri): BackupResult = withContext(Dispatchers.IO) {
        try {
            val raw = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
                ?: return@withContext BackupResult.Error("خواندن فایل پشتیبان ممکن نشد.")
            val root = JSONObject(raw)
            if (root.optInt("backup_version", 0) < 1) {
                return@withContext BackupResult.Error("ساختار فایل پشتیبان معتبر نیست.")
            }

            root.optJSONArray("khatmas")?.let { arr ->
                val list = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    KhatmaEntity(
                        uuid = o.getString("uuid"),
                        number = o.getInt("number"),
                        startAyahId = o.getInt("start_ayah_id"),
                        currentAyahId = o.getInt("current_ayah_id"),
                        dedication = if (o.isNull("dedication")) null else o.optString("dedication"),
                        startedAt = o.getLong("started_at"),
                        completedAt = if (o.isNull("completed_at")) null else o.optLong("completed_at"),
                        updatedAt = o.getLong("updated_at"),
                        isSynced = false
                    )
                }
                userDao.insertKhatmas(list)
            }

            var historyCount = 0
            root.optJSONArray("reading_history")?.let { arr ->
                val list = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    ReadingHistoryEntity(
                        uuid = o.getString("uuid"),
                        ayahId = o.getInt("ayah_id"),
                        khatmaUuid = o.getString("khatma_uuid"),
                        readAtEpochMs = o.getLong("read_at_epoch_ms"),
                        jalaliDate = com.example.core.JalaliCalendar.toIsoKey(o.getLong("read_at_epoch_ms")),
                        isSynced = false
                    )
                }
                historyCount = list.size
                userDao.insertHistoryBatch(list)
            }

            root.optJSONArray("khatmas")?.let { arr ->
                if (arr.length() > 0) {
                    userDao.deleteUntouchedKhatmas((0 until arr.length()).map { arr.getJSONObject(it).getString("uuid") })
                }
            }

            root.optJSONArray("bookmarks")?.let { arr ->
                val list = (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    BookmarkEntity(
                        ayahId = o.getInt("ayah_id"),
                        note = if (o.isNull("note")) null else o.optString("note"),
                        createdAt = o.getLong("created_at"),
                        updatedAt = o.getLong("updated_at"),
                        deletedAt = if (o.isNull("deleted_at")) null else o.optLong("deleted_at"),
                        isSynced = false
                    )
                }
                val local = userDao.getAllBookmarks().associateBy { it.ayahId }
                userDao.insertBookmarks(list.filter {
                    it.ayahId in 1..6236 && it.updatedAt >= (local[it.ayahId]?.updatedAt ?: 0L)
                })
            }

            root.optJSONObject("prefs")?.let { p ->
                val current = prefsRepo.getCurrent()
                prefsRepo.restoreFromBackup(
                    current.copy(
                        cooldownMinutes = p.optInt("cooldown_minutes", current.cooldownMinutes),
                        quietHoursEnabled = p.optBoolean("quiet_hours_enabled", current.quietHoursEnabled),
                        quietStartMin = p.optInt("quiet_start_min", current.quietStartMin),
                        quietEndMin = p.optInt("quiet_end_min", current.quietEndMin),
                        fontScale = FontScalePreset.fromKey(p.optString("font_scale")),
                        translationFontScale = FontScalePreset.fromKey(p.optString("translation_font_scale")),
                        themeMode = ThemeMode.fromKey(p.optString("theme_mode")),
                        showTranslationInCard = p.optBoolean("show_translation_in_card", current.showTranslationInCard),
                        selectedTextTrId = p.optString("selected_text_tr_id", current.selectedTextTrId),
                        selectedReciterId = p.optString("selected_reciter_id", current.selectedReciterId),
                        selectedAudioTrId = p.optString("selected_audio_tr_id", current.selectedAudioTrId),
                        autoPlayAudio = p.optBoolean("auto_play_audio", current.autoPlayAudio),
                        continuousRecitation = p.optBoolean("continuous_recitation", current.continuousRecitation),
                        wifiOnlyDownload = p.optBoolean("wifi_only_download", current.wifiOnlyDownload),
                        dailyGoal = p.optInt("daily_goal", current.dailyGoal)
                    )
                )
            }

            BackupResult.Success("بازیابی با موفقیت انجام شد ($historyCount سابقه قرائت ادغام شد).")
        } catch (e: Exception) {
            BackupResult.Error("خطا در بازیابی فایل پشتیبان: ${e.localizedMessage ?: "نامشخص"}")
        }
    }
}
