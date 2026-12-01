package com.luisamezcuadev.cimamx.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.luisamezcuadev.cimamx.ui.glass.GlassCard

/**
 * Panel de avisos de clima: tres interruptores, en este orden: lluvia, cambio
 * brusco de temperatura y resumen recurrente. Si el permiso de notificaciones
 * no está concedido, al activar uno primero se muestra la explicación
 * (onRequestPermission), no se pide el permiso del sistema directamente.
 */
@Composable
fun NotificationSettingsCard(
    rainEnabled: Boolean,
    tempEnabled: Boolean,
    summaryEnabled: Boolean,
    notificationsGranted: Boolean,
    showDeniedNotice: Boolean,
    onRainChange: (Boolean) -> Unit,
    onTempChange: (Boolean) -> Unit,
    onSummaryChange: (Boolean) -> Unit,
    /** Se llama con "rain", "temp", "summary" o "test": es lo que el usuario intentó activar. */
    onRequestPermission: (String) -> Unit,
    onOpenSettings: () -> Unit,
    /** Prueba manual: corre el trabajo una sola vez. Solo se llama con el permiso concedido; si no, se pide primero con onRequestPermission("test"). */
    onTest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    GlassCard(modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Avisos de clima", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(
                "Te avisamos aunque la app esté cerrada, con el último lugar que consultaste.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            AlertRow(
                title = "Lluvia probable",
                description = "Si hay 60 % o más de probabilidad de lluvia en las próximas 6 horas.",
                checked = rainEnabled,
                onCheckedChange = { enabled ->
                    if (enabled && !notificationsGranted) onRequestPermission("rain") else onRainChange(enabled)
                },
            )
            AlertRow(
                title = "Cambio brusco de temperatura",
                description = "Si la temperatura máxima tiene cambios altos entre hoy y mañana.",
                checked = tempEnabled,
                onCheckedChange = { enabled ->
                    if (enabled && !notificationsGranted) onRequestPermission("temp") else onTempChange(enabled)
                },
            )
            AlertRow(
                title = "Resumen del clima cada hora",
                description = "Te muestra la temperatura actual y la máxima y mínima de hoy, de 7:00 a 22:00.",
                checked = summaryEnabled,
                onCheckedChange = { enabled ->
                    if (enabled && !notificationsGranted) onRequestPermission("summary") else onSummaryChange(enabled)
                },
            )
            if (showDeniedNotice && !notificationsGranted) {
                Text(
                    "No recibirás avisos hasta que lo actives en Ajustes.",
                    style = MaterialTheme.typography.bodySmall,
                )
                TextButton(onClick = onOpenSettings) { Text("Abrir ajustes") }
            }
            Text(
                "Corre el trabajo una vez y te manda el resumen aunque sea de noche.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(
                onClick = {
                    if (!notificationsGranted) onRequestPermission("test") else onTest()
                },
            ) { Text("Probar ahora") }
        }
    }
}

@Composable
private fun AlertRow(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
            Text(
                description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
