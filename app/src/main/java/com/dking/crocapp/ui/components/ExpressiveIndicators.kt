package com.dking.crocapp.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Material 3 Expressive-inspired wavy linear progress indicator.
 * Renders an animated sinusoidal active wave followed by a clean flat track.
 * Pass `progress = null` for an indeterminate scanning wave.
 */
@Composable
fun WavyLinearProgressIndicator(
    progress: Float?,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    strokeWidth: Dp = 4.dp,
    amplitude: Dp = 3.dp,
    wavelength: Dp = 26.dp
) {
    val infiniteTransition = rememberInfiniteTransition(label = "wavyLinear")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wavePhase"
    )
    val sweepFraction by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "indeterminateSweep"
    )

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(amplitude * 2 + strokeWidth + 2.dp)
    ) {
        val strokePx = strokeWidth.toPx()
        val ampPx = amplitude.toPx()
        val waveLenPx = wavelength.toPx().coerceAtLeast(12f)
        val centerY = size.height / 2f
        val padX = strokePx / 2f
        val usableWidth = (size.width - strokePx).coerceAtLeast(1f)

        val startX: Float
        val endX: Float
        if (progress == null) {
            val segWidth = usableWidth * 0.42f
            val travel = usableWidth + segWidth
            val head = padX - segWidth + travel * sweepFraction
            startX = head.coerceIn(padX, padX + usableWidth)
            endX = (head + segWidth).coerceIn(padX, padX + usableWidth)
        } else {
            val clamped = progress.coerceIn(0f, 1f)
            startX = padX
            endX = padX + usableWidth * clamped
        }

        // Track behind/ahead of the active wave
        if (progress == null) {
            drawLine(
                color = trackColor,
                start = Offset(padX, centerY),
                end = Offset(padX + usableWidth, centerY),
                strokeWidth = strokePx,
                cap = StrokeCap.Round
            )
        } else if (endX < padX + usableWidth) {
            val trackStart = if (endX > padX) (endX + strokePx * 1.4f).coerceAtMost(padX + usableWidth) else padX
            drawLine(
                color = trackColor,
                start = Offset(trackStart, centerY),
                end = Offset(padX + usableWidth, centerY),
                strokeWidth = strokePx,
                cap = StrokeCap.Round
            )
        }

        // Active sinusoidal wave
        val activeLen = endX - startX
        if (activeLen > 2f) {
            val path = Path()
            val step = 3f
            var x = startX
            var first = true
            while (x <= endX) {
                val theta = ((x - padX) / waveLenPx) * (2f * PI.toFloat()) - phase
                // Smoothly taper amplitude right at the end caps so StrokeCap.Round sits clean
                val edgeTaper = ((x - startX) / 10f).coerceIn(0f, 1f) *
                    ((endX - x) / 10f).coerceIn(0f, 1f)
                val y = centerY + sin(theta) * ampPx * edgeTaper
                if (first) {
                    path.moveTo(x, y)
                    first = false
                } else {
                    path.lineTo(x, y)
                }
                x += step
            }
            if (x - step < endX) {
                path.lineTo(endX, centerY)
            }
            drawPath(
                path = path,
                color = color,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )
        }
    }
}

/**
 * Expressive circular progress gauge with a gentle wavy active arc and clean center slot
 * for tabular percentage readouts.
 */
