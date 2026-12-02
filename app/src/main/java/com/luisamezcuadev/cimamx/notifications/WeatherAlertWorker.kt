package com.luisamezcuadev.cimamx.notifications

import android.content.Context
import androidx.glance.appwidget.updateAll
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.luisamezcuadev.cimamx.core.ApiConfig
import com.luisamezcuadev.cimamx.core.WeatherException
import com.luisamezcuadev.cimamx.data.local.SettingsStore
import com.luisamezcuadev.cimamx.data.remote.openmeteo.OpenMeteoApi
import com.luisamezcuadev.cimamx.data.remote.openmeteo.toDomain
import com.luisamezcuadev.cimamx.widget.ClimaWidget
import com.luisamezcuadev.cimamx.widget.WidgetWeatherStore
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.io.IOException
import java.time.LocalDate
import java.time.LocalTime
import java.util.concurrent.TimeUnit
import kotlin.coroutines.cancellation.CancellationException

/**
 * Trabajo en segundo plano que consulta Open-Meteo para el último lugar guardado
 * y envía avisos de lluvia o de cambio brusco de temperatura, como máximo uno
 * por regla y por día, además de un resumen recurrente del clima actual cada
 * cada hora, solo de 7:00 a 22:00. No usa Hilt ni pide ubicación: solo lee el
 * lugar que la app guardó mientras estaba abierta (ver SettingsStore.saveLastPlace).
 */
class WeatherAlertWorker(appContext: Context, params: WorkerParameters) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val settings = SettingsStore(applicationContext)
        if (!settings.rainAlertsEnabled && !settings.tempAlertsEnabled && !settings.summaryEnabled) {
            return Result.success()
        }

        // Sin lugar guardado no hay nada que consultar.
        val place = settings.lastPlace() ?: return Result.success()
        val today = LocalDate.now().toString() // yyyy-MM-dd, zona del dispositivo

        val weather = try {
            openMeteoApi().forecast(place.latitude, place.longitude).toDomain()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return when (e) {
                // Errores de red o del servidor: reintentar más tarde.
                is IOException, is HttpException -> Result.retry()
                // Errores de parseo o de datos: no reintentar en bucle.
                is SerializationException, is WeatherException -> Result.success()
                else -> Result.success()
            }
        }

        // El widget muestra estos mismos datos: se guardan y se actualiza,
        // sin crear otro trabajo periódico ni pedir ubicación. Si el clima no
        // se pudo obtener, el Worker ya regresó arriba y el widget conserva
        // los datos anteriores; si actualizar el widget falla, no se rompe
        // el trabajo de avisos.
        WidgetWeatherStore.save(applicationContext, weather)
        // updateAll es suspend: no se puede llamar dentro de runCatching,
        // cuyo lambda no es suspend. Con try/catch en este doWork() suspend
        // sí compila, y si actualizar el widget falla no se rompe el trabajo.
        try {
            ClimaWidget().updateAll(applicationContext)
        } catch (_: Exception) {
            // El widget conserva los datos anteriores.
        }

        if (settings.rainAlertsEnabled && settings.shouldSend(AlertRule.RAIN, today)) {
            val rain = checkRain(weather.hourly)
            if (rain != null) {
                WeatherNotifications.notifyRain(applicationContext, place.title, rain.hour, rain.probability)
                settings.markSent(AlertRule.RAIN, today)
            }
        }

        if (settings.tempAlertsEnabled && settings.shouldSend(AlertRule.TEMP, today)) {
            val change = checkTemperatureChange(weather.daily)
            if (change != null) {
                WeatherNotifications.notifyTempChange(
                    applicationContext,
                    place.title,
                    change.todayMax,
                    change.tomorrowMax,
                )
                settings.markSent(AlertRule.TEMP, today)
            }
        }

        // Resumen recurrente: mismo trabajo y mismo intervalo de 1 hora, sin
        // límite de 1 al día, pero solo de 7:00 a 22:00 hora local. Los avisos
        // de lluvia y temperatura de arriba no tienen este límite y siguen
        // funcionando de noche.
        if (settings.summaryEnabled) {
            val hourNow = LocalTime.now().hour
            if (hourNow in 7..21) {
                WeatherNotifications.notifySummary(applicationContext, place.title, weather)
            }
        }

        return Result.success()
    }

    /**
     * Retrofit mínimo solo para Open-Meteo, con el mismo Json tolerante y los
     * mismos timeouts que NetworkModule. No se reutiliza el grafo de Hilt
     * porque WorkManager crea el Worker sin inyección.
     */
    private fun openMeteoApi(): OpenMeteoApi {
        val json = Json {
            ignoreUnknownKeys = true
            coerceInputValues = true
            isLenient = true
        }
        val client = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .callTimeout(90, TimeUnit.SECONDS)
            .build()
        return Retrofit.Builder()
            .baseUrl(ApiConfig.OPEN_METEO_BASE_URL)
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(OpenMeteoApi::class.java)
    }
}
