package com.luisamezcuadev.cimamx.data.local

import android.content.Context
import com.luisamezcuadev.cimamx.notifications.AlertRule
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

/** Último lugar consultado, para que el trabajo en segundo plano lo use sin pedir ubicación. */
data class LastPlace(
    val latitude: Double,
    val longitude: Double,
    val title: String,
    val ides: Int?,
    val idmun: Int?,
    val isGps: Boolean,
)

/** Recuerda si se usa GPS o un municipio elegido a mano. */
@Singleton
class SettingsStore @Inject constructor(@ApplicationContext context: Context) {
    private val prefs = context.getSharedPreferences("cimamx_settings", Context.MODE_PRIVATE)

    var useGps: Boolean
        get() = prefs.getBoolean(KEY_USE_GPS, true)
        set(value) = prefs.edit().putBoolean(KEY_USE_GPS, value).apply()

    fun saveManual(ides: Int, idmun: Int) {
        prefs.edit().putInt(KEY_IDES, ides).putInt(KEY_IDMUN, idmun).apply()
    }

    fun manualSelection(): Pair<Int, Int>? {
        if (!prefs.contains(KEY_IDES) || !prefs.contains(KEY_IDMUN)) return null
        return prefs.getInt(KEY_IDES, 0) to prefs.getInt(KEY_IDMUN, 0)
    }

    // ---- Último lugar consultado ----------------------------------------------------------

    /** Guarda el último lugar consultado. Nunca se pide ubicación en segundo plano: */
    /** el Worker solo lee lo que aquí se guardó mientras la app estaba abierta. */
    fun saveLastPlace(latitude: Double, longitude: Double, title: String, ides: Int?, idmun: Int?, isGps: Boolean) {
        prefs.edit()
            .putString(KEY_LAST_LAT, latitude.toString())
            .putString(KEY_LAST_LON, longitude.toString())
            .putString(KEY_LAST_TITLE, title)
            .apply {
                if (ides != null) putInt(KEY_LAST_IDES, ides) else remove(KEY_LAST_IDES)
                if (idmun != null) putInt(KEY_LAST_IDMUN, idmun) else remove(KEY_LAST_IDMUN)
            }
            .putBoolean(KEY_LAST_IS_GPS, isGps)
            .apply()
    }

    fun lastPlace(): LastPlace? {
        val lat = prefs.getString(KEY_LAST_LAT, null)?.toDoubleOrNull() ?: return null
        val lon = prefs.getString(KEY_LAST_LON, null)?.toDoubleOrNull() ?: return null
        val title = prefs.getString(KEY_LAST_TITLE, null) ?: return null
        return LastPlace(
            latitude = lat,
            longitude = lon,
            title = title,
            ides = if (prefs.contains(KEY_LAST_IDES)) prefs.getInt(KEY_LAST_IDES, 0) else null,
            idmun = if (prefs.contains(KEY_LAST_IDMUN)) prefs.getInt(KEY_LAST_IDMUN, 0) else null,
            isGps = prefs.getBoolean(KEY_LAST_IS_GPS, false),
        )
    }

    // ---- Avisos de clima ------------------------------------------------------------------

    /** Por defecto ambos avisos están activados. */
    var rainAlertsEnabled: Boolean
        get() = prefs.getBoolean(KEY_RAIN_ALERTS, true)
        set(value) = prefs.edit().putBoolean(KEY_RAIN_ALERTS, value).apply()

    var tempAlertsEnabled: Boolean
        get() = prefs.getBoolean(KEY_TEMP_ALERTS, true)
        set(value) = prefs.edit().putBoolean(KEY_TEMP_ALERTS, value).apply()

    /** Resumen recurrente del clima cada hora (7:00 a 22:00). Por defecto activado. */
    var summaryEnabled: Boolean
        get() = prefs.getBoolean(KEY_SUMMARY, true)
        set(value) = prefs.edit().putBoolean(KEY_SUMMARY, value).apply()

    // ---- Sin avisos repetidos: máximo 1 por regla y por día -------------------------------

    /**
     * [today] es la fecha en formato yyyy-MM-dd (zona del dispositivo).
     * Devuelve true si esa regla aún no se envió hoy.
     */
    fun shouldSend(rule: AlertRule, today: String): Boolean {
        val key = when (rule) {
            AlertRule.RAIN -> KEY_RAIN_ALERT_LAST_DATE
            AlertRule.TEMP -> KEY_TEMP_ALERT_LAST_DATE
        }
        return prefs.getString(key, null) != today
    }

    /** Marca que la regla ya se envió hoy, para no repetirla. */
    fun markSent(rule: AlertRule, today: String) {
        val key = when (rule) {
            AlertRule.RAIN -> KEY_RAIN_ALERT_LAST_DATE
            AlertRule.TEMP -> KEY_TEMP_ALERT_LAST_DATE
        }
        prefs.edit().putString(key, today).apply()
    }

    private companion object {
        const val KEY_USE_GPS = "use_gps"
        const val KEY_IDES = "manual_ides"
        const val KEY_IDMUN = "manual_idmun"
        const val KEY_LAST_LAT = "last_place_lat"
        const val KEY_LAST_LON = "last_place_lon"
        const val KEY_LAST_TITLE = "last_place_title"
        const val KEY_LAST_IDES = "last_place_ides"
        const val KEY_LAST_IDMUN = "last_place_idmun"
        const val KEY_LAST_IS_GPS = "last_place_is_gps"
        const val KEY_RAIN_ALERTS = "alerts_rain_enabled"
        const val KEY_TEMP_ALERTS = "alerts_temp_enabled"
        const val KEY_SUMMARY = "summary_enabled"
        const val KEY_RAIN_ALERT_LAST_DATE = "rain_alert_last_date"
        const val KEY_TEMP_ALERT_LAST_DATE = "temp_alert_last_date"
    }
}
