package com.luisamezcuadev.cimamx.data.repository

import android.annotation.SuppressLint
import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.luisamezcuadev.cimamx.core.WeatherException
import com.luisamezcuadev.cimamx.domain.model.Coordinates
import com.luisamezcuadev.cimamx.domain.model.ErrorReason
import com.luisamezcuadev.cimamx.domain.model.GeocodedPlace
import com.luisamezcuadev.cimamx.domain.repository.LocationRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.cancellation.CancellationException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

@Singleton
class LocationRepositoryImpl @Inject constructor(
    @ApplicationContext private val context: Context,
) : LocationRepository {

    private val fused = LocationServices.getFusedLocationProviderClient(context)

    override fun isLocationEnabled(): Boolean =
        context.getSystemService(LocationManager::class.java)?.isLocationEnabled == true

    override suspend fun currentCoordinates(): Coordinates {
        val location = withTimeoutOrNull(LOCATION_TIMEOUT_MS) { freshLocation() ?: lastLocation() }
        return location?.let { Coordinates(it.latitude, it.longitude) }
            ?: throw WeatherException(ErrorReason.LOCATION_UNAVAILABLE)
    }

    /** Precisión equilibrada: basta para un municipio y consume menos batería que GPS de alta precisión. */
    @SuppressLint("MissingPermission")
    private suspend fun freshLocation(): Location? = suspendCancellableCoroutine { cont ->
        val cts = CancellationTokenSource()
        cont.invokeOnCancellation { cts.cancel() }
        fused.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, cts.token)
            .addOnSuccessListener { cont.resume(it) }
            .addOnFailureListener { cont.resumeWithException(it) }
    }

    @SuppressLint("MissingPermission")
    private suspend fun lastLocation(): Location? = suspendCancellableCoroutine { cont ->
        fused.lastLocation
            .addOnSuccessListener { cont.resume(it) }
            .addOnFailureListener { cont.resumeWithException(it) }
    }

    @Suppress("DEPRECATION")
    override suspend fun reverseGeocode(coordinates: Coordinates): GeocodedPlace? {
        if (!Geocoder.isPresent()) return null
        val geocoder = Geocoder(context, Locale.forLanguageTag("es-MX"))
        val addresses: List<Address> = try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                suspendCancellableCoroutine<List<Address>> { cont ->
                    geocoder.getFromLocation(
                        coordinates.latitude, coordinates.longitude, 1,
                        object : Geocoder.GeocodeListener {
                            override fun onGeocode(addresses: MutableList<Address>) = cont.resume(addresses)
                            override fun onError(errorMessage: String?) = cont.resume(emptyList())
                        },
                    )
                }
            } else {
                withContext(Dispatchers.IO) {
                    geocoder.getFromLocation(coordinates.latitude, coordinates.longitude, 1).orEmpty()
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            emptyList()
        }
        val a = addresses.firstOrNull() ?: return null
        return GeocodedPlace(estado = a.adminArea, municipio = a.subAdminArea, localidad = a.locality)
    }

    private companion object {
        const val LOCATION_TIMEOUT_MS = 15_000L
    }
}