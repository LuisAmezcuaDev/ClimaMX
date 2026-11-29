package com.luisamezcuadev.cimamx.core

import com.luisamezcuadev.cimamx.domain.model.ErrorReason
import com.luisamezcuadev.cimamx.domain.model.SourceState
import kotlinx.serialization.SerializationException
import retrofit2.HttpException
import java.io.EOFException
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.time.Instant
import java.util.zip.ZipException
import kotlin.coroutines.cancellation.CancellationException

class WeatherException(val reason: ErrorReason, cause: Throwable? = null) : Exception(reason.name, cause)

fun Throwable.toErrorReason(): ErrorReason = when (this) {
    is WeatherException -> reason
    is SocketTimeoutException -> ErrorReason.TIMEOUT
    is UnknownHostException -> ErrorReason.NETWORK
    is HttpException -> ErrorReason.SERVER
    is ZipException, is EOFException -> ErrorReason.CORRUPT_DATA
    is SerializationException -> ErrorReason.PARSE
    is SecurityException -> ErrorReason.PERMISSION_DENIED
    is IOException -> ErrorReason.NETWORK
    else -> ErrorReason.UNKNOWN
}

/** Ejecuta [block] y lo convierte en estado; las cancelaciones de corrutina se propagan. */
suspend fun <T> sourceCall(block: suspend () -> T): SourceState<T> = try {
    SourceState.Success(block(), Instant.now())
} catch (e: CancellationException) {
    throw e
} catch (e: Exception) {
    SourceState.Failure(e.toErrorReason())
}