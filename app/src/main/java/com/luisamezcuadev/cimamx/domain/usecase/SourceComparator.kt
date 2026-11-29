package com.luisamezcuadev.cimamx.domain.usecase

import com.luisamezcuadev.cimamx.domain.model.DailyForecast
import com.luisamezcuadev.cimamx.domain.model.Discrepancy
import kotlin.math.abs
import kotlin.math.roundToInt

/** Detecta diferencias relevantes entre fuentes sin reemplazar ni mezclar sus valores. */
object SourceComparator {
    private const val TEMP_THRESHOLD_C = 3.0
    private const val RAIN_THRESHOLD_POINTS = 30

    fun compare(openMeteo: List<DailyForecast>, conagua: List<DailyForecast>): List<Discrepancy> {
        val conaguaByDate = conagua.associateBy { it.date }
        val result = mutableListOf<Discrepancy>()
        for (om in openMeteo) {
            val cg = conaguaByDate[om.date] ?: continue
            if (differs(om.tempMaxC, cg.tempMaxC, TEMP_THRESHOLD_C)) {
                result += Discrepancy(om.date, "Temperatura máxima", temp(om.tempMaxC), temp(cg.tempMaxC))
            }
            if (differs(om.tempMinC, cg.tempMinC, TEMP_THRESHOLD_C)) {
                result += Discrepancy(om.date, "Temperatura mínima", temp(om.tempMinC), temp(cg.tempMinC))
            }
            val rainOm = om.precipitationProbability?.toDouble()
            val rainCg = cg.precipitationProbability?.toDouble()
            if (differs(rainOm, rainCg, RAIN_THRESHOLD_POINTS.toDouble())) {
                result += Discrepancy(om.date, "Probabilidad de lluvia", "${om.precipitationProbability} %", "${cg.precipitationProbability} %")
            }
        }
        return result
    }

    private fun differs(a: Double?, b: Double?, threshold: Double) =
        a != null && b != null && abs(a - b) >= threshold

    private fun temp(v: Double?) = v?.let { "${it.roundToInt()}°" } ?: "—"
}