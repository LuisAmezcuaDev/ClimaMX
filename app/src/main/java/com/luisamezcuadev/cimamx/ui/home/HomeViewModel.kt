package com.luisamezcuadev.cimamx.ui.home

import android.content.Context
import androidx.glance.appwidget.updateAll
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.luisamezcuadev.cimamx.core.toErrorReason
import com.luisamezcuadev.cimamx.data.local.LastPlace
import com.luisamezcuadev.cimamx.data.local.SettingsStore
import com.luisamezcuadev.cimamx.notifications.WeatherAlertScheduler
import com.luisamezcuadev.cimamx.widget.ClimaWidget
import com.luisamezcuadev.cimamx.widget.WidgetWeatherStore
import com.luisamezcuadev.cimamx.domain.model.ConaguaForecast
import com.luisamezcuadev.cimamx.domain.model.Coordinates
import com.luisamezcuadev.cimamx.domain.model.ErrorReason
import com.luisamezcuadev.cimamx.domain.model.EstadoRef
import com.luisamezcuadev.cimamx.domain.model.Municipio
import com.luisamezcuadev.cimamx.domain.model.OpenMeteoWeather
import com.luisamezcuadev.cimamx.domain.model.SourceState
import com.luisamezcuadev.cimamx.domain.repository.ConaguaRepository
import com.luisamezcuadev.cimamx.domain.repository.LocationRepository
import com.luisamezcuadev.cimamx.domain.repository.OpenMeteoRepository
import com.luisamezcuadev.cimamx.domain.usecase.SourceComparator
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val location: LocationRepository,
    private val openMeteo: OpenMeteoRepository,
    private val conagua: ConaguaRepository,
    private val settings: SettingsStore,
    @ApplicationContext private val appContext: Context,
) : ViewModel() {

    private val _state = MutableStateFlow(
        HomeUiState(
            mode = if (settings.useGps) LocationMode.GPS else LocationMode.MANUAL,
            rainAlertsEnabled = settings.rainAlertsEnabled,
            tempAlertsEnabled = settings.tempAlertsEnabled,
            summaryEnabled = settings.summaryEnabled,
        ),
    )
    val state: StateFlow<HomeUiState> = _state.asStateFlow()

    private var loadJob: Job? = null
    private var pickerJob: Job? = null
    private var started = false
    private var permissionGranted = false
    private var lastFix: Pair<Coordinates, Long>? = null

    // ---- Ciclo de vida y permisos ---------------------------------------------------------

    fun start(hasPermission: Boolean) {
        if (started) return
        started = true
        permissionGranted = hasPermission
        if (_state.value.mode == LocationMode.MANUAL) {
            val saved = settings.manualSelection()
            if (saved != null) {
                loadSavedManual(saved.first, saved.second)
                return
            }
            _state.update { it.copy(mode = LocationMode.GPS) }
        }
        // Al abrir, mostrar al instante el último lugar guardado, sin esperar
        // al GPS fresco: el título aparece de inmediato y el clima se carga
        // con esas coordenadas. El GPS se comprueba después, en segundo plano.
        val savedPlace = settings.lastPlace()
        if (savedPlace != null) {
            loadInstantSavedPlace(savedPlace, hasPermission)
            return
        }
        if (hasPermission) loadGps(forceLocation = false)
        else _state.update { it.copy(locationStatus = LocationStatus.NeedsPermission) }
    }

    fun onPermissionResult(granted: Boolean) {
        permissionGranted = granted
        if (_state.value.mode != LocationMode.GPS) return
        if (granted) loadGps(forceLocation = false)
        else _state.update { it.copy(locationStatus = LocationStatus.PermissionDenied) }
    }

    /** Al volver de los ajustes: si el GPS estaba apagado y ya se encendió, se reintenta. */
    fun onResume() {
        val s = _state.value
        if (s.mode == LocationMode.GPS && permissionGranted && s.locationStatus == LocationStatus.ServicesDisabled) {
            loadGps(forceLocation = false)
        }
    }

    // ---- Acciones del usuario -------------------------------------------------------------

    fun refresh() {
        val s = _state.value
        when (s.mode) {
            LocationMode.GPS -> if (permissionGranted) loadGps(forceLocation = true)
            LocationMode.MANUAL -> s.place?.municipio?.let { loadManual(it, force = true) }
        }
    }

    fun useGps(hasPermission: Boolean) {
        settings.useGps = true
        permissionGranted = hasPermission
        if (hasPermission) {
            _state.update { it.copy(mode = LocationMode.GPS) }
            loadGps(forceLocation = false)
        } else {
            loadJob?.cancel()
            _state.update {
                it.copy(
                    mode = LocationMode.GPS,
                    locationStatus = LocationStatus.NeedsPermission,
                    place = null,
                    openMeteo = SourceState.Loading,
                    conagua = SourceState.Loading,
                    discrepancies = emptyList(),
                    isRefreshing = false,
                )
            }
        }
    }

    fun selectMunicipio(m: Municipio) {
        settings.useGps = false
        settings.saveManual(m.ides, m.idmun)
        _state.update { it.copy(picker = PickerState(estados = it.picker.estados)) }
        loadManual(m, force = false)
    }

    // ---- Avisos de clima ---------------------------------------------------------------

    fun setRainAlertsEnabled(enabled: Boolean) {
        settings.rainAlertsEnabled = enabled
        _state.update { it.copy(rainAlertsEnabled = enabled) }
        applyAlertScheduling()
    }

    fun setTempAlertsEnabled(enabled: Boolean) {
        settings.tempAlertsEnabled = enabled
        _state.update { it.copy(tempAlertsEnabled = enabled) }
        applyAlertScheduling()
    }

    fun setSummaryEnabled(enabled: Boolean) {
        settings.summaryEnabled = enabled
        _state.update { it.copy(summaryEnabled = enabled) }
        applyAlertScheduling()
    }

    /** El trabajo se cancela solo si los dos avisos y el resumen están apagados; si alguno está prendido se programa. */
    private fun applyAlertScheduling() {
        val s = _state.value
        if (s.rainAlertsEnabled || s.tempAlertsEnabled || s.summaryEnabled) WeatherAlertScheduler.schedule(appContext)
        else WeatherAlertScheduler.cancel(appContext)
    }

    // ---- Selector de estado y municipio ---------------------------------------------------

    fun openPicker() {
        _state.update { it.copy(picker = it.picker.copy(visible = true, error = null)) }
        if (_state.value.picker.estados.isEmpty()) loadEstados()
    }

    fun closePicker() {
        pickerJob?.cancel()
        _state.update { it.copy(picker = it.picker.copy(visible = false, loading = false)) }
    }

    fun backToEstados() {
        pickerJob?.cancel()
        _state.update {
            it.copy(picker = it.picker.copy(selectedEstado = null, municipios = emptyList(), query = "", loading = false, error = null))
        }
    }

    fun setQuery(query: String) = _state.update { it.copy(picker = it.picker.copy(query = query)) }

    fun retryPicker() {
        val estado = _state.value.picker.selectedEstado
        if (estado != null) pickEstado(estado) else loadEstados()
    }

    fun pickEstado(estado: EstadoRef) {
        pickerJob?.cancel()
        pickerJob = viewModelScope.launch {
            _state.update {
                it.copy(picker = it.picker.copy(selectedEstado = estado, municipios = emptyList(), query = "", loading = true, error = null))
            }
            try {
                val lista = conagua.municipios(estado.ides)
                _state.update { it.copy(picker = it.picker.copy(loading = false, municipios = lista)) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(picker = it.picker.copy(loading = false, error = e.toErrorReason())) }
            }
        }
    }

    private fun loadEstados() {
        pickerJob?.cancel()
        pickerJob = viewModelScope.launch {
            _state.update { it.copy(picker = it.picker.copy(loading = true, error = null)) }
            try {
                val lista = conagua.estados()
                _state.update { it.copy(picker = it.picker.copy(loading = false, estados = lista)) }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(picker = it.picker.copy(loading = false, error = e.toErrorReason())) }
            }
        }
    }

    // ---- Carga instantánea del último lugar ----------------------------------------------

    /**
     * Al abrir la app: muestra de inmediato el clima del último lugar guardado
     * (sin esperar al GPS) y después comprueba en segundo plano si la ubicación
     * fresca es otra. Todo ocurre en un solo trabajo (loadJob), en orden, para
     * no correr dos cargas a la vez ni que una pise a la otra.
     * Sin permiso de ubicación también se muestra el lugar guardado, sin pedir GPS.
     */
    private fun loadInstantSavedPlace(saved: LastPlace, hasPermission: Boolean) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            val savedCoords = Coordinates(saved.latitude, saved.longitude)
            // 1. Mostrar al instante el lugar guardado.
            _state.update { it.copy(locationStatus = LocationStatus.Ready, isRefreshing = true) }
            loadForGps(savedCoords, force = false)
            _state.update { it.copy(isRefreshing = false) }
            // 2. Sin permiso o con el GPS apagado, no se pide nada más.
            if (!hasPermission) return@launch
            if (!location.isLocationEnabled()) return@launch
            // 3. Pedir el GPS fresco (con la misma caché de 10 min de loadGps).
            // Si falla, ya se está mostrando el lugar guardado: no se muestra
            // error ni se borra nada. Solo el permiso revocado se señala.
            val fresh: Coordinates = try {
                val now = System.currentTimeMillis()
                val cached = lastFix
                if (cached != null && now - cached.second < GPS_CACHE_MS) cached.first
                else location.currentCoordinates().also { lastFix = it to now }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (e is SecurityException) {
                    _state.update { it.copy(locationStatus = LocationStatus.PermissionDenied) }
                }
                return@launch
            }
            // 4. Prácticamente el mismo lugar: no recargar, sin parpadeo ni Loading.
            if (distanceKm(savedCoords, fresh) < RELOAD_DISTANCE_KM) return@launch
            // 5. Lugar distinto: recarga discreta. loadForGps conserva los datos
            // (keepData, porque place.isGps ya es true), solo cambia el lugar.
            loadForGps(fresh, force = false)
            _state.update { it.copy(isRefreshing = false) }
        }
    }

    /** Distancia en km entre dos coordenadas (fórmula de Haversine). */
    private fun distanceKm(a: Coordinates, b: Coordinates): Double {
        val earthRadiusKm = 6371.0
        val dLat = Math.toRadians(b.latitude - a.latitude)
        val dLon = Math.toRadians(b.longitude - a.longitude)
        val lat1 = Math.toRadians(a.latitude)
        val lat2 = Math.toRadians(b.latitude)
        val h = sin(dLat / 2).pow(2) + cos(lat1) * cos(lat2) * sin(dLon / 2).pow(2)
        return 2 * earthRadiusKm * asin(sqrt(h))
    }

    // ---- Carga por GPS --------------------------------------------------------------------

    private fun loadGps(forceLocation: Boolean) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            if (!location.isLocationEnabled()) {
                _state.update { it.copy(locationStatus = LocationStatus.ServicesDisabled, isRefreshing = false) }
                return@launch
            }
            _state.update { it.copy(locationStatus = LocationStatus.Locating, isRefreshing = true) }

            val now = System.currentTimeMillis()
            val cached = lastFix
            val coords: Coordinates = if (!forceLocation && cached != null && now - cached.second < GPS_CACHE_MS) {
                cached.first
            } else {
                try {
                    location.currentCoordinates().also { lastFix = it to now }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    if (e is SecurityException) {
                        _state.update { it.copy(locationStatus = LocationStatus.PermissionDenied, isRefreshing = false) }
                        return@launch
                    }
                    // Respaldo: si el GPS falla (sin señal, adentro, sin fix),
                    // se carga el clima del último lugar guardado en vez de
                    // dejar la pantalla en error. El modo sigue siendo GPS y
                    // no se pide ubicación de nuevo: loadForGps ya carga
                    // Open-Meteo y CONAGUA con esas coordenadas.
                    val saved = settings.lastPlace()
                    if (saved != null) {
                        val fallback = Coordinates(saved.latitude, saved.longitude)
                        lastFix = fallback to now
                        _state.update { it.copy(locationStatus = LocationStatus.Ready) }
                        loadForGps(fallback, force = false)
                        _state.update { it.copy(isRefreshing = false) }
                        return@launch
                    }
                    _state.update { it.copy(locationStatus = LocationStatus.Failed, isRefreshing = false) }
                    return@launch
                }
            }

            _state.update { it.copy(locationStatus = LocationStatus.Ready) }
            loadForGps(coords, force = forceLocation)
            _state.update { it.copy(isRefreshing = false) }
        }
    }

    private suspend fun loadForGps(coords: Coordinates, force: Boolean) {
        val keepData = _state.value.place?.isGps == true
        _state.update {
            if (keepData) {
                it.copy(place = it.place?.copy(coordinates = coords))
            } else {
                it.copy(
                    place = PlaceInfo("Tu ubicación", coords, null, true, null, null),
                    openMeteo = SourceState.Loading,
                    conagua = SourceState.Loading,
                    discrepancies = emptyList(),
                )
            }
        }
        // Aunque el municipio aún no esté resuelto, el lugar ya sirve para los avisos.
        _state.value.place?.let { p ->
            settings.saveLastPlace(coords.latitude, coords.longitude, p.title, p.municipio?.ides, p.municipio?.idmun, true)
        }
        coroutineScope {
            launch { fetchOpenMeteo(coords) }
            launch {
                val geo = withTimeoutOrNull(GEOCODE_TIMEOUT_MS) { location.reverseGeocode(coords) }
                val resolved = try {
                    conagua.resolve(coords, geo)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    _state.update { it.copy(conagua = SourceState.Failure(e.toErrorReason())) }
                    return@launch
                }
                if (resolved == null) {
                    _state.update { it.copy(conagua = SourceState.Failure(ErrorReason.OUTSIDE_COVERAGE)) }
                    return@launch
                }
                val m = resolved.municipio
                // Nombre exacto en modo GPS: el Geocoder ya devuelve la
                // localidad (p. ej. "San Francisco Uricho") y antes se
                // descartaba y solo quedaba el municipio. Sin otra API:
                // el Geocoder de Android no necesita clave. En modo manual
                // sigue siendo el municipio, porque el catálogo de CONAGUA
                // solo llega hasta municipio, no tiene localidades.
                val localidad = geo?.localidad?.takeIf {
                    it.isNotBlank() && !it.equals(m.nombre, ignoreCase = true)
                }
                val title = localidad ?: "${m.nombre}, ${m.estado}"
                _state.update {
                    it.copy(
                        place = it.place?.copy(
                            title = title,
                            municipio = m,
                            resolution = resolved.method,
                            distanceKm = resolved.distanceKm,
                        ),
                    )
                }
                settings.saveLastPlace(coords.latitude, coords.longitude, title, m.ides, m.idmun, true)
                fetchConagua(m, force)
            }
        }
    }

    // ---- Carga manual ---------------------------------------------------------------------

    private fun loadManual(m: Municipio, force: Boolean) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch { runManual(m, force) }
    }

    private fun loadSavedManual(ides: Int, idmun: Int) {
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            _state.update { it.copy(isRefreshing = true, locationStatus = LocationStatus.Ready) }
            val m = try {
                conagua.findMunicipio(ides, idmun)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.update { it.copy(conagua = SourceState.Failure(e.toErrorReason()), isRefreshing = false) }
                return@launch
            }
            if (m != null) {
                runManual(m, force = false)
            } else {
                settings.useGps = true
                _state.update { it.copy(mode = LocationMode.GPS, isRefreshing = false) }
                if (permissionGranted) loadGps(forceLocation = false)
                else _state.update { it.copy(locationStatus = LocationStatus.NeedsPermission) }
            }
        }
    }

    private suspend fun runManual(m: Municipio, force: Boolean) {
        val samePlace = _state.value.place?.municipio?.let { it.ides == m.ides && it.idmun == m.idmun } == true
        _state.update {
            it.copy(
                mode = LocationMode.MANUAL,
                locationStatus = LocationStatus.Ready,
                isRefreshing = true,
                place = PlaceInfo("${m.nombre}, ${m.estado}", m.coordinates, m, false, null, null),
                openMeteo = if (samePlace) it.openMeteo else SourceState.Loading,
                conagua = if (samePlace) it.conagua else SourceState.Loading,
                discrepancies = if (samePlace) it.discrepancies else emptyList(),
            )
        }
        settings.saveLastPlace(m.latitude, m.longitude, "${m.nombre}, ${m.estado}", m.ides, m.idmun, false)
        coroutineScope {
            launch { fetchOpenMeteo(m.coordinates) }
            launch { fetchConagua(m, force) }
        }
        _state.update { it.copy(isRefreshing = false) }
    }

    // ---- Fuentes (independientes entre sí) ------------------------------------------------

    private suspend fun fetchOpenMeteo(coords: Coordinates) {
        val result = openMeteo.forecast(coords)
        _state.update { it.copy(openMeteo = result).withDiscrepancies() }
        // El widget muestra estos mismos datos: al abrir la app también se
        // actualiza, sin esperar a la siguiente hora del Worker. Si actualizar
        // el widget falla, la pantalla no se ve afectada.
        val weather = (result as? SourceState.Success<OpenMeteoWeather>)?.data
        if (weather != null) {
            WidgetWeatherStore.save(appContext, weather)
            // updateAll es suspend: no se puede llamar dentro de runCatching,
            // cuyo lambda no es suspend. Con try/catch en esta función suspend
            // sí compila, y si actualizar el widget falla la pantalla no se ve afectada.
            try {
                ClimaWidget().updateAll(appContext)
            } catch (_: Exception) {
                // El widget conserva los datos anteriores.
            }
        }
    }

    private suspend fun fetchConagua(m: Municipio, force: Boolean) {
        val result = conagua.forecast(m, force)
        _state.update { it.copy(conagua = result).withDiscrepancies() }
    }

    private fun HomeUiState.withDiscrepancies(): HomeUiState {
        val om = (openMeteo as? SourceState.Success<OpenMeteoWeather>)?.data?.daily
        val cg = (conagua as? SourceState.Success<ConaguaForecast>)?.data?.days
        return copy(discrepancies = if (om != null && cg != null) SourceComparator.compare(om, cg) else emptyList())
    }

    private companion object {
        const val GPS_CACHE_MS = 10 * 60 * 1000L
        const val GEOCODE_TIMEOUT_MS = 6_000L
        /** Si el GPS fresco está a menos de esto del lugar guardado, no se recarga nada. */
        const val RELOAD_DISTANCE_KM = 5.0
    }
}