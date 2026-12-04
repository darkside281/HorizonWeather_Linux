package com.horizon.weather.ui.weather

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke

@Composable
fun HorizonWeatherLogo(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val sx = w / 108f
        val sy = h / 108f

        // Twilight indigo-slate-teal backdrop
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF1E1B4B), Color(0xFF0F172A), Color(0xFF042F2E)),
                start = Offset.Zero,
                end = Offset(w, h),
            ),
            cornerRadius = CornerRadius(24f * sx, 24f * sy),
        )

        // Cyan radial glow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x4038BDF8), Color(0x1A2DD4BF), Color.Transparent),
                center = Offset(54f * sx, 48f * sy),
                radius = 44f * sx,
            ),
            radius = 44f * sx,
            center = Offset(54f * sx, 48f * sy),
        )

        // Sun outer glow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0x99FDE047), Color(0x40F59E0B), Color.Transparent),
                center = Offset(74f * sx, 31f * sy),
                radius = 16f * sx,
            ),
            radius = 16f * sx,
            center = Offset(74f * sx, 31f * sy),
        )

        // Sun core
        drawCircle(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFFFEF08A), Color(0xFFF59E0B)),
                start = Offset(68f * sx, 24f * sy),
                end = Offset(80f * sx, 38f * sy),
            ),
            radius = 7.5f * sx,
            center = Offset(74f * sx, 31f * sy),
        )

        // Echo aurora ribbon
        val echoPath = Path().apply {
            moveTo(18f * sx, 72f * sy)
            quadraticTo(42f * sx, 38f * sy, 62f * sx, 56f * sy)
            quadraticTo(77f * sx, 68f * sy, 92f * sx, 46f * sy)
        }
        drawPath(
            path = echoPath,
            brush = Brush.linearGradient(
                colors = listOf(Color(0x7A2DD4BF), Color(0x7A38BDF8), Color(0x7AA855F7)),
                start = Offset(18f * sx, 72f * sy),
                end = Offset(92f * sx, 46f * sy),
            ),
            style = Stroke(width = 3.2f * sx, cap = StrokeCap.Round),
        )

        // Primary aurora ribbon
        val primaryPath = Path().apply {
            moveTo(14f * sx, 66f * sy)
            quadraticTo(38f * sx, 24f * sy, 58f * sx, 46f * sy)
            quadraticTo(76f * sx, 62f * sy, 94f * sx, 35f * sy)
        }
        drawPath(
            path = primaryPath,
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF2DD4BF), Color(0xFF38BDF8), Color(0xFFE879F9)),
                start = Offset(14f * sx, 66f * sy),
                end = Offset(94f * sx, 35f * sy),
            ),
            style = Stroke(width = 6.2f * sx, cap = StrokeCap.Round),
        )

        // Horizon silhouette hills
        val hillPath = Path().apply {
            moveTo(0f, 84f * sy)
            quadraticTo(28f * sx, 68f * sy, 54f * sx, 78f * sy)
            quadraticTo(82f * sx, 88f * sy, 108f * sx, 72f * sy)
            lineTo(108f * sx, 108f * sy)
            lineTo(0f, 108f * sy)
            close()
        }
        drawPath(
            path = hillPath,
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xCC0D2340), Color(0xFF071324)),
                startY = 68f * sy,
                endY = 108f * sy,
            ),
        )
    }
}
