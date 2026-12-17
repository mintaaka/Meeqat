package com.ken.meeqat.data.qibla

import com.ken.meeqat.data.prayer.PrayerCalculationConfig
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

object QiblaCalculator {
    private const val EARTH_RADIUS_KM = 6371.0

    /**
     * Computes great-circle initial bearing from the user's coordinates to the Kaaba
     * in degrees clockwise from True North in [0.0, 360.0).
     */
    fun calculateBearingDegrees(latitude: Double, longitude: Double): Double {
        val lat1 = Math.toRadians(latitude)
        val lon1 = Math.toRadians(longitude)
        val lat2 = Math.toRadians(PrayerCalculationConfig.KAABA_LATITUDE)
        val lon2 = Math.toRadians(PrayerCalculationConfig.KAABA_LONGITUDE)
        val deltaLon = lon2 - lon1

        val y = sin(deltaLon) * cos(lat2)
        val x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(deltaLon)
        val bearingDegrees = Math.toDegrees(atan2(y, x))
        return (bearingDegrees + 360.0) % 360.0
    }

    /**
     * Computes shortest signed angular delta in [-180, 180].
     */
    fun shortestSignedDeltaDegrees(targetDegrees: Float, currentDegrees: Float): Float {
        return ((targetDegrees - currentDegrees + 540f) % 360f) - 180f
    }

    fun isAlignedWithQibla(
        bearingDegrees: Float,
        headingDegrees: Float,
        toleranceDegrees: Float = 3f
    ): Boolean {
        return abs(shortestSignedDeltaDegrees(bearingDegrees, headingDegrees)) <= toleranceDegrees
    }

    fun distanceToKaabaKm(latitude: Double, longitude: Double): Double {
        val dLat = Math.toRadians(PrayerCalculationConfig.KAABA_LATITUDE - latitude)
        val dLon = Math.toRadians(PrayerCalculationConfig.KAABA_LONGITUDE - longitude)
        val lat1 = Math.toRadians(latitude)
        val lat2 = Math.toRadians(PrayerCalculationConfig.KAABA_LATITUDE)

        val a = sin(dLat / 2.0) * sin(dLat / 2.0) +
            cos(lat1) * cos(lat2) * sin(dLon / 2.0) * sin(dLon / 2.0)
        val c = 2.0 * asin(sqrt(a))
        return EARTH_RADIUS_KM * c
    }

    fun cardinalDirection(degrees: Double): String {
        val directions = arrayOf("N", "NNE", "NE", "ENE", "E", "ESE", "SE", "SSE", "S", "SSW", "SW", "WSW", "W", "WNW", "NW", "NNW")
        val normalized = ((degrees % 360.0) + 360.0) % 360.0
        val index = (((normalized + 11.25) / 22.5).toInt()) % 16
        return directions[index]
    }
}
