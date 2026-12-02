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
import androidx.glance.appwidget.cornerRadius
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

/**
 * Widget compacto de una sola fila y bordes circulares: a la izquierda
 * la temperatura actual grande, el lugar y la descripción; a la derecha
 * las próximas 5 horas, cada una con su hora, su icono y su temperatura.
 * Las horas van en formato 24 h ("20:00") para que quepan las 5 en una fila.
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

@Composable
private fun ClimaWidgetContent(placeTitle: String?, weather: WidgetWeather?) {
    Box(
        modifier = GlanceModifier.fillMaxSize()
            .background(GlanceTheme.colors.surface)
            .appWidgetBackground()
            .cornerRadius(16.dp)
            .clickable(actionStartActivity<MainActivity>()),
    ) {
        Column(
            modifier = GlanceModifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 4.dp),
            verticalAlignment = Alignment.Vertical.CenterVertically,
        ) {
            if (placeTitle == null) {
                // Sin lugar guardado: texto discreto, sin error grande.
                Text(
                    text = "CimaMX",
                    style = TextStyle(
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = GlanceTheme.colors.onSurface,
                    ),
                )
                Text(
                    text = "Abre la app para elegir un lugar",
                    style = TextStyle(
                        fontSize = 12.sp,
                        color = GlanceTheme.colors.secondary,
                    ),
                )
            } else {
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Vertical.CenterVertically,
                ) {
                    // Temperatura actual grande.
                    Text(
                        text = WeatherText.temp(weather?.temperatureC),
                        style = TextStyle(
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold,
                            color = AccentBlue,
                        ),
                    )
                    // Lugar y descripción.
                    Column(
                        modifier = GlanceModifier.defaultWeight().padding(start = 8.dp),
                    ) {
                        Text(
                            text = "📍 $placeTitle",
                            style = TextStyle(
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = GlanceTheme.colors.onSurface,
                            ),
                            maxLines = 1,
                        )
                        Text(
                            text = if (weather == null) {
                                "Abre la app para actualizar el clima"
                            } else {
                                "${WmoCodes.emoji(weather.weatherCode, weather.isDay)} ${WmoCodes.describe(weather.weatherCode)}"
                            },
                            style = TextStyle(
                                fontSize = 11.sp,
                                color = GlanceTheme.colors.onSurface,
                            ),
                            maxLines = 1,
                        )
                    }

                    // Próximas 5 horas, hora + icono + temperatura.
                    if (!weather?.hourly.isNullOrEmpty()) {
                        Row(
                            modifier = GlanceModifier.padding(start = 8.dp),
                            verticalAlignment = Alignment.Vertical.CenterVertically,
                        ) {
                            weather!!.hourly.forEach { hour ->
                                Column(
                                    modifier = GlanceModifier.padding(horizontal = 3.dp),
                                    horizontalAlignment = Alignment.Horizontal.CenterHorizontally,
                                ) {
                                    Text(
                                        text = WeatherText.hour(hour.time),
                                        style = TextStyle(
                                            fontSize = 10.sp,
                                            color = GlanceTheme.colors.onSurface,
                                        ),
                                        maxLines = 1,
                                    )
                                    Text(
                                        text = WmoCodes.emoji(hour.weatherCode, hour.isDay),
                                        style = TextStyle(fontSize = 14.sp),
                                    )
                                    Text(
                                        text = WeatherText.temp(hour.temperatureC),
                                        style = TextStyle(
                                            fontSize = 11.sp,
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
