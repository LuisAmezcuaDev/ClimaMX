package com.luisamezcuadev.cimamx.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.luisamezcuadev.cimamx.MainActivity
import com.luisamezcuadev.cimamx.R
import com.luisamezcuadev.cimamx.domain.model.OpenMeteoWeather
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

/** Canales y notificaciones de los avisos y del resumen de clima. */
object WeatherNotifications {
    const val CHANNEL_ID = "climamx_alerts"
    private const val CHANNEL_NAME = "Avisos de clima"
    private const val CHANNEL_DESCRIPTION = "Avisos de lluvia probable y cambios bruscos de temperatura."
    private const val NOTIFICATION_ID_RAIN = 1001
    private const val NOTIFICATION_ID_TEMP = 1002

    /** Canal propio del resumen recurrente, para poder silenciarlo sin apagar los avisos. */
    const val SUMMARY_CHANNEL_ID = "climamx_resumen"
    private const val SUMMARY_CHANNEL_NAME = "Resumen del clima"
    private const val SUMMARY_CHANNEL_DESCRIPTION = "Resumen del clima actual cada hora, de 7:00 a 22:00."
    private const val NOTIFICATION_ID_SUMMARY = 1003

    /**
     * Azul principal de la app: el color superior del cielo por defecto en
     * SkyBackground (Glass.kt, skyColors: 0xFF1B5FBF). Se usa como acento de
     * las notificaciones. El literal no cabe en un Int con signo, Kotlin lo
     * trata como Long; .toInt() conserva los 32 bits que espera setColor().
     */
    private val ACCENT_COLOR = 0xFF1B5FBF.toInt()

    private val hourFormatter = DateTimeFormatter.ofPattern("HH:mm")

    fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channel = NotificationChannel(
            CHANNEL_ID,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply { description = CHANNEL_DESCRIPTION }
        manager.createNotificationChannel(channel)
        val summaryChannel = NotificationChannel(
            SUMMARY_CHANNEL_ID,
            SUMMARY_CHANNEL_NAME,
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply { description = SUMMARY_CHANNEL_DESCRIPTION }
        manager.createNotificationChannel(summaryChannel)
    }

    private fun openAppIntent(context: Context): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        return PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
    }

    /** Aviso de lluvia probable: hora con mayor probabilidad y su porcentaje. */
    fun notifyRain(context: Context, placeTitle: String, hour: LocalDateTime, probability: Int) {
        createChannel(context)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Va a llover")
            .setContentText("En $placeTitle hay $probability % de probabilidad de lluvia alrededor de las ${hour.format(hourFormatter)}.")
            .setColor(ACCENT_COLOR)
            .setColorized(true)
            .setContentIntent(openAppIntent(context))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(NOTIFICATION_ID_RAIN, notification)
    }

    /** Aviso de cambio brusco de temperatura entre hoy y mañana. */
    fun notifyTempChange(context: Context, placeTitle: String, todayMax: Double, tomorrowMax: Double) {
        createChannel(context)
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("Cambio brusco de temperatura")
            .setContentText(
                "En $placeTitle la máxima pasa de ${todayMax.roundToInt()}° hoy a ${tomorrowMax.roundToInt()}° mañana.",
            )
            .setColor(ACCENT_COLOR)
            .setColorized(true)
            .setContentIntent(openAppIntent(context))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(NOTIFICATION_ID_TEMP, notification)
    }

    /** Formato igual que ui/Format.kt: "9°" o "—" si falta el dato. */
    private fun tempText(v: Double?): String = v?.let { "${it.roundToInt()}°" } ?: "—"

    /**
     * Resumen recurrente: solo la temperatura actual. Título con la temperatura
     * (por ejemplo "9°", o "—" si falta el dato) y texto solo con el lugar.
     * Usa siempre el mismo ID (1003) para que cada resumen reemplace al anterior
     * y no se acumulen notificaciones. La ventana horaria (7:00 a 22:00) se
     * controla en el Worker, no aquí.
     */
    fun notifySummary(context: Context, placeTitle: String, weather: OpenMeteoWeather) {
        createChannel(context)
        val notification = NotificationCompat.Builder(context, SUMMARY_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(tempText(weather.current.temperatureC))
            .setContentText(placeTitle)
            .setColor(ACCENT_COLOR)
            .setColorized(true)
            .setContentIntent(openAppIntent(context))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(NOTIFICATION_ID_SUMMARY, notification)
    }
}
