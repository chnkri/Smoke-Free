package com.example.ui.components

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MonitorWeight
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.Watch
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.PermissionController
import com.example.data.AppPreferencesStore
import com.example.data.DateKeys
import com.example.data.HealthConnectAvailability
import com.example.data.HealthConnectManager
import com.example.data.HealthSyncOutcome
import com.example.data.MotivationPrefsState
import com.example.data.UserGender
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.launch
import java.util.Locale

@Stable
class HealthConnectUiController(
    val availability: HealthConnectAvailability,
    val isSyncing: Boolean,
    val grantedPermissionsCount: Int,
    val totalPermissionsCount: Int,
    val onConnectOrSync: () -> Unit,
    val onOpenHealthConnectSettings: () -> Unit,
    val onInstallOrUpdateProvider: () -> Unit
) {
    val hasAnyPermissions: Boolean get() = grantedPermissionsCount > 0
}

@Composable
fun rememberHealthConnectController(
    prefsStore: AppPreferencesStore,
    onMessage: (String) -> Unit
): HealthConnectUiController {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val availability = remember(context) { HealthConnectManager.getAvailability(context) }
    var isSyncing by remember { mutableStateOf(false) }
    var grantedCount by remember { mutableIntStateOf(0) }

    suspend fun performSync(requestIfNeeded: Boolean, launchPermissionFlow: () -> Unit) {
        if (availability != HealthConnectAvailability.AVAILABLE) {
            val msg = when (availability) {
                HealthConnectAvailability.PROVIDER_UPDATE_REQUIRED ->
                    "Install or update Health Connect from Play Store to sync Garmin Connect & Google Fit."
                HealthConnectAvailability.UNAVAILABLE ->
                    "Health Connect is unavailable on this Android version or device."
                HealthConnectAvailability.AVAILABLE -> ""
            }
            if (msg.isNotEmpty()) onMessage(msg)
            return
        }
        isSyncing = true
        when (val outcome = HealthConnectManager.syncLatestVitals(context)) {
            is HealthSyncOutcome.Success -> {
                grantedCount = outcome.snapshot.grantedPermissionsCount
                prefsStore.applyHealthConnectSnapshot(outcome.snapshot)
                val snap = outcome.snapshot
                val foundAnyMetric = listOfNotNull(
                    snap.heightCm,
                    snap.weightKg,
                    snap.restingHeartRateBpm,
                    snap.latestHeartRateBpm,
                    snap.spo2Percent,
                    snap.todaySteps
                ).isNotEmpty()
                val sourceNote = snap.sourcesSummary?.let { " from $it" }.orEmpty()
                val msg = if (foundAnyMetric) {
                    "Synced latest vitals$sourceNote via Health Connect."
                } else {
                    "Connected to Health Connect (${snap.grantedPermissionsCount}/${snap.totalPermissionsCount} permissions). No new Garmin/Fit vitals found yet."
                }
                onMessage(msg)
            }
            is HealthSyncOutcome.PermissionsRequired -> {
                grantedCount = outcome.grantedCount
                if (requestIfNeeded) {
                    launchPermissionFlow()
                }
            }
            is HealthSyncOutcome.Unavailable -> {
                onMessage("Health Connect is currently unavailable on this device.")
            }
            is HealthSyncOutcome.Failed -> {
                onMessage(outcome.message)
            }
        }
        isSyncing = false
    }

    val permissionsLauncher = rememberLauncherForActivityResult(
        contract = PermissionController.createRequestPermissionResultContract()
    ) { granted ->
        grantedCount = granted.count { it in HealthConnectManager.REQUIRED_PERMISSIONS }
        if (grantedCount > 0) {
            scope.launch {
                performSync(requestIfNeeded = false, launchPermissionFlow = {})
            }
        } else {
            onMessage("Health Connect permissions were not granted.")
        }
    }

    LaunchedEffect(availability) {
        if (availability == HealthConnectAvailability.AVAILABLE) {
            grantedCount = HealthConnectManager.getGrantedPermissionsCount(context)
            if (grantedCount > 0) {
                isSyncing = true
                when (val outcome = HealthConnectManager.syncLatestVitals(context)) {
                    is HealthSyncOutcome.Success -> {
                        grantedCount = outcome.snapshot.grantedPermissionsCount
                        prefsStore.applyHealthConnectSnapshot(outcome.snapshot)
                    }
                    else -> Unit
                }
                isSyncing = false
            }
        }
    }

    return remember(availability, isSyncing, grantedCount) {
        HealthConnectUiController(
            availability = availability,
            isSyncing = isSyncing,
            grantedPermissionsCount = grantedCount,
            totalPermissionsCount = HealthConnectManager.REQUIRED_PERMISSIONS.size,
            onConnectOrSync = {
                scope.launch {
                    performSync(
                        requestIfNeeded = true,
                        launchPermissionFlow = {
                            permissionsLauncher.launch(HealthConnectManager.REQUIRED_PERMISSIONS)
                        }
                    )
                }
            },
            onOpenHealthConnectSettings = {
                val opened = HealthConnectManager.openHealthConnectSettings(context)
                if (!opened) {
                    onMessage("Open Settings -> Security & Privacy -> Privacy Controls -> Health Connect.")
                }
            },
            onInstallOrUpdateProvider = {
                val opened = HealthConnectManager.openHealthConnectPlayStore(context)
                if (!opened) {
                    onMessage("Search for Health Connect by Google on the Play Store.")
                }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BodyProfileAndHealthSyncCard(
    prefsState: MotivationPrefsState,
    healthController: HealthConnectUiController,
    onSaveBodyProfile: (
        gender: UserGender,
        ageYears: Int?,
        heightCm: Double?,
        weightKg: Double?
    ) -> Unit,
    onShowPrivacyInfo: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedGender by remember(prefsState.userGender) { mutableStateOf(prefsState.userGender) }
    var ageText by remember(prefsState.userAge) {
        mutableStateOf(prefsState.userAge?.toString().orEmpty())
    }
    var heightText by remember(prefsState.heightCm) {
        mutableStateOf(
            prefsState.heightCm?.let { String.format(Locale.US, "%.1f", it).removeSuffix(".0") }.orEmpty()
        )
    }
    var weightText by remember(prefsState.weightKg) {
        mutableStateOf(
            prefsState.weightKg?.let { String.format(Locale.US, "%.1f", it).removeSuffix(".0") }.orEmpty()
        )
    }

    val previewHeight = heightText.toDoubleOrNull()?.takeIf { it in 60.0..260.0 }
    val previewWeight = weightText.toDoubleOrNull()?.takeIf { it in 20.0..350.0 }
    val previewBmi = if (previewHeight != null && previewWeight != null) {
        val hM = previewHeight / 100.0
        previewWeight / (hM * hM)
    } else null

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Watch,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column {
                        Text(
                            text = "Body Profile & Health Connect",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Sync height, weight & vitals from Garmin Connect & Google Fit",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(
                    onClick = onShowPrivacyInfo,
                    modifier = Modifier.testTag("health_connect_privacy_info_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = "Health Connect data privacy info",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.35f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val statusHeadline = when (healthController.availability) {
                        HealthConnectAvailability.AVAILABLE -> {
                            val syncedFrom = prefsState.vitalsSourcesSummary
                            when {
                                syncedFrom != null -> "Synced via $syncedFrom"
                                healthController.hasAnyPermissions ->
                                    "Connected (${healthController.grantedPermissionsCount}/${healthController.totalPermissionsCount} vitals permissions)"
                                else -> "Ready to link Garmin Connect & Google Fit"
                            }
                        }
                        HealthConnectAvailability.PROVIDER_UPDATE_REQUIRED ->
                            "Health Connect app update required"
                        HealthConnectAvailability.UNAVAILABLE ->
                            "Health Connect unavailable on this device"
                    }

                    Text(
                        text = statusHeadline,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )

                    val syncedTime = prefsState.vitalsLastSyncedEpochMs
                    val helperCopy = when (healthController.availability) {
                        HealthConnectAvailability.AVAILABLE -> {
                            if (syncedTime != null) {
                                "Last synced: ${DateKeys.readableDateTime(syncedTime)}. Make sure Health Connect sync is enabled inside Garmin Connect & Google Fit."
                            } else {
                                "Enable Health Connect sync inside Garmin Connect & Google Fit, then tap Connect below."
                            }
                        }
                        HealthConnectAvailability.PROVIDER_UPDATE_REQUIRED ->
                            "Install or update Google's Health Connect app to bridge Garmin Connect & Google Fit vitals."
                        HealthConnectAvailability.UNAVAILABLE ->
                            "You can still enter your Gender, Age, Height, and Weight manually below."
                    }

                    Text(
                        text = helperCopy,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                    )

                    when (healthController.availability) {
                        HealthConnectAvailability.AVAILABLE -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = healthController.onConnectOrSync,
                                    enabled = !healthController.isSyncing,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("sync_health_connect_button"),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    if (healthController.isSyncing) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            color = MaterialTheme.colorScheme.onPrimary,
                                            strokeWidth = 2.dp
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Rounded.Sync,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (healthController.hasAnyPermissions) "Sync Vitals" else "Connect",
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                                OutlinedButton(
                                    onClick = healthController.onOpenHealthConnectSettings,
                                    modifier = Modifier
                                        .height(48.dp)
                                        .testTag("open_health_connect_settings_button"),
                                    shape = RoundedCornerShape(14.dp),
                                    contentPadding = PaddingValues(horizontal = 14.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Settings,
                                        contentDescription = "Health Connect Settings",
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Settings", style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                        HealthConnectAvailability.PROVIDER_UPDATE_REQUIRED -> {
                            FilledTonalButton(
                                onClick = healthController.onInstallOrUpdateProvider,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("install_health_connect_button"),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Text("Install / Update Health Connect")
                            }
                        }
                        HealthConnectAvailability.UNAVAILABLE -> Unit
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Gender (saved to your profile — not shared by Health Connect)",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(
                        UserGender.FEMALE,
                        UserGender.MALE,
                        UserGender.NON_BINARY,
                        UserGender.PREFER_NOT_TO_SAY
                    ).forEach { option ->
                        FilterChip(
                            selected = selectedGender == option,
                            onClick = { selectedGender = option },
                            label = { Text(option.label) },
                            modifier = Modifier.testTag("gender_chip_${option.name.lowercase()}")
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = ageText,
                    onValueChange = { input ->
                        if (input.length <= 3 && input.all { it.isDigit() }) {
                            ageText = input
                        }
                    },
                    label = { Text("Age") },
                    placeholder = { Text("yrs") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .weight(0.85f)
                        .testTag("profile_age_input")
                )
                OutlinedTextField(
                    value = heightText,
                    onValueChange = { input ->
                        if (input.length <= 6 && input.all { it.isDigit() || it == '.' }) {
                            heightText = input
                        }
                    },
                    label = { Text("Height (cm)") },
                    placeholder = { Text("175") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1.1f)
                        .testTag("profile_height_input")
                )
                OutlinedTextField(
                    value = weightText,
                    onValueChange = { input ->
                        if (input.length <= 6 && input.all { it.isDigit() || it == '.' }) {
                            weightText = input
                        }
                    },
                    label = { Text("Weight (kg)") },
                    placeholder = { Text("70") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier
                        .weight(1.1f)
                        .testTag("profile_weight_input")
                )
            }

            if (previewBmi != null) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = String.format(Locale.US, "Calculated BMI: %.1f", previewBmi),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily
                        ),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            FilledTonalButton(
                onClick = {
                    val age = ageText.toIntOrNull()?.takeIf { it in 13..120 }
                    val h = heightText.toDoubleOrNull()?.takeIf { it in 60.0..260.0 }
                    val w = weightText.toDoubleOrNull()?.takeIf { it in 20.0..350.0 }
                    onSaveBodyProfile(selectedGender, age, h, w)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("save_body_profile_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("Save Body Profile", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
fun LiveRecoveryVitalsCard(
    prefsState: MotivationPrefsState,
    healthController: HealthConnectUiController,
    modifier: Modifier = Modifier
) {
    val hasAnyVitals = listOfNotNull(
        prefsState.restingHeartRateBpm,
        prefsState.latestHeartRateBpm,
        prefsState.spo2Percent,
        prefsState.todaySteps,
        prefsState.heightCm,
        prefsState.weightKg
    ).isNotEmpty()

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.HealthAndSafety,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column {
                        Text(
                            text = "Live Recovery Vitals",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = prefsState.vitalsSourcesSummary?.let { "From $it via Health Connect" }
                                ?: "Garmin Connect & Google Fit via Health Connect",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (healthController.availability == HealthConnectAvailability.AVAILABLE) {
                    FilledTonalButton(
                        onClick = healthController.onConnectOrSync,
                        enabled = !healthController.isSyncing,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("recovery_sync_vitals_button"),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp)
                    ) {
                        if (healthController.isSyncing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Sync,
                                contentDescription = "Sync vitals",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (healthController.hasAnyPermissions) "Sync" else "Connect",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                } else if (healthController.availability == HealthConnectAvailability.PROVIDER_UPDATE_REQUIRED) {
                    OutlinedButton(
                        onClick = healthController.onInstallOrUpdateProvider,
                        modifier = Modifier.height(48.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Update", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            if (!hasAnyVitals && !healthController.hasAnyPermissions) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                ) {
                    Text(
                        text = when (healthController.availability) {
                            HealthConnectAvailability.AVAILABLE ->
                                "Tap Connect to read your Resting Heart Rate, Blood Oxygen (SpO₂), Steps, Height & Weight from Garmin Connect or Google Fit."
                            HealthConnectAvailability.PROVIDER_UPDATE_REQUIRED ->
                                "Install or update Health Connect from Play Store to display smartwatch & fitness vitals alongside your milestones."
                            HealthConnectAvailability.UNAVAILABLE ->
                                "Health Connect is not supported on this device. Add your Height & Weight manually in Profile anytime."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val hrValue = prefsState.restingHeartRateBpm?.let { "$it bpm" }
                        ?: prefsState.latestHeartRateBpm?.let { "$it bpm" }
                        ?: "—"
                    val hrCaption = when {
                        prefsState.restingHeartRateBpm != null -> "Resting heart rate"
                        prefsState.latestHeartRateBpm != null -> "Latest heart rate"
                        else -> "Drops as heart heals"
                    }
                    VitalMetricTile(
                        icon = Icons.Rounded.Favorite,
                        label = "Heart Rate",
                        value = hrValue,
                        caption = hrCaption,
                        modifier = Modifier.weight(1f)
                    )

                    val spo2Value = prefsState.spo2Percent?.let {
                        String.format(Locale.US, "%.1f", it).removeSuffix(".0") + "%"
                    } ?: "—"
                    VitalMetricTile(
                        icon = Icons.Rounded.Air,
                        label = "Blood Oxygen",
                        value = spo2Value,
                        caption = if (prefsState.spo2Percent != null) "SpO₂ saturation" else "Clears with CO drop",
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val stepsValue = prefsState.todaySteps?.let {
                        String.format(Locale("en", "IN"), "%,d", it)
                    } ?: "—"
                    VitalMetricTile(
                        icon = Icons.Rounded.DirectionsWalk,
                        label = "Today's Steps",
                        value = stepsValue,
                        caption = if (prefsState.todaySteps != null) "Daily movement" else "Sync Garmin / Fit",
                        modifier = Modifier.weight(1f)
                    )

                    val bodyValue = when {
                        prefsState.bmiValue != null ->
                            String.format(Locale.US, "%.1f BMI", prefsState.bmiValue)
                        prefsState.weightKg != null ->
                            String.format(Locale.US, "%.1f kg", prefsState.weightKg)
                        prefsState.heightCm != null ->
                            String.format(Locale.US, "%.0f cm", prefsState.heightCm)
                        else -> "—"
                    }
                    val bodyCaption = buildList {
                        prefsState.heightCm?.let { add("${it.toInt()} cm") }
                        prefsState.weightKg?.let { add("${String.format(Locale.US, "%.1f", it)} kg") }
                        if (prefsState.userGender != UserGender.UNSPECIFIED) add(prefsState.userGender.label)
                        prefsState.userAge?.let { add("${it}y") }
                    }.joinToString(" • ").ifBlank { "Set in Profile" }

                    VitalMetricTile(
                        icon = Icons.Rounded.MonitorWeight,
                        label = "Body & BMI",
                        value = bodyValue,
                        caption = bodyCaption,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun VitalMetricTile(
    icon: ImageVector,
    label: String,
    value: String,
    caption: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = caption,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
fun HealthConnectPrivacyDialog(
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.HealthAndSafety,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = { Text("Health Connect Privacy & Use") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Smoke Free only requests read-only Health Connect permissions for Height, Weight, Resting Heart Rate, Heart Rate, Blood Oxygen (SpO₂), and Daily Steps.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = "• Purpose: Display cardiovascular & respiratory vitals alongside your smoking recovery milestones and calculate BMI.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "• Storage & Control: Your Health Connect vitals are stored privately on this device, never sold or shared with third parties, and can be revoked anytime in Health Connect settings or wiped via Reset Profile.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Got it")
            }
        }
    )
}
