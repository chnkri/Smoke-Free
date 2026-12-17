package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.data.DateKeys
import com.example.data.MotivationPrefsState
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.viewmodel.ClearAirDashboardData
import java.util.Locale
import kotlin.math.max

private data class QuitQuote(
    val text: String,
    val tag: String,
    val reflection: String
)

private val MOTIVATION_QUOTES = listOf(
    QuitQuote(
        text = "Every cigarette you don't smoke is a quiet vote for the stronger, freer version of yourself.",
        tag = "Identity",
        reflection = "You aren't giving something up—you are taking your breath and focus back."
    ),
    QuitQuote(
        text = "A craving is just a passing storm cloud. Stand still for three minutes and watch the sky clear.",
        tag = "Resilience",
        reflection = "No urge lasts forever. Every single wave weakens when you refuse to feed it."
    ),
    QuitQuote(
        text = "Your lungs are already repairing themselves right now, quietly rewarding every smoke-free hour.",
        tag = "Health",
        reflection = "Within days, circulation deepens and breathing opens up noticeably."
    ),
    QuitQuote(
        text = "You never regret skipping a cigarette—you only ever celebrate waking up proud the next morning.",
        tag = "Freedom",
        reflection = "Protect tomorrow morning's pride with one calm decision right now."
    ),
    QuitQuote(
        text = "Small daily savings compound into real freedom—fund the experiences you truly want instead of ash.",
        tag = "Savings",
        reflection = "Watch your ₹ savings goal fill up one smoke-free day at a time."
    )
)

