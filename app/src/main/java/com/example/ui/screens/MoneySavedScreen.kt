package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.FitnessCenter
import androidx.compose.material.icons.rounded.FlightTakeoff
import androidx.compose.material.icons.rounded.LocalMovies
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.SmokeFree
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.MotivationPrefsState
import com.example.data.SavingsCategory
import com.example.data.SavingsTarget
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.viewmodel.ClearAirDashboardData
import java.util.Locale
import kotlin.math.ceil
import kotlin.math.max

@Composable
fun MoneySavedScreen(
    data: ClearAirDashboardData,
    prefsState: MotivationPrefsState,
    onAddTarget: (title: String, costRupees: Long, category: SavingsCategory) -> Unit,
    onToggleClaimTarget: (targetId: String) -> Unit,
    onDeleteTarget: (targetId: String) -> Unit,
    modifier: Modifier = Modifier
) {
    var showAddDialog by remember { mutableStateOf(false) }

    val profile = data.profile
    val currency = profile.currencySymbol.ifBlank { "₹" }
    val packSize = profile.cigarettesPerPack.coerceAtLeast(1L).toDouble()
    val costPerCig = (profile.packPriceCents / 100.0) / packSize
    val savedExact = data.cigsAvoidedTotal * costPerCig
    val avoidedRatePerDay = (profile.baselineCigsPerDay - profile.dailyTargetCigs)
        .coerceAtLeast(1L)
        .toDouble()
    val dailySavingsRate = avoidedRatePerDay * costPerCig

    val weeklyProjected = dailySavingsRate * 7.0
    val monthlyProjected = dailySavingsRate * 30.0
    val yearlyProjected = dailySavingsRate * 365.0
    val fiveYearProjected = yearlyProjected * 5.0

    val nextTarget = prefsState.savingsTargets.firstOrNull { !it.isClaimed }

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
            // 1. Money Saved Hero Card
            item {
                MoneySavedHeroCard(
                    moneySavedFormatted = data.moneySavedFormatted,
                    dailySavingsFormatted = formatRupeesCompact(dailySavingsRate, currency),
                    cigsAvoidedTotal = data.cigsAvoidedTotal,
                    nextTarget = nextTarget,
                    savedExact = savedExact,
                    dailySavingsRate = dailySavingsRate,
                    currency = currency,
                    onAddTargetClick = { showAddDialog = true }
                )
            }

            // 2. Savings Projections Strip (1W, 1M, 1Y, 5Y)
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
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.TrendingUp,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column {
                                Text(
                                    text = "Savings Forecast",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Saving ${formatRupeesCompact(dailySavingsRate, currency)}/day vs your baseline (${profile.baselineCigsPerDay}/day)",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ProjectionTile(
                                period = "1 Week",
                                amount = formatRupeesCompact(weeklyProjected, currency),
                                modifier = Modifier.weight(1f)
                            )
                            ProjectionTile(
                                period = "1 Month",
                                amount = formatRupeesCompact(monthlyProjected, currency),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            ProjectionTile(
                                period = "1 Year",
                                amount = formatRupeesCompact(yearlyProjected, currency),
                                highlight = true,
                                modifier = Modifier.weight(1f)
                            )
                            ProjectionTile(
                                period = "5 Years",
                                amount = formatRupeesCompact(fiveYearProjected, currency),
                                highlight = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // 3. Savings Targets Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Savings Targets",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Turn smoke-free rupees into real rewards",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    FilledTonalButton(
                        onClick = { showAddDialog = true },
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("add_savings_target_button"),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("New Target", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            if (prefsState.savingsTargets.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surface,
                        tonalElevation = 1.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(26.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CardGiftcard,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(34.dp)
                            )
                            Text(
                                text = "No savings targets set yet",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = "Set a reward you are excited about—earbuds, a weekend trip, or an investment goal—to stay motivated every day.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(
                    items = prefsState.savingsTargets,
                    key = { it.id }
                ) { target ->
                    SavingsTargetCard(
                        target = target,
                        savedExact = savedExact,
                        dailySavingsRate = dailySavingsRate,
                        currency = currency,
                        onToggleClaim = { onToggleClaimTarget(target.id) },
                        onDelete = { onDeleteTarget(target.id) }
                    )
                }
            }

            // 4. Tangible Purchasing Power Card
            item {
                PurchasingPowerCard(
                    yearlyProjected = yearlyProjected,
                    currency = currency
                )
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }

    if (showAddDialog) {
        AddSavingsTargetDialog(
            currency = currency,
            onDismiss = { showAddDialog = false },
            onAdd = { title, cost, category ->
                onAddTarget(title, cost, category)
                showAddDialog = false
            }
        )
    }
}

@Composable
private fun MoneySavedHeroCard(
    moneySavedFormatted: String,
    dailySavingsFormatted: String,
    cigsAvoidedTotal: Long,
    nextTarget: SavingsTarget?,
    savedExact: Double,
    dailySavingsRate: Double,
    currency: String,
    onAddTargetClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        shadowElevation = 4.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        listOf(
                            MaterialTheme.colorScheme.primaryContainer,
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                        )
                    )
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Savings,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "TOTAL MONEY SAVED",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SmokeFree,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "$cigsAvoidedTotal skipped",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = moneySavedFormatted,
                    style = MaterialTheme.typography.displayMedium.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.testTag("total_money_saved_text")
                )

                Text(
                    text = "Earning back $dailySavingsFormatted every smoke-free day",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                )

                Spacer(modifier = Modifier.height(16.dp))

                if (nextTarget != null) {
                    val remaining = max(0.0, nextTarget.targetAmountRupees - savedExact)
                    val pct = ((savedExact / nextTarget.targetAmountRupees.coerceAtLeast(1L)) * 100.0)
                        .toInt()
                        .coerceIn(0, 100)
                    val daysLeft = if (dailySavingsRate > 0.0) ceil(remaining / dailySavingsRate).toInt() else 0
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.55f)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "NEXT UP: ${nextTarget.title}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "$pct%",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = JetBrainsMonoFontFamily
                                    ),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            LinearProgressIndicator(
                                progress = { (pct / 100f).coerceIn(0f, 1f) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(CircleShape),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant
                            )
                            Text(
                                text = if (remaining <= 0.5) {
                                    "Funded! Claim ${nextTarget.title} below."
                                } else {
                                    "${formatRupeesCompact(remaining, currency)} left (~$daysLeft days smoke-free)"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    Button(
                        onClick = onAddTargetClick,
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Set Your Next Savings Target")
                    }
                }
            }
        }
    }
}

