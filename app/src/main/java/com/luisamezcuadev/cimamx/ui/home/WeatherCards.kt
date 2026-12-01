package com.luisamezcuadev.cimamx.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.luisamezcuadev.cimamx.domain.model.DailyForecast
import com.luisamezcuadev.cimamx.domain.model.Discrepancy
import com.luisamezcuadev.cimamx.domain.model.HourlyPoint
import com.luisamezcuadev.cimamx.domain.model.OpenMeteoWeather
import com.luisamezcuadev.cimamx.domain.model.WeatherSource
import com.luisamezcuadev.cimamx.domain.model.WmoCodes
import com.luisamezcuadev.cimamx.ui.WeatherText
import com.luisamezcuadev.cimamx.ui.emoji
import java.time.Instant
import java.time.LocalDate
import com.luisamezcuadev.cimamx.domain.model.WeatherKind
import com.luisamezcuadev.cimamx.ui.components.WeatherIcon
import com.luisamezcuadev.cimamx.ui.glass.GlassCard
@Composable
fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
}

/** Etiqueta visible de procedencia de cada dato. */
@Composable
fun SourceBadge(source: WeatherSource, detail: String? = null) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(shape = RoundedCornerShape(50), color = MaterialTheme.colorScheme.secondaryContainer) {
            Text(
                source.label,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        }
        if (detail != null) {
            Text(detail, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
fun CurrentCard(weather: OpenMeteoWeather, updatedAt: Instant) {
    val c = weather.current
    GlassCard(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            SourceBadge(WeatherSource.OPEN_METEO, "Ahora · actualizado ${WeatherText.updated(updatedAt)}")
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                WeatherIcon(WeatherKind.fromWmo(c.weatherCode), c.isDay, Modifier.size(72.dp))
                Column {
                    Text(
                        WeatherText.temp(c.temperatureC),
                        style = MaterialTheme.typography.displayMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(WmoCodes.describe(c.weatherCode), style = MaterialTheme.typography.titleMedium)
                }
            }
            HorizontalDivider()
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Metric("Sensación", WeatherText.temp(c.apparentTemperatureC), Modifier.weight(1f))
                Metric("Humedad", WeatherText.percent(c.humidityPercent), Modifier.weight(1f))
                Metric(
                    "Viento",
                    "${WeatherText.kmh(c.windSpeedKmh)} ${WeatherText.cardinal(c.windDirectionDeg)}".trim(),
                    Modifier.weight(1f),
                )
                Metric("Lluvia", WeatherText.mm(c.precipitationMm), Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun Metric(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
    }
}

/**Ya no se esta usando*/
@Composable
fun HourlyRow(points: List<HourlyPoint>) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(points, key = { it.time.toString() }) { p ->
            Card {
                Column(
                    Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(WeatherText.hour(p.time), style = MaterialTheme.typography.labelMedium)
                    Text(WmoCodes.emoji(p.weatherCode), fontSize = 24.sp)
                    Text(WeatherText.temp(p.temperatureC), fontWeight = FontWeight.SemiBold)
                    Text("💧 ${WeatherText.percent(p.precipitationProbability)}", style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

/** Un día con las dos fuentes lado a lado, sin mezclar sus valores. */
/**Ya no se esta usando*/
@Composable
fun DailyCard(date: LocalDate, openMeteo: DailyForecast?, conagua: DailyForecast?) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(WeatherText.day(date), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                DayColumn(WeatherSource.OPEN_METEO, openMeteo, Modifier.weight(1f))
                DayColumn(WeatherSource.CONAGUA, conagua, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun DayColumn(source: WeatherSource, day: DailyForecast?, modifier: Modifier) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        SourceBadge(source)
        if (day == null) {
            Text("Sin datos", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            Text("${day.emoji()} ${day.description.orEmpty()}".trim(), style = MaterialTheme.typography.bodyMedium)
            Text(
                "${WeatherText.temp(day.tempMaxC)} máx · ${WeatherText.temp(day.tempMinC)} mín",
                style = MaterialTheme.typography.titleSmall,
            )
            Text(
                "💧 ${WeatherText.percent(day.precipitationProbability)} · ${WeatherText.mm(day.precipitationMm)}",
                style = MaterialTheme.typography.bodySmall,
            )
            if (day.windSpeedKmh != null) {
                Text("🌬️ ${WeatherText.kmh(day.windSpeedKmh)}", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
fun LoadingCard(text: String) {
    Card(Modifier.fillMaxWidth()) {
        Row(
            Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
            Text(text, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
fun SourceMessageCard(source: WeatherSource, message: String, isError: Boolean = true, onRetry: (() -> Unit)? = null) {
    val colors = if (isError) {
        CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer,
        )
    } else {
        CardDefaults.cardColors()
    }
    Card(Modifier.fillMaxWidth(), colors = colors) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SourceBadge(source)
            Text(message, style = MaterialTheme.typography.bodyMedium)
            if (onRetry != null) Button(onClick = onRetry) { Text("Reintentar") }
        }
    }
}

@Composable
fun DiscrepancyCard(items: List<Discrepancy>) {
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
        ),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("⚠️ Las fuentes no coinciden", style = MaterialTheme.typography.titleMedium)
            Text(
                "Son pronósticos de modelos distintos, no mediciones. Ninguno reemplaza al otro.",
                style = MaterialTheme.typography.bodySmall,
            )
            items.forEach { d ->
                Text(
                    "${WeatherText.day(d.date)} · ${d.variable}: Open-Meteo ${d.openMeteoValue} vs CONAGUA ${d.conaguaValue}",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

@Composable
fun AttributionFooter() {
    Text(
        "Datos: Open-Meteo.com (licencia CC BY 4.0) y Servicio Meteorológico Nacional (CONAGUA). " +
                "Son pronósticos y pueden cambiar.",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(vertical = 8.dp),
    )
}