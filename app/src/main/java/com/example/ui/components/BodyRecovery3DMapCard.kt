package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DirectionsRun
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.MilestoneProgress
import com.example.data.RecoveryTimelineCatalog
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

enum class BodyRecoveryZone(
    val title: String,
    val shortLabel: String,
    val icon: ImageVector,
    val anchor3D: Vec3,
    val preferredYawRad: Float,
    val milestoneIds: List<String>,
    val biologyOverview: String
) {
    HEAD_SENSES(
        title = "Brain & Senses",
        shortLabel = "Brain",
        icon = Icons.Rounded.Psychology,
        anchor3D = Vec3(0f, -0.78f, 0.08f),
        preferredYawRad = 0.25f,
        milestoneIds = listOf("m_48_hours", "m_6_months", "m_5_years"),
        biologyOverview = "Smell and taste receptors regenerate within 48h, nicotine receptors rebalance over months, and cerebral stroke risk declines sharply."
    ),
    AIRWAYS(
        title = "Throat & Airways",
        shortLabel = "Airways",
        icon = Icons.Rounded.AutoAwesome,
        anchor3D = Vec3(0f, -0.52f, 0.06f),
        preferredYawRad = -0.22f,
        milestoneIds = listOf("m_72_hours", "m_90_days"),
        biologyOverview = "Bronchial smooth muscle relaxes within 72 hours, calming airway constriction and reducing throat irritation."
    ),
    LUNGS(
        title = "Lungs & Cilia",
        shortLabel = "Lungs",
        icon = Icons.Rounded.Air,
        anchor3D = Vec3(-0.15f, -0.29f, 0.06f),
        preferredYawRad = -0.35f,
        milestoneIds = listOf("m_72_hours", "m_30_days", "m_90_days", "m_10_years"),
        biologyOverview = "Microscopic lung cilia regrow to sweep out mucus, breathing capacity rises up to 30%, and long-term lung tissue risk halves."
    ),
    HEART(
        title = "Heart & Arteries",
        shortLabel = "Heart",
        icon = Icons.Rounded.Favorite,
        anchor3D = Vec3(0.06f, -0.22f, 0.11f),
        preferredYawRad = 0.30f,
        milestoneIds = listOf("m_20_min", "m_8_hours", "m_24_hours", "m_1_year"),
        biologyOverview = "Pulse and blood pressure stabilize in 20 minutes, carbon monoxide clears in 24h, and coronary heart disease risk drops by half at 1 year."
    ),
    CIRCULATION(
        title = "Circulation & Limbs",
        shortLabel = "Limbs",
        icon = Icons.Rounded.DirectionsRun,
        anchor3D = Vec3(-0.26f, 0.24f, 0.05f),
        preferredYawRad = -0.45f,
        milestoneIds = listOf("m_20_min", "m_14_days", "m_5_years"),
        biologyOverview = "Peripheral blood vessels dilate within minutes, warming fingers and toes and boosting walking stamina within 2 weeks."
    )
}

data class Vec3(val x: Float, val y: Float, val z: Float)

private data class ProjectedPoint(val x: Float, val y: Float, val zDepth: Float, val scale: Float)

private data class ZoneTelemetry(
    val zone: BodyRecoveryZone,
    val linkedMilestones: List<MilestoneProgress>,
    val averageProgress: Float,
    val unlockedCount: Int,
    val isActiveNext: Boolean
)

