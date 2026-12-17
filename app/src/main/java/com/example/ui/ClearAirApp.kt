package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.AppPreferencesStore
import com.example.data.ClearAirRepository
import com.example.data.WidgetSyncStore
import com.example.ui.auth.signOutGoogle
import com.example.ui.components.HealthConnectPrivacyDialog
import com.example.ui.components.rememberHealthConnectController
import com.example.ui.screens.BaselineSetupScreen
import com.example.ui.screens.CravingsToolkitScreen
import com.example.ui.screens.MoneySavedScreen
import com.example.ui.screens.MotivationScreen
import com.example.ui.screens.QuitPlanScreen
import com.example.ui.screens.RecoveryTimelineScreen
import com.example.ui.screens.TodayScreen
import com.example.ui.viewmodel.ClearAirUiState
import com.example.ui.viewmodel.ClearAirViewModel
import com.example.widget.ClearAirWidgetProvider
import com.example.widget.WidgetPinHelper
import com.example.widget.WidgetPinOutcome
import com.example.widget.WidgetStyle
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

enum class ClearAirTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    TODAY(R.string.nav_today, Icons.Rounded.Home, Icons.Outlined.Home),
    RECOVERY(R.string.nav_recovery, Icons.Rounded.Favorite, Icons.Outlined.FavoriteBorder),
    SAVED(R.string.nav_saved, Icons.Rounded.Savings, Icons.Outlined.Savings),
    MOTIVATION(R.string.nav_motivation, Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome),
    TOOLKIT(R.string.nav_toolkit, Icons.Rounded.SelfImprovement, Icons.Outlined.SelfImprovement)
}

