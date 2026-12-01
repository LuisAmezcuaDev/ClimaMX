package com.luisamezcuadev.cimamx.notifications

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import java.util.concurrent.TimeUnit

/**
 * Programa o cancela la revisión periódica de avisos de clima.
 * Por defecto cada hora, solo con internet y sin batería baja.
 */
object WeatherAlertScheduler {
    const val UNIQUE_WORK_NAME = "climamx_weather_alerts"

    /** Intervalo entre revisiones. No se usa 15 minutos para cuidar la batería. */
    const val INTERVAL_HOURS = 1L

    fun schedule(context: Context) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .setRequiresBatteryNotLow(true)
            .build()
        val request = PeriodicWorkRequestBuilder<WeatherAlertWorker>(INTERVAL_HOURS, TimeUnit.HOURS)
            .setConstraints(constraints)
            .build()
        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
            UNIQUE_WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request,
        )
    }

    fun cancel(context: Context) {
        WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_WORK_NAME)
    }

    /**
     * Prueba manual: corre el trabajo una sola vez, sin las Constraints del
     * trabajo periódico (el Worker ya maneja el fallo de red). Usa un nombre
     * único distinto al periódico para no tocar su programación.
     */
    fun runOnce(context: Context) {
        val request = OneTimeWorkRequestBuilder<WeatherAlertWorker>()
            .setInputData(workDataOf(KEY_FORCE_TEST to true))
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            UNIQUE_TEST_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request,
        )
    }

    private const val UNIQUE_TEST_WORK_NAME = "climamx_weather_alerts_test"
    const val KEY_FORCE_TEST = "force_test"
}
