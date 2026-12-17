package com.example.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.os.Build

enum class WidgetStyle(
    val displayName: String,
    val sizeLabel: String,
    val summary: String,
    val providerClass: Class<*>
) {
    FULL_MILESTONE(
        displayName = "Full Tracker & Milestone",
        sizeLabel = "4×3 Resizable",
        summary = "Today's count, -/+1 controls, and full live recovery milestone details.",
        providerClass = ClearAirWidgetProvider::class.java
    ),
    COMPACT_COUNTER(
        displayName = "Compact Quick Counter",
        sizeLabel = "2×2 Resizable",
        summary = "Minimalist obsidian counter with fast -/+1 buttons and smoke-free badge.",
        providerClass = CompactCounterWidgetProvider::class.java
    ),
    RECOVERY_SAVINGS(
        displayName = "Recovery & Savings",
        sizeLabel = "4×2 Resizable",
        summary = "Smoke-free clock, rupees saved (₹), milestone progress bar, and +1 button.",
        providerClass = RecoverySavingsWidgetProvider::class.java
    )
}

enum class WidgetPinOutcome {
    REQUESTED,
    UNSUPPORTED_LAUNCHER
}

object WidgetPinHelper {
    fun requestPinWidget(context: Context, style: WidgetStyle = WidgetStyle.FULL_MILESTONE): WidgetPinOutcome {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return WidgetPinOutcome.UNSUPPORTED_LAUNCHER
        }
        val appWidgetManager = AppWidgetManager.getInstance(context)
        if (!appWidgetManager.isRequestPinAppWidgetSupported) {
            return WidgetPinOutcome.UNSUPPORTED_LAUNCHER
        }
        val provider = ComponentName(context, style.providerClass)
        val accepted = appWidgetManager.requestPinAppWidget(provider, null, null)
        return if (accepted) WidgetPinOutcome.REQUESTED else WidgetPinOutcome.UNSUPPORTED_LAUNCHER
    }
}
