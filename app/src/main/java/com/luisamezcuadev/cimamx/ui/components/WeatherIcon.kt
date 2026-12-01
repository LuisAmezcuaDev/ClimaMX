package com.luisamezcuadev.cimamx.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import com.luisamezcuadev.cimamx.domain.model.WeatherKind
import kotlin.math.cos
import kotlin.math.sin

private val RainColor = Color(0xFF4FC3F7)

/** Icono dibujado: cambia a luna y a nubes más oscuras cuando [isDay] es falso. */
@Composable
fun WeatherIcon(kind: WeatherKind, isDay: Boolean, modifier: Modifier = Modifier.size(48.dp)) {
    Canvas(modifier) {
        val s = size.minDimension
        val light = if (isDay) Color(0xFFF2F6FA) else Color(0xFFB4BED0)
        val dark = if (isDay) Color(0xFFB5C0CF) else Color(0xFF7E889C)
        when (kind) {
            WeatherKind.CLEAR, WeatherKind.UNKNOWN ->
                celestial(isDay, Offset(s * 0.5f, s * 0.5f), s * 0.22f)
            WeatherKind.MOSTLY_CLEAR -> {
                celestial(isDay, Offset(s * 0.40f, s * 0.40f), s * 0.20f)
                cloud(s * 0.30f, s * 0.46f, s * 0.60f, light)
            }
            WeatherKind.PARTLY_CLOUDY -> {
                celestial(isDay, Offset(s * 0.36f, s * 0.36f), s * 0.18f)
                cloud(s * 0.18f, s * 0.38f, s * 0.74f, light)
            }
            WeatherKind.CLOUDY -> {
                cloud(s * 0.22f, s * 0.14f, s * 0.54f, dark)
                cloud(s * 0.08f, s * 0.30f, s * 0.84f, light)
            }
            WeatherKind.FOG -> {
                cloud(s * 0.10f, s * 0.12f, s * 0.80f, light)
                repeat(3) { i ->
                    val y = s * (0.72f + i * 0.10f)
                    val inset = if (i % 2 == 0) 0.20f else 0.12f
                    drawLine(
                        Color(0xFFCFD8DC), Offset(s * inset, y), Offset(s * (1f - inset), y),
                        strokeWidth = s * 0.06f, cap = StrokeCap.Round,
                    )
                }
            }
            WeatherKind.DRIZZLE, WeatherKind.RAIN -> {
                celestial(isDay, Offset(s * 0.34f, s * 0.30f), s * 0.16f)
                cloud(s * 0.14f, s * 0.24f, s * 0.76f, dark)
                drops(s * 0.32f, s * 0.78f, s * 0.15f, 3, s * 0.16f)
            }
            WeatherKind.HEAVY_RAIN -> {
                cloud(s * 0.10f, s * 0.10f, s * 0.80f, dark)
                drops(s * 0.26f, s * 0.68f, s * 0.22f, 4, s * 0.16f)
            }
            WeatherKind.SNOW -> {
                cloud(s * 0.10f, s * 0.10f, s * 0.80f, dark)
                repeat(3) { i -> drawCircle(Color.White, s * 0.045f, Offset(s * (0.32f + i * 0.18f), s * 0.74f)) }
                repeat(3) { i -> drawCircle(Color.White, s * 0.045f, Offset(s * (0.41f + i * 0.18f), s * 0.88f)) }
            }
            WeatherKind.THUNDER -> {
                cloud(s * 0.10f, s * 0.08f, s * 0.80f, dark)
                bolt(s * 0.38f, s * 0.52f, s * 0.30f, s * 0.44f)
            }
        }
    }
}

private fun DrawScope.celestial(isDay: Boolean, c: Offset, r: Float) = if (isDay) sun(c, r) else moon(c, r)

private fun DrawScope.sun(c: Offset, r: Float) {
    for (i in 0 until 8) {
        val a = Math.toRadians(i * 45.0)
        val dx = cos(a).toFloat()
        val dy = sin(a).toFloat()
        drawLine(
            Color(0xFFFFB300),
            Offset(c.x + dx * r * 1.35f, c.y + dy * r * 1.35f),
            Offset(c.x + dx * r * 1.75f, c.y + dy * r * 1.75f),
            strokeWidth = r * 0.28f, cap = StrokeCap.Round,
        )
    }
    drawCircle(
        Brush.linearGradient(
            listOf(Color(0xFFFFE082), Color(0xFFFFA000)),
            start = Offset(c.x - r, c.y - r), end = Offset(c.x + r, c.y + r),
        ),
        radius = r, center = c,
    )
}

private fun DrawScope.moon(c: Offset, r: Float) {
    val full = Path().apply { addOval(Rect(center = c, radius = r)) }
    val cut = Path().apply { addOval(Rect(center = Offset(c.x + r * 0.55f, c.y - r * 0.35f), radius = r * 0.85f)) }
    val crescent = Path.combine(PathOperation.Difference, full, cut)
    drawPath(
        crescent,
        Brush.linearGradient(
            listOf(Color(0xFFFFFDE7), Color(0xFFB0BEC5)),
            start = Offset(c.x - r, c.y - r), end = Offset(c.x + r, c.y + r),
        ),
    )
}

private fun DrawScope.cloud(x: Float, y: Float, w: Float, color: Color) {
    val h = w * 0.62f
    drawRoundRect(color, Offset(x, y + h * 0.42f), Size(w, h * 0.58f), CornerRadius(h * 0.29f))
    drawCircle(color, h * 0.30f, Offset(x + w * 0.30f, y + h * 0.46f))
    drawCircle(color, h * 0.40f, Offset(x + w * 0.58f, y + h * 0.38f))
}

private fun DrawScope.drops(x: Float, y: Float, len: Float, count: Int, gap: Float) {
    repeat(count) { i ->
        val sx = x + i * gap
        drawLine(RainColor, Offset(sx, y), Offset(sx - len * 0.35f, y + len), strokeWidth = len * 0.28f, cap = StrokeCap.Round)
    }
}

private fun DrawScope.bolt(x: Float, y: Float, w: Float, h: Float) {
    val p = Path().apply {
        moveTo(x + w * 0.60f, y)
        lineTo(x + w * 0.10f, y + h * 0.56f)
        lineTo(x + w * 0.45f, y + h * 0.56f)
        lineTo(x + w * 0.30f, y + h)
        lineTo(x + w * 0.90f, y + h * 0.38f)
        lineTo(x + w * 0.55f, y + h * 0.38f)
        close()
    }
    drawPath(p, Color(0xFFFFD54F))
}