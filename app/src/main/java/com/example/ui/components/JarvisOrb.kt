package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

enum class OrbActivityState {
    IDLE,
    LISTENING,
    THINKING,
    SPEAKING,
}

@Composable
fun JarvisOrb(
    accentColor: Color,
    activity: OrbActivityState,
    rmsLevel: Float,
    modifier: Modifier = Modifier,
    size: Dp = 152.dp,
) {
    val animatedColor by animateColorAsState(
        targetValue = accentColor,
        animationSpec = tween(durationMillis = 450),
        label = "orb_color",
    )

    val transition = rememberInfiniteTransition(label = "orb_motion")
    val slowSpin by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (activity) {
                    OrbActivityState.THINKING -> 2600
                    OrbActivityState.SPEAKING -> 4800
                    OrbActivityState.LISTENING -> 5600
                    OrbActivityState.IDLE -> 11000
                },
                easing = LinearEasing,
            ),
        ),
        label = "slow_spin",
    )

    val reverseSpin by transition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9000, easing = LinearEasing),
        ),
        label = "reverse_spin",
    )

    val breathe by transition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (activity == OrbActivityState.SPEAKING) 520 else 2100,
                easing = FastOutSlowInEasing,
            ),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "breathe",
    )

    val energyTarget = when (activity) {
        OrbActivityState.LISTENING -> 0.35f + rmsLevel.coerceIn(0f, 1f) * 0.65f
        OrbActivityState.SPEAKING -> 0.55f
        OrbActivityState.THINKING -> 0.45f
        OrbActivityState.IDLE -> 0.1f
    }
    val energy by animateFloatAsState(
        targetValue = energyTarget,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 260f),
        label = "orb_energy",
    )

    Box(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "Jarvis assistant core indicator" },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height
            val center = Offset(w / 2f, h / 2f)
            val baseRadius = (minOf(w, h) / 2f) * 0.78f

            // Ambient outer halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        animatedColor.copy(alpha = 0.28f + energy * 0.22f),
                        animatedColor.copy(alpha = 0.08f),
                        Color.Transparent,
                    ),
                    center = center,
                    radius = baseRadius * (1.28f + energy * 0.14f),
                ),
                radius = baseRadius * (1.28f + energy * 0.14f),
                center = center,
            )

            // Outer rotating orbital arcs
            rotate(degrees = slowSpin, pivot = center) {
                val rOuter = baseRadius * (1.0f + energy * 0.05f)
                val stroke = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
                drawArc(
                    color = animatedColor.copy(alpha = 0.75f),
                    startAngle = 10f,
                    sweepAngle = 105f,
                    useCenter = false,
                    topLeft = Offset(center.x - rOuter, center.y - rOuter),
                    size = Size(rOuter * 2f, rOuter * 2f),
                    style = stroke,
                )
                drawArc(
                    color = animatedColor.copy(alpha = 0.45f),
                    startAngle = 185f,
                    sweepAngle = 120f,
                    useCenter = false,
                    topLeft = Offset(center.x - rOuter, center.y - rOuter),
                    size = Size(rOuter * 2f, rOuter * 2f),
                    style = stroke,
                )
            }

            // Counter-rotating dashed inner arc
            rotate(degrees = reverseSpin, pivot = center) {
                val rInner = baseRadius * 0.80f
                val stroke = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round)
                for (i in 0 until 3) {
                    drawArc(
                        color = Color.White.copy(alpha = 0.38f + energy * 0.25f),
                        startAngle = i * 120f + 15f,
                        sweepAngle = 52f,
                        useCenter = false,
                        topLeft = Offset(center.x - rInner, center.y - rInner),
                        size = Size(rInner * 2f, rInner * 2f),
                        style = stroke,
                    )
                }
            }

            // Breathing inner core sphere
            val coreRadius = baseRadius * 0.50f * breathe * (1f + energy * 0.14f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.92f),
                        animatedColor.copy(alpha = 0.90f),
                        animatedColor.copy(alpha = 0.22f),
                    ),
                    center = Offset(center.x - coreRadius * 0.18f, center.y - coreRadius * 0.18f),
                    radius = coreRadius * 1.15f,
                ),
                radius = coreRadius,
                center = center,
            )

            // Crisp ring border around core
            drawCircle(
                color = Color.White.copy(alpha = 0.45f),
                radius = coreRadius * 1.04f,
                center = center,
                style = Stroke(width = 1.2.dp.toPx()),
            )
        }
    }
}

@Composable
fun VoiceWaveformBars(
    accentColor: Color,
    isActive: Boolean,
    rmsLevel: Float,
    modifier: Modifier = Modifier,
    barCount: Int = 24,
) {
    val transition = rememberInfiniteTransition(label = "wave_motion")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
        ),
        label = "wave_phase",
    )

    val amp by animateFloatAsState(
        targetValue = if (isActive) maxOf(0.28f, rmsLevel) else 0.08f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 280f),
        label = "wave_amp",
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(28.dp)
            .semantics { contentDescription = "Audio waveform visualizer" },
    ) {
        val totalWidth = size.width
        val totalHeight = size.height
        val slotWidth = totalWidth / barCount
        val barWidth = (slotWidth * 0.48f).coerceAtMost(5.dp.toPx())
        val midY = totalHeight / 2f

        for (i in 0 until barCount) {
            val centerFactor = 1f - abs(i - (barCount - 1) / 2f) / (barCount / 2f)
            val ripple = 0.55f + 0.45f * sin(phase + i * 0.62f)
            val barFraction = (0.16f + amp * centerFactor * ripple).coerceIn(0.14f, 0.96f)
            val h = totalHeight * barFraction
            val x = i * slotWidth + (slotWidth - barWidth) / 2f

            drawRoundRect(
                color = accentColor.copy(alpha = if (isActive) 0.45f + centerFactor * 0.55f else 0.25f),
                topLeft = Offset(x, midY - h / 2f),
                size = Size(barWidth, h),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f),
            )
        }
    }
}
