package com.luisamezcuadev.cimamx.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.luisamezcuadev.cimamx.MainActivity
import com.luisamezcuadev.cimamx.data.local.SettingsStore
import com.luisamezcuadev.cimamx.domain.model.WmoCodes
import com.luisamezcuadev.cimamx.ui.WeatherText
import java.time.Instant
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Widget de clima, estilo como el de la captura de referencia: a la
 * izquierda el lugar, la hora de actualización, la temperatura actual
 * grande y la descripción; a la derecha las próximas 5 horas, cada una
 * con su hora, su icono y su temperatura.
 *
 * No consulta la red ni pide ubicación: muestra el último lugar guardado
 * ([SettingsStore.lastPlace]) y el último clima guardado por el Worker
 * horario o por la app ([WidgetWeatherStore]). Al tocarlo abre la app.
 * Si no hay lugar guardado, muestra un texto discreto que invita a abrir
 * la app; si hay lugar pero aún no hay datos, muestra el lugar con "—°".
 */
class ClimaWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val placeTitle = SettingsStore(context).lastPlace()?.title
        val weather = WidgetWeatherStore.load(context)
        provideContent {
            GlanceTheme {
                ClimaWidgetContent(placeTitle, weather)
            }
        }
    }
}

/** Azul principal de la app (cielo en Glass.kt); más claro de noche para que se lea. */
private val AccentBlue = ColorProvider(
    day = Color(0xFF1B5FBF),
    night = Color(0xFF8DBBF5),
)

/** Hora en formato 12 h, como "8 p. m.", igual que en la captura. */
private val hourFormatter = DateTimeFormatter.ofPattern("h a", Locale.forLanguageTag("es-MX"))

@Composable
private fun ClimaWidgetContent(placeTitle: String?, weather: WidgetWeather?) {
    Box(
        modifier = GlanceModifier.fillMaxSize()
            .background(GlanceTheme.colors.surface)
            .appWidgetBackground()
            .clickable(actionStartActivity<MainActivity>()),
    ) {
        Column(modifier = GlanceModifier.fillMaxSize().padding(12.dp)) {
            if (placeTitle == null) {
                // Sin lugar guardado: texto discreto, sin error grande.
                Column(
                    modifier = GlanceModifier.fillMaxSize(),
                    verticalAlignment = Alignment.Vertical.CenterVertically,
                ) {
                    Text(
                        text = "CimaMX",
                        style = TextStyle(
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = GlanceTheme.colors.onSurface,
                        ),
                    )
                    Text(
                        text = "Abre la app para elegir un lugar",
                        style = TextStyle(
                            fontSize = 14.sp,
                            color = GlanceTheme.colors.secondary,
                        ),
                    )
                }
            } else {
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Vertical.CenterVertically,
                ) {
                    // Lado izquierdo: lugar, actualización, temperatura y descripción.
                    Column(modifier = GlanceModifier.defaultWeight()) {
                        Text(
                            text = "📍 $placeTitle",
                            style = TextStyle(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = GlanceTheme.colors.onSurface,
                            ),
                            maxLines = 1,
                        )
                        if (weather != null) {
                            Text(
                                text = WeatherText.updated(Instant.ofEpochMilli(weather.updatedAtMillis)),
                                style = TextStyle(
                                    fontSize = 11.sp,
                                    color = GlanceTheme.colors.secondary,
                                ),
                            )
                        }
                        Text(
                            text = WeatherText.temp(weather?.temperatureC),
                            style = TextStyle(
                                fontSize = 40.sp,
                                fontWeight = FontWeight.Bold,
                                color = AccentBlue,
                            ),
                        )
                        Text(
                            text = if (weather == null) {
                                "Abre la app para actualizar el clima"
                            } else {
                                "${WmoCodes.emoji(weather.weatherCode, weather.isDay)} ${WmoCodes.describe(weather.weatherCode)}"
                            },
                            style = TextStyle(
                                fontSize = 13.sp,
                                color = GlanceTheme.colors.onSurface,
                            ),
                            maxLines = 1,
                        )
                    }

                    // Lado derecho: próximas 5 horas, hora + icono + temperatura.
                    if (!weather?.hourly.isNullOrEmpty()) {
                        Row(
                            modifier = GlanceModifier.padding(start = 8.dp),
                            verticalAlignment = Alignment.Vertical.CenterVertically,
                        ) {
                            weather!!.hourly.forEach { hour ->
                                Column(
                                    modifier = GlanceModifier.padding(horizontal = 4.dp),
                                    horizontalAlignment = Alignment.Horizontal.CenterHorizontally,
                                ) {
                                    Text(
                                        text = hour.time.format(hourFormatter),
                                        style = TextStyle(
                                            fontSize = 11.sp,
                                            color = GlanceTheme.colors.onSurface,
                                        ),
                                        maxLines = 1,
                                    )
                                    Text(
                                        text = WmoCodes.emoji(hour.weatherCode, hour.isDay),
                                        style = TextStyle(fontSize = 18.sp),
                                    )
                                    Text(
                                        text = WeatherText.temp(hour.temperatureC),
                                        style = TextStyle(
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = GlanceTheme.colors.onSurface,
                                        ),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
