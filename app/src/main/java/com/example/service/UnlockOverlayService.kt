package com.example.service

import android.app.ForegroundServiceStartNotAllowedException
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.media.AudioManager
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.MainActivity
import com.example.NoorAyahApplication
import com.example.R
import com.example.core.DisplayRuleEngine
import com.example.core.DisplayRuleInput
import com.example.core.JalaliCalendar
import com.example.core.PersianUtils
import com.example.data.prefs.UserPrefs
import com.example.ui.components.AyahCardView
import com.example.ui.theme.NoorAyahTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Foreground Service (`specialUse`) listening dynamically for ACTION_USER_PRESENT
 * and ACTION_SCREEN_OFF (never statically registered in Manifest).
 * Displays the Ayah card overlay ONLY when all 5 DisplayRuleEngine rules pass.
 */
class UnlockOverlayService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var overlayManager: OverlayWindowManager
    private var receiverRegistered = false
    private var testOnly = false

    /** Closes the card; a service started only for a test preview also stops. */
    private fun closeOverlay() {
        overlayManager.dismiss()
        if (testOnly) stopSelf()
    }

    private val unlockReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            when (intent.action) {
                Intent.ACTION_USER_PRESENT -> handleDeviceUnlocked()
                Intent.ACTION_SCREEN_OFF -> {
                    overlayManager.dismiss()
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        overlayManager = OverlayWindowManager(this)
        createNotificationChannel()
        startForegroundCompat(buildNotification(paused = false))
        registerDynamicUnlockReceiver()
        _isRunning.value = true
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                overlayManager.dismiss()
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_PAUSE_UNTIL_TOMORROW -> {
                overlayManager.dismiss()
                scope.launch {
                    val app = applicationContext as? NoorAyahApplication
                    app?.container?.repository?.pauseUntilTomorrow()
                    updateNotification(paused = true)
                }
            }
            ACTION_SHOW_TEST_CARD -> {
                showAyahOverlay(isTestPreview = true)
            }
            else -> {
                testOnly = false
                scope.launch {
                    val app = applicationContext as? NoorAyahApplication
                    val prefs = app?.container?.prefsRepository?.getCurrent()
                    val isPaused = (prefs?.pausedUntil ?: 0L) > System.currentTimeMillis()
                    updateNotification(paused = isPaused)
                }
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        _isRunning.value = false
        overlayManager.dismiss()
        if (receiverRegistered) {
            try {
                unregisterReceiver(unlockReceiver)
            } catch (_: Exception) {
            }
            receiverRegistered = false
        }
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun registerDynamicUnlockReceiver() {
        if (receiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_USER_PRESENT)
            addAction(Intent.ACTION_SCREEN_OFF)
        }
        ContextCompat.registerReceiver(
            this,
            unlockReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        receiverRegistered = true
    }

    private fun handleDeviceUnlocked() {
        scope.launch {
            val app = applicationContext as? NoorAyahApplication ?: return@launch
            val prefs = app.container.prefsRepository.getCurrent()
            val audioManager = getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            val audioMode = audioManager?.mode ?: AudioManager.MODE_NORMAL
            val now = System.currentTimeMillis()
            updateNotification(paused = prefs.pausedUntil > now)

            val decision = DisplayRuleEngine.evaluate(
                DisplayRuleInput(
                    serviceEnabled = prefs.serviceEnabled,
                    overlayPermissionGranted = Settings.canDrawOverlays(this@UnlockOverlayService),
                    pausedUntilEpochMs = prefs.pausedUntil,
                    quietHoursEnabled = prefs.quietHoursEnabled,
                    quietStartMin = prefs.quietStartMin,
                    quietEndMin = prefs.quietEndMin,
                    audioMode = audioMode,
                    cooldownMinutes = prefs.cooldownMinutes,
                    lastShownAtEpochMs = prefs.lastShownAt,
                    nowEpochMs = now,
                    currentMinuteOfDay = JalaliCalendar.minutesOfDay(now)
                )
            )
            if (decision.shouldShow) {
                app.container.prefsRepository.setLastShownAt(now)
                showAyahOverlay(isTestPreview = false)
            }
        }
    }

    private fun showAyahOverlay(isTestPreview: Boolean) {
        if (!Settings.canDrawOverlays(this)) return
        scope.launch {
            val app = applicationContext as? NoorAyahApplication ?: return@launch
            testOnly = isTestPreview && !app.container.prefsRepository.getCurrent().serviceEnabled
            val repo = app.container.repository
            val prefs = app.container.prefsRepository.getCurrent()
            val catalog = withContext(Dispatchers.IO) { repo.getCatalog() }
            val reciterName = catalog.reciters.firstOrNull { it.id == prefs.selectedReciterId }?.name
                ?: "استاد پرهیزگار"
            val initialId = repo.getCurrentAyahGlobalId()
            val initialCard = repo.getResolvedAyahCard(initialId)

            val cardState = MutableStateFlow(initialCard)
            val audioNotice = MutableStateFlow<String?>(null)

            overlayManager.show(onDismissRequested = { closeOverlay() }) {
                val card by cardState.collectAsStateWithLifecycle()
                val notice by audioNotice.collectAsStateWithLifecycle()

                NoorAyahTheme(themeMode = prefs.themeMode) {
                    AyahCardView(
                        card = card,
                        fontScale = prefs.fontScale,
                        translationFontScale = prefs.translationFontScale,
                        initialShowTranslation = prefs.showTranslationInCard,
                        reciterName = reciterName,
                        audioNotice = notice,
                        onClose = { closeOverlay() },
                        onNextAyah = {
                            scope.launch {
                                val nextKhatma = repo.markCurrentReadAndAdvance(card.globalId)
                                val nextCard = repo.getResolvedAyahCard(nextKhatma.currentAyahId)
                                cardState.value = nextCard
                                NoorAyahWidgetProvider.requestRefresh(this@UnlockOverlayService)
                            }
                        },
                        onToggleBookmark = {
                            scope.launch {
                                val nowBookmarked = repo.toggleBookmark(card.globalId)
                                cardState.value = card.copy(isBookmarked = nowBookmarked)
                            }
                        },
                        onShare = {
                            com.example.share.ShareCardRenderer.sharePlainText(
                                this@UnlockOverlayService,
                                card
                            )
                            closeOverlay()
                        },
                        onOpenInQuran = {
                            val openIntent = Intent(this@UnlockOverlayService, MainActivity::class.java).apply {
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                                putExtra(EXTRA_OPEN_SURAH, card.surahNumber)
                                putExtra(EXTRA_OPEN_AYAH_ID, card.globalId)
                            }
                            startActivity(openIntent)
                            closeOverlay()
                        },
                        onPauseUntilTomorrow = {
                            scope.launch {
                                repo.pauseUntilTomorrow()
                                updateNotification(paused = true)
                                closeOverlay()
                            }
                        },
                        onPlayRecitation = {
                            audioNotice.value = "برای پخش تلاوت آفلاین، فایل صوتی قاری را از بخش دانلودها دریافت کنید."
                        },
                        onToggleAudioTranslation = {
                            audioNotice.value = "فایل ترجمه گویا هنوز دانلود نشده است."
                        },
                        onChangeReciter = {
                            val openIntent = Intent(this@UnlockOverlayService, MainActivity::class.java).apply {
                                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                            }
                            startActivity(openIntent)
                            closeOverlay()
                        }
                    )
                }
            }
            if (isTestPreview) {
                Log.d("UnlockOverlayService", "Test overlay shown")
            }
        }
    }

    private fun startForegroundCompat(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notif_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notif_channel_desc)
                setShowBadge(false)
            }
            val nm = getSystemService(NotificationManager::class.java)
            nm?.createNotificationChannel(channel)
        }
    }

    private fun updateNotification(paused: Boolean) {
        val nm = getSystemService(NotificationManager::class.java)
        nm?.notify(NOTIFICATION_ID, buildNotification(paused))
    }

    private fun buildNotification(paused: Boolean): Notification {
        val openPending = PendingIntent.getActivity(
            this,
            100,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val pausePending = PendingIntent.getService(
            this,
            101,
            Intent(this, UnlockOverlayService::class.java).apply {
                action = ACTION_PAUSE_UNTIL_TOMORROW
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_noorayah)
            .setContentTitle(getString(R.string.notif_active_title))
            .setContentText(
                if (paused) getString(R.string.notif_paused_text)
                else getString(R.string.notif_active_text)
            )
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setContentIntent(openPending)
            .addAction(
                0,
                getString(R.string.action_pause_until_tomorrow),
                pausePending
            )
            .build()
    }

    companion object {
        const val CHANNEL_ID = "noorayah_unlock_service"
        const val NOTIFICATION_ID = 4101
        const val ACTION_STOP = "com.aistudio.noorayah.ACTION_STOP"
        const val ACTION_PAUSE_UNTIL_TOMORROW = "com.aistudio.noorayah.ACTION_PAUSE_UNTIL_TOMORROW"
        const val ACTION_SHOW_TEST_CARD = "com.aistudio.noorayah.ACTION_SHOW_TEST_CARD"
        const val EXTRA_OPEN_SURAH = "extra_open_surah"
        const val EXTRA_OPEN_AYAH_ID = "extra_open_ayah_id"

        private val _isRunning = MutableStateFlow(false)
        val isRunning: StateFlow<Boolean> = _isRunning.asStateFlow()

        /**
         * Safely starts the Foreground Service handling Android 12+/15+
         * ForegroundServiceStartNotAllowedException cleanly.
         */
        fun startSafely(context: Context): Boolean {
            val intent = Intent(context, UnlockOverlayService::class.java)
            return try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
                true
            } catch (e: Exception) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && e is ForegroundServiceStartNotAllowedException) {
                    Log.w("UnlockOverlayService", "Background FGS start blocked by Android: ${e.message}")
                } else {
                    Log.e("UnlockOverlayService", "Unable to start service: ${e.message}")
                }
                false
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, UnlockOverlayService::class.java).apply {
                action = ACTION_STOP
            }
            try {
                context.startService(intent)
            } catch (_: Exception) {
                context.stopService(Intent(context, UnlockOverlayService::class.java))
            }
        }

        fun showTestOverlay(context: Context): Boolean {
            if (!Settings.canDrawOverlays(context)) return false
            val intent = Intent(context, UnlockOverlayService::class.java).apply {
                action = ACTION_SHOW_TEST_CARD
            }
            return try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
                true
            } catch (_: Exception) {
                false
            }
        }
    }
}
