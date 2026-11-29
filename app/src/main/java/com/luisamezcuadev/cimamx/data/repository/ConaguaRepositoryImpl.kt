package com.luisamezcuadev.cimamx.data.repository

import com.luisamezcuadev.cimamx.core.WeatherException
import com.luisamezcuadev.cimamx.core.haversineKm
import com.luisamezcuadev.cimamx.core.normalizeForMatch
import com.luisamezcuadev.cimamx.core.toErrorReason
import com.luisamezcuadev.cimamx.data.local.MunicipioRow
import com.luisamezcuadev.cimamx.data.local.SmnDao
import com.luisamezcuadev.cimamx.data.local.toDailyForecast
import com.luisamezcuadev.cimamx.data.local.toMunicipio
import com.luisamezcuadev.cimamx.data.remote.conagua.ConaguaApi
import com.luisamezcuadev.cimamx.data.remote.conagua.GzipSupport
import com.luisamezcuadev.cimamx.data.remote.conagua.SmnDailyDto
import com.luisamezcuadev.cimamx.data.remote.conagua.toEntity
import com.luisamezcuadev.cimamx.domain.model.ConaguaForecast
import com.luisamezcuadev.cimamx.domain.model.Coordinates
import com.luisamezcuadev.cimamx.domain.model.ErrorReason
import com.luisamezcuadev.cimamx.domain.model.EstadoRef
import com.luisamezcuadev.cimamx.domain.model.GeocodedPlace
import com.luisamezcuadev.cimamx.domain.model.Municipio
import com.luisamezcuadev.cimamx.domain.model.ResolutionMethod
import com.luisamezcuadev.cimamx.domain.model.ResolvedMunicipio
import com.luisamezcuadev.cimamx.domain.model.SourceState
import com.luisamezcuadev.cimamx.domain.repository.ConaguaRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.decodeToSequence
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.cancellation.CancellationException

@Singleton
class ConaguaRepositoryImpl @Inject constructor(
    private val api: ConaguaApi,
    private val dao: SmnDao,
    private val json: Json,
) : ConaguaRepository {

    private val mutex = Mutex()

    override suspend fun forecast(municipio: Municipio, forceRefresh: Boolean): SourceState<ConaguaForecast> = try {
        val refreshError = ensureFresh(forceRefresh)
        val rows = dao.pronostico(municipio.ides, municipio.idmun)
        if (rows.isEmpty()) {
            SourceState.Failure(refreshError ?: ErrorReason.NOT_FOUND)
        } else {
            SourceState.Success(
                data = ConaguaForecast(municipio, rows.map { it.toDailyForecast() }),
                updatedAt = Instant.ofEpochMilli(rows.first().fetchedAt),
                stale = refreshError != null,
            )
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        SourceState.Failure(e.toErrorReason())
    }

    override suspend fun estados(): List<EstadoRef> {
        requireCatalog()
        return dao.estados().map { EstadoRef(it.ides, it.estado) }
    }

    override suspend fun municipios(ides: Int): List<Municipio> {
        requireCatalog()
        return dao.municipiosDe(ides).map { it.toMunicipio() }
    }

    override suspend fun findMunicipio(ides: Int, idmun: Int): Municipio? {
        requireCatalog()
        return dao.municipiosDe(ides).firstOrNull { it.idmun == idmun }?.toMunicipio()
    }

    override suspend fun resolve(coordinates: Coordinates, geocoded: GeocodedPlace?): ResolvedMunicipio? {
        requireCatalog()
        val all = dao.todosLosMunicipios()
        if (all.isEmpty()) return null

        val stateHint = geocoded?.estado?.normalizeForMatch()
            ?.removePrefix("estado de ")?.trim()?.takeIf { it.isNotBlank() }
        val inState = if (stateHint != null) all.filter { stateMatches(it.estado, stateHint) } else emptyList()

        if (inState.isNotEmpty()) {
            val hints = listOfNotNull(geocoded?.municipio, geocoded?.localidad)
            matchByName(inState, hints)?.let { row ->
                return ResolvedMunicipio(row.toMunicipio(), ResolutionMethod.NAME_MATCH, distance(coordinates, row))
            }
        }

        val pool = inState.ifEmpty { all }
        val nearest = pool.minByOrNull { distance(coordinates, it) } ?: return null
        val km = distance(coordinates, nearest)
        if (km > MAX_DISTANCE_KM) return null
        return ResolvedMunicipio(nearest.toMunicipio(), ResolutionMethod.NEAREST_POINT, km)
    }

    // ---- Internos -----------------------------------------------------------------------------

    private fun distance(c: Coordinates, row: MunicipioRow) = haversineKm(c, Coordinates(row.lat, row.lon))

    private fun stateMatches(smnState: String, hint: String): Boolean {
        val s = smnState.normalizeForMatch()
        return s == hint || s.startsWith("$hint ") || hint.startsWith("$s ")
    }

    private fun matchByName(candidates: List<MunicipioRow>, hints: List<String>): MunicipioRow? {
        for (raw in hints) {
            val hint = raw.normalizeForMatch().removePrefix("municipio de ").trim()
            if (hint.isBlank()) continue
            candidates.firstOrNull { it.municipio.normalizeForMatch() == hint }?.let { return it }
        }
        return null
    }

    /** Descarga si hay datos viejos (>1 h) o si se pidió forzar (máximo cada 5 min). Devuelve el error, si hubo. */
    private suspend fun ensureFresh(force: Boolean): ErrorReason? = mutex.withLock {
        val last = dao.ultimaDescarga()
        val age = if (last == null) Long.MAX_VALUE else System.currentTimeMillis() - last
        val needed = last == null || age > TTL_MS || (force && age > MIN_REFRESH_MS)
        if (!needed) return@withLock null
        try {
            download()
            null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            e.toErrorReason()
        }
    }

    private suspend fun requireCatalog() {
        val error = ensureFresh(force = false)
        if (dao.ultimaDescarga() == null) throw WeatherException(error ?: ErrorReason.NOT_FOUND)
    }

    @OptIn(ExperimentalSerializationApi::class)
    private suspend fun download() {
        val now = System.currentTimeMillis()
        val rows = withContext(Dispatchers.IO) {
            api.forecast(method = 1).use { body ->
                GzipSupport.openJson(body).use { stream ->
                    json.decodeToSequence<SmnDailyDto>(stream)
                        .mapNotNull { it.toEntity(now) }
                        .toList()
                }
            }
        }
        if (rows.isEmpty()) throw WeatherException(ErrorReason.EMPTY_RESPONSE)
        dao.reemplazarTodo(rows)
    }

    private companion object {
        const val TTL_MS = 60 * 60 * 1000L
        const val MIN_REFRESH_MS = 5 * 60 * 1000L
        const val MAX_DISTANCE_KM = 200.0
    }
}