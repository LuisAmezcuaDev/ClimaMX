package com.luisamezcuadev.cimamx.data.remote.conagua

import com.luisamezcuadev.cimamx.data.local.SmnDailyEntity
import kotlinx.serialization.Serializable
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/** Los valores llegan como texto (a veces con espacios), por eso todo es String? y se convierte aparte. */
@Serializable
data class SmnDailyDto(
    val ides: String? = null,
    val idmun: String? = null,
    val nes: String? = null,
    val nmun: String? = null,
    val dloc: String? = null,
    val ndia: String? = null,
    val tmax: String? = null,
    val tmin: String? = null,
    val desciel: String? = null,
    val probprec: String? = null,
    val prec: String? = null,
    val velvien: String? = null,
    val raf: String? = null,
    val dirvienc: String? = null,
    val dirvieng: String? = null,
    val cc: String? = null,
    val dh: String? = null,
    val lat: String? = null,
    val lon: String? = null,
)

private fun String?.num(): Double? = this?.trim()?.replace(',', '.')?.toDoubleOrNull()
private fun String?.int(): Int? = num()?.toInt()

/** Devuelve null si faltan los datos mínimos para identificar el registro. */
fun SmnDailyDto.toEntity(fetchedAt: Long): SmnDailyEntity? {
    val idEstado = ides.int() ?: return null
    val idMunicipio = idmun.int() ?: return null
    val dia = ndia.int() ?: return null
    val latitud = lat.num() ?: return null
    val longitud = lon.num() ?: return null
    val fecha = dloc?.trim()?.take(8)?.let {
        runCatching { LocalDate.parse(it, DateTimeFormatter.BASIC_ISO_DATE) }.getOrNull()
    } ?: return null
    return SmnDailyEntity(
        ides = idEstado,
        idmun = idMunicipio,
        ndia = dia,
        estado = nes?.trim().orEmpty(),
        municipio = nmun?.trim().orEmpty(),
        lat = latitud,
        lon = longitud,
        fecha = fecha.toString(),
        tmax = tmax.num(),
        tmin = tmin.num(),
        descripcionCielo = desciel?.trim(),
        probPrecip = probprec.int(),
        precipMm = prec.num(),
        vientoKmh = velvien.num(),
        rachaKmh = raf.num(),
        dirViento = dirvienc?.trim(),
        dirVientoGrados = dirvieng.num(),
        nubosidad = cc.num(),
        desfaseUtc = dh.int(),
        fetchedAt = fetchedAt,
    )
}