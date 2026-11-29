package com.luisamezcuadev.cimamx.data.local

import androidx.room.Entity
import com.luisamezcuadev.cimamx.domain.model.DailyForecast
import com.luisamezcuadev.cimamx.domain.model.Municipio
import com.luisamezcuadev.cimamx.domain.model.WeatherSource
import java.time.LocalDate

/** Una fila por municipio y día. De esta misma tabla sale el catálogo de estados y municipios. */
@Entity(tableName = "smn_daily", primaryKeys = ["ides", "idmun", "ndia"])
data class SmnDailyEntity(
    val ides: Int,
    val idmun: Int,
    val ndia: Int,
    val estado: String,
    val municipio: String,
    val lat: Double,
    val lon: Double,
    val fecha: String,
    val tmax: Double?,
    val tmin: Double?,
    val descripcionCielo: String?,
    val probPrecip: Int?,
    val precipMm: Double?,
    val vientoKmh: Double?,
    val rachaKmh: Double?,
    val dirViento: String?,
    val dirVientoGrados: Double?,
    val nubosidad: Double?,
    val desfaseUtc: Int?,
    val fetchedAt: Long,
)

data class EstadoRow(val ides: Int, val estado: String)

data class MunicipioRow(
    val ides: Int,
    val idmun: Int,
    val municipio: String,
    val estado: String,
    val lat: Double,
    val lon: Double,
)

fun MunicipioRow.toMunicipio() = Municipio(ides, idmun, municipio, estado, lat, lon)

fun SmnDailyEntity.toDailyForecast() = DailyForecast(
    date = LocalDate.parse(fecha),
    tempMaxC = tmax,
    tempMinC = tmin,
    precipitationProbability = probPrecip,
    precipitationMm = precipMm,
    windSpeedKmh = vientoKmh,
    gustKmh = rachaKmh,
    description = descripcionCielo,
    weatherCode = null,
    source = WeatherSource.CONAGUA,
)