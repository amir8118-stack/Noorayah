package com.example.core

import java.util.Calendar
import java.util.TimeZone

data class JalaliDate(
    val year: Int,
    val month: Int,
    val day: Int
) : Comparable<JalaliDate> {
    override fun compareTo(other: JalaliDate): Int {
        return when {
            year != other.year -> year - other.year
            month != other.month -> month - other.month
            else -> day - other.day
        }
    }

    /** Formats strictly as yyyy-MM-dd with leading zeros in ASCII digits for DB indexing. */
    fun toIsoKey(): String = String.format(java.util.Locale.ROOT, "%04d-%02d-%02d", year, month, day)

    fun toPersianDisplay(includeMonthName: Boolean = true): String {
        return if (includeMonthName) {
            "${PersianUtils.toPersianDigits(day)} ${JalaliCalendar.monthName(month)} ${PersianUtils.toPersianDigits(year)}"
        } else {
            PersianUtils.toPersianDigits(String.format("%04d/%02d/%02d", year, month, day))
        }
    }
}

/**
 * Pure Kotlin Jalali (Solar Hijri) <-> Gregorian calendar converter.
 * Accurate across Iranian leap years using the standard JDF/FarsiWeb algorithm.
 * Handles UTC storage and Asia/Tehran display (no DST since 1401/2022).
 */
object JalaliCalendar {
    val tehranTimeZone: TimeZone = TimeZone.getTimeZone("Asia/Tehran")

    private val monthNames = arrayOf(
        "",
        "فروردین", "اردیبهشت", "خرداد",
        "تیر", "مرداد", "شهریور",
        "مهر", "آبان", "آذر",
        "دی", "بهمن", "اسفند"
    )

    private val weekdayNames = arrayOf(
        "شنبه", "یکشنبه", "دوشنبه", "سه‌شنبه", "چهارشنبه", "پنجشنبه", "جمعه"
    )

    fun monthName(month: Int): String = monthNames.getOrElse(month) { "" }

    fun weekdayNamesShort(): List<String> = listOf("ش", "ی", "د", "س", "چ", "پ", "ج")

    fun weekdayName(indexSaturdayZero: Int): String =
        weekdayNames.getOrElse(indexSaturdayZero) { "" }

    /** Convert Gregorian (gy, gm 1..12, gd 1..31) to JalaliDate. */
    fun gregorianToJalali(gy: Int, gm: Int, gd: Int): JalaliDate {
        val gdm = intArrayOf(0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334)
        val gy2 = if (gm > 2) gy + 1 else gy
        var days = 355666 + (365 * gy) + ((gy2 + 3) / 4) - ((gy2 + 99) / 100) +
            ((gy2 + 399) / 400) + gd + gdm[gm - 1]
        var jy = -1595 + (33 * (days / 12053))
        days %= 12053
        jy += 4 * (days / 1461)
        days %= 1461
        if (days > 365) {
            jy += (days - 1) / 365
            days = (days - 1) % 365
        }
        val jm: Int
        val jd: Int
        if (days < 186) {
            jm = 1 + (days / 31)
            jd = 1 + (days % 31)
        } else {
            jm = 7 + ((days - 186) / 30)
            jd = 1 + ((days - 186) % 30)
        }
        return JalaliDate(jy, jm, jd)
    }

    /** Convert JalaliDate to Gregorian Triple(year, month 1..12, day 1..31). */
    fun jalaliToGregorian(jy: Int, jm: Int, jd: Int): Triple<Int, Int, Int> {
        val jyAdj = jy + 1595
        var days = -355668 + (365 * jyAdj) + ((jyAdj / 33) * 8) +
            (((jyAdj % 33) + 3) / 4) + jd +
            if (jm < 7) (jm - 1) * 31 else ((jm - 7) * 30) + 186
        var gy = 400 * (days / 146097)
        days %= 146097
        if (days > 36524) {
            gy += 100 * (--days / 36524)
            days %= 36524
            if (days >= 365) days++
        }
        gy += 4 * (days / 1461)
        days %= 1461
        if (days > 365) {
            gy += (days - 1) / 365
            days = (days - 1) % 365
        }
        var gd = days + 1
        val salA = intArrayOf(
            0, 31, if ((gy % 4 == 0 && gy % 100 != 0) || (gy % 400 == 0)) 29 else 28,
            31, 30, 31, 30, 31, 31, 30, 31, 30, 31
        )
        var gm = 0
        while (gm < 13 && gd > salA[gm]) {
            gd -= salA[gm]
            gm++
        }
        return Triple(gy, gm, gd)
    }

