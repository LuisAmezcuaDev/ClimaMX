package com.luisamezcuadev.cimamx.data.remote.openmeteo

import retrofit2.http.GET
import retrofit2.http.Query

private const val CURRENT_VARS =
    "temperature_2m,apparent_temperature,relative_humidity_2m,precipitation,weather_code,wind_speed_10m,wind_direction_10m,is_day"
private const val HOURLY_VARS = "temperature_2m,precipitation_probability,precipitation,weather_code,is_day"
private const val DAILY_VARS =
    "weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max,precipitation_sum,wind_speed_10m_max"

interface OpenMeteoApi {
    @GET("v1/forecast")
    suspend fun forecast(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("current") current: String = CURRENT_VARS,
        @Query("hourly") hourly: String = HOURLY_VARS,
        @Query("daily") daily: String = DAILY_VARS,
        @Query("timezone") timezone: String = "auto",
        @Query("forecast_days") forecastDays: Int = 7,
    ): OpenMeteoResponse
}