package com.luisamezcuadev.cimamx.data.remote.conagua

import okhttp3.ResponseBody
import retrofit2.http.GET
import retrofit2.http.Query
import retrofit2.http.Streaming

interface ConaguaApi {
    /** method=1: pronóstico diario a 3 días de todos los municipios. Se lee en flujo, sin cargarlo entero. */
    @Streaming
    @GET(".")
    suspend fun forecast(@Query("method") method: Int): ResponseBody
}