package com.example.data

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class AppColorTheme(
    val id: String,
    val displayName: String,
    val subtitle: String,
    val primaryHex: Long,
    val secondaryHex: Long,
    val backgroundHex: Long
) {
    MIDNIGHT_AMBER(
        id = "midnight_amber",
        displayName = "Midnight Amber",
        subtitle = "Obsidian indigo & warm sunrise gold",
        primaryHex = 0xFFFFB547,
        secondaryHex = 0xFF38BDF8,
        backgroundHex = 0xFF0B0E17
    ),
    ARCTIC_CYAN(
        id = "arctic_cyan",
        displayName = "Arctic Pulse",
        subtitle = "Deep ocean slate & electric oxygen cyan",
        primaryHex = 0xFF38E8D5,
        secondaryHex = 0xFF818CF8,
        backgroundHex = 0xFF091118
    ),
    VELVET_CORAL(
        id = "velvet_coral",
        displayName = "Dusk Horizon",
        subtitle = "Charcoal plum & luminous sunset coral",
        primaryHex = 0xFFFF8A65,
        secondaryHex = 0xFFF472B6,
        backgroundHex = 0xFF110D16
    ),
    DEEP_PINE(
        id = "deep_pine",
        displayName = "Forest Night",
        subtitle = "Deep pine slate & soft eucalyptus mint",
        primaryHex = 0xFF7ADBBF,
        secondaryHex = 0xFFA7CFC2,
        backgroundHex = 0xFF0C1412
    );

    companion object {
        fun fromId(raw: String?): AppColorTheme =
            entries.firstOrNull { it.id == raw } ?: MIDNIGHT_AMBER
    }
}

enum class SavingsCategory(val label: String) {
    TECH("Tech"),
    TRAVEL("Travel"),
    FITNESS("Fitness"),
    TREAT("Treat"),
    INVEST("Savings");

    companion object {
        fun fromLabel(raw: String?): SavingsCategory =
            entries.firstOrNull { it.name == raw || it.label == raw } ?: TREAT
    }
}

data class SavingsTarget(
    val id: String,
    val title: String,
    val targetAmountRupees: Long,
    val category: SavingsCategory = SavingsCategory.TREAT,
    val isClaimed: Boolean = false
)

enum class UserGender(val label: String) {
    UNSPECIFIED("Not set"),
    FEMALE("Female"),
    MALE("Male"),
    NON_BINARY("Non-binary"),
    PREFER_NOT_TO_SAY("Prefer not to say");

    companion object {
        fun fromId(raw: String?): UserGender =
            entries.firstOrNull { it.name == raw || it.label == raw } ?: UNSPECIFIED
    }
}

data class MotivationPrefsState(
    val selectedTheme: AppColorTheme = AppColorTheme.MIDNIGHT_AMBER,
    val pledgedDateKey: String? = null,
    val pledgeStreakCount: Int = 0,
    val savingsTargets: List<SavingsTarget> = DEFAULT_TARGETS,
    val personalReasons: List<String> = DEFAULT_REASONS,
    val userGender: UserGender = UserGender.UNSPECIFIED,
    val userAge: Int? = null,
    val heightCm: Double? = null,
    val weightKg: Double? = null,
    val restingHeartRateBpm: Long? = null,
    val latestHeartRateBpm: Long? = null,
    val spo2Percent: Double? = null,
    val todaySteps: Long? = null,
    val vitalsSourcesSummary: String? = null,
    val vitalsLastSyncedEpochMs: Long? = null
) {
    val primaryActiveTarget: SavingsTarget?
        get() = savingsTargets.firstOrNull { !it.isClaimed } ?: savingsTargets.firstOrNull()

    val rewardTitle: String
        get() = primaryActiveTarget?.title ?: "Personal Reward"

    val rewardCostRupees: Long
        get() = primaryActiveTarget?.targetAmountRupees ?: 2500L

    val bmiValue: Double?
        get() {
            val hCm = heightCm ?: return null
            val wKg = weightKg ?: return null
            if (hCm < 60.0 || wKg < 20.0) return null
            val hMeters = hCm / 100.0
            return wKg / (hMeters * hMeters)
        }

    companion object {
        val DEFAULT_TARGETS = listOf(
            SavingsTarget(
                id = "target_earbuds",
                title = "Wireless Earbuds",
                targetAmountRupees = 2500L,
                category = SavingsCategory.TECH,
                isClaimed = false
            ),
            SavingsTarget(
                id = "target_trip",
                title = "Weekend Getaway",
                targetAmountRupees = 8000L,
                category = SavingsCategory.TRAVEL,
                isClaimed = false
            )
        )

        val DEFAULT_REASONS = listOf(
            "Wake up with clear lungs and steady energy",
            "Keep thousands of rupees in my pocket every month",
            "Reclaim deeper stamina, taste, and restful sleep",
            "Stay healthy and fully present for the people I love"
        )
    }
}

