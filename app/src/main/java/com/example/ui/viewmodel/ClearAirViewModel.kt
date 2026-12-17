package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ClearAirRepository
import com.example.data.CravingWin
import com.example.data.DailyLog
import com.example.data.DateKeys
import com.example.data.MilestoneProgress
import com.example.data.QuitProfile
import com.example.data.RecoveryTimelineCatalog
import com.example.data.ToolkitTool
import com.example.data.WidgetSyncStore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.max

data class DayBarPoint(
    val dateKey: String,
    val label: String,
    val count: Long,
    val isToday: Boolean
)

data class ClearAirDashboardData(
    val profile: QuitProfile,
    val todayKey: String,
    val todayCount: Long,
    val todayLastTrigger: String?,
    val smokeFreeDurationMs: Long,
    val smokeFreeFormatted: String,
    val smokeFreeDaysExact: Double,
    val cigsAvoidedTotal: Long,
    val moneySavedFormatted: String,
    val last7Days: List<DayBarPoint>,
    val milestones: List<MilestoneProgress>,
    val overallRecoveryPercent: Int,
    val unlockedMilestonesCount: Int,
    val nextMilestone: MilestoneProgress?,
    val recentCravingWins: List<CravingWin>,
    val isBusy: Boolean
)

sealed interface ClearAirUiState {
    data object Loading : ClearAirUiState
    data class NeedsBaselineSetup(val isBusy: Boolean = false) : ClearAirUiState
    data class Ready(val data: ClearAirDashboardData) : ClearAirUiState
    data class Error(val message: String) : ClearAirUiState
}

