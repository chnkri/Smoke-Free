package com.example.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.ui.theme.JetBrainsMonoFontFamily
import kotlinx.coroutines.delay
import kotlin.math.hypot
import kotlin.random.Random

private data class MistOrb(
    val id: Long,
    val xFraction: Float,
    val yFraction: Float,
    val radiusDp: Float,
    val speedPerSec: Float,
    val isGoldenBonus: Boolean
)

private data class PopBurst(
    val id: Long,
    val xFraction: Float,
    val yFraction: Float,
    val ageSec: Float,
    val isGolden: Boolean
)

@Composable
fun ClearMistMiniGameCard(
    bestScore: Long,
    onRoundComplete: (score: Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val roundDurationSec = 45
    var isRunning by remember { mutableStateOf(false) }
    var isFinished by remember { mutableStateOf(false) }
    var remainingSec by remember { mutableIntStateOf(roundDurationSec) }
    var score by remember { mutableIntStateOf(0) }
    var combo by remember { mutableIntStateOf(0) }
    var poppedCount by remember { mutableIntStateOf(0) }
    var nextId by remember { mutableLongStateOf(1L) }
    var spawnAccumulator by remember { mutableFloatStateOf(0f) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }

    val orbs = remember { mutableStateListOf<MistOrb>() }
    val bursts = remember { mutableStateListOf<PopBurst>() }

    fun startRound() {
        orbs.clear()
        bursts.clear()
        score = 0
        combo = 0
        poppedCount = 0
        remainingSec = roundDurationSec
        spawnAccumulator = 0f
        isFinished = false
        isRunning = true
    }

    // Countdown timer
    LaunchedEffect(isRunning) {
        if (!isRunning) return@LaunchedEffect
        while (isRunning && remainingSec > 0) {
            delay(1000L)
            remainingSec -= 1
        }
        if (isRunning && remainingSec <= 0) {
            isRunning = false
            isFinished = true
            onRoundComplete(score.toLong())
        }
    }

    // 60fps simulation loop
    LaunchedEffect(isRunning) {
        if (!isRunning) return@LaunchedEffect
        val dt = 0.016f
        while (isRunning) {
            delay(16L)
            spawnAccumulator += dt
            val spawnInterval = (0.72f - (roundDurationSec - remainingSec) * 0.006f).coerceAtLeast(0.36f)
            if (spawnAccumulator >= spawnInterval && orbs.size < 9) {
                spawnAccumulator = 0f
                val isGolden = Random.nextFloat() < 0.16f
                orbs.add(
                    MistOrb(
                        id = nextId++,
                        xFraction = 0.14f + Random.nextFloat() * 0.72f,
                        yFraction = 1.06f,
                        radiusDp = if (isGolden) 24f else (26f + Random.nextFloat() * 14f),
                        speedPerSec = if (isGolden) 0.34f else (0.18f + Random.nextFloat() * 0.15f),
                        isGoldenBonus = isGolden
                    )
                )
            }

            // Advance orbs upward
            val iter = orbs.listIterator()
            while (iter.hasNext()) {
                val orb = iter.next()
                val nextY = orb.yFraction - orb.speedPerSec * dt
                if (nextY < -0.08f) {
                    iter.remove()
                    combo = 0
                } else {
                    iter.set(orb.copy(yFraction = nextY))
                }
            }

            // Advance burst ripples
            val burstIter = bursts.listIterator()
            while (burstIter.hasNext()) {
                val burst = burstIter.next()
                val nextAge = burst.ageSec + dt
                if (nextAge >= 0.45f) {
                    burstIter.remove()
                } else {
                    burstIter.set(burst.copy(ageSec = nextAge))
                }
            }
        }
    }

    val skyTop = MaterialTheme.colorScheme.background
    val skyBottom = MaterialTheme.colorScheme.primaryContainer
    val mistColor = MaterialTheme.colorScheme.primary
    val mintColor = MaterialTheme.colorScheme.primary
    val goldColor = Color(0xFFFFD166)

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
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
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Clear the Mist",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Tap rising smoke orbs to clear them into fresh air for 45 seconds.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = "Personal best score",
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Best $bestScore",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily
                            ),
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // HUD Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HudPill(label = "SCORE", value = score.toString(), modifier = Modifier.weight(1f))
                HudPill(label = "STREAK", value = "x${(combo / 3 + 1).coerceAtMost(4)}", modifier = Modifier.weight(1f))
                HudPill(label = "TIME", value = "${remainingSec}s", modifier = Modifier.weight(1f))
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Interactive Playfield Canvas
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(300.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(Brush.verticalGradient(listOf(skyTop, skyBottom)))
                    .onSizeChanged { canvasSize = it }
                    .pointerInput(isRunning) {
                        if (!isRunning) return@pointerInput
                        detectTapGestures { tapOffset ->
                            val w = canvasSize.width.toFloat().coerceAtLeast(1f)
                            val h = canvasSize.height.toFloat().coerceAtLeast(1f)
                            val density = this.density
                            var hitIndex = -1
                            for (i in orbs.indices.reversed()) {
                                val orb = orbs[i]
                                val cx = orb.xFraction * w
                                val cy = orb.yFraction * h
                                val hitRadius = (orb.radiusDp + 16f) * density
                                if (hypot(tapOffset.x - cx, tapOffset.y - cy) <= hitRadius) {
                                    hitIndex = i
                                    break
                                }
                            }
                            if (hitIndex >= 0) {
                                val hit = orbs.removeAt(hitIndex)
                                combo += 1
                                poppedCount += 1
                                val multiplier = (combo / 3 + 1).coerceAtMost(4)
                                val pts = if (hit.isGoldenBonus) 25 * multiplier else 10 * multiplier
                                score += pts
                                bursts.add(
                                    PopBurst(
                                        id = nextId++,
                                        xFraction = hit.xFraction,
                                        yFraction = hit.yFraction,
                                        ageSec = 0f,
                                        isGolden = hit.isGoldenBonus
                                    )
                                )
                            } else {
                                combo = 0
                            }
                        }
                    }
                    .testTag("clear_mist_playfield"),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    // Ambient decorative breeze lines
                    drawLine(
                        color = mistColor.copy(alpha = 0.12f),
                        start = Offset(0f, size.height * 0.25f),
                        end = Offset(size.width, size.height * 0.20f),
                        strokeWidth = 2.dp.toPx()
                    )
                    drawLine(
                        color = mistColor.copy(alpha = 0.10f),
                        start = Offset(0f, size.height * 0.65f),
                        end = Offset(size.width, size.height * 0.58f),
                        strokeWidth = 2.dp.toPx()
                    )

                    // Draw active mist orbs
                    orbs.forEach { orb ->
                        val center = Offset(orb.xFraction * size.width, orb.yFraction * size.height)
                        val radiusPx = orb.radiusDp.dp.toPx()
                        if (orb.isGoldenBonus) {
                            drawCircle(
                                color = goldColor.copy(alpha = 0.28f),
                                radius = radiusPx * 1.25f,
                                center = center
                            )
                            drawCircle(
                                color = goldColor.copy(alpha = 0.92f),
                                radius = radiusPx,
                                center = center
                            )
                        } else {
                            drawCircle(
                                color = Color.White.copy(alpha = 0.20f),
                                radius = radiusPx * 1.18f,
                                center = center
                            )
                            drawCircle(
                                color = Color(0xFFDDE7E3).copy(alpha = 0.88f),
                                radius = radiusPx,
                                center = center
                            )
                            drawCircle(
                                color = Color.White.copy(alpha = 0.55f),
                                radius = radiusPx * 0.35f,
                                center = Offset(center.x - radiusPx * 0.28f, center.y - radiusPx * 0.28f)
                            )
                        }
                    }

                    // Draw fresh air pop rings
                    bursts.forEach { burst ->
                        val progress = (burst.ageSec / 0.45f).coerceIn(0f, 1f)
                        val alpha = (1f - progress).coerceIn(0f, 1f)
                        val center = Offset(burst.xFraction * size.width, burst.yFraction * size.height)
                        val ringRadius = (18f + progress * 44f).dp.toPx()
                        drawCircle(
                            color = (if (burst.isGolden) goldColor else mintColor).copy(alpha = alpha),
                            radius = ringRadius,
                            center = center,
                            style = Stroke(width = 3.dp.toPx())
                        )
                    }
                }

                if (!isRunning) {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
                        modifier = Modifier.padding(20.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(30.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = if (isFinished) {
                                    "Air Cleared! Score: $score"
                                } else {
                                    "Ready to Distract Your Hands?"
                                },
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (isFinished) {
                                    "You cleared $poppedCount smoke orbs and gave that urge 45 seconds to fade."
                                } else {
                                    "Pop rising orbs before they escape. Golden orbs grant bonus points!"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Button(
                                onClick = { startRound() },
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("start_mini_game_button"),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary
                                )
                            ) {
                                Icon(
                                    imageVector = if (isFinished) Icons.Rounded.Refresh else Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isFinished) "Play Again" else "Start 45s Round",
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HudPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant
    ) {
        Column(
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
