package com.malayaliprayer.app.domain

import com.malayaliprayer.app.data.LocationProfile
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tan

object QiblaCalculator {
    private const val KAABA_LATITUDE = 21.422487
    private const val KAABA_LONGITUDE = 39.826206
    private const val EARTH_RADIUS_KM = 6371.0088

    fun bearingDegrees(location: LocationProfile): Double {
        val lat1 = Math.toRadians(location.latitude)
        val lat2 = Math.toRadians(KAABA_LATITUDE)
        val deltaLongitude = Math.toRadians(KAABA_LONGITUDE - location.longitude)
        val y = sin(deltaLongitude)
        val x = cos(lat1) * tan(lat2) - sin(lat1) * cos(deltaLongitude)
        return (Math.toDegrees(atan2(y, x)) + 360.0) % 360.0
    }

    fun compassLabel(bearing: Double): String {
        val labels = listOf("N", "NE", "E", "SE", "S", "SW", "W", "NW")
        val index = ((bearing + 22.5) / 45.0).toInt() % labels.size
        return labels[index]
    }

    fun distanceToKaabaKm(location: LocationProfile): Double {
        val lat1 = Math.toRadians(location.latitude)
        val lat2 = Math.toRadians(KAABA_LATITUDE)
        val deltaLatitude = Math.toRadians(KAABA_LATITUDE - location.latitude)
        val deltaLongitude = Math.toRadians(KAABA_LONGITUDE - location.longitude)
        val haversine = sin(deltaLatitude / 2.0) * sin(deltaLatitude / 2.0) +
            cos(lat1) * cos(lat2) * sin(deltaLongitude / 2.0) * sin(deltaLongitude / 2.0)
        return 2.0 * EARTH_RADIUS_KM * atan2(sqrt(haversine), sqrt(1.0 - haversine))
    }
}
