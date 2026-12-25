package com.example.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.example.NoorAyahApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * Restarts UnlockOverlayService after BOOT_COMPLETED or MY_PACKAGE_REPLACED
 * ONLY when the user explicitly left the service enabled.
 * Handles Android 15+ ForegroundServiceStartNotAllowedException safely.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) {
            return
        }
        val pending = goAsync()
        val app = context.applicationContext as? NoorAyahApplication
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val enabled = app?.container?.prefsRepository?.getCurrent()?.serviceEnabled ?: false
                if (enabled) {
                    UnlockOverlayService.startSafely(context.applicationContext)
                }
            } catch (e: Exception) {
                Log.w("BootReceiver", "Could not restart UnlockOverlayService: ${e.message}")
            } finally {
                pending.finish()
            }
        }
    }
}