@Composable
fun ClearAirMainShell(
    currentUserId: String,
    prefsStore: AppPreferencesStore
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val prefsState by prefsStore.state.collectAsStateWithLifecycle()

    val viewModel: ClearAirViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                ClearAirViewModel(
                    repository = ClearAirRepository(db),
                    widgetSyncStore = WidgetSyncStore(app),
                    currentUserId = currentUserId,
                    onRefreshWidgets = { ClearAirWidgetProvider.refreshAllWidgetStyles(app) }
                )
            }
        }
    )

    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var activeTab by rememberSaveable { mutableStateOf(ClearAirTab.TODAY) }
    var showProfileScreen by rememberSaveable { mutableStateOf(false) }
    var showHealthPrivacyDialog by remember { mutableStateOf(false) }
    val healthController = rememberHealthConnectController(
        prefsStore = prefsStore,
        onMessage = { msg ->
            scope.launch {
                snackbarHostState.showSnackbar(msg)
            }
        }
    )

    LaunchedEffect(viewModel) {
        viewModel.events.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    // Back press closes Profile overlay first, or returns secondary tabs cleanly to Today
    BackHandler(enabled = showProfileScreen || activeTab != ClearAirTab.TODAY) {
        if (showProfileScreen) {
            showProfileScreen = false
        } else {
            activeTab = ClearAirTab.TODAY
        }
    }

    fun triggerPinWidget(style: WidgetStyle) {
        val outcome = WidgetPinHelper.requestPinWidget(context, style)
        scope.launch {
            val msg = when (outcome) {
                WidgetPinOutcome.REQUESTED ->
                    "Pin prompt opened for ${style.displayName}! Confirm to place it on your home screen."
                WidgetPinOutcome.UNSUPPORTED_LAUNCHER ->
                    "Long-press your home screen, choose Widgets → Smoke Free, and drag ${style.displayName} onto your screen."
            }
            snackbarHostState.showSnackbar(msg)
        }
    }

    val currentUser = Firebase.auth.currentUser
    var googleDisplayName by remember(currentUser?.uid) { mutableStateOf(currentUser?.displayName) }
    var googleEmail by remember(currentUser?.uid) { mutableStateOf(currentUser?.email) }
    var googleEmailVerified by remember(currentUser?.uid) { mutableStateOf(currentUser?.isEmailVerified == true) }

    LaunchedEffect(currentUserId) {
        runCatching {
            Firebase.auth.currentUser?.reload()?.await()
        }.onSuccess {
            val refreshed = Firebase.auth.currentUser
            if (refreshed != null && refreshed.uid == currentUserId) {
                googleDisplayName = refreshed.displayName
                googleEmail = refreshed.email
                googleEmailVerified = refreshed.isEmailVerified
            }
        }
    }

    val isReady = uiState is ClearAirUiState.Ready

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                if (isReady) {
                    val readyState = uiState as ClearAirUiState.Ready
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.background
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            if (showProfileScreen) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    IconButton(
                                        onClick = { showProfileScreen = false },
                                        modifier = Modifier.testTag("close_profile_plan_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                            contentDescription = "Back to dashboard",
                                            tint = MaterialTheme.colorScheme.onBackground
                                        )
                                    }
                                    Text(
                                        text = "Profile & Quit Plan",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                }
                            } else {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Air,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Text(
                                        text = stringResource(id = R.string.app_name),
                                        style = MaterialTheme.typography.titleLarge.copy(
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = MaterialTheme.colorScheme.onBackground
                                    )
                                }
                            }

                            if (!showProfileScreen) {
                                Surface(
                                    onClick = { showProfileScreen = true },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("open_profile_plan_button"),
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Person,
                                            contentDescription = "Open Profile & Plan",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = readyState.data.moneySavedFormatted,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        val firstInitial = googleDisplayName?.trim()?.firstOrNull()?.uppercaseChar()
                                        if (firstInitial != null) {
                                            Surface(
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.primary
                                            ) {
                                                Text(
                                                    text = firstInitial.toString(),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onPrimary,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            bottomBar = {
                if (isReady && !showProfileScreen && !useNavigationRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = 3.dp
                    ) {
                        ClearAirTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(id = tab.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(id = tab.labelRes),
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag("nav_tab_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isReady && !showProfileScreen && useNavigationRail) {
                    NavigationRail(
                        modifier = Modifier.fillMaxHeight(),
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        Spacer(modifier = Modifier.height(16.dp))
                        ClearAirTab.entries.forEach { tab ->
                            val selected = activeTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { activeTab = tab },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(id = tab.labelRes)
                                    )
                                },
                                label = {
                                    Text(
                                        text = stringResource(id = tab.labelRes),
                                        style = MaterialTheme.typography.labelSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag("nav_rail_${tab.name.lowercase()}")
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (val state = uiState) {
                        is ClearAirUiState.Loading -> {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.height(14.dp))
                                Text(
                                    text = "Syncing your smoke-free journey...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        is ClearAirUiState.NeedsBaselineSetup -> {
                            BaselineSetupScreen(
                                userDisplayName = googleDisplayName,
                                userEmail = googleEmail,
                                isBusy = state.isBusy,
                                onCompleteSetup = { base, target, perPack, cents, sym, reason, startMs, lastMs, tTitle, tCost, tCat ->
                                    prefsStore.setInitialSavingsTarget(tTitle, tCost, tCat)
                                    viewModel.completeBaselineSetup(
                                        baselineCigsPerDay = base,
                                        dailyTargetCigs = target,
                                        cigarettesPerPack = perPack,
                                        packPriceCents = cents,
                                        currencySymbol = sym,
                                        motivationReason = reason,
                                        quitStartEpochMs = startMs,
                                        lastSmokeEpochMs = lastMs
                                    )
                                    showProfileScreen = false
                                    activeTab = ClearAirTab.TODAY
                                },
                                onSignOut = {
                                    signOutGoogle(
                                        credentialManager = credentialManager,
                                        scope = scope,
                                        onBeforeSignOut = {
                                            viewModel.clearLocalWidgetOnSignOut()
                                        }
                                    )
                                }
                            )
                        }
                        is ClearAirUiState.Error -> {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(28.dp),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ErrorOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.tertiary,
                                    modifier = Modifier.size(44.dp)
                                )
                                Spacer(modifier = Modifier.height(12.dp))
                                Text(
                                    text = "Unable to load your data",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = state.message,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                        is ClearAirUiState.Ready -> {
                            if (showProfileScreen) {
                                QuitPlanScreen(
                                    data = state.data,
                                    prefsState = prefsState,
                                    healthController = healthController,
                                    selectedTheme = prefsState.selectedTheme,
                                    onSelectTheme = { theme ->
                                        prefsStore.setTheme(theme)
                                        scope.launch {
                                            snackbarHostState.showSnackbar("Switched theme to ${theme.displayName}.")
                                        }
                                    },
                                    userEmail = googleEmail,
                                    userDisplayName = googleDisplayName,
                                    isEmailVerified = googleEmailVerified,
                                    onSaveBodyProfile = { gender, ageYears, heightCm, weightKg ->
                                        prefsStore.updateBodyProfile(
                                            gender = gender,
                                            ageYears = ageYears,
                                            heightCm = heightCm,
                                            weightKg = weightKg
                                        )
                                        scope.launch {
                                            snackbarHostState.showSnackbar("Body profile saved.")
                                        }
                                    },
                                    onShowHealthPrivacyInfo = { showHealthPrivacyDialog = true },
                                    onSavePlan = { base, target, perPack, cents, sym, reason, startMs, lastMs ->
                                        viewModel.saveQuitPlan(
                                            baselineCigsPerDay = base,
                                            dailyTargetCigs = target,
                                            cigarettesPerPack = perPack,
                                            packPriceCents = cents,
                                            currencySymbol = sym,
                                            motivationReason = reason,
                                            quitStartEpochMs = startMs,
                                            lastSmokeEpochMs = lastMs
                                        )
                                    },
                                    onPinWidget = { style -> triggerPinWidget(style) },
                                    onResetProfileAfresh = {
                                        viewModel.wipeProfileAndStartAfresh {
                                            prefsStore.resetProgressForFreshStart()
                                            showProfileScreen = false
                                            activeTab = ClearAirTab.TODAY
                                        }
                                    },
                                    onSignOut = {
                                        signOutGoogle(
                                            credentialManager = credentialManager,
                                            scope = scope,
                                            onBeforeSignOut = {
                                                viewModel.clearLocalWidgetOnSignOut()
                                            }
                                        )
                                    }
                                )
                            } else {
                                AnimatedContent(
                                    targetState = activeTab,
                                    label = "main_tab_transition"
                                ) { tab ->
                                    when (tab) {
                                        ClearAirTab.TODAY -> TodayScreen(
                                            data = state.data,
                                            onAdjustCount = { delta, trigger ->
                                                viewModel.adjustTodayCount(delta, trigger)
                                            },
                                            onOpenToolkit = { activeTab = ClearAirTab.TOOLKIT },
                                            onOpenRecovery = { activeTab = ClearAirTab.RECOVERY },
                                            onPinWidget = { style -> triggerPinWidget(style) }
                                        )
                                        ClearAirTab.RECOVERY -> RecoveryTimelineScreen(
                                            data = state.data,
                                            prefsState = prefsState,
                                            healthController = healthController
                                        )
                                        ClearAirTab.SAVED -> MoneySavedScreen(
                                            data = state.data,
                                            prefsState = prefsState,
                                            onAddTarget = { title, cost, category ->
                                                prefsStore.addSavingsTarget(title, cost, category)
                                                scope.launch {
                                                    snackbarHostState.showSnackbar("Added savings target: $title")
                                                }
                                            },
                                            onToggleClaimTarget = { targetId ->
                                                prefsStore.toggleClaimTarget(targetId)
                                            },
                                            onDeleteTarget = { targetId ->
                                                prefsStore.deleteSavingsTarget(targetId)
                                            }
                                        )
                                        ClearAirTab.MOTIVATION -> MotivationScreen(
                                            data = state.data,
                                            prefsState = prefsState,
                                            onCommitPledge = {
                                                val committed = prefsStore.commitDailyPledge()
                                                if (committed) {
                                                    scope.launch {
                                                        snackbarHostState.showSnackbar("Daily smoke-free pledge locked in! You've got this.")
                                                    }
                                                }
                                            },
                                            onUpdateRewardGoal = { title, cost ->
                                                prefsStore.updateRewardGoal(title, cost)
                                                scope.launch {
                                                    snackbarHostState.showSnackbar("Reward goal updated to $title.")
                                                }
                                            },
                                            onAddReason = { reason ->
                                                prefsStore.addPersonalReason(reason)
                                            },
                                            onRemoveReason = { reason ->
                                                prefsStore.removePersonalReason(reason)
                                            },
                                            onOpenToolkit = { activeTab = ClearAirTab.TOOLKIT }
                                        )
                                        ClearAirTab.TOOLKIT -> CravingsToolkitScreen(
                                            data = state.data,
                                            onRecordVictory = { tool, trigger, score ->
                                                viewModel.recordCravingVictory(tool, trigger, score)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showHealthPrivacyDialog) {
            HealthConnectPrivacyDialog(
                onDismiss = { showHealthPrivacyDialog = false }
            )
        }
    }
}
