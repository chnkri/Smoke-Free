package com.example.ui.screens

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
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CurrencyRupee
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.SavingsCategory
import com.example.ui.components.QuitDateTimePickerSection
import com.example.ui.theme.JetBrainsMonoFontFamily
import java.util.Locale
import kotlin.math.roundToLong

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BaselineSetupScreen(
    userDisplayName: String?,
    userEmail: String?,
    isBusy: Boolean,
    onCompleteSetup: (
        baselineCigsPerDay: Long,
        dailyTargetCigs: Long,
        cigarettesPerPack: Long,
        packPriceCents: Long,
        currencySymbol: String,
        motivationReason: String,
        quitStartEpochMs: Long,
        lastSmokeEpochMs: Long,
        initialTargetTitle: String,
        initialTargetRupees: Long,
        initialTargetCategory: SavingsCategory
    ) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    var baselineCigs by remember { mutableLongStateOf(10L) }
    var dailyTargetCigs by remember { mutableLongStateOf(0L) }
    var cigsPerPack by remember { mutableLongStateOf(10L) }
    var currencySymbol by remember { mutableStateOf("₹") }
    var packPriceText by remember { mutableStateOf("180") }
    var quitEpochMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var motivationReason by remember { mutableStateOf("Breathe easier and feel stronger every day") }

    var targetTitle by remember { mutableStateOf("Wireless Earbuds") }
    var targetCostText by remember { mutableStateOf("2500") }
    var targetCategory by remember { mutableStateOf(SavingsCategory.TECH) }

    val parsedPackPrice = packPriceText.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 180.0
    val costPerCig = parsedPackPrice / cigsPerPack.coerceAtLeast(1L).toDouble()
    val netAvoidedPerDay = (baselineCigs - dailyTargetCigs).coerceAtLeast(1L)
    val monthlyProjected = netAvoidedPerDay * 30.0 * costPerCig
    val yearlyProjected = netAvoidedPerDay * 365.0 * costPerCig
    val cleanCurrency = currencySymbol.ifBlank { "₹" }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Welcome Header & Profile Identity Pill
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(28.dp),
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
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Air,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = "CREATE YOUR QUIT PROFILE",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "Welcome, ${userDisplayName?.split(" ")?.firstOrNull() ?: "Friend"}",
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                            IconButton(
                                onClick = onSignOut,
                                modifier = Modifier.testTag("onboarding_sign_out_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                                    contentDescription = "Sign out",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }

                        Text(
                            text = "Log your current smoking baseline once so Smoke Free can accurately track cigarettes avoided, money saved, and body recovery milestones.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.88f)
                        )

                        if (!userEmail.isNullOrBlank()) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Person,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = userEmail,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 1. Baseline Cigarettes & Daily Goal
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
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "1. Daily Smoking Baseline",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        SetupStepper(
                            title = "Cigarettes / Day Currently",
                            subtitle = "Your usual daily average before today",
                            value = baselineCigs,
                            min = 1L,
                            max = 100L,
                            onValueChange = { baselineCigs = it },
                            tagPrefix = "setup_baseline"
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf(5L, 10L, 15L, 20L, 30L).forEach { count ->
                                FilterChip(
                                    selected = baselineCigs == count,
                                    onClick = { baselineCigs = count },
                                    label = { Text("$count / day") }
                                )
                            }
                        }

                        SetupStepper(
                            title = "Target Limit / Day",
                            subtitle = "Keep at 0 to quit completely, or taper down",
                            value = dailyTargetCigs,
                            min = 0L,
                            max = 100L,
                            onValueChange = { dailyTargetCigs = it },
                            tagPrefix = "setup_target"
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf(0L to "0 (Quit Free)", 3L to "3 (Taper)", 5L to "5 (Taper)").forEach { (limit, label) ->
                                FilterChip(
                                    selected = dailyTargetCigs == limit,
                                    onClick = { dailyTargetCigs = limit },
                                    label = { Text(label) }
                                )
                            }
                        }
                    }
                }
            }

            // 2. Pack Cost & Live Savings Preview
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
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CurrencyRupee,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "2. Pack Cost & Savings Rate",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        SetupStepper(
                            title = "Cigarettes per Pack",
                            subtitle = "Standard packs are 10 or 20 sticks",
                            value = cigsPerPack,
                            min = 1L,
                            max = 50L,
                            onValueChange = { cigsPerPack = it },
                            tagPrefix = "setup_pack_size"
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = currencySymbol,
                                onValueChange = { currencySymbol = it.take(3) },
                                label = { Text("Currency") },
                                singleLine = true,
                                modifier = Modifier.width(100.dp)
                            )
                            OutlinedTextField(
                                value = packPriceText,
                                onValueChange = { input ->
                                    if (input.length <= 7 && input.all { it.isDigit() || it == '.' }) {
                                        packPriceText = input
                                    }
                                },
                                label = { Text("Price per Pack ($cleanCurrency)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("setup_pack_price_input")
                            )
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            listOf("100", "180", "250", "340").forEach { preset ->
                                FilterChip(
                                    selected = packPriceText == preset,
                                    onClick = { packPriceText = preset },
                                    label = { Text("$cleanCurrency$preset") }
                                )
                            }
                        }

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Savings,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(24.dp)
                                )
                                Column {
                                    Text(
                                        text = "Projected Smoke-Free Savings",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                    Text(
                                        text = "${formatSetupRupees(monthlyProjected, cleanCurrency)} / month  •  ${formatSetupRupees(yearlyProjected, cleanCurrency)} / year",
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = MaterialTheme.colorScheme.onSecondaryContainer
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Recovery Start & First Savings Goal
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
                        verticalArrangement = Arrangement.spacedBy(14.dp)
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
                                text = "3. Quit Start & First Target",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        Text(
                            text = "Set your quit date & time (or pick a quick preset):",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        QuitDateTimePickerSection(
                            selectedEpochMs = quitEpochMs,
                            onEpochSelected = { quitEpochMs = it },
                            label = "Quit Date & Time"
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CardGiftcard,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = "First Money-Saved Target",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            val targetPresets = listOf(
                                Triple("Dinner Treat", "1000", SavingsCategory.TREAT),
                                Triple("Wireless Earbuds", "2500", SavingsCategory.TECH),
                                Triple("Running Shoes", "4500", SavingsCategory.FITNESS),
                                Triple("Weekend Trip", "8000", SavingsCategory.TRAVEL)
                            )
                            targetPresets.forEach { (name, cost, cat) ->
                                FilterChip(
                                    selected = targetTitle == name,
                                    onClick = {
                                        targetTitle = name
                                        targetCostText = cost
                                        targetCategory = cat
                                    },
                                    label = { Text("$name ($cleanCurrency$cost)") }
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = targetTitle,
                                onValueChange = { targetTitle = it.take(60) },
                                label = { Text("Target Name") },
                                singleLine = true,
                                modifier = Modifier.weight(1.4f)
                            )
                            OutlinedTextField(
                                value = targetCostText,
                                onValueChange = { input ->
                                    if (input.length <= 7 && input.all { it.isDigit() }) {
                                        targetCostText = input
                                    }
                                },
                                label = { Text("Goal ($cleanCurrency)") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        OutlinedTextField(
                            value = motivationReason,
                            onValueChange = { motivationReason = it.take(200) },
                            label = { Text("Your Personal Why") },
                            maxLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            // Primary Launch CTA
            item {
                Button(
                    onClick = {
                        val startEpoch = quitEpochMs.coerceAtLeast(0L)
                        val packCents = (parsedPackPrice * 100.0).roundToLong().coerceIn(0L, 100_000L)
                        val targetCost = targetCostText.toLongOrNull()?.coerceIn(50L, 5_000_000L) ?: 2500L
                        onCompleteSetup(
                            baselineCigs,
                            dailyTargetCigs,
                            cigsPerPack,
                            packCents,
                            cleanCurrency,
                            motivationReason,
                            startEpoch,
                            startEpoch,
                            targetTitle.ifBlank { "First Reward" },
                            targetCost,
                            targetCategory
                        )
                    },
                    enabled = !isBusy,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("complete_baseline_setup_button"),
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.5.dp
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Save Baseline & Start Journey",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun SetupStepper(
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
        Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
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

private fun formatSetupRupees(amount: Double, currency: String): String {
    return String.format(Locale("en", "IN"), "%s%,.0f", currency, amount.coerceAtLeast(0.0))
}
