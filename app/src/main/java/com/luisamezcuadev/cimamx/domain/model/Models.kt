package com.luisamezcuadev.cimamx.domain.model

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime

data class Coordinates(val latitude: Double, val longitude: Double)

data class Municipio(
    val ides: Int,
    val idmun: Int,
    val nombre: String,
    val estado: String,
    val latitude: Double,
    val longitude: Double,
) {
    val coordinates: Coordinates get() = Coordinates(latitude, longitude)
}

data class EstadoRef(val ides: Int, val nombre: String)

enum class WeatherSource(val label: String) {
    OPEN_METEO("Open-Meteo"),
    CONAGUA("CONAGUA/SMN"),
}

enum class ErrorReason {
    NETWORK, TIMEOUT, SERVER, EMPTY_RESPONSE, CORRUPT_DATA, PARSE, NOT_FOUND,
    OUTSIDE_COVERAGE, LOCATION_UNAVAILABLE, PERMISSION_DENIED, UNKNOWN,
}

/** Estado independiente de cada fuente: una puede fallar sin afectar a la otra. */
sealed interface SourceState<out T> {
    data object Loading : SourceState<Nothing>
    data class Success<T>(val data: T, val updatedAt: Instant, val stale: Boolean = false) : SourceState<T>
    data class Failure(val reason: ErrorReason) : SourceState<Nothing>
}

data class CurrentConditions(
    val temperatureC: Double?,
    val apparentTemperatureC: Double?,
    val humidityPercent: Int?,
    val windSpeedKmh: Double?,
    val windDirectionDeg: Int?,
    val precipitationMm: Double?,
    val weatherCode: Int?,
    val isDay: Boolean = true,
    )

data class HourlyPoint(
    val time: LocalDateTime,
    val temperatureC: Double?,
    val precipitationProbability: Int?,
    val precipitationMm: Double?,
    val weatherCode: Int?,
    val isDay: Boolean = true,
)

/** Pronóstico diario común a ambas fuentes; [source] conserva la procedencia. */
data class DailyForecast(
    val date: LocalDate,
    val tempMaxC: Double?,
    val tempMinC: Double?,
    val precipitationProbability: Int?,
    val precipitationMm: Double?,
    val windSpeedKmh: Double?,
    val gustKmh: Double?,
    val description: String?,
    val weatherCode: Int?,
    val source: WeatherSource,
)

data class OpenMeteoWeather(
    val timezone: String?,
    val current: CurrentConditions,
    val hourly: List<HourlyPoint>,
    val daily: List<DailyForecast>,
)

data class ConaguaForecast(val municipio: Municipio, val days: List<DailyForecast>)

data class Discrepancy(
    val date: LocalDate,
    val variable: String,
    val openMeteoValue: String,
    val conaguaValue: String,
)

enum class ResolutionMethod { NAME_MATCH, NEAREST_POINT }

data class ResolvedMunicipio(
    val municipio: Municipio,
    val method: ResolutionMethod,
    val distanceKm: Double,
)

data class GeocodedPlace(val estado: String?, val municipio: String?, val localidad: String?)

@Suppress("unused")
private val keepInstantImport: Instant? = null