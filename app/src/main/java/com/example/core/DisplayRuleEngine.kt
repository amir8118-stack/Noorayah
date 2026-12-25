package com.example.core

import android.media.AudioManager

data class DisplayRuleInput(
    val serviceEnabled: Boolean,
    val overlayPermissionGranted: Boolean,
    val pausedUntilEpochMs: Long,
    val quietHoursEnabled: Boolean,
    val quietStartMin: Int, // 0..1439
    val quietEndMin: Int,   // 0..1439
    val audioMode: Int,     // AudioManager.mode
    val cooldownMinutes: Int, // 0, 5, 15, 30, 60
    val lastShownAtEpochMs: Long,
    val nowEpochMs: Long,
    val currentMinuteOfDay: Int // 0..1439
)

enum class DisplayBlockReason(val labelFa: String) {
    SERVICE_DISABLED("سرویس خاموش است"),
    OVERLAY_PERMISSION_MISSING("مجوز نمایش روی برنامه‌ها فعال نیست"),
    PAUSED_UNTIL_TOMORROW("نمایش تا فردا متوقف است"),
    QUIET_HOURS("در بازه ساعت سکوت هستید"),
    ACTIVE_CALL("تماس در جریان است"),
    COOLDOWN_NOT_ELAPSED("زمان فاصله بین نمایش‌ها هنوز سپری نشده")
}

data class DisplayRuleResult(
    val shouldShow: Boolean,
    val blockReason: DisplayBlockReason? = null
)

/**
 * Evaluates the exact 5 display rules in strict order per NoorAyah Section 3.3:
 * 1. Service enabled & overlay permission granted
 * 2. Not paused until tomorrow
 * 3. Outside quiet hours (correctly wraps across midnight, e.g. 23:00 -> 06:00)
 * 4. No active call via AudioManager.mode (no READ_PHONE_STATE permission!)
 * 5. Cooldown elapsed
 */
object DisplayRuleEngine {

    fun isInQuietHours(currentMin: Int, startMin: Int, endMin: Int): Boolean {
        val now = ((currentMin % 1440) + 1440) % 1440
        val start = ((startMin % 1440) + 1440) % 1440
        val end = ((endMin % 1440) + 1440) % 1440
        if (start == end) return false
        return if (start < end) {
            now in start until end
        } else {
            // Wraps past midnight, e.g. 23:00 (1380) to 06:00 (360)
            now >= start || now < end
        }
    }

    fun isCallActive(audioMode: Int): Boolean {
        return audioMode == AudioManager.MODE_RINGTONE ||
            audioMode == AudioManager.MODE_IN_CALL ||
            audioMode == AudioManager.MODE_IN_COMMUNICATION ||
            audioMode == AudioManager.MODE_CALL_SCREENING
    }

    fun evaluate(input: DisplayRuleInput): DisplayRuleResult {
        // Rule 1: Service enabled and permission granted
        if (!input.serviceEnabled) {
            return DisplayRuleResult(false, DisplayBlockReason.SERVICE_DISABLED)
        }
        if (!input.overlayPermissionGranted) {
            return DisplayRuleResult(false, DisplayBlockReason.OVERLAY_PERMISSION_MISSING)
        }

        // Rule 2: Not paused until tomorrow
        if (input.pausedUntilEpochMs > input.nowEpochMs) {
            return DisplayRuleResult(false, DisplayBlockReason.PAUSED_UNTIL_TOMORROW)
        }

        // Rule 3: Outside quiet hours
        if (input.quietHoursEnabled &&
            isInQuietHours(input.currentMinuteOfDay, input.quietStartMin, input.quietEndMin)
        ) {
            return DisplayRuleResult(false, DisplayBlockReason.QUIET_HOURS)
        }

        // Rule 4: No active phone or VoIP call (AudioManager.mode only)
        if (isCallActive(input.audioMode)) {
            return DisplayRuleResult(false, DisplayBlockReason.ACTIVE_CALL)
        }

        // Rule 5: Cooldown elapsed (guard against clock rollback causing negative elapsed)
        if (input.cooldownMinutes > 0 && input.lastShownAtEpochMs > 0L) {
            val elapsedMs = input.nowEpochMs - input.lastShownAtEpochMs
            val requiredMs = input.cooldownMinutes * 60_000L
            if (elapsedMs in 0 until requiredMs) {
                return DisplayRuleResult(false, DisplayBlockReason.COOLDOWN_NOT_ELAPSED)
            }
        }

        return DisplayRuleResult(true, null)
    }
}
