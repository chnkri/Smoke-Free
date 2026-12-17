package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

@Keep
@IgnoreExtraProperties
data class QuitProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val quitStartEpochMs: Long = 0L,
    val lastSmokeEpochMs: Long = 0L,
    val baselineCigsPerDay: Long = 10L,
    val dailyTargetCigs: Long = 0L,
    val cigarettesPerPack: Long = 10L,
    val packPriceCents: Long = 18000L,
    val currencySymbol: String = "₹",
    val cravingsDefeated: Long = 0L,
    val bestMiniGameScore: Long = 0L,
    val motivationReason: String = "Breathe easier and feel stronger every day",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DailyLog(
    @DocumentId val id: String = "",
    val dateKey: String = "",
    val count: Long = 0L,
    val lastTrigger: String? = null,
    val note: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CravingWin(
    @DocumentId val id: String = "",
    val toolUsed: String = ToolkitTool.QUICK_WIN.wireValue,
    val trigger: String = "Craving Now",
    @ServerTimestamp val createdAt: Timestamp? = null
)

enum class ToolkitTool(val wireValue: String, val displayLabel: String) {
    BREATHING("BREATHING", "Guided Breathing"),
    MINI_GAME("MINI_GAME", "Clear the Mist"),
    MOTIVATION("MOTIVATION", "Motivational Boost"),
    QUICK_WIN("QUICK_WIN", "Quick Win");

    companion object {
        fun fromWire(raw: String?): ToolkitTool =
            entries.firstOrNull { it.wireValue == raw } ?: QUICK_WIN
    }
}

object DateKeys {
    private val keyPattern = Regex("^[0-9]{4}-[0-9]{2}-[0-9]{2}$")

    fun todayKey(nowMs: Long = System.currentTimeMillis()): String {
        val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return formatter.format(Date(nowMs))
    }

    fun daysAgoKey(daysAgo: Int, nowMs: Long = System.currentTimeMillis()): String {
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMs
            add(Calendar.DAY_OF_YEAR, -daysAgo)
        }
        val formatter = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return formatter.format(cal.time)
    }

    fun shortDayLabel(daysAgo: Int, nowMs: Long = System.currentTimeMillis()): String {
        if (daysAgo == 0) return "Today"
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMs
            add(Calendar.DAY_OF_YEAR, -daysAgo)
        }
        return SimpleDateFormat("EEE", Locale.US).format(cal.time)
    }

    fun readableToday(nowMs: Long = System.currentTimeMillis()): String {
        return SimpleDateFormat("EEE, MMM d", Locale.US).format(Date(nowMs))
    }

    fun readableDateOnly(epochMs: Long): String {
        return SimpleDateFormat("dd MMM yyyy", Locale.US).format(Date(epochMs))
    }

    fun readableTimeOnly(epochMs: Long): String {
        return SimpleDateFormat("h:mm a", Locale.US).format(Date(epochMs))
    }

    fun readableDateTime(epochMs: Long): String {
        return SimpleDateFormat("dd MMM yyyy • h:mm a", Locale.US).format(Date(epochMs))
    }

    fun isValid(dateKey: String): Boolean = dateKey.length == 10 && keyPattern.matches(dateKey)
}

val SMOKING_TRIGGER_TAGS = listOf(
    "Stress",
    "Coffee",
    "After Meal",
    "Social",
    "Routine",
    "Boredom"
)
