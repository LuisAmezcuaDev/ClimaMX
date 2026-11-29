package com.luisamezcuadev.cimamx.domain.repository

import com.luisamezcuadev.cimamx.domain.model.ConaguaForecast
import com.luisamezcuadev.cimamx.domain.model.Coordinates
import com.luisamezcuadev.cimamx.domain.model.EstadoRef
import com.luisamezcuadev.cimamx.domain.model.GeocodedPlace
import com.luisamezcuadev.cimamx.domain.model.Municipio
import com.luisamezcuadev.cimamx.domain.model.OpenMeteoWeather
import com.luisamezcuadev.cimamx.domain.model.ResolvedMunicipio
import com.luisamezcuadev.cimamx.domain.model.SourceState

interface LocationRepository {
    fun isLocationEnabled(): Boolean

    /** Lanza [com.luisamezcuadev.cimamx.core.WeatherException] si no se logra obtener la posición. */
    suspend fun currentCoordinates(): Coordinates

    /** Nombre de estado y municipio según el geocodificador de Android; null si no está disponible. */
    suspend fun reverseGeocode(coordinates: Coordinates): GeocodedPlace?
}

interface OpenMeteoRepository {
    suspend fun forecast(coordinates: Coordinates): SourceState<OpenMeteoWeather>
}

interface ConaguaRepository {
    suspend fun forecast(municipio: Municipio, forceRefresh: Boolean = false): SourceState<ConaguaForecast>
    suspend fun estados(): List<EstadoRef>
    suspend fun municipios(ides: Int): List<Municipio>
    suspend fun findMunicipio(ides: Int, idmun: Int): Municipio?
    suspend fun resolve(coordinates: Coordinates, geocoded: GeocodedPlace?): ResolvedMunicipio?
}