package com.luisamezcuadev.cimamx.core

import com.luisamezcuadev.cimamx.domain.model.Coordinates
import java.text.Normalizer
import java.util.Locale
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

private val DIACRITICS = "\\p{M}+".toRegex()
private val NON_ALNUM = "[^a-z0-9 ]".toRegex()
private val SPACES = "\\s+".toRegex()

/** Minúsculas, sin acentos ni signos, para comparar nombres de lugares. */
fun String.normalizeForMatch(): String =
    Normalizer.normalize(this, Normalizer.Form.NFD)
        .replace(DIACRITICS, "")
        .lowercase(Locale.ROOT)
        .replace(NON_ALNUM, " ")
        .replace(SPACES, " ")
        .trim()

fun haversineKm(a: Coordinates, b: Coordinates): Double {
    val dLat = Math.toRadians(b.latitude - a.latitude)
    val dLon = Math.toRadians(b.longitude - a.longitude)
    val h = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(a.latitude)) * cos(Math.toRadians(b.latitude)) * sin(dLon / 2).pow(2)
    return 2 * 6371.0 * asin(sqrt(h))
}