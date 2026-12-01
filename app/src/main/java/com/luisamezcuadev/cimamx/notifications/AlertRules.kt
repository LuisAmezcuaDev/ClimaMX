package com.luisamezcuadev.cimamx.notifications

import com.luisamezcuadev.cimamx.domain.model.DailyForecast
import com.luisamezcuadev.cimamx.domain.model.HourlyPoint
import java.time.LocalDate
import java.time.LocalDateTime
import kotlin.math.abs

/** Reglas de aviso. Una por tipo, para limitarlas a una al día cada una. */
enum class AlertRule { RAIN, TEMP }

/** Valores por defecto de las reglas (documentados para poder ajustarlos en un solo lugar). */
object AlertDefaults {
    /** Probabilidad mínima de lluvia para avisar. */
    const val RAIN_PROBABILITY_THRESHOLD = 60
    /** Ventana hacia adelante en la que se busca lluvia probable. */
    const val RAIN_WINDOW_HOURS = 6L
    /** Cambio mínimo de temperatura máxima entre hoy y mañana para avisar. */
    const val TEMP_CHANGE_THRESHOLD_C = 8.0
}

/** Lluvia probable: la hora con mayor probabilidad en las próximas horas y su porcentaje. */
data class RainAlert(val hour: LocalDateTime, val probability: Int)

/** Cambio brusco de temperatura: máximas de hoy y de mañana, y la diferencia. */
data class TempChangeAlert(val todayMax: Double, val tomorrowMax: Double, val difference: Double)

/**
 * Regla de lluvia: busca en las próximas [AlertDefaults.RAIN_WINDOW_HOURS] horas
 * el punto con mayor probabilidad de lluvia. Devuelve null si ninguna llega al umbral.
 */
fun checkRain(
    hourly: List<HourlyPoint>,
    now: LocalDateTime = LocalDateTime.now(),
): RainAlert? {
    val end = now.plusHours(AlertDefaults.RAIN_WINDOW_HOURS)
    val best = hourly
        .filter { !it.time.isBefore(now) && !it.time.isAfter(end) }
        .maxByOrNull { it.precipitationProbability ?: 0 }
        ?: return null
    val probability = best.precipitationProbability ?: return null
    if (probability < AlertDefaults.RAIN_PROBABILITY_THRESHOLD) return null
    return RainAlert(hour = best.time, probability = probability)
}

/**
 * Regla de temperatura: compara la máxima de hoy con la de mañana.
 * Devuelve null si falta algún dato o el cambio es menor que el umbral.
 */
fun checkTemperatureChange(
    daily: List<DailyForecast>,
    today: LocalDate = LocalDate.now(),
): TempChangeAlert? {
    val todayMax = daily.firstOrNull { it.date == today }?.tempMaxC ?: return null
    val tomorrowMax = daily.firstOrNull { it.date == today.plusDays(1) }?.tempMaxC ?: return null
    val difference = abs(todayMax - tomorrowMax)
    if (difference < AlertDefaults.TEMP_CHANGE_THRESHOLD_C) return null
    return TempChangeAlert(todayMax = todayMax, tomorrowMax = tomorrowMax, difference = difference)
}
