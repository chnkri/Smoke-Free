package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.AppColorTheme
import com.example.data.DateKeys
import com.example.data.MotivationPrefsState
import com.example.data.UserGender
import com.example.ui.components.BodyProfileAndHealthSyncCard
import com.example.ui.components.HealthConnectUiController
import com.example.ui.components.QuitDateTimePickerSection
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.viewmodel.ClearAirDashboardData
import com.example.widget.WidgetStyle
import java.util.Locale
import kotlin.math.roundToLong

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QuitPlanScreen(
    data: ClearAirDashboardData,
    prefsState: MotivationPrefsState,
    healthController: HealthConnectUiController,
    selectedTheme: AppColorTheme,
    onSelectTheme: (AppColorTheme) -> Unit,
    userEmail: String?,
    userDisplayName: String?,
    isEmailVerified: Boolean = false,
    onSaveBodyProfile: (
        gender: UserGender,
        ageYears: Int?,
        heightCm: Double?,
        weightKg: Double?
    ) -> Unit,
    onShowHealthPrivacyInfo: () -> Unit,
    onSavePlan: (
        baselineCigsPerDay: Long,
        dailyTargetCigs: Long,
        cigarettesPerPack: Long,
        packPriceCents: Long,
        currencySymbol: String,
        motivationReason: String,
        quitStartEpochMs: Long,
        lastSmokeEpochMs: Long
    ) -> Unit,
    onPinWidget: (WidgetStyle) -> Unit,
    onResetProfileAfresh: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val profile = data.profile
    var showResetConfirmDialog by remember { mutableStateOf(false) }

    var baseline by remember(profile.baselineCigsPerDay) { mutableLongStateOf(profile.baselineCigsPerDay) }
    var dailyTarget by remember(profile.dailyTargetCigs) { mutableLongStateOf(profile.dailyTargetCigs) }
    var cigsPerPack by remember(profile.cigarettesPerPack) { mutableLongStateOf(profile.cigarettesPerPack) }
    var packPriceText by remember(profile.packPriceCents) {
        mutableStateOf(String.format(Locale.US, "%.2f", profile.packPriceCents / 100.0))
    }
    var currencySymbol by remember(profile.currencySymbol) { mutableStateOf(profile.currencySymbol) }
    var motivationReason by remember(profile.motivationReason) { mutableStateOf(profile.motivationReason) }
    var quitStartMs by remember(profile.quitStartEpochMs) { mutableLongStateOf(profile.quitStartEpochMs) }
    var lastSmokeMs by remember(profile.lastSmokeEpochMs) { mutableLongStateOf(profile.lastSmokeEpochMs) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Consolidated User Profile Summary Header
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(26.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Person,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(26.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = userDisplayName?.ifBlank { null } ?: "Smoke Free Profile",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                if (!userEmail.isNullOrBlank()) {
                                    Text(
                                        text = if (isEmailVerified) "$userEmail • Google Verified" else userEmail,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                    )
                                }
                            }
                        }

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        text = "BASELINE",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "${profile.baselineCigsPerDay}/day",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = JetBrainsMonoFontFamily
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Column {
                                    Text(
                                        text = "PACK COST",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "${profile.currencySymbol}${String.format(Locale.US, "%.0f", profile.packPriceCents / 100.0)} / ${profile.cigarettesPerPack}",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = JetBrainsMonoFontFamily
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "STREAK",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = data.smokeFreeFormatted,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = JetBrainsMonoFontFamily
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Quit Date: ${DateKeys.readableDateTime(profile.quitStartEpochMs)}",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily
                                ),
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }

                        val bioSummary = buildList {
                            if (prefsState.userGender != UserGender.UNSPECIFIED) add(prefsState.userGender.label)
                            prefsState.userAge?.let { add("$it yrs") }
                            prefsState.heightCm?.let { add("${it.toInt()} cm") }
                            prefsState.weightKg?.let { add("${String.format(Locale.US, "%.1f", it)} kg") }
                            prefsState.restingHeartRateBpm?.let { add("RHR $it bpm") }
                        }.joinToString(" • ")

                        if (bioSummary.isNotBlank()) {
                            Text(
                                text = bioSummary,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.9f)
                            )
                        }

                        OutlinedButton(
                            onClick = onSignOut,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("sign_out_button"),
                            shape = RoundedCornerShape(14.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.Logout,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Sign Out", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            // Body Profile & Garmin / Google Fit Health Connect Sync
            item {
                BodyProfileAndHealthSyncCard(
                    prefsState = prefsState,
                    healthController = healthController,
                    onSaveBodyProfile = onSaveBodyProfile,
                    onShowPrivacyInfo = onShowHealthPrivacyInfo
                )
            }

            // 0. Dark Color Theme Selector
            item {
                ColorThemePickerCard(
                    selectedTheme = selectedTheme,
                    onSelectTheme = onSelectTheme
                )
            }

            // 1. Habits & Daily Goal Card
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(26.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            text = "Daily Targets & Costs",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        StepperRow(
                            title = "Previous Baseline / Day",
                            subtitle = "Used to calculate cigarettes avoided & savings",
                            value = baseline,
                            min = 1L,
                            max = 100L,
                            onValueChange = { baseline = it },
                            tagPrefix = "baseline"
                        )

                        StepperRow(
                            title = "Daily Target Limit",
                            subtitle = "Set to 0 for Cold Turkey, or taper down gradually",
                            value = dailyTarget,
                            min = 0L,
                            max = 100L,
                            onValueChange = { dailyTarget = it },
                            tagPrefix = "daily_target"
                        )

                        StepperRow(
                            title = "Cigarettes Per Pack",
                            subtitle = "Standard pack in India is 10 or 20",
                            value = cigsPerPack,
                            min = 1L,
                            max = 50L,
                            onValueChange = { cigsPerPack = it },
                            tagPrefix = "cigs_per_pack"
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            OutlinedTextField(
                                value = currencySymbol,
                                onValueChange = { currencySymbol = it.take(3) },
                                label = { Text("Currency") },
                                singleLine = true,
                                modifier = Modifier
                                    .width(104.dp)
                                    .testTag("currency_input")
                            )
                            OutlinedTextField(
                                value = packPriceText,
                                onValueChange = { input ->
                                    if (input.length <= 8 && input.all { it.isDigit() || it == '.' }) {
                                        packPriceText = input
                                    }
                                },
                                label = { Text("Price per Pack") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("pack_price_input")
                            )
                        }

                        OutlinedTextField(
                            value = motivationReason,
                            onValueChange = { motivationReason = it.take(200) },
                            label = { Text("Your Personal Why") },
                            placeholder = { Text("e.g., Breathe easier and save for a trip") },
                            maxLines = 3,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("motivation_reason_input")
                        )
                    }
                }
            }

            // 2. Smoke-Free Recovery Clock Presets
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(26.dp),
                    color = MaterialTheme.colorScheme.surface,
                    tonalElevation = 2.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Smoke-Free Clock",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Pick your exact quit date & time, or choose a quick preset:",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        QuitDateTimePickerSection(
                            selectedEpochMs = lastSmokeMs,
                            onEpochSelected = { targetEpoch ->
                                lastSmokeMs = targetEpoch
                                quitStartMs = targetEpoch
                            },
                            label = "Quit Date & Time",
                            presets = listOf(
                                "Just now" to 0L,
                                "12 hours ago" to 12L * 3_600_000L,
                                "1 day ago" to 1L * 86_400_000L,
                                "3 days ago" to 3L * 86_400_000L,
                                "2 weeks ago" to 14L * 86_400_000L,
                                "1 month ago" to 30L * 86_400_000L,
                                "3 months ago" to 90L * 86_400_000L
                            )
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        Button(
                            onClick = {
                                val parsedPrice = packPriceText.toDoubleOrNull() ?: (profile.packPriceCents / 100.0)
                                val cents = (parsedPrice * 100.0).roundToLong().coerceIn(0L, 100_000L)
                                onSavePlan(
                                    baseline,
                                    dailyTarget,
                                    cigsPerPack,
                                    cents,
                                    currencySymbol,
                                    motivationReason,
                                    quitStartMs,
                                    lastSmokeMs
                                )
                            },
                            enabled = !data.isBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("save_quit_plan_button"),
                            shape = RoundedCornerShape(16.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Save Quit Plan", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            // 3. Home Screen Widget Styles Card
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Column {
                            Text(
                                text = "Home Screen Widget Styles",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Choose any of the 3 resizable dark styles to pin directly to your home screen:",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                            )
                        }

                        WidgetStyle.entries.forEach { style ->
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.7f)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = style.displayName,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = "${style.sizeLabel} • ${style.summary}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    FilledTonalButton(
                                        onClick = { onPinWidget(style) },
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("plan_pin_widget_${style.name.lowercase()}"),
                                        shape = RoundedCornerShape(14.dp),
                                        contentPadding = PaddingValues(horizontal = 14.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Widgets,
                                            contentDescription = "Pin ${style.displayName}",
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Pin", style = MaterialTheme.typography.labelLarge)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. Reset Baseline & Wipe All Counters ("Start Afresh")
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RestartAlt,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = "Reset Baseline & Start Afresh",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                        Text(
                            text = "Completely wipe your baseline, daily cigarette logs, craving victories, pledge streak, and savings targets so you can log a brand-new baseline from zero.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.88f)
                        )
                        Button(
                            onClick = { showResetConfirmDialog = true },
                            enabled = !data.isBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("reset_profile_afresh_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.tertiary,
                                contentColor = MaterialTheme.colorScheme.onTertiary
                            )
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteForever,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Wipe Profile & Reset All Counters",
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }

    if (showResetConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showResetConfirmDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Rounded.DeleteForever,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.tertiary
                )
            },
            title = { Text("Wipe Profile & Start Afresh?") },
            text = {
                Text(
                    text = "This will permanently delete all daily cigarette logs, reset your smoke-free clock, clear craving wins, clear pledge streaks and savings targets, and return you to baseline setup.",
                    style = MaterialTheme.typography.bodyMedium
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showResetConfirmDialog = false
                        onResetProfileAfresh()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.tertiary,
                        contentColor = MaterialTheme.colorScheme.onTertiary
                    ),
                    modifier = Modifier.testTag("confirm_wipe_profile_button")
                ) {
                    Text("Wipe & Reset")
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirmDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun ColorThemePickerCard(
    selectedTheme: AppColorTheme,
    onSelectTheme: (AppColorTheme) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Palette,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Column {
                    Text(
                        text = "Dark Color Theme",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Switch palettes anytime to match your vibe.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            AppColorTheme.entries.forEach { theme ->
                val isSelected = theme == selectedTheme
                Surface(
                    onClick = { onSelectTheme(theme) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("theme_option_${theme.id}"),
                    shape = RoundedCornerShape(18.dp),
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceVariant
                    },
                    border = if (isSelected) {
                        BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                    } else {
                        null
                    }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // 3-tone swatch preview
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(Color(theme.backgroundHex))
                            )
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(Color(theme.primaryHex))
                            )
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(Color(theme.secondaryHex))
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = theme.displayName,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )
                            Text(
                                text = theme.subtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                }
                            )
                        }

                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Selected theme",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StepperRow(
    title: String,
    subtitle: String,
    value: Long,
    min: Long,
    max: Long,
    onValueChange: (Long) -> Unit,
    tagPrefix: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilledTonalIconButton(
                onClick = { onValueChange((value - 1L).coerceAtLeast(min)) },
                enabled = value > min,
                modifier = Modifier.testTag("${tagPrefix}_minus")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Remove,
                    contentDescription = "Decrease $title",
                    modifier = Modifier.size(20.dp)
                )
            }
            Text(
                text = value.toString(),
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = JetBrainsMonoFontFamily
                ),
                color = MaterialTheme.colorScheme.primary
            )
            FilledTonalIconButton(
                onClick = { onValueChange((value + 1L).coerceAtMost(max)) },
                enabled = value < max,
                modifier = Modifier.testTag("${tagPrefix}_plus")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Increase $title",
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
