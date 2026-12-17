package com.example.data

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit

data class WidgetSnapshot(
    val dateKey: String,
    val todayCount: Long,
    val dailyTarget: Long,
    val baselinePerDay: Long,
    val lastSmokeEpochMs: Long,
    val moneySavedDisplay: String,
    val cigsAvoidedTotal: Long,
    val userId: String?
)

/**
 * Lightweight local mirror backing all 3 Smoke Free Home Screen Widgets so renders and +1/-1
 * button taps respond immediately even when the app process is cold, while syncing
 * changes back to Firebase Firestore whenever authenticated.
 */
class WidgetSyncStore(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun readSnapshot(nowMs: Long = System.currentTimeMillis()): WidgetSnapshot {
        val todayKey = DateKeys.todayKey(nowMs)
        val storedKey = prefs.getString(KEY_DATE, null)
        val todayCount = if (storedKey == todayKey) {
            prefs.getLong(KEY_TODAY_COUNT, 0L).coerceIn(0L, 200L)
        } else {
            0L
        }
        return WidgetSnapshot(
            dateKey = todayKey,
            todayCount = todayCount,
            dailyTarget = prefs.getLong(KEY_DAILY_TARGET, 0L).coerceIn(0L, 100L),
            baselinePerDay = prefs.getLong(KEY_BASELINE, 10L).coerceIn(1L, 100L),
            lastSmokeEpochMs = prefs.getLong(KEY_LAST_SMOKE_MS, nowMs),
            moneySavedDisplay = prefs.getString(KEY_MONEY_SAVED, "₹0") ?: "₹0",
            cigsAvoidedTotal = prefs.getLong(KEY_CIGS_AVOIDED, 0L).coerceAtLeast(0L),
            userId = prefs.getString(KEY_USER_ID, null)
        )
    }

    fun writeSyncedState(
        userId: String,
        dateKey: String,
        todayCount: Long,
        dailyTarget: Long,
        baselinePerDay: Long,
        lastSmokeEpochMs: Long,
        moneySavedDisplay: String = "₹0",
        cigsAvoidedTotal: Long = 0L
    ) {
        prefs.edit {
            putString(KEY_USER_ID, userId)
            putString(KEY_DATE, dateKey)
            putLong(KEY_TODAY_COUNT, todayCount.coerceIn(0L, 200L))
            putLong(KEY_DAILY_TARGET, dailyTarget.coerceIn(0L, 100L))
            putLong(KEY_BASELINE, baselinePerDay.coerceIn(1L, 100L))
            putLong(KEY_LAST_SMOKE_MS, lastSmokeEpochMs)
            putString(KEY_MONEY_SAVED, moneySavedDisplay)
            putLong(KEY_CIGS_AVOIDED, cigsAvoidedTotal.coerceAtLeast(0L))
        }
    }

    fun applyWidgetDelta(delta: Int, nowMs: Long = System.currentTimeMillis()): WidgetSnapshot {
        val current = readSnapshot(nowMs)
        val nextCount = (current.todayCount + delta).coerceIn(0L, 200L)
        val nextLastSmoke = if (delta > 0) nowMs else current.lastSmokeEpochMs
        prefs.edit {
            putString(KEY_DATE, current.dateKey)
            putLong(KEY_TODAY_COUNT, nextCount)
            putLong(KEY_LAST_SMOKE_MS, nextLastSmoke)
        }
        return current.copy(todayCount = nextCount, lastSmokeEpochMs = nextLastSmoke)
    }

    fun resetForFreshStart(nowMs: Long = System.currentTimeMillis()) {
        prefs.edit {
            putString(KEY_DATE, DateKeys.todayKey(nowMs))
            putLong(KEY_TODAY_COUNT, 0L)
            putLong(KEY_DAILY_TARGET, 0L)
            putLong(KEY_BASELINE, 10L)
            putLong(KEY_LAST_SMOKE_MS, nowMs)
            putString(KEY_MONEY_SAVED, "₹0")
            putLong(KEY_CIGS_AVOIDED, 0L)
        }
    }

    fun clearOnSignOut() {
        prefs.edit {
            remove(KEY_USER_ID)
            putLong(KEY_TODAY_COUNT, 0L)
            putString(KEY_MONEY_SAVED, "₹0")
            putLong(KEY_CIGS_AVOIDED, 0L)
        }
    }

    companion object {
        private const val PREFS_NAME = "clearair_widget_sync"
        private const val KEY_USER_ID = "user_id"
        private const val KEY_DATE = "date_key"
        private const val KEY_TODAY_COUNT = "today_count"
        private const val KEY_DAILY_TARGET = "daily_target"
        private const val KEY_BASELINE = "baseline_per_day"
        private const val KEY_LAST_SMOKE_MS = "last_smoke_ms"
        private const val KEY_MONEY_SAVED = "money_saved_display"
        private const val KEY_CIGS_AVOIDED = "cigs_avoided_total"
    }
}
