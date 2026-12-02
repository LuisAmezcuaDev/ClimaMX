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
data class WidgetHour(
    val time: LocalDateTime,
    val temperatureC: Double?,
    val weatherCode: Int?,
    val isDay: Boolean = true,
)

data class WidgetWeather(
    val temperatureC: Double?,
    val weatherCode: Int?,
    val isDay: Boolean = true,
    val tempMaxC: Double?,
    val tempMinC: Double?,
    val rainProbability: Int?,
    val hourly: List<WidgetHour> = emptyList(),
    val updatedAtMillis: Long,
)

object WidgetWeatherStore {
    private const val PREFS_NAME = "cimamx_widget"
    private const val KEY_TEMP = "temp_c"
    private const val KEY_CODE = "weather_code"
    private const val KEY_MAX = "temp_max_c"
    private const val KEY_MIN = "temp_min_c"
    private const val KEY_RAIN = "rain_probability"
    private const val KEY_HOURLY = "hourly_next_5"
    private const val KEY_IS_DAY = "is_day"
    private const val KEY_UPDATED_AT = "updated_at_millis"

    /** Guarda el clima actual, la máxima/mínima de hoy, la mayor probabilidad de lluvia en 6 h y las próximas 5 horas. */
    fun save(context: Context, weather: OpenMeteoWeather) {
        val today = weather.daily.firstOrNull { it.date == LocalDate.now() }
        val now = LocalDateTime.now()
        val rain = weather.hourly
            .filter { !it.time.isBefore(now) && !it.time.isAfter(now.plusHours(6)) }
            .mapNotNull { it.precipitationProbability }
            .maxOrNull()
        // Próximas 5 horas después de la hora actual, como en la captura
        // de referencia: si son las 19:01, se muestran 20, 21, 22, 23 y 0.
        val nextHours = weather.hourly
            .filter { it.time.isAfter(now) }
            .take(5)
            .joinToString(";") { "${it.time}|${it.temperatureC ?: ""}|${it.weatherCode ?: ""}|${if (it.isDay) 1 else 0}" }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit()
            .putString(KEY_TEMP, weather.current.temperatureC?.toString())
            .putInt(KEY_CODE, weather.current.weatherCode ?: -1)
            .putBoolean(KEY_IS_DAY, weather.current.isDay)
            .putString(KEY_MAX, today?.tempMaxC?.toString())
            .putString(KEY_MIN, today?.tempMinC?.toString())
            .putInt(KEY_RAIN, rain ?: -1)
            .putString(KEY_HOURLY, nextHours)
            .putLong(KEY_UPDATED_AT, System.currentTimeMillis())
            .apply()
    }

    /** Último clima guardado, o null si el widget aún no tiene datos. */
    fun load(context: Context): WidgetWeather? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val updatedAt = prefs.getLong(KEY_UPDATED_AT, 0L)
        if (updatedAt == 0L) return null
        val hourly = prefs.getString(KEY_HOURLY, null).orEmpty()
            .split(";")
            .mapNotNull { entry ->
                val parts = entry.split("|")
                if (parts.size < 3) return@mapNotNull null
                val time = runCatching { LocalDateTime.parse(parts[0]) }.getOrNull()
                    ?: return@mapNotNull null
                WidgetHour(
                    time = time,
                    temperatureC = parts[1].toDoubleOrNull(),
                    weatherCode = parts[2].toIntOrNull(),
                    // Datos guardados antes de este cambio no traen el 4º campo: se asume día.
                    isDay = parts.getOrNull(3)?.toIntOrNull()?.let { it == 1 } ?: true,
                )
            }
        return WidgetWeather(
            temperatureC = prefs.getString(KEY_TEMP, null)?.toDoubleOrNull(),
            weatherCode = prefs.getInt(KEY_CODE, -1).takeIf { it != -1 },
            isDay = prefs.getBoolean(KEY_IS_DAY, true),
            tempMaxC = prefs.getString(KEY_MAX, null)?.toDoubleOrNull(),
            tempMinC = prefs.getString(KEY_MIN, null)?.toDoubleOrNull(),
            rainProbability = prefs.getInt(KEY_RAIN, -1).takeIf { it != -1 },
            hourly = hourly,
            updatedAtMillis = updatedAt,
        )
    }
}
