package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews
import androidx.core.graphics.toColorInt
import com.example.MainActivity
import com.example.R
import com.example.data.ClearAirRepository
import com.example.data.DateKeys
import com.example.data.RecoveryTimelineCatalog
import com.example.data.WidgetSyncStore
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.max

class ClearAirWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            updateWidgetInstance(
                context = context,
                appWidgetManager = appWidgetManager,
                appWidgetId = appWidgetId,
                options = appWidgetManager.getAppWidgetOptions(appWidgetId)
            )
        }
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        updateWidgetInstance(context, appWidgetManager, appWidgetId, newOptions)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_INCREMENT -> handleDeltaAction(context, delta = 1)
            ACTION_DECREMENT -> handleDeltaAction(context, delta = -1)
        }
    }

    private fun handleDeltaAction(context: Context, delta: Int) {
        val store = WidgetSyncStore(context)
        val updated = store.applyWidgetDelta(delta)
        refreshAllWidgetStyles(context)

        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val uid = Firebase.auth.currentUser?.uid
                if (!uid.isNullOrBlank()) {
                    val repo = ClearAirRepository(context.applicationContext)
                    repo.setDailyCountDirect(
                        userId = uid,
                        dateKey = updated.dateKey,
                        targetCount = updated.todayCount,
                        updateLastSmokeIfToday = delta > 0
                    )
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_INCREMENT = "com.example.widget.ACTION_INCREMENT_CIG"
        const val ACTION_DECREMENT = "com.example.widget.ACTION_DECREMENT_CIG"

        fun refreshAllWidgetStyles(context: Context) {
            refreshAllWidgets(context)
            CompactCounterWidgetProvider.refreshAllWidgets(context)
            RecoverySavingsWidgetProvider.refreshAllWidgets(context)
        }

        fun refreshAllWidgets(context: Context) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, ClearAirWidgetProvider::class.java)
            val ids = appWidgetManager.getAppWidgetIds(component)
            for (id in ids) {
                updateWidgetInstance(
                    context = context,
                    appWidgetManager = appWidgetManager,
                    appWidgetId = id,
                    options = appWidgetManager.getAppWidgetOptions(id)
                )
            }
        }

        internal fun createActionPendingIntent(
            context: Context,
            action: String,
            requestCode: Int
        ): PendingIntent {
            val intent = Intent(context, ClearAirWidgetProvider::class.java).apply {
                this.action = action
            }
            return PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        internal fun createOpenAppPendingIntent(context: Context, requestCode: Int): PendingIntent {
            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            return PendingIntent.getActivity(
                context,
                requestCode,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        private fun updateWidgetInstance(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int,
            options: Bundle?
        ) {
            val nowMs = System.currentTimeMillis()
            val snapshot = WidgetSyncStore(context).readSnapshot(nowMs)
            val views = RemoteViews(context.packageName, R.layout.widget_clearair)

            val minHeightDp = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 160) ?: 160
            val minWidthDp = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 250) ?: 250

            val smokeFreeMs = max(0L, nowMs - snapshot.lastSmokeEpochMs)
            val smokeFreeLabel = RecoveryTimelineCatalog.formatDurationCompact(smokeFreeMs)
            val headerDate = if (minWidthDp >= 240) {
                "${DateKeys.readableToday(nowMs)} • $smokeFreeLabel free"
            } else {
                "$smokeFreeLabel free"
            }

            views.setTextViewText(R.id.widget_date, headerDate)
            views.setTextViewText(R.id.widget_count, snapshot.todayCount.toString())

            val statusText: String
            val statusColor: Int
            when {
                snapshot.todayCount == 0L -> {
                    statusText = context.getString(R.string.widget_status_smoke_free)
                    statusColor = "#38BDF8".toColorInt()
                }
                snapshot.dailyTarget > 0L && snapshot.todayCount <= snapshot.dailyTarget -> {
                    statusText = context.getString(
                        R.string.widget_status_within_target,
                        snapshot.todayCount,
                        snapshot.dailyTarget
                    )
                    statusColor = "#FFB547".toColorInt()
                }
                else -> {
                    statusText = context.getString(
                        R.string.widget_status_logged,
                        snapshot.todayCount,
                        snapshot.baselinePerDay
                    )
                    statusColor = "#F97066".toColorInt()
                }
            }
            views.setTextViewText(R.id.widget_status, statusText)
            views.setTextColor(R.id.widget_status, statusColor)

            val milestones = RecoveryTimelineCatalog.evaluate(smokeFreeMs)
            val currentMilestone = milestones.firstOrNull { !it.unlocked }
            if (currentMilestone != null) {
                val pct = (currentMilestone.progressFraction * 100f).toInt().coerceIn(0, 100)
                val remaining = RecoveryTimelineCatalog.formatRemainingReadable(currentMilestone.remainingMs)
                views.setTextViewText(
                    R.id.widget_milestone_kicker,
                    context.getString(R.string.widget_milestone_label)
                )
                views.setTextViewText(R.id.widget_milestone_meta, "$pct% • $remaining")
                views.setTextViewText(R.id.widget_milestone_title, currentMilestone.milestone.title)
                views.setTextViewText(R.id.widget_milestone_detail, currentMilestone.milestone.shortSummary)
                views.setProgressBar(R.id.widget_milestone_progress, 100, pct, false)
            } else {
                views.setTextViewText(R.id.widget_milestone_kicker, "RECOVERY COMPLETE")
                views.setTextViewText(R.id.widget_milestone_meta, "100%")
                views.setTextViewText(
                    R.id.widget_milestone_title,
                    context.getString(R.string.widget_milestone_all_done)
                )
                views.setTextViewText(
                    R.id.widget_milestone_detail,
                    "Every major cardiovascular and lung milestone has been reached."
                )
                views.setProgressBar(R.id.widget_milestone_progress, 100, 100, false)
            }

            views.setViewVisibility(
                R.id.widget_milestone_detail,
                if (minHeightDp >= 165) View.VISIBLE else View.GONE
            )
            views.setViewVisibility(
                R.id.widget_milestone_kicker,
                if (minHeightDp >= 130) View.VISIBLE else View.GONE
            )
            views.setViewVisibility(
                R.id.widget_milestone_container,
                if (minHeightDp >= 95) View.VISIBLE else View.GONE
            )

            val openAppPendingIntent = createOpenAppPendingIntent(context, 100)
            views.setOnClickPendingIntent(R.id.widget_header, openAppPendingIntent)
            views.setOnClickPendingIntent(R.id.widget_stats_tap, openAppPendingIntent)
            views.setOnClickPendingIntent(R.id.widget_milestone_container, openAppPendingIntent)
            views.setOnClickPendingIntent(
                R.id.widget_btn_increment,
                createActionPendingIntent(context, ACTION_INCREMENT, 101)
            )
            views.setOnClickPendingIntent(
                R.id.widget_btn_decrement,
                createActionPendingIntent(context, ACTION_DECREMENT, 102)
            )

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
