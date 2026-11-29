package com.luisamezcuadev.cimamx.data.remote.conagua

import com.luisamezcuadev.cimamx.core.WeatherException
import com.luisamezcuadev.cimamx.domain.model.ErrorReason
import okhttp3.ResponseBody
import java.io.InputStream
import java.util.zip.GZIPInputStream

/**
 * Decide por la firma de los primeros bytes (0x1F 0x8B) si el cuerpo sigue comprimido.
 * Si OkHttp ya lo descomprimió, se usa tal cual: así nunca se descomprime dos veces.
 */
object GzipSupport {
    private const val GZIP_MAGIC = 0x1f8b

    fun openJson(body: ResponseBody): InputStream {
        val source = body.source()
        if (!source.request(2)) throw WeatherException(ErrorReason.EMPTY_RESPONSE)
        val magic = source.peek().readShort().toInt() and 0xFFFF
        val raw = source.inputStream()
        return if (magic == GZIP_MAGIC) GZIPInputStream(raw, 64 * 1024) else raw
    }
}