package com.luisamezcuadev.cimamx.data.remote.openmeteo

import com.luisamezcuadev.cimamx.core.WeatherException
import com.luisamezcuadev.cimamx.domain.model.CurrentConditions
import com.luisamezcuadev.cimamx.domain.model.DailyForecast
import com.luisamezcuadev.cimamx.domain.model.ErrorReason
import com.luisamezcuadev.cimamx.domain.model.HourlyPoint
import com.luisamezcuadev.cimamx.domain.model.OpenMeteoWeather
import com.luisamezcuadev.cimamx.domain.model.WeatherSource
import com.luisamezcuadev.cimamx.domain.model.WmoCodes
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

fun OpenMeteoResponse.toDomain(): OpenMeteoWeather {
    val cur = current ?: throw WeatherException(ErrorReason.PARSE)
    val now = cur.time?.let { runCatching { LocalDateTime.parse(it) }.getOrNull() }

    val hourlyPoints = hourly?.let { h ->
        h.time.mapIndexedNotNull { i, t ->
            val time = runCatching { LocalDateTime.parse(t) }.getOrNull() ?: return@mapIndexedNotNull null
            HourlyPoint(
                time = time,
                temperatureC = h.temperature.getOrNull(i),
                precipitationProbability = h.precipitationProbability.getOrNull(i)?.roundToInt(),
                precipitationMm = h.precipitation.getOrNull(i),
                weatherCode = h.weatherCode.getOrNull(i),
                isDay = h.isDay.getOrNull(i)?.let { it == 1 } ?: true,
                )
        }
    }.orEmpty()
    val from = now?.truncatedTo(ChronoUnit.HOURS) ?: hourlyPoints.firstOrNull()?.time
    val next24 = hourlyPoints.filter { from == null || !it.time.isBefore(from) }.take(24)

    val days = daily?.let { d ->
        d.time.mapIndexedNotNull { i, t ->
            val date = runCatching { LocalDate.parse(t) }.getOrNull() ?: return@mapIndexedNotNull null
            val code = d.weatherCode.getOrNull(i)
            DailyForecast(
                date = date,
                tempMaxC = d.tempMax.getOrNull(i),
                tempMinC = d.tempMin.getOrNull(i),
                precipitationProbability = d.precipitationProbabilityMax.getOrNull(i)?.roundToInt(),
                precipitationMm = d.precipitationSum.getOrNull(i),
                windSpeedKmh = d.windSpeedMax.getOrNull(i),
                gustKmh = null,
                description = WmoCodes.describe(code),
                weatherCode = code,
                source = WeatherSource.OPEN_METEO,
            )
        }
    }.orEmpty()

    return OpenMeteoWeather(
        timezone = timezone,
        current = CurrentConditions(
            temperatureC = cur.temperature,
            apparentTemperatureC = cur.apparentTemperature,
            humidityPercent = cur.relativeHumidity?.roundToInt(),
            windSpeedKmh = cur.windSpeed,
            windDirectionDeg = cur.windDirection?.roundToInt(),
            precipitationMm = cur.precipitation,
            weatherCode = cur.weatherCode,
            isDay = cur.isDay?.let { it == 1 } ?: true,
        ),
        hourly = next24,
        daily = days,
    )
}