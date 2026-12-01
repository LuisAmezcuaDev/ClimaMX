package com.luisamezcuadev.cimamx.ui

import com.luisamezcuadev.cimamx.domain.model.DailyForecast
import com.luisamezcuadev.cimamx.domain.model.ErrorReason
import com.luisamezcuadev.cimamx.domain.model.WmoCodes
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

object WeatherText {
    private val esMx: Locale = Locale.forLanguageTag("es-MX")
    private val dayFormatter = DateTimeFormatter.ofPattern("EEE d MMM", esMx)
    private val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")
    private val cardinals = listOf("N", "NE", "E", "SE", "S", "SO", "O", "NO")

    fun temp(v: Double?) = v?.let { "${it.roundToInt()}°" } ?: "—"
    fun percent(v: Int?) = v?.let { "$it %" } ?: "—"
    fun mm(v: Double?) = v?.let { String.format(esMx, "%.1f mm", it) } ?: "—"
    fun kmh(v: Double?) = v?.let { "${it.roundToInt()} km/h" } ?: "—"
    fun hour(t: LocalDateTime): String = t.format(timeFormatter)
    fun updated(i: Instant): String = i.atZone(ZoneId.systemDefault()).format(timeFormatter)

    fun cardinal(deg: Int?): String =
        deg?.let { cardinals[(((it % 360) + 360) % 360 / 45.0 + 0.5).toInt() % 8] } ?: ""

    fun day(d: LocalDate, today: LocalDate = LocalDate.now()): String = when (d) {
        today -> "Hoy"
        today.plusDays(1) -> "Mañana"
        else -> d.format(dayFormatter).replaceFirstChar { it.uppercase() }
    }
}

fun DailyForecast.emoji(): String =
    if (weatherCode != null) WmoCodes.emoji(weatherCode) else WmoCodes.emojiForText(description)

fun ErrorReason.userMessage(): String = when (this) {
    ErrorReason.NETWORK -> "Sin conexión a internet."
    ErrorReason.TIMEOUT -> "La solicitud tardó demasiado."
    ErrorReason.SERVER -> "El servicio respondió con un error."
    ErrorReason.EMPTY_RESPONSE -> "El servicio devolvió una respuesta vacía."
    ErrorReason.CORRUPT_DATA -> "Los datos recibidos están dañados."
    ErrorReason.PARSE -> "No se pudo interpretar la respuesta."
    ErrorReason.NOT_FOUND -> "No hay datos para este municipio."
    ErrorReason.OUTSIDE_COVERAGE -> "Tu ubicación queda fuera de la cobertura de CONAGUA."
    ErrorReason.LOCATION_UNAVAILABLE -> "No se pudo obtener la ubicación."
    ErrorReason.PERMISSION_DENIED -> "Falta el permiso de ubicación."
    ErrorReason.UNKNOWN -> "Ocurrió un error inesperado."
}