class ClearAirViewModel(
    private val repository: ClearAirRepository,
    private val widgetSyncStore: WidgetSyncStore,
    private val currentUserId: String,
    private val onRefreshWidgets: () -> Unit
) : ViewModel() {

    private val _isBusy = MutableStateFlow(false)
    private var lastWidgetSyncKey: String? = null
    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val events: SharedFlow<String> = _events.asSharedFlow()

    // Live 1-second ticker driving real-time smoke-free clock and milestone bars
    private val tickerFlow: Flow<Long> = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(1000L)
        }
    }

    init {
        viewModelScope.launch {
            val result = repository.migrateLegacyCurrencyIfNeeded(currentUserId)
            result.onFailure { err ->
                Log.w(TAG, "Currency migration check skipped", err)
            }
        }
    }

    val uiState: StateFlow<ClearAirUiState> = combine(
        repository.observeProfile(currentUserId),
        repository.observeDailyLogs(currentUserId),
        repository.observeCravingWins(currentUserId),
        tickerFlow,
        _isBusy
    ) { profile, logs, wins, nowMs, busy ->
        if (profile == null) {
            return@combine ClearAirUiState.NeedsBaselineSetup(isBusy = busy)
        }
        val effectiveProfile = profile
        val todayKey = DateKeys.todayKey(nowMs)
        val logsByDate = logs.associateBy { it.dateKey }
        val todayLog = logsByDate[todayKey]
        val todayCount = todayLog?.count ?: 0L

        val smokeFreeMs = max(0L, nowMs - effectiveProfile.lastSmokeEpochMs)
        val smokeFreeDaysExact = smokeFreeMs / 86_400_000.0
        val daysSinceStart = max(1.0, (nowMs - effectiveProfile.quitStartEpochMs) / 86_400_000.0)
        val startDateKey = DateKeys.todayKey(effectiveProfile.quitStartEpochMs)
        val smokedSinceStart = logs
            .filter { it.dateKey >= startDateKey }
            .sumOf { it.count }
        val expectedBaseline = (daysSinceStart * effectiveProfile.baselineCigsPerDay).toLong()
        val cigsAvoided = max(0L, expectedBaseline - smokedSinceStart)

        val packSize = effectiveProfile.cigarettesPerPack.coerceAtLeast(1L).toDouble()
        val savedCents = ((cigsAvoided.toDouble() / packSize) * effectiveProfile.packPriceCents).toLong()
        val moneyFormatted = formatMoney(savedCents, effectiveProfile.currencySymbol)

        // Keep all 3 home screen widget mirrors synced without spamming Binder IPC every 1s
        val minuteBucket = smokeFreeMs / 60_000L
        val syncKey = "$currentUserId|$todayKey|$todayCount|${effectiveProfile.dailyTargetCigs}|" +
            "${effectiveProfile.baselineCigsPerDay}|${effectiveProfile.lastSmokeEpochMs}|" +
            "$moneyFormatted|$cigsAvoided|$minuteBucket"
        if (syncKey != lastWidgetSyncKey) {
            lastWidgetSyncKey = syncKey
            widgetSyncStore.writeSyncedState(
                userId = currentUserId,
                dateKey = todayKey,
                todayCount = todayCount,
                dailyTarget = effectiveProfile.dailyTargetCigs,
                baselinePerDay = effectiveProfile.baselineCigsPerDay,
                lastSmokeEpochMs = effectiveProfile.lastSmokeEpochMs,
                moneySavedDisplay = moneyFormatted,
                cigsAvoidedTotal = cigsAvoided
            )
            onRefreshWidgets()
        }

        val last7 = (6 downTo 0).map { offset ->
            val key = DateKeys.daysAgoKey(offset, nowMs)
            DayBarPoint(
                dateKey = key,
                label = DateKeys.shortDayLabel(offset, nowMs),
                count = logsByDate[key]?.count ?: 0L,
                isToday = offset == 0
            )
        }

        val milestoneProgress = RecoveryTimelineCatalog.evaluate(smokeFreeMs)
        val unlockedCount = milestoneProgress.count { it.unlocked }
        val overallPct = RecoveryTimelineCatalog.overallRecoveryPercent(milestoneProgress)
        val nextUp = milestoneProgress.firstOrNull { !it.unlocked }

        ClearAirUiState.Ready(
            ClearAirDashboardData(
                profile = effectiveProfile,
                todayKey = todayKey,
                todayCount = todayCount,
                todayLastTrigger = todayLog?.lastTrigger,
                smokeFreeDurationMs = smokeFreeMs,
                smokeFreeFormatted = RecoveryTimelineCatalog.formatDurationCompact(smokeFreeMs),
                smokeFreeDaysExact = smokeFreeDaysExact,
                cigsAvoidedTotal = cigsAvoided,
                moneySavedFormatted = moneyFormatted,
                last7Days = last7,
                milestones = milestoneProgress,
                overallRecoveryPercent = overallPct,
                unlockedMilestonesCount = unlockedCount,
                nextMilestone = nextUp,
                recentCravingWins = wins,
                isBusy = busy
            )
        ) as ClearAirUiState
    }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing ClearAir state", rootError)
            emit(ClearAirUiState.Error(rootError.message ?: "Unable to sync your quit progress."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = ClearAirUiState.Loading
        )

    fun adjustTodayCount(delta: Int, trigger: String? = null) {
        viewModelScope.launch {
            _isBusy.value = true
            val todayKey = DateKeys.todayKey()
            val result = repository.adjustDailyCount(
                userId = currentUserId,
                dateKey = todayKey,
                delta = delta,
                trigger = trigger
            )
            _isBusy.value = false
            result.onSuccess { updatedCount ->
                if (delta > 0) {
                    _events.tryEmit("Logged cigarette ($updatedCount today). Keep going—one slip doesn't erase your effort.")
                } else {
                    _events.tryEmit("Updated today's count to $updatedCount.")
                }
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "Couldn't update daily count.")
            }
        }
    }

    fun completeBaselineSetup(
        baselineCigsPerDay: Long,
        dailyTargetCigs: Long,
        cigarettesPerPack: Long,
        packPriceCents: Long,
        currencySymbol: String,
        motivationReason: String,
        quitStartEpochMs: Long,
        lastSmokeEpochMs: Long
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.createInitialProfile(
                userId = currentUserId,
                baselineCigsPerDay = baselineCigsPerDay,
                dailyTargetCigs = dailyTargetCigs,
                cigarettesPerPack = cigarettesPerPack,
                packPriceCents = packPriceCents,
                currencySymbol = currencySymbol,
                motivationReason = motivationReason,
                quitStartEpochMs = quitStartEpochMs,
                lastSmokeEpochMs = lastSmokeEpochMs
            )
            _isBusy.value = false
            result.onSuccess {
                widgetSyncStore.writeSyncedState(
                    userId = currentUserId,
                    dateKey = DateKeys.todayKey(),
                    todayCount = 0L,
                    dailyTarget = dailyTargetCigs,
                    baselinePerDay = baselineCigsPerDay,
                    lastSmokeEpochMs = lastSmokeEpochMs,
                    moneySavedDisplay = "${currencySymbol.ifBlank { "₹" }}0",
                    cigsAvoidedTotal = 0L
                )
                onRefreshWidgets()
                _events.tryEmit("Profile created! Your smoke-free journey has begun.")
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "Couldn't create your baseline profile.")
            }
        }
    }

    fun wipeProfileAndStartAfresh(onLocalReset: () -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.wipeProfileAndStartAfresh(currentUserId)
            _isBusy.value = false
            result.onSuccess {
                widgetSyncStore.resetForFreshStart()
                onRefreshWidgets()
                onLocalReset()
                _events.tryEmit("All counters and logs wiped. Log a fresh baseline to begin again.")
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "Couldn't reset profile right now.")
            }
        }
    }

    fun saveQuitPlan(
        baselineCigsPerDay: Long,
        dailyTargetCigs: Long,
        cigarettesPerPack: Long,
        packPriceCents: Long,
        currencySymbol: String,
        motivationReason: String,
        quitStartEpochMs: Long,
        lastSmokeEpochMs: Long
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.updateQuitPlan(
                userId = currentUserId,
                baselineCigsPerDay = baselineCigsPerDay,
                dailyTargetCigs = dailyTargetCigs,
                cigarettesPerPack = cigarettesPerPack,
                packPriceCents = packPriceCents,
                currencySymbol = currencySymbol,
                motivationReason = motivationReason,
                quitStartEpochMs = quitStartEpochMs,
                lastSmokeEpochMs = lastSmokeEpochMs
            )
            _isBusy.value = false
            result.onSuccess {
                _events.tryEmit("Quit plan saved and synced.")
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "Couldn't save quit plan.")
            }
        }
    }

    fun recordCravingVictory(
        tool: ToolkitTool,
        trigger: String,
        miniGameScore: Long? = null
    ) {
        val currentBest = (uiState.value as? ClearAirUiState.Ready)?.data?.profile?.bestMiniGameScore ?: 0L
        viewModelScope.launch {
            val result = repository.recordCravingVictory(
                userId = currentUserId,
                tool = tool,
                trigger = trigger,
                miniGameScore = miniGameScore,
                currentBestScore = currentBest
            )
            result.onSuccess {
                val message = if (miniGameScore != null && miniGameScore > currentBest) {
                    "New best score ($miniGameScore) and +1 craving defeated!"
                } else {
                    "Craving defeated! Your smoke-free streak stays strong."
                }
                _events.tryEmit(message)
            }.onFailure { err ->
                _events.tryEmit(err.localizedMessage ?: "Couldn't log craving victory.")
            }
        }
    }

    fun clearLocalWidgetOnSignOut() {
        widgetSyncStore.clearOnSignOut()
        onRefreshWidgets()
    }

    private fun formatMoney(cents: Long, symbol: String): String {
        val amount = cents / 100.0
        val cleanSymbol = symbol.ifBlank { "₹" }
        return if (amount >= 100.0 || cents % 100L == 0L) {
            String.format(Locale("en", "IN"), "%s%,.0f", cleanSymbol, amount)
        } else {
            String.format(Locale("en", "IN"), "%s%,.2f", cleanSymbol, amount)
        }
    }

    private companion object {
        const val TAG = "ClearAirVM"
    }
}