class AppPreferencesStore(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _state = MutableStateFlow(loadState())
    val state: StateFlow<MotivationPrefsState> = _state.asStateFlow()

    private fun loadState(): MotivationPrefsState {
        val theme = AppColorTheme.fromId(prefs.getString(KEY_THEME, AppColorTheme.MIDNIGHT_AMBER.id))
        val pledgedDate = prefs.getString(KEY_PLEDGED_DATE, null)
        val pledgeStreak = prefs.getInt(KEY_PLEDGE_STREAK, 0).coerceAtLeast(0)
        val targets = parseTargets(prefs.getString(KEY_TARGETS_JSON, null))
        val reasons = parseReasons(prefs.getString(KEY_REASONS_JSON, null))
        val gender = UserGender.fromId(prefs.getString(KEY_GENDER, null))
        val age = prefs.getInt(KEY_AGE, -1).takeIf { it in 13..120 }
        val heightCm = readOptionalDouble(KEY_HEIGHT_CM)
        val weightKg = readOptionalDouble(KEY_WEIGHT_KG)
        val restingHr = prefs.getLong(KEY_RESTING_HR, -1L).takeIf { it > 0L }
        val latestHr = prefs.getLong(KEY_LATEST_HR, -1L).takeIf { it > 0L }
        val spo2 = readOptionalDouble(KEY_SPO2)
        val steps = prefs.getLong(KEY_STEPS_TODAY, -1L).takeIf { it >= 0L }
        val sources = prefs.getString(KEY_VITALS_SOURCES, null)?.takeIf { it.isNotBlank() }
        val syncedMs = prefs.getLong(KEY_VITALS_SYNCED_MS, -1L).takeIf { it > 0L }

        return MotivationPrefsState(
            selectedTheme = theme,
            pledgedDateKey = pledgedDate,
            pledgeStreakCount = pledgeStreak,
            savingsTargets = targets,
            personalReasons = reasons,
            userGender = gender,
            userAge = age,
            heightCm = heightCm,
            weightKg = weightKg,
            restingHeartRateBpm = restingHr,
            latestHeartRateBpm = latestHr,
            spo2Percent = spo2,
            todaySteps = steps,
            vitalsSourcesSummary = sources,
            vitalsLastSyncedEpochMs = syncedMs
        )
    }

    private fun readOptionalDouble(key: String): Double? {
        if (!prefs.contains(key)) return null
        val raw = prefs.getString(key, null) ?: return null
        return raw.toDoubleOrNull()
    }

    fun setTheme(theme: AppColorTheme) {
        prefs.edit { putString(KEY_THEME, theme.id) }
        _state.value = _state.value.copy(selectedTheme = theme)
    }

    fun commitDailyPledge(todayKey: String = DateKeys.todayKey()): Boolean {
        val current = _state.value
        if (current.pledgedDateKey == todayKey) return false
        val nextStreak = current.pledgeStreakCount + 1
        prefs.edit {
            putString(KEY_PLEDGED_DATE, todayKey)
            putInt(KEY_PLEDGE_STREAK, nextStreak)
        }
        _state.value = current.copy(
            pledgedDateKey = todayKey,
            pledgeStreakCount = nextStreak
        )
        return true
    }

    fun updateRewardGoal(title: String, costRupees: Long) {
        val cleanTitle = title.trim().take(60).ifBlank { "Personal Reward" }
        val cleanCost = costRupees.coerceIn(50L, 5_000_000L)
        val current = _state.value.savingsTargets
        val primary = current.firstOrNull { !it.isClaimed } ?: current.firstOrNull()
        val updated = if (primary != null) {
            current.map { item ->
                if (item.id == primary.id) {
                    item.copy(title = cleanTitle, targetAmountRupees = cleanCost)
                } else {
                    item
                }
            }
        } else {
            listOf(
                SavingsTarget(
                    id = UUID.randomUUID().toString(),
                    title = cleanTitle,
                    targetAmountRupees = cleanCost,
                    category = SavingsCategory.TREAT,
                    isClaimed = false
                )
            )
        }
        saveTargets(updated)
    }

    fun setInitialSavingsTarget(
        title: String,
        targetAmountRupees: Long,
        category: SavingsCategory = SavingsCategory.TREAT
    ) {
        val cleanTitle = title.trim().take(60).ifBlank { "First Smoke-Free Reward" }
        val cleanCost = targetAmountRupees.coerceIn(50L, 5_000_000L)
        val first = SavingsTarget(
            id = UUID.randomUUID().toString(),
            title = cleanTitle,
            targetAmountRupees = cleanCost,
            category = category,
            isClaimed = false
        )
        saveTargets(listOf(first))
    }

    fun addSavingsTarget(
        title: String,
        targetAmountRupees: Long,
        category: SavingsCategory
    ) {
        val cleanTitle = title.trim().take(60)
        if (cleanTitle.isEmpty()) return
        val cleanCost = targetAmountRupees.coerceIn(50L, 5_000_000L)
        val newTarget = SavingsTarget(
            id = UUID.randomUUID().toString(),
            title = cleanTitle,
            targetAmountRupees = cleanCost,
            category = category,
            isClaimed = false
        )
        saveTargets((_state.value.savingsTargets + newTarget).take(15))
    }

    fun deleteSavingsTarget(targetId: String) {
        saveTargets(_state.value.savingsTargets.filterNot { it.id == targetId })
    }

    fun toggleClaimTarget(targetId: String) {
        val updated = _state.value.savingsTargets.map { target ->
            if (target.id == targetId) target.copy(isClaimed = !target.isClaimed) else target
        }
        saveTargets(updated)
    }

    fun addPersonalReason(reason: String) {
        val clean = reason.trim().take(120)
        if (clean.isEmpty()) return
        val updated = (_state.value.personalReasons + clean).distinct().take(12)
        saveReasons(updated)
    }

    fun removePersonalReason(reason: String) {
        val updated = _state.value.personalReasons.filterNot { it == reason }
        saveReasons(updated)
    }

    fun updateBodyProfile(
        gender: UserGender,
        ageYears: Int?,
        heightCm: Double?,
        weightKg: Double?
    ) {
        val cleanAge = ageYears?.coerceIn(13, 120)
        val cleanHeight = heightCm?.coerceIn(60.0, 260.0)
        val cleanWeight = weightKg?.coerceIn(20.0, 350.0)
        prefs.edit {
            putString(KEY_GENDER, gender.name)
            if (cleanAge != null) putInt(KEY_AGE, cleanAge) else remove(KEY_AGE)
            if (cleanHeight != null) putString(KEY_HEIGHT_CM, cleanHeight.toString()) else remove(KEY_HEIGHT_CM)
            if (cleanWeight != null) putString(KEY_WEIGHT_KG, cleanWeight.toString()) else remove(KEY_WEIGHT_KG)
        }
        _state.value = _state.value.copy(
            userGender = gender,
            userAge = cleanAge,
            heightCm = cleanHeight,
            weightKg = cleanWeight
        )
    }

    fun applyHealthConnectSnapshot(snapshot: HealthVitalsSnapshot) {
        val current = _state.value
        val nextHeight = snapshot.heightCm ?: current.heightCm
        val nextWeight = snapshot.weightKg ?: current.weightKg
        val nextRestingHr = snapshot.restingHeartRateBpm ?: current.restingHeartRateBpm
        val nextLatestHr = snapshot.latestHeartRateBpm ?: current.latestHeartRateBpm
        val nextSpo2 = snapshot.spo2Percent ?: current.spo2Percent
        val nextSteps = snapshot.todaySteps ?: current.todaySteps
        val nextSources = snapshot.sourcesSummary ?: current.vitalsSourcesSummary
        val nextSyncedMs = snapshot.lastSyncedEpochMs ?: current.vitalsLastSyncedEpochMs

        prefs.edit {
            if (nextHeight != null) putString(KEY_HEIGHT_CM, nextHeight.toString())
            if (nextWeight != null) putString(KEY_WEIGHT_KG, nextWeight.toString())
            if (nextRestingHr != null) putLong(KEY_RESTING_HR, nextRestingHr)
            if (nextLatestHr != null) putLong(KEY_LATEST_HR, nextLatestHr)
            if (nextSpo2 != null) putString(KEY_SPO2, nextSpo2.toString())
            if (nextSteps != null) putLong(KEY_STEPS_TODAY, nextSteps)
            if (nextSources != null) putString(KEY_VITALS_SOURCES, nextSources)
            if (nextSyncedMs != null) putLong(KEY_VITALS_SYNCED_MS, nextSyncedMs)
        }
        _state.value = current.copy(
            heightCm = nextHeight,
            weightKg = nextWeight,
            restingHeartRateBpm = nextRestingHr,
            latestHeartRateBpm = nextLatestHr,
            spo2Percent = nextSpo2,
            todaySteps = nextSteps,
            vitalsSourcesSummary = nextSources,
            vitalsLastSyncedEpochMs = nextSyncedMs
        )
    }

    fun resetProgressForFreshStart() {
        val currentTheme = _state.value.selectedTheme
        prefs.edit {
            remove(KEY_PLEDGED_DATE)
            remove(KEY_PLEDGE_STREAK)
            remove(KEY_REWARD_TITLE)
            remove(KEY_REWARD_COST)
            remove(KEY_TARGETS_JSON)
            remove(KEY_REASONS_JSON)
            remove(KEY_GENDER)
            remove(KEY_AGE)
            remove(KEY_HEIGHT_CM)
            remove(KEY_WEIGHT_KG)
            remove(KEY_RESTING_HR)
            remove(KEY_LATEST_HR)
            remove(KEY_SPO2)
            remove(KEY_STEPS_TODAY)
            remove(KEY_VITALS_SOURCES)
            remove(KEY_VITALS_SYNCED_MS)
            putString(KEY_THEME, currentTheme.id)
        }
        _state.value = MotivationPrefsState(
            selectedTheme = currentTheme,
            pledgedDateKey = null,
            pledgeStreakCount = 0,
            savingsTargets = MotivationPrefsState.DEFAULT_TARGETS,
            personalReasons = MotivationPrefsState.DEFAULT_REASONS
        )
    }

    private fun saveTargets(targets: List<SavingsTarget>) {
        val array = JSONArray()
        targets.forEach { target ->
            val obj = JSONObject()
                .put("id", target.id)
                .put("title", target.title)
                .put("cost", target.targetAmountRupees)
                .put("category", target.category.name)
                .put("claimed", target.isClaimed)
            array.put(obj)
        }
        prefs.edit { putString(KEY_TARGETS_JSON, array.toString()) }
        _state.value = _state.value.copy(savingsTargets = targets)
    }

    private fun parseTargets(json: String?): List<SavingsTarget> {
        if (json.isNullOrBlank()) {
            val legacyTitle = prefs.getString(KEY_REWARD_TITLE, null)?.trim()?.take(60)
            val legacyCost = prefs.getLong(KEY_REWARD_COST, -1L)
            return if (!legacyTitle.isNullOrBlank() && legacyCost > 0L) {
                listOf(
                    SavingsTarget(
                        id = "target_migrated",
                        title = legacyTitle,
                        targetAmountRupees = legacyCost.coerceIn(50L, 5_000_000L),
                        category = SavingsCategory.TREAT,
                        isClaimed = false
                    )
                )
            } else {
                MotivationPrefsState.DEFAULT_TARGETS
            }
        }
        return try {
            val arr = JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id").ifBlank { UUID.randomUUID().toString() }
                    val title = obj.optString("title").trim()
                    val cost = obj.optLong("cost", 1000L).coerceIn(50L, 5_000_000L)
                    val cat = SavingsCategory.fromLabel(obj.optString("category"))
                    val claimed = obj.optBoolean("claimed", false)
                    if (title.isNotEmpty()) {
                        add(
                            SavingsTarget(
                                id = id,
                                title = title,
                                targetAmountRupees = cost,
                                category = cat,
                                isClaimed = claimed
                            )
                        )
                    }
                }
            }
        } catch (_: Exception) {
            MotivationPrefsState.DEFAULT_TARGETS
        }
    }

    private fun saveReasons(reasons: List<String>) {
        val array = JSONArray()
        reasons.forEach { array.put(it) }
        prefs.edit { putString(KEY_REASONS_JSON, array.toString()) }
        _state.value = _state.value.copy(personalReasons = reasons)
    }

    private fun parseReasons(json: String?): List<String> {
        if (json.isNullOrBlank()) return MotivationPrefsState.DEFAULT_REASONS
        return try {
            val arr = JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    val text = arr.optString(i).trim()
                    if (text.isNotEmpty()) add(text)
                }
            }
        } catch (_: Exception) {
            MotivationPrefsState.DEFAULT_REASONS
        }
    }

    companion object {
        private const val PREFS_NAME = "smoke_free_prefs"
        private const val KEY_THEME = "selected_theme"
        private const val KEY_PLEDGED_DATE = "pledged_date_key"
        private const val KEY_PLEDGE_STREAK = "pledge_streak_count"
        private const val KEY_REWARD_TITLE = "reward_title"
        private const val KEY_REWARD_COST = "reward_cost_rupees"
        private const val KEY_TARGETS_JSON = "savings_targets_json"
        private const val KEY_REASONS_JSON = "personal_reasons_json"
        private const val KEY_GENDER = "user_gender"
        private const val KEY_AGE = "user_age"
        private const val KEY_HEIGHT_CM = "user_height_cm"
        private const val KEY_WEIGHT_KG = "user_weight_kg"
        private const val KEY_RESTING_HR = "vitals_resting_hr"
        private const val KEY_LATEST_HR = "vitals_latest_hr"
        private const val KEY_SPO2 = "vitals_spo2"
        private const val KEY_STEPS_TODAY = "vitals_steps_today"
        private const val KEY_VITALS_SOURCES = "vitals_sources_summary"
        private const val KEY_VITALS_SYNCED_MS = "vitals_last_synced_ms"
    }
}
