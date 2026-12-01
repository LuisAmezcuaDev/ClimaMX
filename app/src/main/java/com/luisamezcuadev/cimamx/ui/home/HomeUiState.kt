package com.luisamezcuadev.cimamx.ui.home

import com.luisamezcuadev.cimamx.domain.model.ConaguaForecast
import com.luisamezcuadev.cimamx.domain.model.Coordinates
import com.luisamezcuadev.cimamx.domain.model.Discrepancy
import com.luisamezcuadev.cimamx.domain.model.ErrorReason
import com.luisamezcuadev.cimamx.domain.model.EstadoRef
import com.luisamezcuadev.cimamx.domain.model.Municipio
import com.luisamezcuadev.cimamx.domain.model.OpenMeteoWeather
import com.luisamezcuadev.cimamx.domain.model.ResolutionMethod
import com.luisamezcuadev.cimamx.domain.model.SourceState

enum class LocationMode { GPS, MANUAL }

enum class LocationStatus { Idle, NeedsPermission, PermissionDenied, ServicesDisabled, Locating, Failed, Ready }

data class PlaceInfo(
    val title: String,
    val coordinates: Coordinates,
    val municipio: Municipio?,
    val isGps: Boolean,
    val resolution: ResolutionMethod?,
    val distanceKm: Double?,
)

data class PickerState(
    val visible: Boolean = false,
    val loading: Boolean = false,
    val error: ErrorReason? = null,
    val estados: List<EstadoRef> = emptyList(),
    val selectedEstado: EstadoRef? = null,
    val municipios: List<Municipio> = emptyList(),
    val query: String = "",
)

data class HomeUiState(
    val mode: LocationMode = LocationMode.GPS,
    val locationStatus: LocationStatus = LocationStatus.Idle,
    val place: PlaceInfo? = null,
    val openMeteo: SourceState<OpenMeteoWeather> = SourceState.Loading,
    val conagua: SourceState<ConaguaForecast> = SourceState.Loading,
    val discrepancies: List<Discrepancy> = emptyList(),
    val isRefreshing: Boolean = false,
    val picker: PickerState = PickerState(),
    /** Avisos de clima: por defecto ambos activados (ver SettingsStore). */
    val rainAlertsEnabled: Boolean = true,
    val tempAlertsEnabled: Boolean = true,
    /** Resumen recurrente del clima cada hora. Por defecto activado. */
    val summaryEnabled: Boolean = true,
)