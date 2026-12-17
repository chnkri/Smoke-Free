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

class CompactCounterWidgetProvider : AppWidgetProvider() {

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
            val component = ComponentName(context, CompactCounterWidgetProvider::class.java)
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
            val views = RemoteViews(context.packageName, R.layout.widget_compact_counter)

            val minHeightDp = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 120) ?: 120
            val smokeFreeMs = max(0L, nowMs - snapshot.lastSmokeEpochMs)
            val smokeFreeLabel = RecoveryTimelineCatalog.formatDurationCompact(smokeFreeMs)
            val currentMilestone = RecoveryTimelineCatalog.evaluate(smokeFreeMs).firstOrNull { !it.unlocked }

            views.setTextViewText(R.id.compact_smoke_free, "$smokeFreeLabel free")
            views.setTextViewText(R.id.compact_count, snapshot.todayCount.toString())

            val milestoneText = if (currentMilestone != null) {
                val pct = (currentMilestone.progressFraction * 100f).toInt().coerceIn(0, 100)
                "${currentMilestone.milestone.title} • $pct%"
            } else {
                "All milestones reached"
            }
            views.setTextViewText(R.id.compact_milestone_chip, milestoneText)
            views.setViewVisibility(
                R.id.compact_milestone_chip,
                if (minHeightDp >= 115) View.VISIBLE else View.GONE
            )

            val openAppIntent = ClearAirWidgetProvider.createOpenAppPendingIntent(context, 200)
            views.setOnClickPendingIntent(R.id.compact_header, openAppIntent)
            views.setOnClickPendingIntent(R.id.compact_count_tap, openAppIntent)
            views.setOnClickPendingIntent(
                R.id.compact_btn_increment,
                ClearAirWidgetProvider.createActionPendingIntent(
                    context,
                    ClearAirWidgetProvider.ACTION_INCREMENT,
                    201
                )
            )
            views.setOnClickPendingIntent(
                R.id.compact_btn_decrement,
                ClearAirWidgetProvider.createActionPendingIntent(
                    context,
                    ClearAirWidgetProvider.ACTION_DECREMENT,
                    202
                )
            )

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
