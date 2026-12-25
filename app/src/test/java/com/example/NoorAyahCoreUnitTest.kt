package com.example

import android.media.AudioManager
import com.example.core.CatalogPathResolver
import com.example.core.DisplayBlockReason
import com.example.core.DisplayRuleEngine
import com.example.core.DisplayRuleInput
import com.example.core.JalaliCalendar
import com.example.core.JalaliDate
import com.example.core.QuranMetadata
import com.example.core.QuranTextNormalizer
import com.example.core.Sha256Util
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class NoorAyahCoreUnitTest {

    @Test
    fun quranMetadata_hasExact114SurahsAnd6236Ayahs() {
        assertEquals(114, QuranMetadata.surahs.size)
        val total = QuranMetadata.surahs.sumOf { it.ayahCount }
        assertEquals(6236, total)

        // Verify round-trip global IDs at boundaries
        assertEquals(1 to 1, QuranMetadata.fromGlobalAyahId(1))
        assertEquals(1 to 7, QuranMetadata.fromGlobalAyahId(7))
        assertEquals(2 to 1, QuranMetadata.fromGlobalAyahId(8))
        assertEquals(114 to 6, QuranMetadata.fromGlobalAyahId(6236))

        // Wrap around 6236 -> 1 for Khatma
        assertEquals(1, QuranMetadata.nextGlobalAyahId(6236))
        assertEquals(2, QuranMetadata.nextGlobalAyahId(1))

        // Basmalah rule: NOT on Fatihah (1) or Tawbah (9), YES on ayah 1 of others
        assertFalse(QuranMetadata.needsSeparateBasmalah(1, 1))
        assertFalse(QuranMetadata.needsSeparateBasmalah(9, 1))
        assertTrue(QuranMetadata.needsSeparateBasmalah(2, 1))
        assertFalse(QuranMetadata.needsSeparateBasmalah(2, 2))
    }

    @Test
    fun jalaliCalendar_conversionsLeapYearsAndFormatting() {
        // Nowruz 1403 (leap year): 2024-03-20
        val nowruz1403 = JalaliCalendar.gregorianToJalali(2024, 3, 20)
        assertEquals(JalaliDate(1403, 1, 1), nowruz1403)
        assertEquals("1403-01-01", nowruz1403.toIsoKey())
        assertTrue(JalaliCalendar.isLeapYear(1403))
        assertEquals(30, JalaliCalendar.daysInMonth(1403, 12))

        // 1399, 1403, 1408 are Iranian leap years; 1404 is non-leap
        assertTrue(JalaliCalendar.isLeapYear(1399))
        assertTrue(JalaliCalendar.isLeapYear(1403))
        assertFalse(JalaliCalendar.isLeapYear(1404))
        assertTrue(JalaliCalendar.isLeapYear(1408))
        assertEquals(29, JalaliCalendar.daysInMonth(1404, 12))

        // 30 Esfand 1403 == 2025-03-20
        val esfand30 = JalaliCalendar.jalaliToGregorian(1403, 12, 30)
        assertEquals(Triple(2025, 3, 20), esfand30)

        // Round-trip Jalali -> Gregorian -> Jalali
        val (gy, gm, gd) = JalaliCalendar.jalaliToGregorian(1405, 10, 3)
        val back = JalaliCalendar.gregorianToJalali(gy, gm, gd)
        assertEquals(JalaliDate(1405, 10, 3), back)
    }

    @Test
    fun jalaliCalendar_streakCalculation() {
        val cal = Calendar.getInstance(JalaliCalendar.tehranTimeZone).apply {
            set(2026, Calendar.DECEMBER, 24, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val now = cal.timeInMillis
        val d0 = JalaliCalendar.toIsoKey(now)
        val d1 = JalaliCalendar.toIsoKey(now - 86_400_000L)
        val d2 = JalaliCalendar.toIsoKey(now - 2 * 86_400_000L)
        val d4 = JalaliCalendar.toIsoKey(now - 4 * 86_400_000L)

        assertEquals(3, JalaliCalendar.calculateStreak(setOf(d0, d1, d2, d4), now))
        // Streak survives if user read yesterday but not yet today
        assertEquals(2, JalaliCalendar.calculateStreak(setOf(d1, d2), now))
        assertEquals(0, JalaliCalendar.calculateStreak(setOf(d4), now))
    }

    @Test
    fun displayRules_quietHoursMidnightWrapAndOrder() {
        // 23:00 (1380) to 06:00 (360)
        assertTrue(DisplayRuleEngine.isInQuietHours(23 * 60 + 30, 23 * 60, 6 * 60))
        assertTrue(DisplayRuleEngine.isInQuietHours(0, 23 * 60, 6 * 60))
        assertTrue(DisplayRuleEngine.isInQuietHours(5 * 60 + 59, 23 * 60, 6 * 60))
        assertFalse(DisplayRuleEngine.isInQuietHours(6 * 60, 23 * 60, 6 * 60))
        assertFalse(DisplayRuleEngine.isInQuietHours(14 * 60, 23 * 60, 6 * 60))

        val base = DisplayRuleInput(
            serviceEnabled = true,
            overlayPermissionGranted = true,
            pausedUntilEpochMs = 0L,
            quietHoursEnabled = true,
            quietStartMin = 23 * 60,
            quietEndMin = 6 * 60,
            audioMode = AudioManager.MODE_NORMAL,
            cooldownMinutes = 15,
            lastShownAtEpochMs = 1_000_000L,
            nowEpochMs = 1_000_000L + 20 * 60_000L,
            currentMinuteOfDay = 12 * 60
        )

        assertTrue(DisplayRuleEngine.evaluate(base).shouldShow)

        // Rule 1: disabled
        assertEquals(
            DisplayBlockReason.SERVICE_DISABLED,
            DisplayRuleEngine.evaluate(base.copy(serviceEnabled = false)).blockReason
        )
        // Rule 2: paused
        assertEquals(
            DisplayBlockReason.PAUSED_UNTIL_TOMORROW,
            DisplayRuleEngine.evaluate(base.copy(pausedUntilEpochMs = base.nowEpochMs + 1000)).blockReason
        )
        // Rule 3: quiet hours
        assertEquals(
            DisplayBlockReason.QUIET_HOURS,
            DisplayRuleEngine.evaluate(base.copy(currentMinuteOfDay = 2 * 60)).blockReason
        )
        // Rule 4: call active
        assertEquals(
            DisplayBlockReason.ACTIVE_CALL,
            DisplayRuleEngine.evaluate(base.copy(audioMode = AudioManager.MODE_IN_CALL)).blockReason
        )
        // Rule 5: cooldown active
        assertEquals(
            DisplayBlockReason.COOLDOWN_NOT_ELAPSED,
            DisplayRuleEngine.evaluate(base.copy(lastShownAtEpochMs = base.nowEpochMs - 5 * 60_000L)).blockReason
        )
        // Clock rollback does NOT permanently block overlay
        assertTrue(
            DisplayRuleEngine.evaluate(base.copy(lastShownAtEpochMs = base.nowEpochMs + 100_000L)).shouldShow
        )
    }

    @Test
    fun catalogPathResolver_templatesAndSecurity() {
        val expanded = CatalogPathResolver.expandPattern(
            "audio/reciters/parhizgar/{surah:03d}{ayah:03d}.mp3",
            surah = 2,
            ayah = 255
        )
        assertEquals("audio/reciters/parhizgar/002255.mp3", expanded)

        val safeUrl = CatalogPathResolver.resolveSafeHttpsUrl(
            "https://cdn.noorayah.ir/media/",
            expanded
        )
        assertNotNull(safeUrl)
        assertEquals("https://cdn.noorayah.ir/media/audio/reciters/parhizgar/002255.mp3", safeUrl)

        // Reject HTTP, path traversal, and host escapes
        assertNull(CatalogPathResolver.resolveSafeHttpsUrl("http://cdn.noorayah.ir/media/", expanded))
        assertNull(CatalogPathResolver.resolveSafeHttpsUrl("https://cdn.noorayah.ir/media/", "../secret.mp3"))
        assertNull(CatalogPathResolver.resolveSafeHttpsUrl("https://cdn.noorayah.ir/media/", "https://evil.example/a.mp3"))
    }

    @Test
    fun quranTextNormalizer_unifiesCharactersAndStripsDiacritics() {
        val normalized = QuranTextNormalizer.normalizeForSearch("ٱلْكِتَابُ كَثِيرٌ يَوْمَ أَإِآ")
        assertEquals("الکتاب کثیر یوم ااا", normalized)
    }

    @Test
    fun sha256Util_verifiesDigest() {
        val bytes = "noorayah".toByteArray(Charsets.UTF_8)
        val digest = Sha256Util.sha256Hex(bytes)
        assertEquals(64, digest.length)
        assertTrue(Sha256Util.verify(bytes, digest.uppercase()))
        assertFalse(Sha256Util.verify(bytes, "0000"))
    }
}
