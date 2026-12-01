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
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.defaultWeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.luisamezcuadev.cimamx.MainActivity
import com.luisamezcuadev.cimamx.data.local.SettingsStore
import com.luisamezcuadev.cimamx.domain.model.WmoCodes
import com.luisamezcuadev.cimamx.ui.WeatherText
import java.time.Instant

/**
 * Widget detallado de clima (un solo tamaño, mediano).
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
            .clickable(actionStartActivity<MainActivity>()),
    ) {
        Column(modifier = GlanceModifier.fillMaxSize().padding(16.dp)) {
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
                // Lugar y hora de última actualización.
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Vertical.CenterVertically,
                ) {
                    Text(
                        text = placeTitle,
                        modifier = GlanceModifier.defaultWeight(),
                        style = TextStyle(
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = GlanceTheme.colors.onSurface,
                        ),
                        maxLines = 1,
                    )
                    if (weather != null) {
                        Text(
                            text = "Actualizado ${WeatherText.updated(Instant.ofEpochMilli(weather.updatedAtMillis))}",
                            style = TextStyle(
                                fontSize = 12.sp,
                                color = GlanceTheme.colors.secondary,
                            ),
                        )
                    }
                }

                // Temperatura actual grande, con descripción, máxima/mínima y lluvia.
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Vertical.CenterVertically,
                ) {
                    Text(
                        text = WeatherText.temp(weather?.temperatureC),
                        style = TextStyle(
                            fontSize = 46.sp,
                            fontWeight = FontWeight.Bold,
                            color = AccentBlue,
                        ),
                    )
                    Column(modifier = GlanceModifier.padding(start = 12.dp).defaultWeight()) {
                        Text(
                            text = if (weather == null) {
                                "Abre la app para actualizar el clima"
                            } else {
                                "${WmoCodes.emoji(weather.weatherCode)} ${WmoCodes.describe(weather.weatherCode)}"
                            },
                            style = TextStyle(
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = GlanceTheme.colors.onSurface,
                            ),
                            maxLines = 1,
                        )
                        Text(
                            text = "Máx ${WeatherText.temp(weather?.tempMaxC)} · Mín ${WeatherText.temp(weather?.tempMinC)}",
                            style = TextStyle(
                                fontSize = 14.sp,
                                color = GlanceTheme.colors.onSurface,
                            ),
                        )
                        Text(
                            text = "Lluvia ${WeatherText.percent(weather?.rainProbability)} en las próximas 6 h",
                            style = TextStyle(
                                fontSize = 14.sp,
                                color = GlanceTheme.colors.onSurface,
                            ),
                        )
                    }
                }
            }
        }
    }
}