private data class TimelinePreviewOption(
    val label: String,
    val simulatedMs: Long?
) {
    companion object {
        private const val MINUTE_MS = 60_000L
        private const val HOUR_MS = 60 * MINUTE_MS
        private const val DAY_MS = 24 * HOUR_MS

        val OPTIONS = listOf(
            TimelinePreviewOption("Live", null),
            TimelinePreviewOption("24h", 1L * DAY_MS),
            TimelinePreviewOption("3d", 3L * DAY_MS),
            TimelinePreviewOption("2w", 14L * DAY_MS),
            TimelinePreviewOption("3m", 90L * DAY_MS),
            TimelinePreviewOption("1y", 365L * DAY_MS),
            TimelinePreviewOption("10y", 10L * 365L * DAY_MS)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BodyRecovery3DMapCard(
    liveSmokeFreeDurationMs: Long,
    onInspectMilestone: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var previewOption by remember { mutableStateOf(TimelinePreviewOption.OPTIONS.first()) }
    val effectiveDurationMs = previewOption.simulatedMs ?: liveSmokeFreeDurationMs
    val effectiveProgress = remember(effectiveDurationMs) {
        RecoveryTimelineCatalog.evaluate(effectiveDurationMs)
    }

    val zoneTelemetryMap = remember(effectiveProgress) {
        BodyRecoveryZone.entries.associateWith { zone ->
            val linked = effectiveProgress.filter { it.milestone.id in zone.milestoneIds }
            val avg = if (linked.isEmpty()) 0f else linked.sumOf { it.progressFraction.toDouble() }.toFloat() / linked.size
            ZoneTelemetry(
                zone = zone,
                linkedMilestones = linked,
                averageProgress = avg.coerceIn(0f, 1f),
                unlockedCount = linked.count { it.unlocked },
                isActiveNext = linked.any { it.activeNext }
            )
        }
    }

    val defaultActiveZone = remember(zoneTelemetryMap) {
        BodyRecoveryZone.entries.firstOrNull { zoneTelemetryMap[it]?.isActiveNext == true }
            ?: BodyRecoveryZone.HEART
    }

    var selectedZone by remember { mutableStateOf(defaultActiveZone) }
    var autoRotate by remember { mutableStateOf(true) }
    var yawRad by remember { mutableFloatStateOf(0.28f) }
    var pitchRad by remember { mutableFloatStateOf(0.08f) }

    // Smooth auto-orbit when not dragging
    LaunchedEffect(autoRotate) {
        if (!autoRotate) return@LaunchedEffect
        var lastNanos = 0L
        while (autoRotate) {
            withFrameNanos { frameNanos ->
                if (lastNanos != 0L) {
                    val dtSec = (frameNanos - lastNanos) / 1_000_000_000f
                    yawRad = (yawRad + dtSec * 0.42f) % (2f * PI.toFloat())
                }
                lastNanos = frameNanos
            }
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "body_map_pulse")
    val heartPulse by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1300, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "heart_pulse"
    )
    val breathCycle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "breath_cycle"
    )
    val scanSweep by infiniteTransition.animateFloat(
        initialValue = -0.95f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "scan_sweep"
    )

    val zoneHotspots2D = remember { mutableMapOf<BodyRecoveryZone, Offset>() }

    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val tertiaryColor = MaterialTheme.colorScheme.tertiary
    val surfaceColor = MaterialTheme.colorScheme.surface
    val surfaceVariantColor = MaterialTheme.colorScheme.surfaceVariant
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("body_3d_recovery_map_card"),
        shape = RoundedCornerShape(28.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 3.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header + 3D Orbit Controls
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
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AccessibilityNew,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "3D Body Recovery Map",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Drag 360° or tap organs to trace active healing",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { autoRotate = !autoRotate },
                        modifier = Modifier.testTag("body_3d_toggle_orbit")
                    ) {
                        Icon(
                            imageVector = if (autoRotate) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = if (autoRotate) "Pause 3D orbit" else "Resume 3D orbit",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = {
                            autoRotate = false
                            yawRad = 0f
                            pitchRad = 0.06f
                        },
                        modifier = Modifier.testTag("body_3d_reset_view")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CenterFocusStrong,
                            contentDescription = "Reset front view",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Timeline Progression Preview Strip (Live vs Simulated Milestones)
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = if (previewOption.simulatedMs == null) {
                        "SHOWING LIVE PROGRESSION (${RecoveryTimelineCatalog.formatDurationCompact(liveSmokeFreeDurationMs)})"
                    } else {
                        "PREVIEWING ${previewOption.label.uppercase()} RECOVERY PROGRESSION"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.testTag("body_3d_timeline_strip")
                ) {
                    items(TimelinePreviewOption.OPTIONS) { option ->
                        FilterChip(
                            selected = previewOption == option,
                            onClick = { previewOption = option },
                            label = {
                                Text(
                                    text = option.label,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFamily = JetBrainsMonoFontFamily
                                    )
                                )
                            },
                            modifier = Modifier.testTag("body_3d_preview_${option.label.lowercase()}")
                        )
                    }
                }
            }

            // Interactive 3D Canvas Viewport
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp),
                shape = RoundedCornerShape(24.dp),
                color = Color.Transparent,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                    MaterialTheme.colorScheme.background
                                )
                            )
                        )
                ) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxSize()
                            .testTag("body_3d_canvas")
                            .pointerInput(Unit) {
                                detectDragGestures(
                                    onDragStart = { autoRotate = false },
                                    onDrag = { change, dragAmount ->
                                        change.consume()
                                        yawRad += dragAmount.x * 0.011f
                                        pitchRad = (pitchRad + dragAmount.y * 0.006f).coerceIn(-0.45f, 0.45f)
                                    }
                                )
                            }
                            .pointerInput(zoneTelemetryMap) {
                                detectTapGestures { tapOffset ->
                                    val hit = zoneHotspots2D.entries.minByOrNull { (_, pos) ->
                                        hypot(pos.x - tapOffset.x, pos.y - tapOffset.y)
                                    }
                                    if (hit != null) {
                                        val distance = hypot(hit.value.x - tapOffset.x, hit.value.y - tapOffset.y)
                                        if (distance <= 48.dp.toPx()) {
                                            selectedZone = hit.key
                                            autoRotate = false
                                        }
                                    }
                                }
                            }
                    ) {
                        val center = Offset(size.width * 0.5f, size.height * 0.50f)
                        val bodyScale = size.height * 0.44f

                        drawOrbitStageFloor(
                            center = center,
                            bodyScale = bodyScale,
                            yawRad = yawRad,
                            pitchRad = pitchRad,
                            primaryColor = primaryColor,
                            secondaryColor = secondaryColor
                        )

                        drawHumanBody3DMesh(
                            center = center,
                            bodyScale = bodyScale,
                            yawRad = yawRad,
                            pitchRad = pitchRad,
                            scanSweepY = scanSweep,
                            primaryColor = primaryColor,
                            secondaryColor = secondaryColor,
                            onSurfaceColor = onSurfaceColor,
                            surfaceVariantColor = surfaceVariantColor
                        )

                        drawAnatomicalOrgans3D(
                            center = center,
                            bodyScale = bodyScale,
                            yawRad = yawRad,
                            pitchRad = pitchRad,
                            heartPulse = heartPulse,
                            breathCycle = breathCycle,
                            telemetry = zoneTelemetryMap,
                            selectedZone = selectedZone,
                            primaryColor = primaryColor,
                            secondaryColor = secondaryColor,
                            tertiaryColor = tertiaryColor,
                            surfaceColor = surfaceColor,
                            outHotspots = zoneHotspots2D
                        )
                    }

                    // Overlay Badges inside 3D Viewport
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(12.dp),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.78f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RotateRight,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "3D View",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    val activeZoneStats = zoneTelemetryMap[selectedZone]
                    if (activeZoneStats != null) {
                        Surface(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(12.dp),
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.90f)
                        ) {
                            Text(
                                text = "${selectedZone.shortLabel}: ${(activeZoneStats.averageProgress * 100f).toInt()}%",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }

            // Body Region Selector Pills
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.testTag("body_3d_zone_chips")
            ) {
                items(BodyRecoveryZone.entries) { zone ->
                    val stats = zoneTelemetryMap[zone]
                    val pct = ((stats?.averageProgress ?: 0f) * 100f).toInt()
                    val isSelected = selectedZone == zone
                    Surface(
                        onClick = {
                            selectedZone = zone
                            autoRotate = false
                            yawRad = zone.preferredYawRad
                        },
                        shape = RoundedCornerShape(16.dp),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant
                        },
                        border = if (isSelected) {
                            BorderStroke(1.2.dp, MaterialTheme.colorScheme.primary)
                        } else {
                            null
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("body_zone_chip_${zone.name.lowercase()}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = zone.icon,
                                contentDescription = null,
                                tint = if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "${zone.shortLabel} $pct%",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = JetBrainsMonoFontFamily
                                ),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )
                        }
                    }
                }
            }

            // Selected Body Zone Telemetry Breakdown
            val selectedTelemetry = zoneTelemetryMap[selectedZone]
            if (selectedTelemetry != null) {
                AnimatedContent(
                    targetState = selectedTelemetry,
                    label = "selected_zone_detail"
                ) { telemetry ->
                    val zonePct = (telemetry.averageProgress * 100f).toInt().coerceIn(0, 100)
                    val animatedProgress by animateFloatAsState(
                        targetValue = telemetry.averageProgress,
                        animationSpec = spring(stiffness = 260f),
                        label = "zone_bar_progress"
                    )

                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = telemetry.zone.icon,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = telemetry.zone.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = if (telemetry.isActiveNext) {
                                        MaterialTheme.colorScheme.tertiaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.primaryContainer
                                    }
                                ) {
                                    Text(
                                        text = when {
                                            zonePct >= 100 -> "100% Healed"
                                            telemetry.isActiveNext -> "Actively Healing • $zonePct%"
                                            else -> "$zonePct% Progress"
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = JetBrainsMonoFontFamily
                                        ),
                                        color = if (telemetry.isActiveNext) {
                                            MaterialTheme.colorScheme.onTertiaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        },
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            LinearProgressIndicator(
                                progress = { animatedProgress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(CircleShape),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surface
                            )

                            Text(
                                text = telemetry.zone.biologyOverview,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                telemetry.linkedMilestones.forEach { mp ->
                                    val mPct = (mp.progressFraction * 100f).toInt().coerceIn(0, 100)
                                    Surface(
                                        onClick = { onInspectMilestone(mp.milestone.id) },
                                        modifier = Modifier.minimumInteractiveComponentSize(),
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surface
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            if (mp.unlocked) {
                                                Icon(
                                                    imageVector = Icons.Rounded.CheckCircle,
                                                    contentDescription = "Unlocked",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                            Text(
                                                text = "${mp.milestone.durationLabel} • $mPct%",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontFamily = JetBrainsMonoFontFamily
                                                ),
                                                color = if (mp.unlocked) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurface
                                                },
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun project3D(
    point: Vec3,
    center: Offset,
    bodyScale: Float,
    yawRad: Float,
    pitchRad: Float
): ProjectedPoint {
    val cosY = cos(yawRad)
    val sinY = sin(yawRad)
    val x1 = point.x * cosY + point.z * sinY
    val z1 = -point.x * sinY + point.z * cosY

    val cosP = cos(pitchRad)
    val sinP = sin(pitchRad)
    val y2 = point.y * cosP - z1 * sinP
    val z2 = point.y * sinP + z1 * cosP

    val fov = 3.2f
    val perspective = fov / (fov + z2 + 0.5f).coerceAtLeast(0.8f)
    return ProjectedPoint(
        x = center.x + x1 * bodyScale * perspective,
        y = center.y + y2 * bodyScale * perspective,
        zDepth = z2,
        scale = perspective
    )
}

private fun DrawScope.drawOrbitStageFloor(
    center: Offset,
    bodyScale: Float,
    yawRad: Float,
    pitchRad: Float,
    primaryColor: Color,
    secondaryColor: Color
) {
    val radii = listOf(0.55f, 0.38f)
    radii.forEachIndexed { idx, radius ->
        val path = Path()
        val steps = 40
        for (i in 0..steps) {
            val angle = (i.toFloat() / steps) * 2f * PI.toFloat()
            val p = project3D(
                Vec3(cos(angle) * radius, 0.96f, sin(angle) * radius),
                center,
                bodyScale,
                yawRad,
                pitchRad
            )
            if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
        }
        drawPath(
            path = path,
            color = if (idx == 0) primaryColor.copy(alpha = 0.28f) else secondaryColor.copy(alpha = 0.35f),
            style = Stroke(width = if (idx == 0) 2.dp.toPx() else 1.5.dp.toPx())
        )
    }
}

private data class TorsoRing(val y: Float, val rx: Float, val rz: Float)

private val TORSO_RINGS = listOf(
    TorsoRing(-0.92f, 0.11f, 0.12f), // Crown
    TorsoRing(-0.78f, 0.145f, 0.16f), // Head
    TorsoRing(-0.66f, 0.11f, 0.12f), // Jaw
    TorsoRing(-0.56f, 0.085f, 0.085f), // Neck
    TorsoRing(-0.44f, 0.29f, 0.135f), // Shoulders
    TorsoRing(-0.28f, 0.255f, 0.15f), // Upper chest / ribcage
    TorsoRing(-0.12f, 0.22f, 0.135f), // Lower ribcage
    TorsoRing(0.05f, 0.185f, 0.125f), // Waist
    TorsoRing(0.22f, 0.235f, 0.14f)   // Pelvis / Hips
)

private fun DrawScope.drawHumanBody3DMesh(
    center: Offset,
    bodyScale: Float,
    yawRad: Float,
    pitchRad: Float,
    scanSweepY: Float,
    primaryColor: Color,
    secondaryColor: Color,
    onSurfaceColor: Color,
    surfaceVariantColor: Color
) {
    val ringSegments = 24
    val projectedRings = TORSO_RINGS.map { ring ->
        (0 until ringSegments).map { s ->
            val a = (s.toFloat() / ringSegments) * 2f * PI.toFloat()
            project3D(Vec3(cos(a) * ring.rx, ring.y, sin(a) * ring.rz), center, bodyScale, yawRad, pitchRad)
        }
    }

    // Horizontal anatomical latitude contours
    TORSO_RINGS.forEachIndexed { rIdx, ring ->
        val pts = projectedRings[rIdx]
        val nearScan = kotlin.math.abs(ring.y - scanSweepY) < 0.12f
        for (i in pts.indices) {
            val a = pts[i]
            val b = pts[(i + 1) % pts.size]
            val avgDepth = (a.zDepth + b.zDepth) * 0.5f
            val frontFactor = (0.55f - avgDepth * 1.4f).coerceIn(0.14f, 0.72f)
            drawLine(
                color = if (nearScan) primaryColor.copy(alpha = frontFactor + 0.22f) else onSurfaceColor.copy(alpha = frontFactor * 0.45f),
                start = Offset(a.x, a.y),
                end = Offset(b.x, b.y),
                strokeWidth = if (nearScan) 1.8.dp.toPx() else 1.1.dp.toPx()
            )
        }
    }

    // Vertical anatomical meridian ribs (8 meridians around torso + head)
    for (m in 0 until ringSegments step 3) {
        val meridianPts = projectedRings.map { it[m] }
        for (r in 0 until meridianPts.lastIndex) {
            val p1 = meridianPts[r]
            val p2 = meridianPts[r + 1]
            val avgDepth = (p1.zDepth + p2.zDepth) * 0.5f
            val alpha = (0.48f - avgDepth * 1.3f).coerceIn(0.12f, 0.55f)
            drawLine(
                color = secondaryColor.copy(alpha = alpha * 0.55f),
                start = Offset(p1.x, p1.y),
                end = Offset(p2.x, p2.y),
                strokeWidth = 1.1.dp.toPx()
            )
        }
    }

    // Arms (left and right 3D limbs with joints + circulation rings)
    val armSides = listOf(-1f, 1f)
    armSides.forEach { side ->
        val armNodes = listOf(
            Vec3(side * 0.28f, -0.43f, 0f),
            Vec3(side * 0.36f, -0.14f, -0.02f),
            Vec3(side * 0.41f, 0.16f, 0.05f),
            Vec3(side * 0.43f, 0.25f, 0.07f)
        ).map { project3D(it, center, bodyScale, yawRad, pitchRad) }

        for (i in 0 until armNodes.lastIndex) {
            drawLine(
                color = surfaceVariantColor.copy(alpha = 0.85f),
                start = Offset(armNodes[i].x, armNodes[i].y),
                end = Offset(armNodes[i + 1].x, armNodes[i + 1].y),
                strokeWidth = (12f - i * 2f) * armNodes[i].scale,
                cap = StrokeCap.Round
            )
            drawLine(
                color = onSurfaceColor.copy(alpha = 0.32f),
                start = Offset(armNodes[i].x, armNodes[i].y),
                end = Offset(armNodes[i + 1].x, armNodes[i + 1].y),
                strokeWidth = 1.5.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }

    // Legs (left and right 3D thighs, knees, calves, ankles)
    val legSides = listOf(-1f, 1f)
    legSides.forEach { side ->
        val legNodes = listOf(
            Vec3(side * 0.13f, 0.21f, 0f),
            Vec3(side * 0.145f, 0.52f, 0.02f),
            Vec3(side * 0.13f, 0.82f, -0.02f),
            Vec3(side * 0.13f, 0.93f, 0.05f)
        ).map { project3D(it, center, bodyScale, yawRad, pitchRad) }

        for (i in 0 until legNodes.lastIndex) {
            drawLine(
                color = surfaceVariantColor.copy(alpha = 0.85f),
                start = Offset(legNodes[i].x, legNodes[i].y),
                end = Offset(legNodes[i + 1].x, legNodes[i + 1].y),
                strokeWidth = (16f - i * 3f) * legNodes[i].scale,
                cap = StrokeCap.Round
            )
            drawLine(
                color = onSurfaceColor.copy(alpha = 0.32f),
                start = Offset(legNodes[i].x, legNodes[i].y),
                end = Offset(legNodes[i + 1].x, legNodes[i + 1].y),
                strokeWidth = 1.5.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }
}

private fun DrawScope.drawAnatomicalOrgans3D(
    center: Offset,
    bodyScale: Float,
    yawRad: Float,
    pitchRad: Float,
    heartPulse: Float,
    breathCycle: Float,
    telemetry: Map<BodyRecoveryZone, ZoneTelemetry>,
    selectedZone: BodyRecoveryZone,
    primaryColor: Color,
    secondaryColor: Color,
    tertiaryColor: Color,
    surfaceColor: Color,
    outHotspots: MutableMap<BodyRecoveryZone, Offset>
) {
    // 1. Trachea & Bronchial Airway Tree (Airways zone)
    val airwayStats = telemetry[BodyRecoveryZone.AIRWAYS]
    val airwayColor = zoneColor(airwayStats, primaryColor, secondaryColor, tertiaryColor)
    val neckTop = project3D(Vec3(0f, -0.58f, 0.03f), center, bodyScale, yawRad, pitchRad)
    val carina = project3D(Vec3(0f, -0.37f, 0.03f), center, bodyScale, yawRad, pitchRad)
    val leftBronchus = project3D(Vec3(-0.13f, -0.29f, 0.03f), center, bodyScale, yawRad, pitchRad)
    val rightBronchus = project3D(Vec3(0.13f, -0.29f, 0.03f), center, bodyScale, yawRad, pitchRad)
    drawLine(airwayColor, Offset(neckTop.x, neckTop.y), Offset(carina.x, carina.y), strokeWidth = 4.dp.toPx(), cap = StrokeCap.Round)
    drawLine(airwayColor, Offset(carina.x, carina.y), Offset(leftBronchus.x, leftBronchus.y), strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)
    drawLine(airwayColor, Offset(carina.x, carina.y), Offset(rightBronchus.x, rightBronchus.y), strokeWidth = 3.dp.toPx(), cap = StrokeCap.Round)

    // 2. Bilateral 3D Breathing Lung Lobes (Lungs zone)
    val lungStats = telemetry[BodyRecoveryZone.LUNGS]
    val lungColor = zoneColor(lungStats, primaryColor, secondaryColor, tertiaryColor)
    val breathExpand = 1f + breathCycle * 0.08f
    listOf(-1f, 1f).forEach { side ->
        val lungPath = Path()
        val steps = 18
        for (i in 0..steps) {
            val a = (i.toFloat() / steps) * 2f * PI.toFloat()
            val lx = side * (0.145f + cos(a) * 0.085f * breathExpand)
            val ly = -0.27f + sin(a) * 0.13f * breathExpand
            val lz = 0.03f + sin(a * 2f) * 0.03f
            val p = project3D(Vec3(lx, ly, lz), center, bodyScale, yawRad, pitchRad)
            if (i == 0) lungPath.moveTo(p.x, p.y) else lungPath.lineTo(p.x, p.y)
        }
        lungPath.close()
        drawPath(
            path = lungPath,
            color = lungColor.copy(alpha = 0.18f + (lungStats?.averageProgress ?: 0f) * 0.25f)
        )
        drawPath(
            path = lungPath,
            color = lungColor.copy(alpha = 0.78f),
            style = Stroke(width = 2.dp.toPx(), join = StrokeJoin.Round)
        )
    }

    // 3. Arterial Circulation Paths (Circulation zone)
    val circStats = telemetry[BodyRecoveryZone.CIRCULATION]
    val circColor = zoneColor(circStats, primaryColor, secondaryColor, tertiaryColor)
    val circAlpha = 0.35f + (circStats?.averageProgress ?: 0f) * 0.55f
    val arterialRoutes = listOf(
        listOf(Vec3(0.04f, -0.24f, 0.07f), Vec3(-0.26f, -0.40f, 0.01f), Vec3(-0.42f, 0.22f, 0.07f)),
        listOf(Vec3(0.04f, -0.24f, 0.07f), Vec3(0.26f, -0.40f, 0.01f), Vec3(0.42f, 0.22f, 0.07f)),
        listOf(Vec3(0f, -0.18f, 0.05f), Vec3(-0.13f, 0.22f, 0.03f), Vec3(-0.13f, 0.88f, 0.03f)),
        listOf(Vec3(0f, -0.18f, 0.05f), Vec3(0.13f, 0.22f, 0.03f), Vec3(0.13f, 0.88f, 0.03f))
    )
    arterialRoutes.forEach { route ->
        val pts = route.map { project3D(it, center, bodyScale, yawRad, pitchRad) }
        for (i in 0 until pts.lastIndex) {
            drawLine(
                color = circColor.copy(alpha = circAlpha),
                start = Offset(pts[i].x, pts[i].y),
                end = Offset(pts[i + 1].x, pts[i + 1].y),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round
            )
        }
    }

    // 4. Neural Cortex Glow (Brain & Senses zone)
    val brainStats = telemetry[BodyRecoveryZone.HEAD_SENSES]
    val brainColor = zoneColor(brainStats, primaryColor, secondaryColor, tertiaryColor)
    val brainCenter = project3D(Vec3(0f, -0.80f, 0.02f), center, bodyScale, yawRad, pitchRad)
    drawCircle(
        color = brainColor.copy(alpha = 0.24f + (brainStats?.averageProgress ?: 0f) * 0.28f),
        radius = 18.dp.toPx() * brainCenter.scale,
        center = Offset(brainCenter.x, brainCenter.y)
    )

    // 5. Pulsing Heart Core (Heart zone)
    val heartStats = telemetry[BodyRecoveryZone.HEART]
    val heartColor = zoneColor(heartStats, primaryColor, secondaryColor, tertiaryColor)
    val heartPos = project3D(BodyRecoveryZone.HEART.anchor3D, center, bodyScale, yawRad, pitchRad)
    val beatScale = 1f + heartPulse * 0.28f
    drawCircle(
        color = heartColor.copy(alpha = 0.25f * (1.1f - heartPulse * 0.6f)),
        radius = 18.dp.toPx() * heartPos.scale * beatScale,
        center = Offset(heartPos.x, heartPos.y)
    )
    drawCircle(
        color = heartColor.copy(alpha = 0.90f),
        radius = 7.dp.toPx() * heartPos.scale,
        center = Offset(heartPos.x, heartPos.y)
    )

    // 6. Depth-sorted Interactive Zone Hotspots
    val projectedZones = BodyRecoveryZone.entries
        .map { zone -> zone to project3D(zone.anchor3D, center, bodyScale, yawRad, pitchRad) }
        .sortedByDescending { it.second.zDepth } // Draw back-to-front

    projectedZones.forEach { (zone, proj) ->
        val pos = Offset(proj.x, proj.y)
        outHotspots[zone] = pos
        val stats = telemetry[zone]
        val isSelected = zone == selectedZone
        val isNext = stats?.isActiveNext == true
        val nodeColor = zoneColor(stats, primaryColor, secondaryColor, tertiaryColor)

        if (isSelected || isNext) {
            val ringRadius = (if (isSelected) 18.dp else 15.dp).toPx() * proj.scale * (1f + heartPulse * 0.22f)
            drawCircle(
                color = nodeColor.copy(alpha = if (isSelected) 0.50f else 0.35f),
                radius = ringRadius,
                center = pos,
                style = Stroke(width = 2.dp.toPx())
            )
        }

        drawCircle(
            color = surfaceColor,
            radius = (if (isSelected) 10.dp else 8.dp).toPx() * proj.scale,
            center = pos
        )
        drawCircle(
            color = nodeColor,
            radius = (if (isSelected) 7.5.dp else 5.5.dp).toPx() * proj.scale,
            center = pos
        )
    }
}

private fun zoneColor(
    stats: ZoneTelemetry?,
    primary: Color,
    secondary: Color,
    tertiary: Color
): Color {
    if (stats == null) return secondary
    return when {
        stats.unlockedCount == stats.linkedMilestones.size && stats.linkedMilestones.isNotEmpty() -> primary
        stats.isActiveNext -> tertiary
        stats.averageProgress > 0.2f -> secondary
        else -> secondary.copy(alpha = 0.65f)
    }
}
