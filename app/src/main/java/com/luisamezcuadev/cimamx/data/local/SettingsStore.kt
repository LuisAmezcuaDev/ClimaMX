package com.luisamezcuadev.cimamx.data.local

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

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

    private companion object {
        const val KEY_USE_GPS = "use_gps"
        const val KEY_IDES = "manual_ides"
        const val KEY_IDMUN = "manual_idmun"
    }
}