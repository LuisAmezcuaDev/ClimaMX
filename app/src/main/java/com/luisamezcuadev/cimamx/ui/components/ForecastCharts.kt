package com.luisamezcuadev.cimamx.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.luisamezcuadev.cimamx.domain.model.DailyForecast
import com.luisamezcuadev.cimamx.domain.model.HourlyPoint
import com.luisamezcuadev.cimamx.domain.model.WeatherKind
import com.luisamezcuadev.cimamx.domain.model.WeatherSource
import com.luisamezcuadev.cimamx.ui.WeatherText
import com.luisamezcuadev.cimamx.ui.glass.GlassCard
import com.luisamezcuadev.cimamx.ui.home.SourceBadge
import java.time.LocalDate

val OpenMeteoColor = Color(0xFFFFD54F)
val ConaguaColor = Color(0xFF4DD0E1)

data class ChartSeries(
    val values: List<Double?>,
    val color: Color,
    val dashed: Boolean = false,
    val width: Dp = 3.dp,
)

data class DayPair(val date: LocalDate, val openMeteo: DailyForecast?, val conagua: DailyForecast?)

/** Línea suave por columnas; los valores nulos cortan la línea en vez de inventar datos. */
@Composable
fun LineChartCanvas(series: List<ChartSeries>, columnWidth: Dp, height: Dp, modifier: Modifier = Modifier) {
    val count = series.maxOfOrNull { it.values.size } ?: 0
    if (count == 0) return
    val all = series.flatMap { it.values }.filterNotNull()
    val minV = all.minOrNull() ?: 0.0
    val maxV = all.maxOrNull() ?: 1.0
    val range = (maxV - minV).coerceAtLeast(1.0)

    Canvas(modifier.width(columnWidth * count).height(height)) {
        val colW = size.width / count
        val pad = 12.dp.toPx()
        val usable = size.height - 2 * pad
        fun x(i: Int) = colW * (i + 0.5f)
        fun y(v: Double) = pad + ((maxV - v) / range).toFloat() * usable

        series.forEach { s ->
            val path = Path()
            var prev: Offset? = null
            s.values.forEachIndexed { i, v ->
                if (v == null) {
                    prev = null
                    return@forEachIndexed
                }
                val p = Offset(x(i), y(v))
                val before = prev
                if (before == null) {
                    path.moveTo(p.x, p.y)
                } else {
                    val mid = (before.x + p.x) / 2f
                    path.cubicTo(mid, before.y, mid, p.y, p.x, p.y)
                }
                prev = p
            }
            drawPath(
                path,
                s.color,
                style = Stroke(
                    width = s.width.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                    pathEffect = if (s.dashed) PathEffect.dashPathEffect(floatArrayOf(14f, 12f)) else null,
                ),
            )
            s.values.forEachIndexed { i, v ->
                if (v != null) {
                    val c = Offset(x(i), y(v))
                    drawCircle(Color.White, 5.dp.toPx(), c)
                    drawCircle(s.color, 3.dp.toPx(), c)
                }
            }
        }
    }
}

@Composable
fun HourlyChartCard(points: List<HourlyPoint>, modifier: Modifier = Modifier) {
    val colW = 64.dp
    GlassCard(modifier.fillMaxWidth()) {
        Column(Modifier.padding(vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.padding(horizontal = 16.dp)) { SourceBadge(WeatherSource.OPEN_METEO, "Próximas 24 horas") }
            Column(Modifier.horizontalScroll(rememberScrollState())) {
                Row {
                    points.forEach { p ->
                        Column(
                            Modifier.width(colW),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(WeatherText.hour(p.time), style = MaterialTheme.typography.labelMedium)
                            WeatherIcon(WeatherKind.fromWmo(p.weatherCode), p.isDay, Modifier.size(34.dp))
                            Text(WeatherText.temp(p.temperatureC), fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
                LineChartCanvas(listOf(ChartSeries(points.map { it.temperatureC }, OpenMeteoColor)), colW, 72.dp)
                Row {
                    points.forEach { p ->
                        Text(
                            "💧 ${WeatherText.percent(p.precipitationProbability)}",
                            Modifier.width(colW),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                }
            }
            Text(
                "CONAGUA por hora: próximamente.",
                Modifier.padding(horizontal = 16.dp),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
fun DailyChartCard(days: List<DayPair>, modifier: Modifier = Modifier) {
    GlassCard(modifier.fillMaxWidth()) {
        Column(Modifier.padding(vertical = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                LegendDot(OpenMeteoColor, "Open-Meteo")
                LegendDot(ConaguaColor, "CONAGUA (punteada)")
            }
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val colW = maxOf(96.dp, maxWidth / days.size.coerceAtLeast(1))
                Column(Modifier.horizontalScroll(rememberScrollState())) {
                    Row {
                        days.forEach { d ->
                            val kind = d.openMeteo?.weatherCode?.let { WeatherKind.fromWmo(it) }
                                ?: WeatherKind.fromText(d.conagua?.description)
                            Column(
                                Modifier.width(colW),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(WeatherText.day(d.date), fontWeight = FontWeight.SemiBold)
                                WeatherIcon(kind, true, Modifier.size(40.dp))
                            }
                        }
                    }
                    LineChartCanvas(
                        listOf(
                            ChartSeries(days.map { it.openMeteo?.tempMaxC }, OpenMeteoColor),
                            ChartSeries(days.map { it.openMeteo?.tempMinC }, OpenMeteoColor.copy(alpha = 0.6f)),
                            ChartSeries(days.map { it.conagua?.tempMaxC }, ConaguaColor, dashed = true),
                            ChartSeries(days.map { it.conagua?.tempMinC }, ConaguaColor.copy(alpha = 0.6f), dashed = true),
                        ),
                        colW,
                        120.dp,
                    )
                    Row {
                        days.forEach { d ->
                            Column(
                                Modifier.width(colW),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(maxMin(d.openMeteo), color = OpenMeteoColor, fontWeight = FontWeight.SemiBold)
                                Text(maxMin(d.conagua), color = ConaguaColor, fontWeight = FontWeight.SemiBold)
                                Text(
                                    buildAnnotatedString {
                                        withStyle(SpanStyle(color = OpenMeteoColor)) { append("💧${rain(d.openMeteo)}") }
                                        append("  ")
                                        withStyle(SpanStyle(color = ConaguaColor)) { append("💧${rain(d.conagua)}") }
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                )
                            }
                        }
                    }
                }
            }
            if (days.size > 3) {
                Text(
                    "CONAGUA pronostica 3 días; del cuarto en adelante solo hay datos de Open-Meteo.",
                    Modifier.padding(horizontal = 16.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

private fun maxMin(d: DailyForecast?) =
    if (d == null) "—" else "${WeatherText.temp(d.tempMaxC)}/${WeatherText.temp(d.tempMinC)}"

private fun rain(d: DailyForecast?) = d?.precipitationProbability?.let { "$it%" } ?: "—"

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(color))
        Text(label, style = MaterialTheme.typography.labelMedium)
    }
}