@Composable
fun MotivationScreen(
    data: ClearAirDashboardData,
    prefsState: MotivationPrefsState,
    onCommitPledge: () -> Unit,
    onUpdateRewardGoal: (title: String, costRupees: Long) -> Unit,
    onAddReason: (String) -> Unit,
    onRemoveReason: (String) -> Unit,
    onOpenToolkit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val todayKey = DateKeys.todayKey()
    val hasPledgedToday = prefsState.pledgedDateKey == todayKey
    var quoteIndex by remember { mutableIntStateOf(0) }
    var newReasonText by remember { mutableStateOf("") }
    var showRewardDialog by remember { mutableStateOf(false) }

    val profile = data.profile
    val packSize = profile.cigarettesPerPack.coerceAtLeast(1L).toDouble()
    val costPerCigRupees = (profile.packPriceCents / 100.0) / packSize
    val savedRupeesExact = data.cigsAvoidedTotal * costPerCigRupees
    val monthlyProjectedRupees = profile.baselineCigsPerDay * 30.0 * costPerCigRupees
    val yearlyProjectedRupees = profile.baselineCigsPerDay * 365.0 * costPerCigRupees
    val lifeMinutesRegained = data.cigsAvoidedTotal * 11L
    val rewardFraction = (savedRupeesExact / prefsState.rewardCostRupees.coerceAtLeast(1L).toDouble())
        .toFloat()
        .coerceIn(0f, 1f)
    val rewardPercent = (rewardFraction * 100f).toInt().coerceIn(0, 100)
    val remainingRupees = max(0.0, prefsState.rewardCostRupees - savedRupeesExact)
    val currency = profile.currencySymbol.ifBlank { "₹" }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // 1. Daily Smoke-Free Pledge Hero Card
            item {
                DailyPledgeHeroCard(
                    motivationReason = profile.motivationReason,
                    hasPledgedToday = hasPledgedToday,
                    pledgeStreakCount = prefsState.pledgeStreakCount,
                    smokeFreeFormatted = data.smokeFreeFormatted,
                    onCommitPledge = onCommitPledge,
                    onOpenToolkit = onOpenToolkit
                )
            }

            // 2. Savings Reward Goal Tracker (in ₹)
            item {
                RewardGoalCard(
                    rewardTitle = prefsState.rewardTitle,
                    rewardCostRupees = prefsState.rewardCostRupees,
                    savedFormatted = data.moneySavedFormatted,
                    remainingFormatted = formatRupees(remainingRupees, currency),
                    monthlyProjected = formatRupees(monthlyProjectedRupees, currency),
                    yearlyProjected = formatRupees(yearlyProjectedRupees, currency),
                    progressFraction = rewardFraction,
                    progressPercent = rewardPercent,
                    currency = currency,
                    onEditReward = { showRewardDialog = true }
                )
            }

            // 3. Life & Health Reclaimed Highlights
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ReclaimedStatTile(
                        icon = Icons.Rounded.HourglassTop,
                        value = formatLifeRegained(lifeMinutesRegained),
                        label = "Life Reclaimed",
                        detail = "~11 min / cigarette",
                        modifier = Modifier.weight(1f)
                    )
                    ReclaimedStatTile(
                        icon = Icons.Rounded.Savings,
                        value = formatRupees(yearlyProjectedRupees, currency),
                        label = "1-Year Savings",
                        detail = "At ${profile.baselineCigsPerDay}/day baseline",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 4. Daily Motivation Quote Deck
            item {
                val activeQuote = MOTIVATION_QUOTES[quoteIndex % MOTIVATION_QUOTES.size]
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(26.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.FormatQuote,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = "DAILY REMINDER • ${activeQuote.tag.uppercase()}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                                )
                            }
                            IconButton(
                                onClick = { quoteIndex = (quoteIndex + 1) % MOTIVATION_QUOTES.size },
                                modifier = Modifier.testTag("next_motivation_quote_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = "Next motivation quote",
                                    tint = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }

                        AnimatedContent(
                            targetState = activeQuote,
                            label = "quote_transition"
                        ) { quote ->
                            Column {
                                Text(
                                    text = "\"${quote.text}\"",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = quote.reflection,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                }
            }

            // 5. Personal Reasons to Stay Quit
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
                                imageVector = Icons.Rounded.Favorite,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp)
                            )
                            Text(
                                text = "My Reasons to Stay Smoke-Free",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Re-read your personal list whenever temptation strikes.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        prefsState.personalReasons.forEach { reason ->
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp),
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = reason,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = { onRemoveReason(reason) }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Remove reason",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = newReasonText,
                                onValueChange = { newReasonText = it.take(120) },
                                placeholder = { Text("Add a personal reason...") },
                                singleLine = true,
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("add_reason_input")
                            )
                            Button(
                                onClick = {
                                    if (newReasonText.isNotBlank()) {
                                        onAddReason(newReasonText)
                                        newReasonText = ""
                                    }
                                },
                                enabled = newReasonText.isNotBlank(),
                                modifier = Modifier
                                    .height(54.dp)
                                    .testTag("add_reason_button"),
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Add personal reason",
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }

    if (showRewardDialog) {
        EditRewardGoalDialog(
            initialTitle = prefsState.rewardTitle,
            initialCost = prefsState.rewardCostRupees,
            currency = currency,
            onDismiss = { showRewardDialog = false },
            onSave = { title, cost ->
                onUpdateRewardGoal(title, cost)
                showRewardDialog = false
            }
        )
    }
}

@Composable
private fun DailyPledgeHeroCard(
    motivationReason: String,
    hasPledgedToday: Boolean,
    pledgeStreakCount: Int,
    smokeFreeFormatted: String,
    onCommitPledge: () -> Unit,
    onOpenToolkit: () -> Unit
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
                            MaterialTheme.colorScheme.surfaceVariant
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
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "DAILY QUIT PLEDGE",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f)
                    ) {
                        Text(
                            text = "$pledgeStreakCount pledges",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = if (hasPledgedToday) {
                        "You pledged to stay smoke-free today."
                    } else {
                        "Just for today, choose clean air."
                    },
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = if (motivationReason.isNotBlank()) {
                        "\"$motivationReason\"  •  $smokeFreeFormatted smoke-free"
                    } else {
                        "Already $smokeFreeFormatted smoke-free—keep the momentum alive."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onCommitPledge,
                        enabled = !hasPledgedToday,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp)
                            .testTag("commit_daily_pledge_button"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Verified,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (hasPledgedToday) "Pledged Today" else "I Pledge Today",
                            style = MaterialTheme.typography.labelLarge
                        )
                    }

                    OutlinedButton(
                        onClick = onOpenToolkit,
                        modifier = Modifier
                            .height(50.dp)
                            .testTag("motivation_open_toolkit_button"),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text("Need SOS", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun RewardGoalCard(
    rewardTitle: String,
    rewardCostRupees: Long,
    savedFormatted: String,
    remainingFormatted: String,
    monthlyProjected: String,
    yearlyProjected: String,
    progressFraction: Float,
    progressPercent: Int,
    currency: String,
    onEditReward: () -> Unit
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
                .padding(20.dp)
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
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CardGiftcard,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Smoke-Free Reward Goal",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = rewardTitle,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                IconButton(
                    onClick = onEditReward,
                    modifier = Modifier.testTag("edit_reward_goal_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = "Edit reward goal",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    text = "$savedFormatted of ${formatRupees(rewardCostRupees.toDouble(), currency)}",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "$progressPercent%",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = JetBrainsMonoFontFamily
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            LinearProgressIndicator(
                progress = { progressFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(CircleShape),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant
            )

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = if (progressPercent >= 100) {
                    "Goal reached! You earned $rewardTitle with your smoke-free savings."
                } else {
                    "$remainingFormatted to go  •  Projected $monthlyProjected/month ($yearlyProjected/year)"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ReclaimedStatTile(
    icon: ImageVector,
    value: String,
    label: String,
    detail: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun EditRewardGoalDialog(
    initialTitle: String,
    initialCost: Long,
    currency: String,
    onDismiss: () -> Unit,
    onSave: (title: String, cost: Long) -> Unit
) {
    var titleText by remember { mutableStateOf(initialTitle) }
    var costText by remember { mutableStateOf(initialCost.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Customize Reward Goal") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Pick something exciting you will buy with the money saved by quitting.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = titleText,
                    onValueChange = { titleText = it.take(60) },
                    label = { Text("Reward Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = costText,
                    onValueChange = { input ->
                        if (input.length <= 7 && input.all { it.isDigit() }) {
                            costText = input
                        }
                    },
                    label = { Text("Target Cost ($currency)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            FilledTonalButton(
                onClick = {
                    val cost = costText.toLongOrNull() ?: initialCost
                    onSave(titleText, cost)
                }
            ) {
                Text("Save Goal")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

private fun formatRupees(amount: Double, currency: String): String {
    return String.format(Locale("en", "IN"), "%s%,.0f", currency, amount.coerceAtLeast(0.0))
}

private fun formatLifeRegained(totalMinutes: Long): String {
    val hours = totalMinutes / 60L
    val days = hours / 24L
    return when {
        days >= 1L -> "${days}d ${hours % 24}h"
        hours >= 1L -> "${hours}h ${totalMinutes % 60}m"
        else -> "${totalMinutes}m"
    }
}
