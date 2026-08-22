package com.kunalv.regenos.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.kunalv.regenos.ui.theme.LocalRegenColors
import com.kunalv.regenos.ui.theme.LocalRegenTypography
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

private const val DRAW_MILLIS = 1150
private const val HOLD_MILLIS = 280L

/** Six 45° checkpoint arcs with 15° gaps — the logo mark, animated. */
private const val ARC_SWEEP = 45f
private const val ARC_PITCH = 60f
private const val ARC_LEAD_GAP = 7.5f

/**
 * Opening splash: the marker dot travels one full day-loop, laying down the
 * six checkpoint arcs as it goes, then settles at the top (noon — the start
 * of the logical day) and pulses.
 */
@Composable
fun SplashScreen(onFinished: () -> Unit) {
    val colors = LocalRegenColors.current
    val typography = LocalRegenTypography.current

    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        progress.animateTo(1f, animationSpec = tween(DRAW_MILLIS, easing = FastOutSlowInEasing))
        delay(HOLD_MILLIS)
        onFinished()
    }

    val pulse by rememberInfiniteTransition(label = "splashPulse").animateFloat(
        initialValue = 1.0f,
        targetValue = 1.3f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.size(208.dp)) {
                val p = progress.value
                val radius = 86.dp.toPx()
                val center = Offset(size.width / 2, size.height / 2)
                val topLeft = Offset(center.x - radius, center.y - radius)
                val arcSize = Size(radius * 2, radius * 2)

                // Faint full track fades in first.
                drawCircle(
                    color = colors.ringTrack.copy(
                        alpha = colors.ringTrack.alpha * (p / 0.15f).coerceAtMost(1f)
                    ),
                    radius = radius,
                    center = center,
                    style = Stroke(width = 1.5.dp.toPx())
                )

                // Amber arcs reveal in sequence behind the travelling marker.
                val travelled = p * 360f
                for (i in 0 until 6) {
                    val relStart = ARC_LEAD_GAP + i * ARC_PITCH
                    val visible = (travelled - relStart).coerceIn(0f, ARC_SWEEP)
                    if (visible <= 0f) continue
                    drawArc(
                        color = colors.accent,
                        startAngle = -90f + relStart,
                        sweepAngle = visible,
                        useCenter = false,
                        style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round),
                        topLeft = topLeft,
                        size = arcSize
                    )
                }

                // The marker rides the leading edge, ending back at the top.
                val markerRad = Math.toRadians((-90f + travelled).toDouble())
                val marker = Offset(
                    center.x + radius * cos(markerRad).toFloat(),
                    center.y + radius * sin(markerRad).toFloat()
                )
                drawCircle(
                    color = colors.accent.copy(alpha = 0.28f),
                    radius = 12.dp.toPx() * pulse,
                    center = marker
                )
                drawCircle(color = colors.ringMarkerCore, radius = 5.dp.toPx(), center = marker)
                drawCircle(
                    color = colors.accent,
                    radius = 5.dp.toPx(),
                    center = marker,
                    style = Stroke(width = 3.dp.toPx())
                )
            }
        }

        Spacer(modifier = Modifier.height(26.dp))

        Text(
            text = buildAnnotatedString {
                withStyle(SpanStyle(color = colors.ink)) { append("regen") }
                withStyle(SpanStyle(color = colors.accent)) { append("/os") }
            },
            style = typography.displayLarge,
            // Read progress in the draw phase so the fade doesn't recompose every frame.
            modifier = Modifier.graphicsLayer {
                alpha = ((progress.value - 0.55f) / 0.45f).coerceIn(0f, 1f)
            }
        )
    }
}