@Composable
private fun ProjectionTile(
    period: String,
    amount: String,
    highlight: Boolean = false,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        color = if (highlight) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant
        }
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = period,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = amount,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun SavingsTargetCard(
    target: SavingsTarget,
    savedExact: Double,
    dailySavingsRate: Double,
    currency: String,
    onToggleClaim: () -> Unit,
    onDelete: () -> Unit
) {
    val fraction = (savedExact / target.targetAmountRupees.coerceAtLeast(1L).toDouble())
        .toFloat()
        .coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = fraction,
        animationSpec = spring(stiffness = 260f),
        label = "target_progress"
    )
    val pct = (fraction * 100f).toInt().coerceIn(0, 100)
    val remaining = max(0.0, target.targetAmountRupees - savedExact)
    val daysLeft = if (dailySavingsRate > 0.0) ceil(remaining / dailySavingsRate).toInt() else 0
    val isFunded = savedExact >= target.targetAmountRupees

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("savings_target_card_${target.id}"),
        shape = RoundedCornerShape(24.dp),
        color = if (target.isClaimed) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = if (isFunded && !target.isClaimed) {
            BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary)
        } else {
            null
        },
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = categoryIcon(target.category),
                        contentDescription = target.category.label,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = target.category.label.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = target.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Text(
                    text = formatRupeesCompact(target.targetAmountRupees.toDouble(), currency),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("delete_target_${target.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete ${target.title}",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            LinearProgressIndicator(
                progress = { animatedProgress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(CircleShape),
                color = if (isFunded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when {
                        target.isClaimed -> "Reward claimed!"
                        isFunded -> "Ready to claim ($pct%)"
                        else -> "${formatRupeesCompact(remaining, currency)} left • ~$daysLeft days ($pct%)"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (isFunded || target.isClaimed) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )

                if (isFunded || target.isClaimed) {
                    FilledTonalButton(
                        onClick = onToggleClaim,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("claim_target_${target.id}"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = if (target.isClaimed) {
                                MaterialTheme.colorScheme.surfaceVariant
                            } else {
                                MaterialTheme.colorScheme.primary
                            },
                            contentColor = if (target.isClaimed) {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            } else {
                                MaterialTheme.colorScheme.onPrimary
                            }
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (target.isClaimed) "Claimed" else "Claim Reward",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PurchasingPowerCard(
    yearlyProjected: Double,
    currency: String
) {
    val comparisons = listOf(
        Triple(Icons.Rounded.Coffee, "Specialty Coffees ($currency${200})", (yearlyProjected / 200.0).toInt()),
        Triple(Icons.Rounded.LocalMovies, "Movie & Dinner Nights ($currency${900})", (yearlyProjected / 900.0).toInt()),
        Triple(Icons.Rounded.FitnessCenter, "Monthly Gym Passes ($currency${1500})", (yearlyProjected / 1500.0).toInt()),
        Triple(Icons.Rounded.FlightTakeoff, "Domestic Flight Tickets ($currency${5500})", (yearlyProjected / 5500.0).toInt())
    )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.secondaryContainer
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "1 Year of Smoke-Free Purchasing Power",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
            Text(
                text = "What your annual smoke-free savings (${formatRupeesCompact(yearlyProjected, currency)}) can fund instead:",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
            )
            comparisons.forEach { (icon, label, count) ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                    Text(
                        text = "${count}×",
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddSavingsTargetDialog(
    currency: String,
    onDismiss: () -> Unit,
    onAdd: (title: String, cost: Long, category: SavingsCategory) -> Unit
) {
    var titleText by remember { mutableStateOf("") }
    var costText by remember { mutableStateOf("2500") }
    var selectedCategory by remember { mutableStateOf(SavingsCategory.TREAT) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Savings Target") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Pick a quick preset or set a custom target in $currency:",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val quickIdeas = listOf(
                        Triple("Coffee Treat", "500", SavingsCategory.TREAT),
                        Triple("Smartwatch", "4500", SavingsCategory.TECH),
                        Triple("Sneakers", "6000", SavingsCategory.FITNESS),
                        Triple("Holiday Fund", "15000", SavingsCategory.TRAVEL)
                    )
                    quickIdeas.forEach { (name, amt, cat) ->
                        FilterChip(
                            selected = titleText == name,
                            onClick = {
                                titleText = name
                                costText = amt
                                selectedCategory = cat
                            },
                            label = { Text("$name $currency$amt") }
                        )
                    }
                }
                OutlinedTextField(
                    value = titleText,
                    onValueChange = { titleText = it.take(60) },
                    label = { Text("Target Name") },
                    placeholder = { Text("e.g., Running Shoes") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("target_title_input")
                )
                OutlinedTextField(
                    value = costText,
                    onValueChange = { input ->
                        if (input.length <= 7 && input.all { it.isDigit() }) {
                            costText = input
                        }
                    },
                    label = { Text("Amount ($currency)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("target_amount_input")
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    SavingsCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.label) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            FilledTonalButton(
                onClick = {
                    val cost = costText.toLongOrNull()?.coerceIn(50L, 5_000_000L) ?: 1000L
                    onAdd(titleText.ifBlank { "Custom Reward" }, cost, selectedCategory)
                },
                enabled = titleText.isNotBlank()
            ) {
                Text("Add Target")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

private fun categoryIcon(category: SavingsCategory): ImageVector = when (category) {
    SavingsCategory.TECH -> Icons.Rounded.Devices
    SavingsCategory.TRAVEL -> Icons.Rounded.FlightTakeoff
    SavingsCategory.FITNESS -> Icons.Rounded.FitnessCenter
    SavingsCategory.TREAT -> Icons.Rounded.CardGiftcard
    SavingsCategory.INVEST -> Icons.Rounded.AccountBalanceWallet
}

private fun formatRupeesCompact(amount: Double, currency: String): String {
    return String.format(Locale("en", "IN"), "%s%,.0f", currency, amount.coerceAtLeast(0.0))
}