    /** Exact leap year calculation synchronized with the JDF/FarsiWeb converter (e.g., 1399, 1403, 1408). */
    fun isLeapYear(jy: Int): Boolean {
        val (gy1, gm1, gd1) = jalaliToGregorian(jy, 1, 1)
        val (gy2, gm2, gd2) = jalaliToGregorian(jy + 1, 1, 1)
        val c1 = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(gy1, gm1 - 1, gd1)
        }
        val c2 = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear()
            set(gy2, gm2 - 1, gd2)
        }
        val diffDays = Math.round((c2.timeInMillis - c1.timeInMillis) / 86_400_000.0)
        return diffDays == 366L
    }

    fun daysInMonth(jy: Int, jm: Int): Int = when (jm) {
        in 1..6 -> 31
        in 7..11 -> 30
        12 -> if (isLeapYear(jy)) 30 else 29
        else -> 30
    }

    /** Day of week for first day of Jalali month, where Saturday = 0 .. Friday = 6. */
    fun firstDayOfMonthOffsetSaturdayZero(jy: Int, jm: Int, timeZone: TimeZone = tehranTimeZone): Int {
        val (gy, gm, gd) = jalaliToGregorian(jy, jm, 1)
        val cal = Calendar.getInstance(timeZone).apply {
            set(gy, gm - 1, gd, 12, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.SATURDAY -> 0
            Calendar.SUNDAY -> 1
            Calendar.MONDAY -> 2
            Calendar.TUESDAY -> 3
            Calendar.WEDNESDAY -> 4
            Calendar.THURSDAY -> 5
            Calendar.FRIDAY -> 6
            else -> 0
        }
    }

    fun fromEpochMs(epochMs: Long, timeZone: TimeZone = tehranTimeZone): JalaliDate {
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = epochMs }
        return gregorianToJalali(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    fun toIsoKey(epochMs: Long, timeZone: TimeZone = tehranTimeZone): String =
        fromEpochMs(epochMs, timeZone).toIsoKey()

    fun parseIsoKey(iso: String): JalaliDate? {
        val parts = iso.split("-")
        if (parts.size != 3) return null
        val y = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        val d = parts[2].toIntOrNull() ?: return null
        return if (m in 1..12 && d in 1..31) JalaliDate(y, m, d) else null
    }

    fun formatTime(epochMs: Long, timeZone: TimeZone = tehranTimeZone): String {
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = epochMs }
        val hour = cal.get(Calendar.HOUR_OF_DAY)
        val min = cal.get(Calendar.MINUTE)
        return PersianUtils.toPersianDigits(String.format("%02d:%02d", hour, min))
    }

    fun relativeLabel(isoDate: String, nowEpochMs: Long = System.currentTimeMillis(), timeZone: TimeZone = tehranTimeZone): String {
        val today = fromEpochMs(nowEpochMs, timeZone)
        val yesterday = fromEpochMs(nowEpochMs - 86_400_000L, timeZone)
        return when (isoDate) {
            today.toIsoKey() -> "امروز"
            yesterday.toIsoKey() -> "دیروز"
            else -> parseIsoKey(isoDate)?.toPersianDisplay(includeMonthName = true)
                ?: PersianUtils.toPersianDigits(isoDate)
        }
    }

    /** Returns epoch ms for local midnight at the start of the next day (for "توقف تا فردا"). */
    fun startOfTomorrowEpochMs(nowEpochMs: Long = System.currentTimeMillis(), timeZone: TimeZone = tehranTimeZone): Long {
        val cal = Calendar.getInstance(timeZone).apply {
            timeInMillis = nowEpochMs
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    /** Compute current consecutive day streak given sorted or unsorted distinct ISO Jalali date keys. */
    fun calculateStreak(distinctIsoDates: Set<String>, nowEpochMs: Long = System.currentTimeMillis(), timeZone: TimeZone = tehranTimeZone): Int {
        if (distinctIsoDates.isEmpty()) return 0
        var checkEpoch = nowEpochMs
        var todayKey = toIsoKey(checkEpoch, timeZone)
        if (!distinctIsoDates.contains(todayKey)) {
            // Allow streak to stay alive if user read yesterday
            checkEpoch -= 86_400_000L
            todayKey = toIsoKey(checkEpoch, timeZone)
            if (!distinctIsoDates.contains(todayKey)) return 0
        }
        var streak = 0
        var cursor = checkEpoch
        while (distinctIsoDates.contains(toIsoKey(cursor, timeZone))) {
            streak++
            cursor -= 86_400_000L
        }
        return streak
    }

    fun previousMonth(date: JalaliDate): JalaliDate {
        return if (date.month == 1) JalaliDate(date.year - 1, 12, 1)
        else JalaliDate(date.year, date.month - 1, 1)
    }

    fun nextMonth(date: JalaliDate): JalaliDate {
        return if (date.month == 12) JalaliDate(date.year + 1, 1, 1)
        else JalaliDate(date.year, date.month + 1, 1)
    }

    fun minutesOfDay(epochMs: Long, timeZone: TimeZone = tehranTimeZone): Int {
        val cal = Calendar.getInstance(timeZone).apply { timeInMillis = epochMs }
        return cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    }
}
