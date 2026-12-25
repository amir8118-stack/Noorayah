package com.example.core

import android.os.SystemClock

object PersianUtils {
    private val persianDigits = charArrayOf('۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹')

    fun toPersianDigits(input: String): String {
        val sb = StringBuilder(input.length)
        for (ch in input) {
            if (ch in '0'..'9') {
                sb.append(persianDigits[ch - '0'])
            } else {
                sb.append(ch)
            }
        }
        return sb.toString()
    }

    fun toPersianDigits(number: Int): String = toPersianDigits(number.toString())
    fun toPersianDigits(number: Long): String = toPersianDigits(number.toString())

    fun formatPercent(current: Int, total: Int): String {
        if (total <= 0) return toPersianDigits("0") + "٪"
        val pct = (current.coerceIn(0, total) * 100.0 / total)
        return if (pct < 1.0 && current > 0) {
            toPersianDigits(String.format("%.1f", pct).replace('.', '٫')) + "٪"
        } else {
            toPersianDigits(pct.toInt()) + "٪"
        }
    }

    fun formatMinutesOfDay(minutes: Int): String {
        val safe = ((minutes % 1440) + 1440) % 1440
        val h = safe / 60
        val m = safe % 60
        return toPersianDigits(String.format("%02d:%02d", h, m))
    }

    fun formatBytesPersian(bytes: Long): String {
        return when {
            bytes <= 0L -> "نامشخص"
            bytes < 1024L -> "${toPersianDigits(bytes)} بایت"
            bytes < 1024L * 1024L -> "${toPersianDigits(bytes / 1024L)} کیلوبایت"
            else -> {
                val mb = bytes / (1024.0 * 1024.0)
                toPersianDigits(String.format("%.1f", mb).replace('.', '٫')) + " مگابایت"
            }
        }
    }
}

class ActionDebouncer(private val minIntervalMs: Long = 500L) {
    private var lastClickElapsedMs: Long = 0L

    fun tryAcquire(nowElapsedMs: Long = SystemClock.elapsedRealtime()): Boolean {
        if (nowElapsedMs - lastClickElapsedMs < minIntervalMs && lastClickElapsedMs > 0L) {
            return false
        }
        lastClickElapsedMs = nowElapsedMs
        return true
    }
}
