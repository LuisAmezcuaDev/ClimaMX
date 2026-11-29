package com.luisamezcuadev.cimamx.data.repository

import com.luisamezcuadev.cimamx.core.sourceCall
import com.luisamezcuadev.cimamx.data.remote.openmeteo.OpenMeteoApi
import com.luisamezcuadev.cimamx.data.remote.openmeteo.toDomain
import com.luisamezcuadev.cimamx.domain.model.Coordinates
import com.luisamezcuadev.cimamx.domain.model.OpenMeteoWeather
import com.luisamezcuadev.cimamx.domain.model.SourceState
import com.luisamezcuadev.cimamx.domain.repository.OpenMeteoRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class OpenMeteoRepositoryImpl @Inject constructor(
    private val api: OpenMeteoApi,
) : OpenMeteoRepository {
    override suspend fun forecast(coordinates: Coordinates): SourceState<OpenMeteoWeather> = sourceCall {
        api.forecast(coordinates.latitude, coordinates.longitude).toDomain()
    }
}