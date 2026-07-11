package com.malayaliprayer.app

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.Looper
import androidx.core.content.ContextCompat
import com.malayaliprayer.app.data.LocationProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume

internal const val GPS_LOCATION_ID = "gps-current"

internal data class PlaceSearchResult(
    val name: String,
    val address: String,
    val latitude: Double,
    val longitude: Double
)

internal object DeviceLocationResolver {
    private const val DEFAULT_TIME_ZONE = "Asia/Kolkata"

    fun hasLocationPermission(context: Context): Boolean {
        return hasFineLocationPermission(context) || hasCoarseLocationPermission(context)
    }

    @SuppressLint("MissingPermission")
    suspend fun currentLocationProfile(context: Context): LocationProfile? {
        if (!hasLocationPermission(context)) return null
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return null
        val fineAllowed = hasFineLocationPermission(context)
        val lastKnownProviders = locationProviders(fineAllowed, includePassive = true)
            .filter { provider -> runCatching { manager.isProviderEnabled(provider) }.getOrDefault(false) }
        val lastKnown = lastKnownProviders.mapNotNull { provider ->
            runCatching { manager.getLastKnownLocation(provider) }.getOrNull()
        }.maxWithOrNull(compareBy<Location> { it.time }.thenByDescending { it.accuracy })

        val requestProviders = locationProviders(fineAllowed, includePassive = false)
            .filter { provider -> runCatching { manager.isProviderEnabled(provider) }.getOrDefault(false) }
        val fix = lastKnown ?: requestOneFix(manager, requestProviders)
        return fix?.toLocationProfile(context)
    }

    suspend fun searchPlaces(context: Context, query: String): List<PlaceSearchResult> {
        val trimmed = query.trim()
        if (trimmed.length < 2 || !Geocoder.isPresent()) return emptyList()
        return withContext(Dispatchers.IO) {
            runCatching {
                @Suppress("DEPRECATION")
                Geocoder(context, Locale.getDefault())
                    .getFromLocationName(trimmed, 6)
                    .orEmpty()
                    .mapNotNull { address -> address.toPlaceSearchResult() }
                    .distinctBy { result -> "${result.latitude.roundKey()},${result.longitude.roundKey()}" }
            }.getOrDefault(emptyList())
        }
    }

    @SuppressLint("MissingPermission")
    private suspend fun requestOneFix(manager: LocationManager, providers: List<String>): Location? {
        val provider = providers.firstOrNull() ?: return null
        return withTimeoutOrNull(12_000) {
            suspendCancellableCoroutine { continuation ->
                val listener = object : LocationListener {
                    override fun onLocationChanged(location: Location) {
                        manager.removeUpdates(this)
                        if (continuation.isActive) continuation.resume(location)
                    }

                    @Deprecated("Deprecated in framework")
                    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit

                    override fun onProviderEnabled(provider: String) = Unit
                    override fun onProviderDisabled(provider: String) = Unit
                }
                runCatching {
                    manager.requestSingleUpdate(provider, listener, Looper.getMainLooper())
                }.onFailure {
                    manager.removeUpdates(listener)
                    if (continuation.isActive) continuation.resume(null)
                }
                continuation.invokeOnCancellation { manager.removeUpdates(listener) }
            }
        }
    }

    private suspend fun Location.toLocationProfile(context: Context): LocationProfile {
        val placeLabel = reverseGeocodeLabel(context, latitude, longitude) ?: "Current place"
        return LocationProfile(
            id = GPS_LOCATION_ID,
            name = placeLabel,
            latitude = latitude,
            longitude = longitude,
            timeZoneId = DEFAULT_TIME_ZONE,
            sourceLabel = "GPS place"
        )
    }

    private suspend fun reverseGeocodeLabel(context: Context, latitude: Double, longitude: Double): String? {
        if (!Geocoder.isPresent()) return null
        return withContext(Dispatchers.IO) {
            runCatching {
                @Suppress("DEPRECATION")
                Geocoder(context, Locale.getDefault())
                    .getFromLocation(latitude, longitude, 1)
                    .orEmpty()
                    .firstOrNull()
                    ?.toReadableGpsLabel()
            }.getOrNull()
        }
    }

    private fun Address.toPlaceSearchResult(): PlaceSearchResult? {
        if (!hasLatitude() || !hasLongitude()) return null
        val title = featureName
            ?.takeIf { it.isNotBlank() && it != postalCode }
            ?: locality
            ?: subAdminArea
            ?: adminArea
            ?: countryName
            ?: "Searched place"
        val lines = (0..maxAddressLineIndex).mapNotNull { index ->
            getAddressLine(index)?.takeIf { it.isNotBlank() }
        }
        return PlaceSearchResult(
            name = title,
            address = lines.firstOrNull() ?: listOfNotNull(locality, adminArea, countryName).joinToString(", "),
            latitude = latitude,
            longitude = longitude
        )
    }

    private fun Address.toReadableGpsLabel(): String? {
        val parts = listOfNotNull(
            locality?.takeIf { it.isNotBlank() && it != postalCode },
            subAdminArea?.takeIf { it.isNotBlank() },
            adminArea?.takeIf { it.isNotBlank() }
        ).distinct()
        if (parts.isNotEmpty()) return parts.take(2).joinToString(", ")
        return (0..maxAddressLineIndex)
            .firstNotNullOfOrNull { index -> getAddressLine(index)?.takeIf { it.isNotBlank() } }
    }

    private fun Double.roundKey(): String = "%.4f".format(Locale.US, this)

    private fun hasFineLocationPermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
    }

    private fun hasCoarseLocationPermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
    }

    private fun locationProviders(fineAllowed: Boolean, includePassive: Boolean): List<String> {
        return buildList {
            if (fineAllowed) add(LocationManager.GPS_PROVIDER)
            add(LocationManager.NETWORK_PROVIDER)
            if (includePassive) add(LocationManager.PASSIVE_PROVIDER)
        }.distinct()
    }
}
