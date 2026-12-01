package com.luisamezcuadev.cimamx.ui.glass

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.luisamezcuadev.cimamx.domain.model.WeatherKind

/**
 * Esquema de colores "cristal": superficies translúcidas oscuras y texto blanco.
 * Con esto, los Card, botones y textos existentes se ven como vidrio sin tocarlos.
 */
@Composable
fun GlassTheme(content: @Composable () -> Unit) {
    val white = Color.White
    val pane = Color.Black.copy(alpha = 0.22f)
    val scheme = MaterialTheme.colorScheme.copy(
        primary = white.copy(alpha = 0.92f),
        onPrimary = Color(0xFF0B2A5B),
        background = Color.Transparent,
        onBackground = white,
        surface = Color.Transparent,
        onSurface = white,
        onSurfaceVariant = white.copy(alpha = 0.72f),
        surfaceVariant = pane,
        surfaceContainerLowest = pane,
        surfaceContainerLow = pane,
        surfaceContainer = pane,
        surfaceContainerHigh = pane,
        surfaceContainerHighest = pane,
        secondaryContainer = white.copy(alpha = 0.22f),
        onSecondaryContainer = white,
        tertiaryContainer = Color(0xFFFFB300).copy(alpha = 0.32f),
        onTertiaryContainer = white,
        errorContainer = Color(0xFFD32F2F).copy(alpha = 0.50f),
        onErrorContainer = white,
        outline = white.copy(alpha = 0.45f),
        outlineVariant = white.copy(alpha = 0.25f),
    )
    MaterialTheme(
        colorScheme = scheme,
        typography = MaterialTheme.typography,
        shapes = Shapes(medium = RoundedCornerShape(24.dp), large = RoundedCornerShape(28.dp)),
        content = content,
    )
}

/** Tarjeta con aspecto de vidrio: base translúcida, brillo superior y borde de luz. */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(24.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier
            .clip(shape)
            .background(Color.Black.copy(alpha = 0.20f))
            .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.20f), Color.White.copy(alpha = 0.04f))))
            .border(
                1.dp,
                Brush.linearGradient(listOf(Color.White.copy(alpha = 0.60f), Color.White.copy(alpha = 0.08f), Color.White.copy(alpha = 0.30f))),
                shape,
            ),
        content = content,
    )
}

/** Fondo de cielo que cambia con el clima y con día/noche. */
@Composable
fun SkyBackground(
    kind: WeatherKind?,
    isDay: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val (top, bottom) = skyColors(kind, isDay, isSystemInDarkTheme())
    val topAnimated by animateColorAsState(top, tween(800), label = "skyTop")
    val bottomAnimated by animateColorAsState(bottom, tween(800), label = "skyBottom")
    Box(
        modifier.fillMaxSize().background(Brush.verticalGradient(listOf(topAnimated, bottomAnimated))),
        content = content,
    )
}

private fun skyColors(kind: WeatherKind?, isDay: Boolean, dark: Boolean): Pair<Color, Color> {
    val wet = kind == WeatherKind.RAIN || kind == WeatherKind.HEAVY_RAIN || kind == WeatherKind.DRIZZLE
    val (top, bottom) = when {
        !isDay && (wet || kind == WeatherKind.THUNDER) -> 0xFF151A2C to 0xFF2A3350
        !isDay -> 0xFF0B1026 to 0xFF1D2B53
        kind == WeatherKind.THUNDER -> 0xFF2A2447 to 0xFF4A4373
        wet -> 0xFF35445B to 0xFF5A6D87
        kind == WeatherKind.CLOUDY || kind == WeatherKind.FOG -> 0xFF566A85 to 0xFF8499B3
        kind == WeatherKind.SNOW -> 0xFF6C84A3 to 0xFFA9BCD3
        else -> 0xFF1B5FBF to 0xFF4B93E6
    }
    val t = Color(top)
    val b = Color(bottom)
    return if (dark) lerp(t, Color.Black, 0.30f) to lerp(b, Color.Black, 0.30f) else t to b
}

/** Selector de dos o más opciones con estilo cristal. */
@Composable
fun GlassSegmented(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(50)
    Row(
        modifier
            .clip(shape)
            .background(Color.Black.copy(alpha = 0.22f))
            .border(1.dp, Color.White.copy(alpha = 0.30f), shape)
            .padding(4.dp),
    ) {
        options.forEachIndexed { i, label ->
            val selected = i == selectedIndex
            Box(
                Modifier
                    .weight(1f)
                    .clip(shape)
                    .background(if (selected) Color.White.copy(alpha = 0.28f) else Color.Transparent)
                    .clickable { onSelect(i) }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(label, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
            }
        }
    }
}