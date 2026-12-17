package com.ken.meeqat.data.prayer

import com.ken.meeqat.domain.model.CalculationMethodOption
import com.ken.meeqat.domain.model.KashmirDistrict

/**
 * SINGLE CONFIGURATION FILE FOR METHOD-SPECIFIC TWILIGHT ANGLES, OFFSETS & API ENDPOINTS.
 *
 * Local JSON timetables in app/src/main/assets/ remain source of truth when present for a date.
 * Online AlAdhan API queries use these method parameters when online; otherwise Adhan astronomical
 * calculation uses these configurable angle constants offline.
 */
object PrayerCalculationConfig {
    val DEFAULT_DISTRICT = KashmirDistrict.SRINAGAR
    val DEFAULT_LATITUDE = DEFAULT_DISTRICT.latitude
    val DEFAULT_LONGITUDE = DEFAULT_DISTRICT.longitude
    const val DEFAULT_LOCATION_NAME = "Srinagar"
    const val DEFAULT_TIMEZONE_ID = "Asia/Kolkata"

    // Maghrib prayer starts this many minutes after Iftar (sunset / method's Maghrib time) every day.
    const val MAGHRIB_AFTER_IFTAR_MINUTES: Long = 5L

    // Prohibited (Makruh) Salah windows around sunrise, zawal (mid-day), and sunset.
    const val POST_SUNRISE_MAKRUH_MINUTES: Long = 15L
    const val PRE_SUNSET_MAKRUH_MINUTES: Long = 15L
    const val ZAWAL_FALLBACK_MINUTES_BEFORE_ZUHR: Long = 10L

    // Kaaba coordinates in Makkah al-Mukarramah for great-circle Qibla bearing.
    const val KAABA_LATITUDE = 21.4225
    const val KAABA_LONGITUDE = 39.8262

    // Local astronomical fallback angles for Kashmir methods
    const val HANAFI_FAJR_ANGLE_DEGREES: Double = 18.0
    const val HANAFI_ISHA_ANGLE_DEGREES: Double = 18.0

    const val AHLE_HADEES_FAJR_ANGLE_DEGREES: Double = 18.0
    const val AHLE_HADEES_ISHA_ANGLE_DEGREES: Double = 18.0

    const val JAFFARIA_FAJR_ANGLE_DEGREES: Double = 16.0
    const val JAFFARIA_MAGHRIB_ANGLE_DEGREES: Double = 4.0
    const val JAFFARIA_ISHA_ANGLE_DEGREES: Double = 14.0

    // Additional regional methods with non-built-in Adhan angles
    const val TURKEY_FAJR_ANGLE_DEGREES: Double = 18.0
    const val TURKEY_ISHA_ANGLE_DEGREES: Double = 17.0

    const val TEHRAN_FAJR_ANGLE_DEGREES: Double = 17.7
    const val TEHRAN_MAGHRIB_ANGLE_DEGREES: Double = 4.5
    const val TEHRAN_ISHA_ANGLE_DEGREES: Double = 14.0

    // AlAdhan REST API endpoint
    const val ALADHAN_API_BASE_URL = "https://api.aladhan.com/v1/timings"
    const val ALADHAN_HTTP_TIMEOUT_SECONDS = 8L

    // Online Hijri source & defensive network settings
    const val HAMARIWEB_HIJRI_URL = "https://hamariweb.com/islam/today-islamic-date-in-pakistan.aspx"
    const val HIJRI_HTTP_TIMEOUT_SECONDS = 8L
    const val POST_MAGHRIB_HIJRI_SYNC_DELAY_MINUTES = 10L
    const val HIJRI_VALIDATION_MAX_DIFF_DAYS = 2L

    fun anglesFor(method: CalculationMethodOption): Pair<Double, Double> = when (method) {
        CalculationMethodOption.HANAFI_RAHEEMIYAH ->
            HANAFI_FAJR_ANGLE_DEGREES to HANAFI_ISHA_ANGLE_DEGREES
        CalculationMethodOption.AHLE_HADEES_JK ->
            AHLE_HADEES_FAJR_ANGLE_DEGREES to AHLE_HADEES_ISHA_ANGLE_DEGREES
        CalculationMethodOption.JAFFARIA_QUM ->
            JAFFARIA_FAJR_ANGLE_DEGREES to JAFFARIA_ISHA_ANGLE_DEGREES
        CalculationMethodOption.TURKEY_DIYANET ->
            TURKEY_FAJR_ANGLE_DEGREES to TURKEY_ISHA_ANGLE_DEGREES
        CalculationMethodOption.TEHRAN ->
            TEHRAN_FAJR_ANGLE_DEGREES to TEHRAN_ISHA_ANGLE_DEGREES
        else -> 18.0 to 17.0
    }
}
