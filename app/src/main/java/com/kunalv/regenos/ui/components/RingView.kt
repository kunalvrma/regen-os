package com.kunalv.regenos.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.kunalv.regenos.engine.RegenEngine
import com.kunalv.regenos.engine.SegmentType
import com.kunalv.regenos.ui.theme.LocalRegenTypography
import com.kunalv.regenos.ui.theme.RegenAccent
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun RingView(
    shiftedMinutes: Int,
    modifier: Modifier = Modifier
) {
    val textMeasurer = rememberTextMeasurer()
    val typography = LocalRegenTypography.current
    val labels = listOf(
        0 to "12p",
        300 to "5p",
        630 to "10:30p",
        960 to "4a"
    )

    val infiniteTransition = rememberInfiniteTransition()
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.3f,
        animationSpec = infiniteRepeatable(
            animation = tween(2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    Canvas(modifier = modifier.size(228.dp)) {
        val radius = 94.dp.toPx()
        val center = Offset(size.width / 2, size.height / 2)
        
        drawCircle(
            color = Color(0x1417181C),
            radius = radius,
            center = center,
            style = Stroke(width = 1.5.dp.toPx())
        )
        
        fun angleForMinuteFromNoon(min: Int): Float = (min / 1440f) * 360f

        RegenEngine.SEGMENTS.forEach { seg ->
            val startAngle = angleForMinuteFromNoon(seg.start - 720) - 90f
            val sweepAngle = angleForMinuteFromNoon(seg.end - seg.start)
            
            when (seg.type) {
                SegmentType.CHECKPOINT -> {
                    drawArc(
                        color = RegenAccent,
                        startAngle = startAngle,
                        sweepAngle = sweepAngle,
                        useCenter = false,
                        style = Stroke(width = 7.dp.toPx(), cap = StrokeCap.Round),
                        topLeft = Offset(center.x - radius, center.y - radius),
                        size = Size(radius * 2, radius * 2)
                    )
                }
                SegmentType.OPEN -> {
                    drawArc(
                        color = Color(0x2417181C),
                        startAngle = startAngle,
                        sweepAngle = sweepAngle,
                        useCenter = false,
                        style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round),
                        topLeft = Offset(center.x - radius, center.y - radius),
                        size = Size(radius * 2, radius * 2)
                    )
                }
                SegmentType.SLEEP -> {
                    drawArc(
                        color = Color(0x2E17181C),
                        startAngle = startAngle,
                        sweepAngle = sweepAngle,
                        useCenter = false,
                        style = Stroke(
                            width = 7.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(0.5f.dp.toPx(), 9.dp.toPx()), 0f)
                        ),
                        topLeft = Offset(center.x - radius, center.y - radius),
                        size = Size(radius * 2, radius * 2)
                    )
                }
            }
        }
        
        val labelStyle = typography.mono9.copy(color = Color(0xFFA2A3AC))
        labels.forEach { (min, text) ->
            val angleDeg = angleForMinuteFromNoon(min) - 90f
            val angleRad = Math.toRadians(angleDeg.toDouble())
            val labelRadius = radius + 18.dp.toPx()
            val x = center.x + labelRadius * cos(angleRad).toFloat()
            val y = center.y + labelRadius * sin(angleRad).toFloat()
            val textLayout = textMeasurer.measure(text, labelStyle)
            drawText(
                textLayoutResult = textLayout,
                color = Color(0xFFA2A3AC),
                topLeft = Offset(x - textLayout.size.width / 2, y - textLayout.size.height / 2)
            )
        }
        
        val markerAngleDeg = angleForMinuteFromNoon(shiftedMinutes - 720) - 90f
        val markerAngleRad = Math.toRadians(markerAngleDeg.toDouble())
        val markerX = center.x + radius * cos(markerAngleRad).toFloat()
        val markerY = center.y + radius * sin(markerAngleRad).toFloat()
        
        drawCircle(
            color = RegenAccent.copy(alpha = 0.28f),
            radius = 12.dp.toPx() * pulseScale,
            center = Offset(markerX, markerY)
        )
        drawCircle(
            color = Color.White,
            radius = 5.dp.toPx(),
            center = Offset(markerX, markerY)
        )
        drawCircle(
            color = RegenAccent,
            radius = 5.dp.toPx(),
            center = Offset(markerX, markerY),
            style = Stroke(width = 3.dp.toPx())
        )
    }
}
