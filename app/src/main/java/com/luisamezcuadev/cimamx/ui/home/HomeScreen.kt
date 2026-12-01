package com.luisamezcuadev.cimamx.ui.home

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.luisamezcuadev.cimamx.domain.model.ConaguaForecast
import com.luisamezcuadev.cimamx.domain.model.OpenMeteoWeather
import com.luisamezcuadev.cimamx.domain.model.SourceState
import com.luisamezcuadev.cimamx.domain.model.WeatherKind
import com.luisamezcuadev.cimamx.domain.model.WeatherSource
import com.luisamezcuadev.cimamx.ui.WeatherText
import com.luisamezcuadev.cimamx.ui.components.DailyChartCard
import com.luisamezcuadev.cimamx.ui.components.DayPair
import com.luisamezcuadev.cimamx.ui.components.HourlyChartCard
import com.luisamezcuadev.cimamx.ui.glass.GlassCard
import com.luisamezcuadev.cimamx.ui.glass.GlassSegmented
import com.luisamezcuadev.cimamx.ui.glass.GlassTheme
import com.luisamezcuadev.cimamx.ui.glass.SkyBackground
import com.luisamezcuadev.cimamx.ui.userMessage

private fun Context.hasLocationPermission(): Boolean =
    ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

/** En Android 12 o anterior el permiso de notificaciones no existe: siempre está concedido. */
private fun Context.hasNotificationPermission(): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    } else true

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
fun HomeScreen(viewModel: HomeViewModel) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var hasPermission by remember { mutableStateOf(context.hasLocationPermission()) }
    var permanentlyDenied by remember { mutableStateOf(false) }
    var hasNotificationPermission by remember { mutableStateOf(context.hasNotificationPermission()) }
    var notificationPermanentlyDenied by remember { mutableStateOf(false) }
    var showNotificationExplanation by rememberSaveable { mutableStateOf(false) }
    var notificationDeniedNotice by rememberSaveable { mutableStateOf(false) }
    var pendingAlertToggle by rememberSaveable { mutableStateOf<String?>(null) } // "rain", "temp", "summary" o "test"
    var modeIndex by rememberSaveable { mutableStateOf(0) } // 0 = por hora, 1 = por día

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions(),
    ) { result ->
        val granted = result.values.any { it }
        hasPermission = granted
        val activity = context.findActivity()
        permanentlyDenied = !granted && activity != null &&
                !ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.ACCESS_COARSE_LOCATION)
        viewModel.onPermissionResult(granted)
    }
    val requestPermission: () -> Unit = {
        permissionLauncher.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
    }
    // Permiso de notificaciones: primero se muestra la explicación en la UI y solo
    // al pulsar "Activar avisos" se lanza el diálogo del sistema.
    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        hasNotificationPermission = granted
        showNotificationExplanation = false
        if (granted) {
            notificationDeniedNotice = false
            notificationPermanentlyDenied = false
            when (pendingAlertToggle) {
                "rain" -> viewModel.setRainAlertsEnabled(true)
                "temp" -> viewModel.setTempAlertsEnabled(true)
                "summary" -> viewModel.setSummaryEnabled(true)
                // "Probar ahora": solo se corre la prueba después de conceder el permiso.
                "test" -> viewModel.testAlerts()
            }
        } else {
            notificationDeniedNotice = true
            val activity = context.findActivity()
            notificationPermanentlyDenied = activity != null &&
                    !ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.POST_NOTIFICATIONS)
        }
        pendingAlertToggle = null
    }
    val requestNotificationPermission: (String) -> Unit = { toggle ->
        pendingAlertToggle = toggle
        showNotificationExplanation = true
    }
    val openAppSettings: () -> Unit = {
        context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)))
    }
    val openLocationSettings: () -> Unit = {
        context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
    }

    LaunchedEffect(Unit) { viewModel.start(hasPermission) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        val now = context.hasLocationPermission()
        if (now != hasPermission) {
            hasPermission = now
            if (now) permanentlyDenied = false
            viewModel.onPermissionResult(now)
        }
        // Si el permiso de notificaciones se concedió en Ajustes, se refleja al volver.
        val nowNotif = context.hasNotificationPermission()
        if (nowNotif != hasNotificationPermission) {
            hasNotificationPermission = nowNotif
            if (nowNotif) {
                notificationDeniedNotice = false
                notificationPermanentlyDenied = false
            }
        }
        viewModel.onResume()
    }

    val openMeteoData = (state.openMeteo as? SourceState.Success<OpenMeteoWeather>)
    val conaguaData = (state.conagua as? SourceState.Success<ConaguaForecast>)
    val omDays = openMeteoData?.data?.daily.orEmpty()
    val cgDays = conaguaData?.data?.days.orEmpty()
    val dayPairs = (omDays.map { it.date } + cgDays.map { it.date }).distinct().sorted().map { d ->
        DayPair(d, omDays.firstOrNull { it.date == d }, cgDays.firstOrNull { it.date == d })
    }
    val current = openMeteoData?.data?.current

    SkyBackground(
        kind = current?.weatherCode?.let { WeatherKind.fromWmo(it) },
        isDay = current?.isDay ?: true,
    ) {
        GlassTheme {
            Scaffold(containerColor = Color.Transparent, contentColor = Color.White) { padding ->
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(padding),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item("header") {
                        LocationHeader(
                            place = state.place,
                            mode = state.mode,
                            isRefreshing = state.isRefreshing,
                            canRefresh = state.mode == LocationMode.MANUAL || hasPermission,
                            onRefresh = viewModel::refresh,
                            onPick = viewModel::openPicker,
                            onUseGps = {
                                viewModel.useGps(hasPermission)
                                if (!hasPermission) requestPermission()
                            },
                        )
                    }

                    if (state.mode == LocationMode.GPS) {
                        when (state.locationStatus) {
                            LocationStatus.NeedsPermission, LocationStatus.PermissionDenied -> item("permission") {
                                PermissionCard(
                                    permanentlyDenied = permanentlyDenied,
                                    onAllow = requestPermission,
                                    onOpenSettings = openAppSettings,
                                    onPickManual = viewModel::openPicker,
                                )
                            }
                            LocationStatus.ServicesDisabled -> item("services") {
                                ServicesDisabledCard(onOpenSettings = openLocationSettings, onPickManual = viewModel::openPicker)
                            }
                            LocationStatus.Failed -> item("failed") {
                                LocationFailedCard(onRetry = viewModel::refresh, onPickManual = viewModel::openPicker)
                            }
                            LocationStatus.Locating -> if (state.place == null) item("locating") {
                                LoadingCard("Obteniendo tu ubicación…")
                            }
                            else -> Unit
                        }
                    }

                    if (state.place != null) {
                        item("current") {
                            when (val om = state.openMeteo) {
                                SourceState.Loading -> LoadingCard("Consultando ${WeatherSource.OPEN_METEO.label}…")
                                is SourceState.Failure -> SourceMessageCard(
                                    WeatherSource.OPEN_METEO,
                                    "No disponible: ${om.reason.userMessage()}",
                                    onRetry = viewModel::refresh,
                                )
                                is SourceState.Success -> CurrentCard(om.data, om.updatedAt)
                            }
                        }

                        item("mode") {
                            GlassSegmented(
                                options = listOf("Por hora", "Por día"),
                                selectedIndex = modeIndex,
                                onSelect = { modeIndex = it },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }

                        if (modeIndex == 0) {
                            val hourly = openMeteoData?.data?.hourly.orEmpty()
                            if (hourly.isNotEmpty()) item("hourly") { HourlyChartCard(hourly) }
                        } else {
                            when (val cg = state.conagua) {
                                SourceState.Loading -> item("conagua-loading") {
                                    LoadingCard("Consultando ${WeatherSource.CONAGUA.label}…")
                                }
                                is SourceState.Failure -> item("conagua-error") {
                                    SourceMessageCard(
                                        WeatherSource.CONAGUA,
                                        "No disponible: ${cg.reason.userMessage()} Se muestran solo los datos de Open-Meteo.",
                                        onRetry = viewModel::refresh,
                                    )
                                }
                                is SourceState.Success -> if (cg.stale) item("conagua-stale") {
                                    SourceMessageCard(
                                        WeatherSource.CONAGUA,
                                        "No se pudo actualizar. Se muestran datos guardados de las ${WeatherText.updated(cg.updatedAt)}.",
                                        isError = false,
                                    )
                                }
                            }
                            if (dayPairs.isNotEmpty()) item("daily") { DailyChartCard(dayPairs) }
                            if (state.discrepancies.isNotEmpty()) item("discrepancies") { DiscrepancyCard(state.discrepancies) }
                        }
                    }

                    item("alerts") {
                        NotificationSettingsCard(
                            rainEnabled = state.rainAlertsEnabled,
                            tempEnabled = state.tempAlertsEnabled,
                            summaryEnabled = state.summaryEnabled,
                            notificationsGranted = hasNotificationPermission,
                            showDeniedNotice = notificationDeniedNotice,
                            onRainChange = viewModel::setRainAlertsEnabled,
                            onTempChange = viewModel::setTempAlertsEnabled,
                            onSummaryChange = viewModel::setSummaryEnabled,
                            onRequestPermission = requestNotificationPermission,
                            onOpenSettings = openAppSettings,
                            onTest = viewModel::testAlerts,
                        )
                    }

                    if (showNotificationExplanation) {
                        item("notification-explanation") {
                            GlassCard(Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                    Text(
                                        "🔔 Activar avisos de clima",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                    )
                                    Text(
                                        "Te avisaremos aunque la app esté cerrada: si hay 60 % o más de probabilidad " +
                                                "de lluvia en las próximas 6 horas, o si la máxima cambia 8 °C o más " +
                                                "entre hoy y mañana. Como máximo un aviso de cada tipo al día, y puedes " +
                                                "apagar cada uno por separado en la tarjeta de avisos. También puedes " +
                                                "activar un resumen del clima cada hora, de 7:00 a 22:00, con la " +
                                                "temperatura actual y la máxima y mínima de hoy.",
                                        style = MaterialTheme.typography.bodyMedium,
                                    )
                                    if (notificationPermanentlyDenied) {
                                        Text(
                                            "El permiso está bloqueado. Puedes activarlo en los ajustes de la app.",
                                            style = MaterialTheme.typography.bodySmall,
                                        )
                                        Button(onClick = openAppSettings) { Text("Abrir ajustes") }
                                    } else {
                                        Button(onClick = { notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }) {
                                            Text("Activar avisos")
                                        }
                                    }
                                    TextButton(onClick = { showNotificationExplanation = false; pendingAlertToggle = null }) {
                                        Text("Ahora no")
                                    }
                                }
                            }
                        }
                    }

                    item("footer") { AttributionFooter() }
                }
            }

            if (state.picker.visible) {
                LocationPickerSheet(
                    picker = state.picker,
                    onDismiss = viewModel::closePicker,
                    onPickEstado = viewModel::pickEstado,
                    onBack = viewModel::backToEstados,
                    onQueryChange = viewModel::setQuery,
                    onPickMunicipio = viewModel::selectMunicipio,
                    onRetry = viewModel::retryPicker,
                )
            }
        }
    }
}