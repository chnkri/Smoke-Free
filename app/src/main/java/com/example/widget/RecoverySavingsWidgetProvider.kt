package com.example.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.os.Bundle
import android.view.View
import android.widget.RemoteViews
import com.example.R
import com.example.data.RecoveryTimelineCatalog
import com.example.data.WidgetSyncStore
import kotlin.math.max

class RecoverySavingsWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (id in appWidgetIds) {
            updateWidgetInstance(
                context = context,
                appWidgetManager = appWidgetManager,
                appWidgetId = id,
                options = appWidgetManager.getAppWidgetOptions(id)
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

    companion object {
        fun refreshAllWidgets(context: Context) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, RecoverySavingsWidgetProvider::class.java)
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

        private fun updateWidgetInstance(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int,
            options: Bundle?
        ) {
            val nowMs = System.currentTimeMillis()
            val snapshot = WidgetSyncStore(context).readSnapshot(nowMs)
            val views = RemoteViews(context.packageName, R.layout.widget_recovery_savings)

            val minHeightDp = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 140) ?: 140
            val smokeFreeMs = max(0L, nowMs - snapshot.lastSmokeEpochMs)
            val smokeFreeLabel = RecoveryTimelineCatalog.formatDurationCompact(smokeFreeMs)
            val currentMilestone = RecoveryTimelineCatalog.evaluate(smokeFreeMs).firstOrNull { !it.unlocked }

            views.setTextViewText(R.id.recovery_clock, smokeFreeLabel)
            views.setTextViewText(R.id.recovery_saved, snapshot.moneySavedDisplay)
            views.setTextViewText(
                R.id.recovery_today_line,
                "${snapshot.todayCount} today • ${snapshot.cigsAvoidedTotal} avoided"
            )

            if (currentMilestone != null) {
                val pct = (currentMilestone.progressFraction * 100f).toInt().coerceIn(0, 100)
                val remaining = RecoveryTimelineCatalog.formatRemainingReadable(currentMilestone.remainingMs)
                views.setTextViewText(R.id.recovery_milestone_title, currentMilestone.milestone.title)
                views.setTextViewText(R.id.recovery_milestone_pct, "$pct%")
                views.setTextViewText(
                    R.id.recovery_milestone_detail,
                    "$remaining — ${currentMilestone.milestone.shortSummary}"
                )
                views.setProgressBar(R.id.recovery_milestone_bar, 100, pct, false)
            } else {
                views.setTextViewText(
                    R.id.recovery_milestone_title,
                    context.getString(R.string.widget_milestone_all_done)
                )
                views.setTextViewText(R.id.recovery_milestone_pct, "100%")
                views.setTextViewText(
                    R.id.recovery_milestone_detail,
                    "Every major biological recovery milestone is unlocked!"
                )
                views.setProgressBar(R.id.recovery_milestone_bar, 100, 100, false)
            }

            views.setViewVisibility(
                R.id.recovery_milestone_detail,
                if (minHeightDp >= 155) View.VISIBLE else View.GONE
            )
            views.setViewVisibility(
                R.id.recovery_milestone_box,
                if (minHeightDp >= 95) View.VISIBLE else View.GONE
            )

            val openAppIntent = ClearAirWidgetProvider.createOpenAppPendingIntent(context, 300)
            views.setOnClickPendingIntent(R.id.recovery_stats_tap, openAppIntent)
            views.setOnClickPendingIntent(R.id.recovery_milestone_box, openAppIntent)
            views.setOnClickPendingIntent(
                R.id.recovery_btn_increment,
                ClearAirWidgetProvider.createActionPendingIntent(
                    context,
                    ClearAirWidgetProvider.ACTION_INCREMENT,
                    301
                )
            )

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
