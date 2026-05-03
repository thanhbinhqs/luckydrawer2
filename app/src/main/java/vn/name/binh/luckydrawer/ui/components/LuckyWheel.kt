package vn.name.binh.luckydrawer.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.dp
import vn.name.binh.luckydrawer.model.Player
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun LuckyWheel(
    players: List<Player>,
    rotationAngle: Float,
    modifier: Modifier = Modifier
) {
    val segmentAngle = 360f / players.size.coerceAtLeast(1)
    val currentSegment = remember(rotationAngle) {
        ((rotationAngle % 360f) / segmentAngle).toInt()
    }

    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current

    LaunchedEffect(currentSegment) {
        if (players.isNotEmpty()) {
            haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
        }
    }

    Box(modifier = modifier.aspectRatio(1f)) {
        Canvas(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            val center = Offset(size.width / 2, size.height / 2)
            val radius = size.width / 2
            val sweepAngle = 360f / players.size.coerceAtLeast(1)

            players.forEachIndexed { index, player ->
                val startAngle = index * sweepAngle + rotationAngle
                
                drawArc(
                    color = player.color.takeIf { it != Color.Unspecified } ?: getSegmentColor(index, players.size),
                    startAngle = startAngle,
                    sweepAngle = sweepAngle,
                    useCenter = true,
                    size = Size(size.width, size.height),
                    topLeft = Offset.Zero
                )

                // Text
                val angleRad = (startAngle + sweepAngle / 2) * (PI / 180f).toFloat()
                val textRadius = radius * 0.7f
                val x = center.x + textRadius * cos(angleRad)
                val y = center.y + textRadius * sin(angleRad)

                drawContext.canvas.nativeCanvas.apply {
                    save()
                    rotate(startAngle + sweepAngle / 2, x, y)
                    val paint = android.graphics.Paint().apply {
                        color = android.graphics.Color.WHITE
                        textSize = size.width / 22f
                        textAlign = android.graphics.Paint.Align.CENTER
                        isFakeBoldText = true
                    }
                    drawText(player.name, x, y, paint)
                    restore()
                }
            }

            // Simple Border
            drawCircle(
                color = Color.Black.copy(alpha = 0.05f),
                radius = radius,
                center = center,
                style = Stroke(width = 2.dp.toPx())
            )
        }
    }
}

private fun getSegmentColor(index: Int, total: Int): Color {
    val colors = listOf(
        Color(0xFFFF8A80), // Red
        Color(0xFF82B1FF), // Blue
        Color(0xFFFFD180), // Orange
        Color(0xFFB9F6CA), // Green
        Color(0xFFEA80FC), // Purple
        Color(0xFFFFFF8D), // Yellow
        Color(0xFF84FFFF), // Cyan
        Color(0xFFFF80AB), // Pink
        Color(0xFFB388FF), // Deep Purple
        Color(0xFFA7FFEB)  // Teal
    )
    
    var colorIndex = index % colors.size
    
    // Nếu là ô cuối cùng và bị trùng màu với ô đầu tiên (ô 0)
    if (index == total - 1 && total > 1 && colorIndex == 0) {
        colorIndex = 1 % colors.size
    }
    
    return colors[colorIndex]
}
