package com.luisamezcuadev.cimamx.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.luisamezcuadev.cimamx.core.normalizeForMatch
import com.luisamezcuadev.cimamx.domain.model.EstadoRef
import com.luisamezcuadev.cimamx.domain.model.Municipio
import com.luisamezcuadev.cimamx.domain.model.ResolutionMethod
import com.luisamezcuadev.cimamx.ui.userMessage
import kotlin.math.roundToInt
import androidx.compose.ui.graphics.Color

@Composable
fun LocationHeader(
    place: PlaceInfo?,
    mode: LocationMode,
    isRefreshing: Boolean,
    canRefresh: Boolean,
    onRefresh: () -> Unit,
    onPick: () -> Unit,
    onUseGps: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            place?.title ?: "CimaMX",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
        )
        val detail = when {
            mode == LocationMode.MANUAL -> "✋ Municipio elegido manualmente"
            place?.resolution == ResolutionMethod.NAME_MATCH -> "📍 Ubicación GPS · municipio detectado por nombre"
            place?.resolution == ResolutionMethod.NEAREST_POINT ->
                "📍 Ubicación GPS · municipio detectado por cercanía (≈ ${place.distanceKm?.roundToInt() ?: "?"} km). Si no es el tuyo, elígelo manualmente."
            else -> "📍 Ubicación GPS"
        }
        Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClick = onPick) { Text("Elegir municipio") }
            if (mode == LocationMode.MANUAL) OutlinedButton(onClick = onUseGps) { Text("Mi ubicación") }
        }
        TextButton(onClick = onRefresh, enabled = canRefresh && !isRefreshing) {
            Text(if (isRefreshing) "Actualizando…" else "Actualizar")
        }
    }
}

@Composable
fun PermissionCard(
    permanentlyDenied: Boolean,
    onAllow: () -> Unit,
    onOpenSettings: () -> Unit,
    onPickManual: () -> Unit,
) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("📍 Usar tu ubicación", style = MaterialTheme.typography.titleMedium)
            Text(
                "CimaMX necesita tu ubicación para mostrar el clima de donde estás y encontrar tu municipio. " +
                        "Basta con la ubicación aproximada y solo se usa mientras la app está abierta. " +
                        "A Open-Meteo se le envían coordenadas aproximadas para consultar el pronóstico.",
                style = MaterialTheme.typography.bodyMedium,
            )
            if (permanentlyDenied) {
                Text(
                    "El permiso está bloqueado. Puedes activarlo en los ajustes de la app.",
                    style = MaterialTheme.typography.bodySmall,
                )
                Button(onClick = onOpenSettings) { Text("Abrir ajustes") }
            } else {
                Button(onClick = onAllow) { Text("Permitir ubicación") }
            }
            OutlinedButton(onClick = onPickManual) { Text("Elegir municipio manualmente") }
        }
    }
}

@Composable
fun ServicesDisabledCard(onOpenSettings: () -> Unit, onPickManual: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("📡 La ubicación del teléfono está apagada", style = MaterialTheme.typography.titleMedium)
            Text("Actívala para usar tu posición actual, o elige un municipio a mano.", style = MaterialTheme.typography.bodyMedium)
            Button(onClick = onOpenSettings) { Text("Activar ubicación") }
            OutlinedButton(onClick = onPickManual) { Text("Elegir municipio manualmente") }
        }
    }
}

@Composable
fun LocationFailedCard(onRetry: () -> Unit, onPickManual: () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("No se pudo obtener tu ubicación", style = MaterialTheme.typography.titleMedium)
            Text("Prueba en un lugar con mejor señal o elige un municipio a mano.", style = MaterialTheme.typography.bodyMedium)
            Button(onClick = onRetry) { Text("Reintentar") }
            OutlinedButton(onClick = onPickManual) { Text("Elegir municipio manualmente") }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocationPickerSheet(
    picker: PickerState,
    onDismiss: () -> Unit,
    onPickEstado: (EstadoRef) -> Unit,
    onBack: () -> Unit,
    onQueryChange: (String) -> Unit,
    onPickMunicipio: (Municipio) -> Unit,
    onRetry: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF14203A),
        contentColor = Color.White,
    ) {
        Column(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            val estado = picker.selectedEstado
            Text(
                if (estado == null) "Elige un estado" else "Municipios de ${estado.nombre}",
                style = MaterialTheme.typography.titleLarge,
            )
            if (estado != null) {
                TextButton(onClick = onBack) { Text("← Cambiar de estado") }
                OutlinedTextField(
                    value = picker.query,
                    onValueChange = onQueryChange,
                    label = { Text("Buscar municipio") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            when {
                picker.loading -> Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        CircularProgressIndicator()
                        Text("Cargando catálogo de CONAGUA…", style = MaterialTheme.typography.bodySmall)
                    }
                }
                picker.error != null -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(picker.error.userMessage(), style = MaterialTheme.typography.bodyMedium)
                    Button(onClick = onRetry) { Text("Reintentar") }
                }
                estado == null -> LazyColumn(Modifier.heightIn(max = 480.dp)) {
                    items(picker.estados, key = { it.ides }) { e ->
                        ListItem(headlineContent = { Text(e.nombre) }, modifier = Modifier.clickable { onPickEstado(e) })
                    }
                }
                else -> {
                    val q = picker.query.normalizeForMatch()
                    val filtered = if (q.isBlank()) picker.municipios
                    else picker.municipios.filter { it.nombre.normalizeForMatch().contains(q) }
                    LazyColumn(Modifier.heightIn(max = 480.dp)) {
                        items(filtered, key = { "${it.ides}-${it.idmun}" }) { m ->
                            ListItem(headlineContent = { Text(m.nombre) }, modifier = Modifier.clickable { onPickMunicipio(m) })
                        }
                    }
                }
            }
        }
    }
}