@Composable
fun ExpressiveCircularProgressGauge(
    progress: Float,
    modifier: Modifier = Modifier,
    size: Dp = 168.dp,
    color: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    strokeWidth: Dp = 8.dp,
    waveAmplitude: Dp = 3.dp,
    waveCount: Int = 12,
    centerContent: @Composable () -> Unit = {}
) {
    val infiniteTransition = rememberInfiniteTransition(label = "wavyCircle")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "circleWavePhase"
    )

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            val ampPx = waveAmplitude.toPx()
            val radius = (this.size.minDimension / 2f) - strokePx / 2f - ampPx
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val clamped = progress.coerceIn(0f, 1f)
            val sweepDeg = 360f * clamped

            // Remaining track arc
            if (sweepDeg < 359f) {
                val trackStartDeg = -90f + sweepDeg + if (sweepDeg > 4f) 6f else 0f
                val trackSweepDeg = (360f - sweepDeg - if (sweepDeg > 4f) 12f else 0f).coerceAtLeast(0f)
                if (trackSweepDeg > 1f) {
                    drawArc(
                        color = trackColor,
                        startAngle = trackStartDeg,
                        sweepAngle = trackSweepDeg,
                        useCenter = false,
                        topLeft = Offset(center.x - radius, center.y - radius),
                        size = Size(radius * 2f, radius * 2f),
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                }
            }

            // Active wavy progress arc
            if (sweepDeg > 1f) {
                val path = Path()
                val steps = (sweepDeg * 1.5f).toInt().coerceAtLeast(16)
                for (i in 0..steps) {
                    val frac = i / steps.toFloat()
                    val deg = -90f + sweepDeg * frac
                    val rad = Math.toRadians(deg.toDouble())
                    val edgeTaper = if (sweepDeg < 355f) {
                        (frac * 8f).coerceIn(0f, 1f) * ((1f - frac) * 8f).coerceIn(0f, 1f)
                    } else 1f
                    val r = radius + sin(rad * waveCount + phase).toFloat() * ampPx * edgeTaper
                    val px = center.x + r * cos(rad).toFloat()
                    val py = center.y + r * sin(rad).toFloat()
                    if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                drawPath(
                    path = path,
                    color = color,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round)
                )
            }
        }
        centerContent()
    }
}

/**
 * Celebratory one-shot completion check badge: springs into view, draws the checkmark stroke
 * smoothly, and emits an unclipped radial ring & spark burst.
 */
@Composable
fun CompletedCheckBadge(
    accentColor: Color,
    accentContainer: Color,
    modifier: Modifier = Modifier,
    badgeSize: Dp = 50.dp
) {
    val popScale = remember { Animatable(0.35f) }
    val checkProgress = remember { Animatable(0f) }
    val burstProgress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        delay(80)
        launch {
            popScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = 380f
                )
            )
        }
        launch {
            delay(90)
            checkProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing)
            )
        }
        launch {
            burstProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 700, easing = FastOutSlowInEasing)
            )
        }
    }

    Box(
        modifier = modifier.size(badgeSize),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val burst = burstProgress.value
            if (burst in 0.01f..0.99f) {
                val baseR = size.minDimension / 2f
                drawCircle(
                    color = accentColor.copy(alpha = (1f - burst) * 0.55f),
                    radius = baseR * (1f + 0.72f * burst),
                    style = Stroke(width = 2.4.dp.toPx())
                )
                val rayCount = 8
                val innerR = baseR * (1.08f + 0.48f * burst)
                val rayLen = 6.dp.toPx() * (1f - burst)
                for (i in 0 until rayCount) {
                    val rad = (i * (360f / rayCount) - 90f) * PI.toFloat() / 180f
                    val cosA = cos(rad)
                    val sinA = sin(rad)
                    drawLine(
                        color = accentColor.copy(alpha = (1f - burst) * 0.75f),
                        start = Offset(center.x + innerR * cosA, center.y + innerR * sinA),
                        end = Offset(center.x + (innerR + rayLen) * cosA, center.y + (innerR + rayLen) * sinA),
                        strokeWidth = 2.4.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
            }
        }
        Canvas(
            modifier = Modifier
                .size(badgeSize)
                .graphicsLayer {
                    scaleX = popScale.value
                    scaleY = popScale.value
                }
        ) {
            val radius = size.minDimension / 2f
            drawCircle(color = accentContainer, radius = radius)
            drawCircle(
                color = accentColor.copy(alpha = 0.28f),
                radius = radius - 1.dp.toPx(),
                style = Stroke(width = 1.5.dp.toPx())
            )
            val check = checkProgress.value
            if (check > 0f) {
                val w = size.width
                val h = size.height
                val fullPath = Path().apply {
                    moveTo(w * 0.30f, h * 0.52f)
                    lineTo(w * 0.44f, h * 0.66f)
                    lineTo(w * 0.72f, h * 0.36f)
                }
                val partialPath = Path()
                val measure = PathMeasure().apply { setPath(fullPath, false) }
                measure.getSegment(0f, measure.length * check.coerceIn(0f, 1f), partialPath, true)
                drawPath(
                    path = partialPath,
                    color = accentColor,
                    style = Stroke(
                        width = 3.2.dp.toPx(),
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round
                    )
                )
            }
        }
    }
}
