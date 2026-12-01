package com.luisamezcuadev.cimamx.widget

import android.content.Context
import com.luisamezcuadev.cimamx.domain.model.OpenMeteoWeather
import java.time.LocalDate
import java.time.LocalDateTime

/**
 * Último clima de Open-Meteo para el widget, guardado en disco.
 *
 * El widget no vuelve a consultar la red: lee estos datos, que ya los
 * obtuvo el [com.luisamezcuadev.cimamx.notifications.WeatherAlertWorker]
 * cada hora o la app al abrirse. Si no se pudo obtener el clima, no se
 * sobrescribe nada y el widget conserva los datos anteriores.
 */
data class WidgetWeather(
    val temperatureC: Double?,
    val weatherCode: Int?,
    val tempMaxC: Double?,
    val tempMinC: Double?,
    val rainProbability: Int?,
    val updatedAtMillis: Long,
)

object WidgetWeatherStore {
    private const val PREFS_NAME = "cimamx_widget"
    private const val KEY_TEMP = "temp_c"
    private const val KEY_CODE = "weather_code"
    private const val KEY_MAX = "temp_max_c"
    private const val KEY_MIN = "temp_min_c"
    private const val KEY_RAIN = "rain_probability"
    private const val KEY_UPDATED_AT = "updated_at_millis"

    /** Guarda el clima actual, la máxima/mínima de hoy y la mayor probabilidad de lluvia en 6 h. */
    fun save(context: Context, weather: OpenMeteoWeather) {
        val today = weather.daily.firstOrNull { it.date == LocalDate.now() }
        val now = LocalDateTime.now()
        val rain = weather.hourly
            .filter { !it.time.isBefore(now) && !it.time.isAfter(now.plusHours(6)) }
            .mapNotNull { it.precipitationProbability }
            .maxOrNull()
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_TEMP, weather.current.temperatureC?.toString())
            .putInt(KEY_CODE, weather.current.weatherCode ?: -1)
            .putString(KEY_MAX, today?.tempMaxC?.toString())
            .putString(KEY_MIN, today?.tempMinC?.toString())
            .putInt(KEY_RAIN, rain ?: -1)
            .putLong(KEY_UPDATED_AT, System.currentTimeMillis())
            .apply()
    }

    /** Último clima guardado, o null si el widget aún no tiene datos. */
    fun load(context: Context): WidgetWeather? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val updatedAt = prefs.getLong(KEY_UPDATED_AT, 0L)
        if (updatedAt == 0L) return null
        return WidgetWeather(
            temperatureC = prefs.getString(KEY_TEMP, null)?.toDoubleOrNull(),
            weatherCode = prefs.getInt(KEY_CODE, -1).takeIf { it != -1 },
            tempMaxC = prefs.getString(KEY_MAX, null)?.toDoubleOrNull(),
            tempMinC = prefs.getString(KEY_MIN, null)?.toDoubleOrNull(),
            rainProbability = prefs.getInt(KEY_RAIN, -1).takeIf { it != -1 },
            updatedAtMillis = updatedAt,
        )
    }
}
