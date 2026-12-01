package com.luisamezcuadev.cimamx.notifications

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.luisamezcuadev.cimamx.core.ApiConfig
import com.luisamezcuadev.cimamx.core.WeatherException
import com.luisamezcuadev.cimamx.data.local.SettingsStore
import com.luisamezcuadev.cimamx.data.remote.openmeteo.OpenMeteoApi
import com.luisamezcuadev.cimamx.data.remote.openmeteo.toDomain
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
        // Modo prueba manual ("Probar ahora"): fuerza el resumen aunque sea
        // de noche y aunque el resumen esté apagado. Los avisos de lluvia y
        // temperatura siguen con sus reglas y su límite de 1 por día.
        val forceTest = inputData.getBoolean(WeatherAlertScheduler.KEY_FORCE_TEST, false)
        val settings = SettingsStore(applicationContext)
        if (!forceTest && !settings.rainAlertsEnabled && !settings.tempAlertsEnabled && !settings.summaryEnabled) {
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
            // En modo prueba no se reintenta en bucle: si no se pudo obtener
            // el clima, no se notifica nada y el trabajo termina.
            if (forceTest) return Result.success()
            return when (e) {
                // Errores de red o del servidor: reintentar más tarde.
                is IOException, is HttpException -> Result.retry()
                // Errores de parseo o de datos: no reintentar en bucle.
                is SerializationException, is WeatherException -> Result.success()
                else -> Result.success()
            }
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
        // funcionando de noche. En modo prueba se fuerza el resumen aunque
        // sea de noche y aunque summaryEnabled esté apagado.
        if (forceTest) {
            WeatherNotifications.notifySummary(applicationContext, place.title, weather)
        } else if (settings.summaryEnabled) {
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
