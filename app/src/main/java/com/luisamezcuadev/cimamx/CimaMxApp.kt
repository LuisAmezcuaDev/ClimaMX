package com.luisamezcuadev.cimamx

import android.app.Application
import com.luisamezcuadev.cimamx.data.local.SettingsStore
import com.luisamezcuadev.cimamx.notifications.WeatherAlertScheduler
import com.luisamezcuadev.cimamx.notifications.WeatherNotifications
import dagger.hilt.android.HiltAndroidApp

/** Punto de entrada de la aplicación; inicializa el contenedor de Hilt. */
@HiltAndroidApp
class CimaMxApp : Application() {
    override fun onCreate() {
        super.onCreate()
        WeatherNotifications.createChannel(this)
        // Solo se programa la revisión periódica si al menos un aviso está activado.
        val settings = SettingsStore(this)
        if (settings.rainAlertsEnabled || settings.tempAlertsEnabled) {
            WeatherAlertScheduler.schedule(this)
        }
    }
}
