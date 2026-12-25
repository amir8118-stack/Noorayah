package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.noorAyahDataStore: DataStore<Preferences> by preferencesDataStore(name = "noorayah_prefs")

enum class FontScalePreset(val labelFa: String, val scaleFactor: Float) {
    MEDIUM("متوسط", 1.0f),
    LARGE("درشت", 1.2f),
    EXTRA_LARGE("خیلی درشت", 1.4f);

    companion object {
        fun fromKey(key: String?): FontScalePreset =
            entries.firstOrNull { it.name == key } ?: MEDIUM
    }
}

enum class ThemeMode(val labelFa: String) {
    LIGHT("روشن"),
    DARK("تاریک"),
    SYSTEM("پیرو گوشی");

    companion object {
        fun fromKey(key: String?): ThemeMode =
            entries.firstOrNull { it.name == key } ?: LIGHT
    }
}

data class UserPrefs(
    val serviceEnabled: Boolean = false,
    val cooldownMinutes: Int = 15,
    val lastShownAt: Long = 0L,
    val pausedUntil: Long = 0L,
    val quietHoursEnabled: Boolean = true,
    val quietStartMin: Int = 23 * 60, // 23:00
    val quietEndMin: Int = 6 * 60,    // 06:00
    val fontScale: FontScalePreset = FontScalePreset.LARGE,
    val translationFontScale: FontScalePreset = FontScalePreset.MEDIUM,
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val showTranslationInCard: Boolean = true,
    val selectedTextTrId: String = "fa_fooladvand",
    val selectedReciterId: String = "parhizgar_64",
    val selectedAudioTrId: String = "",
    val autoPlayAudio: Boolean = false,
    val continuousRecitation: Boolean = false,
    val wifiOnlyDownload: Boolean = true,
    val dailyGoal: Int = 5,
    val onboardingCompleted: Boolean = false,
    val quranSourceChecksum: String = ""
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val SERVICE_ENABLED = booleanPreferencesKey("service_enabled")
        val COOLDOWN_MINUTES = intPreferencesKey("cooldown_minutes")
        val LAST_SHOWN_AT = longPreferencesKey("last_shown_at")
        val PAUSED_UNTIL = longPreferencesKey("paused_until")
        val QUIET_HOURS_ENABLED = booleanPreferencesKey("quiet_hours_enabled")
        val QUIET_START_MIN = intPreferencesKey("quiet_start_min")
        val QUIET_END_MIN = intPreferencesKey("quiet_end_min")
        val FONT_SCALE = stringPreferencesKey("font_scale")
        val TRANSLATION_FONT_SCALE = stringPreferencesKey("translation_font_scale")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val SHOW_TRANSLATION = booleanPreferencesKey("show_translation_in_card")
        val SELECTED_TEXT_TR_ID = stringPreferencesKey("selected_text_tr_id")
        val SELECTED_RECITER_ID = stringPreferencesKey("selected_reciter_id")
        val SELECTED_AUDIO_TR_ID = stringPreferencesKey("selected_audio_tr_id")
        val AUTO_PLAY_AUDIO = booleanPreferencesKey("auto_play_audio")
        val CONTINUOUS_RECITATION = booleanPreferencesKey("continuous_recitation")
        val WIFI_ONLY_DOWNLOAD = booleanPreferencesKey("wifi_only_download")
        val DAILY_GOAL = intPreferencesKey("daily_goal")
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val QURAN_SOURCE_CHECKSUM = stringPreferencesKey("quran_source_checksum")
    }

    val prefsFlow: Flow<UserPrefs> = context.noorAyahDataStore.data.map { p ->
        UserPrefs(
            serviceEnabled = p[Keys.SERVICE_ENABLED] ?: false,
            cooldownMinutes = p[Keys.COOLDOWN_MINUTES] ?: 15,
            lastShownAt = p[Keys.LAST_SHOWN_AT] ?: 0L,
            pausedUntil = p[Keys.PAUSED_UNTIL] ?: 0L,
            quietHoursEnabled = p[Keys.QUIET_HOURS_ENABLED] ?: true,
            quietStartMin = p[Keys.QUIET_START_MIN] ?: (23 * 60),
            quietEndMin = p[Keys.QUIET_END_MIN] ?: (6 * 60),
            fontScale = FontScalePreset.fromKey(p[Keys.FONT_SCALE]),
            translationFontScale = FontScalePreset.fromKey(p[Keys.TRANSLATION_FONT_SCALE]),
            themeMode = ThemeMode.fromKey(p[Keys.THEME_MODE]),
            showTranslationInCard = p[Keys.SHOW_TRANSLATION] ?: true,
            selectedTextTrId = p[Keys.SELECTED_TEXT_TR_ID] ?: "fa_fooladvand",
            selectedReciterId = p[Keys.SELECTED_RECITER_ID] ?: "parhizgar_64",
            selectedAudioTrId = p[Keys.SELECTED_AUDIO_TR_ID] ?: "",
            autoPlayAudio = p[Keys.AUTO_PLAY_AUDIO] ?: false,
            continuousRecitation = p[Keys.CONTINUOUS_RECITATION] ?: false,
            wifiOnlyDownload = p[Keys.WIFI_ONLY_DOWNLOAD] ?: true,
            dailyGoal = p[Keys.DAILY_GOAL] ?: 5,
            onboardingCompleted = p[Keys.ONBOARDING_COMPLETED] ?: false,
            quranSourceChecksum = p[Keys.QURAN_SOURCE_CHECKSUM] ?: ""
        )
    }

    suspend fun getCurrent(): UserPrefs = prefsFlow.first()

    suspend fun setServiceEnabled(enabled: Boolean) {
        context.noorAyahDataStore.edit { it[Keys.SERVICE_ENABLED] = enabled }
    }

    suspend fun setCooldownMinutes(minutes: Int) {
        context.noorAyahDataStore.edit { it[Keys.COOLDOWN_MINUTES] = minutes.coerceIn(0, 60) }
    }

    suspend fun setLastShownAt(epochMs: Long) {
        context.noorAyahDataStore.edit { it[Keys.LAST_SHOWN_AT] = epochMs }
    }

    suspend fun setPausedUntil(epochMs: Long) {
        context.noorAyahDataStore.edit { it[Keys.PAUSED_UNTIL] = epochMs }
    }

    suspend fun setQuietHours(enabled: Boolean, startMin: Int, endMin: Int) {
        context.noorAyahDataStore.edit {
            it[Keys.QUIET_HOURS_ENABLED] = enabled
            it[Keys.QUIET_START_MIN] = ((startMin % 1440) + 1440) % 1440
            it[Keys.QUIET_END_MIN] = ((endMin % 1440) + 1440) % 1440
        }
    }

    suspend fun setFontScale(preset: FontScalePreset) {
        context.noorAyahDataStore.edit { it[Keys.FONT_SCALE] = preset.name }
    }

    suspend fun setTranslationFontScale(preset: FontScalePreset) {
        context.noorAyahDataStore.edit { it[Keys.TRANSLATION_FONT_SCALE] = preset.name }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.noorAyahDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setShowTranslationInCard(show: Boolean) {
        context.noorAyahDataStore.edit { it[Keys.SHOW_TRANSLATION] = show }
    }

    suspend fun setSelectedTextTrId(id: String) {
        context.noorAyahDataStore.edit { it[Keys.SELECTED_TEXT_TR_ID] = id }
    }

    suspend fun setSelectedReciterId(id: String) {
        context.noorAyahDataStore.edit { it[Keys.SELECTED_RECITER_ID] = id }
    }

    suspend fun setSelectedAudioTrId(id: String) {
        context.noorAyahDataStore.edit { it[Keys.SELECTED_AUDIO_TR_ID] = id }
    }

    suspend fun setAutoPlayAudio(enabled: Boolean) {
        context.noorAyahDataStore.edit { it[Keys.AUTO_PLAY_AUDIO] = enabled }
    }

    suspend fun setContinuousRecitation(enabled: Boolean) {
        context.noorAyahDataStore.edit { it[Keys.CONTINUOUS_RECITATION] = enabled }
    }

    suspend fun setWifiOnlyDownload(enabled: Boolean) {
        context.noorAyahDataStore.edit { it[Keys.WIFI_ONLY_DOWNLOAD] = enabled }
    }

    suspend fun setDailyGoal(goal: Int) {
        context.noorAyahDataStore.edit { it[Keys.DAILY_GOAL] = goal.coerceIn(1, 100) }
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.noorAyahDataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setQuranSourceChecksum(sha256: String) {
        context.noorAyahDataStore.edit { it[Keys.QURAN_SOURCE_CHECKSUM] = sha256 }
    }

    suspend fun restoreFromBackup(prefs: UserPrefs) {
        context.noorAyahDataStore.edit {
            it[Keys.COOLDOWN_MINUTES] = prefs.cooldownMinutes
            it[Keys.QUIET_HOURS_ENABLED] = prefs.quietHoursEnabled
            it[Keys.QUIET_START_MIN] = prefs.quietStartMin
            it[Keys.QUIET_END_MIN] = prefs.quietEndMin
            it[Keys.FONT_SCALE] = prefs.fontScale.name
            it[Keys.TRANSLATION_FONT_SCALE] = prefs.translationFontScale.name
            it[Keys.THEME_MODE] = prefs.themeMode.name
            it[Keys.SHOW_TRANSLATION] = prefs.showTranslationInCard
            it[Keys.SELECTED_TEXT_TR_ID] = prefs.selectedTextTrId
            it[Keys.SELECTED_RECITER_ID] = prefs.selectedReciterId
            it[Keys.SELECTED_AUDIO_TR_ID] = prefs.selectedAudioTrId
            it[Keys.AUTO_PLAY_AUDIO] = prefs.autoPlayAudio
            it[Keys.CONTINUOUS_RECITATION] = prefs.continuousRecitation
            it[Keys.WIFI_ONLY_DOWNLOAD] = prefs.wifiOnlyDownload
            it[Keys.DAILY_GOAL] = prefs.dailyGoal
        }
    }
}
