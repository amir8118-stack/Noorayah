package com.example.service

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.NoorAyahApplication
import com.example.R
import com.example.core.PersianUtils
import com.example.core.QuranMetadata
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * 4x2 Home Screen Widget fallback per NoorAyah Section 4 for devices without
 * overlay permission or Android Go editions. Never blocks the user.
 */
class NoorAyahWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                updateAllWidgets(context, appWidgetManager, appWidgetIds)
            } finally {
                pending.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_WIDGET_NEXT) {
            val pending = goAsync()
            val app = context.applicationContext as? NoorAyahApplication
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val repo = app?.container?.repository
                    if (repo != null) {
                        val currentId = repo.getCurrentAyahGlobalId()
                        repo.markCurrentReadAndAdvance(currentId)
                    }
                    val manager = AppWidgetManager.getInstance(context)
                    val ids = manager.getAppWidgetIds(ComponentName(context, NoorAyahWidgetProvider::class.java))
                    updateAllWidgets(context, manager, ids)
                } finally {
                    pending.finish()
                }
            }
        }
    }

    companion object {
        const val ACTION_WIDGET_NEXT = "com.aistudio.noorayah.ACTION_WIDGET_NEXT"

        fun requestRefresh(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, NoorAyahWidgetProvider::class.java))
            if (ids.isEmpty()) return
            val intent = Intent(context, NoorAyahWidgetProvider::class.java).apply {
                action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
                putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
            }
            context.sendBroadcast(intent)
        }

        suspend fun updateAllWidgets(
            context: Context,
            manager: AppWidgetManager,
            widgetIds: IntArray
        ) {
            val app = context.applicationContext as? NoorAyahApplication ?: return
            val repo = app.container.repository
            val currentId = repo.getCurrentAyahGlobalId()
            val card = repo.getResolvedAyahCard(currentId)
            val todayCount = repo.getTodayCountOnce()

            val nextIntent = Intent(context, NoorAyahWidgetProvider::class.java).apply {
                action = ACTION_WIDGET_NEXT
            }
            val nextPending = PendingIntent.getBroadcast(
                context,
                1001,
                nextIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val openPending = PendingIntent.getActivity(
                context,
                1002,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val summaryText = buildString {
                append("سوره ${card.surahNameFa}، آیه ${PersianUtils.toPersianDigits(card.ayahNumber)}  •  جزء ${PersianUtils.toPersianDigits(card.juzNumber)}")
                if (!card.textUthmani.isNullOrBlank()) {
                    append("\n")
                    append(card.textUthmani)
                }
            }

            widgetIds.forEach { widgetId ->
                val views = RemoteViews(context.packageName, R.layout.widget_noorayah)
                views.setTextViewText(
                    R.id.widget_today_count,
                    "امروز: ${PersianUtils.toPersianDigits(todayCount)} آیه"
                )
                views.setTextViewText(R.id.widget_surah_info, summaryText)
                views.setOnClickPendingIntent(R.id.widget_btn_next, nextPending)
                views.setOnClickPendingIntent(R.id.widget_btn_open, openPending)
                views.setOnClickPendingIntent(R.id.widget_root, openPending)
                manager.updateAppWidget(widgetId, views)
            }
        }
    }
}
