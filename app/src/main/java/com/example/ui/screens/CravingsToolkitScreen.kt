package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Games
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.TipsAndUpdates
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CravingContext
import com.example.data.MotivationalEngine
import com.example.data.ToolkitTool
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.viewmodel.ClearAirDashboardData
import kotlinx.coroutines.delay

private enum class ToolkitSection(val label: String) {
    BREATHE("Breathe"),
    GAME("Mini-Game"),
    MOTIVATE("Boost")
}

private enum class BreathPattern(
    val label: String,
    val inhaleSec: Int,
    val holdSec: Int,
    val exhaleSec: Int,
    val restSec: Int
) {
    CALM_478("4-7-8 Calm", 4, 7, 8, 0),
    BOX_4444("4-4-4-4 Box", 4, 4, 4, 4)
}

@Composable
fun CravingsToolkitScreen(
    data: ClearAirDashboardData,
    onRecordVictory: (tool: ToolkitTool, trigger: String, miniGameScore: Long?) -> Unit,
    modifier: Modifier = Modifier
) {
    var activeSection by remember { mutableStateOf(ToolkitSection.BREATHE) }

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
            // Emergency Calm Header Banner
            item {
                ToolkitHeaderBanner(
                    cravingsDefeated = data.profile.cravingsDefeated,
                    motivationReason = data.profile.motivationReason
                )
            }

            // Segmented Switcher between the 3 Emergency Tools
            item {
                SingleChoiceSegmentedButtonRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("toolkit_section_switcher")
                ) {
                    ToolkitSection.entries.forEachIndexed { index, section ->
                        SegmentedButton(
                            shape = SegmentedButtonDefaults.itemShape(
                                index = index,
                                count = ToolkitSection.entries.size
                            ),
                            selected = activeSection == section,
                            onClick = { activeSection = section },
                            icon = {
                                val icon = when (section) {
                                    ToolkitSection.BREATHE -> Icons.Rounded.SelfImprovement
                                    ToolkitSection.GAME -> Icons.Rounded.Games
                                    ToolkitSection.MOTIVATE -> Icons.Rounded.AutoAwesome
                                }
                                Icon(
                                    imageVector = icon,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            modifier = Modifier.testTag("toolkit_tab_${section.name.lowercase()}")
                        ) {
                            Text(section.label, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }
            }

            // Active Emergency Tool Panel
            item {
                AnimatedContent(
                    targetState = activeSection,
                    label = "toolkit_section_content"
                ) { section ->
                    when (section) {
                        ToolkitSection.BREATHE -> GuidedBreathingCard(
                            onBreathingVictory = {
                                onRecordVictory(ToolkitTool.BREATHING, "Guided Breathing", null)
                            }
                        )
                        ToolkitSection.GAME -> ClearMistMiniGameCard(
                            bestScore = data.profile.bestMiniGameScore,
                            onRoundComplete = { score ->
                                onRecordVictory(ToolkitTool.MINI_GAME, "Clear the Mist", score)
                            }
                        )
                        ToolkitSection.MOTIVATE -> MotivationalGeneratorCard(
                            data = data,
                            onDefeatCraving = { triggerLabel ->
                                onRecordVictory(ToolkitTool.MOTIVATION, triggerLabel, null)
                            }
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun ToolkitHeaderBanner(
    cravingsDefeated: Long,
    motivationReason: String
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.secondaryContainer
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(id = R.drawable.img_breath_calm_1797470004844),
                contentDescription = null,
                modifier = Modifier.matchParentSize(),
                contentScale = ContentScale.Crop,
                alpha = 0.22f
            )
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
                    Text(
                        text = "CRAVINGS EMERGENCY TOOLKIT",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "$cravingsDefeated defeated",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Ride out the next 3 minutes.",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
                if (motivationReason.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Your why: \"$motivationReason\"",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
                    )
                }
            }
        }
    }
}

@Composable
private fun GuidedBreathingCard(
    onBreathingVictory: () -> Unit
) {
    var pattern by remember { mutableStateOf(BreathPattern.CALM_478) }
    var isRunning by remember { mutableStateOf(false) }
    var phaseIndex by remember { mutableIntStateOf(0) } // 0=Inhale, 1=Hold, 2=Exhale, 3=Rest
    var secondsLeft by remember { mutableIntStateOf(pattern.inhaleSec) }
    var completedCycles by remember { mutableIntStateOf(0) }

    fun resetBreathing(newPattern: BreathPattern = pattern) {
        isRunning = false
        pattern = newPattern
        phaseIndex = 0
        secondsLeft = newPattern.inhaleSec
        completedCycles = 0
    }

    LaunchedEffect(isRunning, pattern) {
        if (!isRunning) return@LaunchedEffect
        while (isRunning) {
            delay(1000L)
            if (secondsLeft > 1) {
                secondsLeft -= 1
            } else {
                val nextPhase = when (phaseIndex) {
                    0 -> 1
                    1 -> 2
                    2 -> if (pattern.restSec > 0) 3 else 0
                    else -> 0
                }
                if (nextPhase == 0) {
                    completedCycles += 1
                }
                phaseIndex = nextPhase
                secondsLeft = when (nextPhase) {
                    0 -> pattern.inhaleSec
                    1 -> pattern.holdSec
                    2 -> pattern.exhaleSec
                    else -> pattern.restSec
                }
            }
        }
    }

    val phaseName = when {
        !isRunning -> "Ready"
        phaseIndex == 0 -> "Inhale slowly"
        phaseIndex == 1 -> "Hold gently"
        phaseIndex == 2 -> "Exhale long"
        else -> "Rest & soften"
    }

    val targetScale = when {
        !isRunning -> 0.56f
        phaseIndex == 0 -> 1.0f
        phaseIndex == 1 -> 1.0f
        phaseIndex == 2 -> 0.48f
        else -> 0.48f
    }
    val animDurationMs = when (phaseIndex) {
        0 -> pattern.inhaleSec * 1000
        1 -> 450
        2 -> pattern.exhaleSec * 1000
        else -> 450
    }
    val orbScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = tween(durationMillis = animDurationMs, easing = FastOutSlowInEasing),
        label = "breath_orb_scale"
    )

    val primaryColor = MaterialTheme.colorScheme.primary
    val containerColor = MaterialTheme.colorScheme.primaryContainer
    val secondaryColor = MaterialTheme.colorScheme.secondary

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Guided Breathing",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "$completedCycles cycles",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = JetBrainsMonoFontFamily
                    ),
                    color = MaterialTheme.colorScheme.primary
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BreathPattern.entries.forEach { option ->
                    FilterChip(
                        selected = pattern == option,
                        onClick = { resetBreathing(option) },
                        label = { Text(option.label, style = MaterialTheme.typography.labelMedium) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Animated Botanical Breath Orb
            Box(
                modifier = Modifier
                    .size(220.dp)
                    .testTag("breathing_orb_canvas"),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val maxR = size.minDimension / 2f
                    val center = Offset(size.width / 2f, size.height / 2f)

                    // Outer guide halo
                    drawCircle(
                        color = primaryColor.copy(alpha = 0.14f),
                        radius = maxR * 0.94f,
                        center = center,
                        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                    )
                    // Soft pulsing aura
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                primaryColor.copy(alpha = 0.34f),
                                containerColor.copy(alpha = 0.12f),
                                Color.Transparent
                            ),
                            center = center,
                            radius = maxR * orbScale * 1.15f
                        ),
                        radius = maxR * orbScale * 1.15f,
                        center = center
                    )
                    // Core breath sphere
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                primaryColor,
                                secondaryColor
                            ),
                            center = center,
                            radius = maxR * orbScale * 0.82f
                        ),
                        radius = maxR * orbScale * 0.82f,
                        center = center
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Rounded.Air,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = if (isRunning) "${secondsLeft}s" else pattern.label.take(5),
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Text(
                        text = phaseName,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.92f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { isRunning = !isRunning },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("breathing_play_pause_button"),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(
                        imageVector = if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (isRunning) "Pause" else "Start Breathing",
                        style = MaterialTheme.typography.labelLarge
                    )
                }

                OutlinedButton(
                    onClick = { resetBreathing() },
                    modifier = Modifier
                        .height(50.dp)
                        .testTag("breathing_reset_button"),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = "Reset breathing timer",
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            FilledTonalButton(
                onClick = {
                    isRunning = false
                    onBreathingVictory()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("breathing_log_victory_button"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Urge Passed — Log Craving Defeated",
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MotivationalGeneratorCard(
    data: ClearAirDashboardData,
    onDefeatCraving: (triggerLabel: String) -> Unit
) {
    var selectedContext by remember { mutableStateOf(CravingContext.CRAVING_NOW) }
    var seedIndex by remember { mutableIntStateOf(0) }

    val nextMilestoneTitle = data.nextMilestone?.milestone?.title ?: "continued lifelong health"
    val boost = remember(
        selectedContext,
        seedIndex,
        data.smokeFreeFormatted,
        data.cigsAvoidedTotal,
        data.moneySavedFormatted,
        nextMilestoneTitle
    ) {
        MotivationalEngine.generate(
            context = selectedContext,
            smokeFreeLabel = data.smokeFreeFormatted,
            cigsAvoided = data.cigsAvoidedTotal,
            moneySavedLabel = data.moneySavedFormatted,
            nextMilestoneLabel = nextMilestoneTitle,
            seedIndex = seedIndex
        )
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
        ) {
            Text(
                text = "Motivational Boost Generator",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Choose what sparked the urge for a personalized message built from your real progress.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(12.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                CravingContext.entries.forEach { ctx ->
                    FilterChip(
                        selected = selectedContext == ctx,
                        onClick = {
                            selectedContext = ctx
                            seedIndex = 0
                        },
                        label = { Text(ctx.label, style = MaterialTheme.typography.labelMedium) },
                        modifier = Modifier.testTag("motivation_ctx_${ctx.name.lowercase()}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            AnimatedContent(
                targetState = boost,
                label = "motivation_boost_card"
            ) { currentBoost ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("motivational_message_card"),
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = currentBoost.headline,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = currentBoost.message,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Spacer(modifier = Modifier.height(14.dp))

                        // Action Step Pill
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.TipsAndUpdates,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column {
                                    Text(
                                        text = "Try right now",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = currentBoost.microAction,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Row(
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Psychology,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = currentBoost.scienceNote,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { seedIndex += 1 },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("generate_new_motivation_button"),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("New Boost", style = MaterialTheme.typography.labelLarge)
                }

                Button(
                    onClick = { onDefeatCraving(selectedContext.label) },
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("motivation_log_victory_button"),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Urge Passed", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}
