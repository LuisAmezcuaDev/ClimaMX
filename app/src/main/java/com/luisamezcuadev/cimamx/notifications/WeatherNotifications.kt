package com.luisamezcuadev.cimamx.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.luisamezcuadev.cimamx.MainActivity
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.roundToInt

/** Canal y notificaciones de los avisos de clima. */
object WeatherNotifications {
    const val CHANNEL_ID = "climamx_alerts"
    private const val CHANNEL_NAME = "Avisos de clima"
    private const val CHANNEL_DESCRIPTION = "Avisos de lluvia probable y cambios bruscos de temperatura."
    private const val NOTIFICATION_ID_RAIN = 1001
    private const val NOTIFICATION_ID_TEMP = 1002

    private val hourFormatter = DateTimeFormatter.ofPattern("HH:mm")

    fun createChannel(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            CHANNEL_NAME,
            NotificationManager.IMPORTANCE_DEFAULT,
        ).apply { description = CHANNEL_DESCRIPTION }
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.createNotificationChannel(channel)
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
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Va a llover")
            .setContentText("En $placeTitle hay $probability % de probabilidad de lluvia alrededor de las ${hour.format(hourFormatter)}.")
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
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Cambio brusco de temperatura")
            .setContentText(
                "En $placeTitle la máxima pasa de ${todayMax.roundToInt()}° hoy a ${tomorrowMax.roundToInt()}° mañana.",
            )
            .setContentIntent(openAppIntent(context))
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(NOTIFICATION_ID_TEMP, notification)
    }
}
