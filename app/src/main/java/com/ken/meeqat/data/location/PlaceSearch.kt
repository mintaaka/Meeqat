package com.ken.meeqat.data.location

import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.os.Build
import androidx.annotation.RequiresApi
import com.ken.meeqat.data.prayer.PrayerCalculationConfig
import com.ken.meeqat.domain.model.KashmirDistrict
import com.ken.meeqat.domain.model.SavedPlace
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.time.ZoneId
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/** A place's display name, with its Urdu name when one is known. */
data class PlaceName(val english: String, val urdu: String?)

/**
 * One location search hit.
 * [district] is set when the hit is one of the built-in districts, so choosing it selects that
 * district (and its timetable) instead of a free-standing searched place.
 */
data class PlaceResult(
    val name: String,
    val nameUrdu: String?,
    val detail: String,
    val detailUrdu: String?,
    val latitude: Double,
    val longitude: Double,
    val zoneId: String?,
    val district: KashmirDistrict? = null
) {
    fun toSavedPlace(): SavedPlace = SavedPlace(
        name = name,
        nameUrdu = nameUrdu,
        latitude = latitude,
        longitude = longitude,
        zoneId = zoneId
    )
}

/**
 * Finds places by name. Built-in Kashmir districts and towns are searched offline and instantly;
 * anything else goes through the phone's own geocoder (needs a connection, no API key).
 */
class PlaceSearch(context: Context) {

    private val appContext = context.applicationContext

    val isOnlineSearchAvailable: Boolean by lazy {
        runCatching { Geocoder.isPresent() }.getOrDefault(false)
    }

    fun searchOffline(query: String, limit: Int = 8): List<PlaceResult> {
        val q = matchKey(query)
        if (q.isEmpty()) return emptyList()
        return builtInPlaces
            .mapNotNull { place -> rank(place, q)?.let { it to place } }
            .sortedBy { it.first }
            .map { it.second }
            .take(limit)
    }

    /** Online results, or an empty list when offline, unavailable or slow. */
    suspend fun searchOnline(query: String, limit: Int = 6): List<PlaceResult> {
        val trimmed = query.trim()
        if (trimmed.length < 2 || !isOnlineSearchAvailable) return emptyList()
        val addresses = withTimeoutOrNull(GEOCODER_TIMEOUT_MS) { geocode(trimmed, limit) }
            ?: return emptyList()
        return withContext(Dispatchers.Default) {
            addresses
                .mapNotNull { it.toPlaceResult() }
                .distinctBy { "${it.name.lowercase(Locale.ROOT)}|${(it.latitude * 20).toInt()}|${(it.longitude * 20).toInt()}" }
        }
    }

    /**
     * The name of the place at a GPS fix: the phone's geocoder (town or village), else the nearest
     * built-in Kashmir place within [NEAR_BUILT_IN_KM], else null (the caller shows coordinates).
     */
    suspend fun nameFor(latitude: Double, longitude: Double): PlaceName? {
        val online = if (isOnlineSearchAvailable) {
            withTimeoutOrNull(GEOCODER_TIMEOUT_MS) { reverseGeocode(latitude, longitude) }
                ?.firstNotNullOfOrNull { it.placeLabel() }
        } else {
            null
        }
        if (online != null) return PlaceName(online, urduNameFor(online))
        val near = nearestBuiltIn(latitude, longitude) ?: return null
        return PlaceName(near.name, near.nameUrdu)
    }

    /** The Urdu name of a built-in place called [englishName], or null. */
    fun urduNameFor(englishName: String): String? {
        val key = matchKey(englishName)
        if (key.isEmpty()) return null
        return builtInPlaces.firstOrNull { matchKey(it.name) == key }?.nameUrdu
    }

    private fun nearestBuiltIn(latitude: Double, longitude: Double): PlaceResult? =
        builtInPlaces
            .map { it to distanceKm(latitude, longitude, it.latitude, it.longitude) }
            .filter { it.second <= NEAR_BUILT_IN_KM }
            .minByOrNull { it.second }
            ?.first

    private suspend fun reverseGeocode(latitude: Double, longitude: Double): List<Address> {
        val geocoder = Geocoder(appContext, Locale.ENGLISH)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            suspendCancellableCoroutine { continuation ->
                val listener = object : Geocoder.GeocodeListener {
                    override fun onGeocode(addresses: MutableList<Address>) {
                        if (continuation.isActive) continuation.resume(addresses.toList())
                    }

                    override fun onError(errorMessage: String?) {
                        if (continuation.isActive) continuation.resume(emptyList())
                    }
                }
                runCatching { geocoder.getFromLocation(latitude, longitude, 3, listener) }
                    .onFailure { if (continuation.isActive) continuation.resume(emptyList()) }
            }
        } else {
            withContext(Dispatchers.IO) {
                @Suppress("DEPRECATION")
                runCatching { geocoder.getFromLocation(latitude, longitude, 3) }.getOrNull().orEmpty()
            }
        }
    }

    /** Town or village first; a neighbourhood, district, state or country only when that is all there is. */
    private fun Address.placeLabel(): String? =
        listOf(locality, subLocality, subAdminArea, adminArea, countryName)
            .firstOrNull { !it.isNullOrBlank() && it.any(Char::isLetter) }
            ?.trim()

    private suspend fun geocode(query: String, limit: Int): List<Address> {
        val geocoder = Geocoder(appContext, Locale.ENGLISH)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            geocodeAsync(geocoder, query, limit)
        } else {
            withContext(Dispatchers.IO) {
                @Suppress("DEPRECATION")
                runCatching { geocoder.getFromLocationName(query, limit) }.getOrNull().orEmpty()
            }
        }
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private suspend fun geocodeAsync(geocoder: Geocoder, query: String, limit: Int): List<Address> =
        suspendCancellableCoroutine { continuation ->
            val listener = object : Geocoder.GeocodeListener {
                override fun onGeocode(addresses: MutableList<Address>) {
                    if (continuation.isActive) continuation.resume(addresses.toList())
                }

                override fun onError(errorMessage: String?) {
                    if (continuation.isActive) continuation.resume(emptyList())
                }
            }
            runCatching { geocoder.getFromLocationName(query, limit, listener) }
                .onFailure { if (continuation.isActive) continuation.resume(emptyList()) }
        }

    private fun Address.toPlaceResult(): PlaceResult? {
        if (!hasLatitude() || !hasLongitude()) return null
        val name = listOf(featureName, locality, subAdminArea, adminArea, countryName)
            .firstOrNull { !it.isNullOrBlank() && it.any(Char::isLetter) }
            ?: return null
        val detail = listOf(locality, adminArea, countryName)
            .filter { !it.isNullOrBlank() && !it.equals(name, ignoreCase = true) }
            .distinct()
            .joinToString(", ")
        return PlaceResult(
            name = name,
            nameUrdu = null,
            detail = detail,
            detailUrdu = null,
            latitude = latitude,
            longitude = longitude,
            zoneId = zoneFor(countryCode, longitude)
        )
    }

    private companion object {
        const val GEOCODER_TIMEOUT_MS = 8_000L
        const val NEAR_BUILT_IN_KM = 15.0
        const val KASHMIR_ZONE = PrayerCalculationConfig.DEFAULT_TIMEZONE_ID

        fun distanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
            val dLat = Math.toRadians(lat2 - lat1)
            val dLon = Math.toRadians(lon2 - lon1)
            val a = sin(dLat / 2).pow(2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
            return 2 * 6371.0 * asin(sqrt(a.coerceIn(0.0, 1.0)))
        }

        /** Lower-case letters and digits only, so "Charar-e-Sharief" matches "chararesharief". */
        fun matchKey(text: String): String =
            text.lowercase(Locale.ROOT).filter { it.isLetterOrDigit() }

        /** 0 = name starts with the query, 1 = name contains it, null = no match. */
        fun rank(place: PlaceResult, q: String): Int? {
            val keys = listOfNotNull(matchKey(place.name), place.nameUrdu?.let(::matchKey))
            return when {
                keys.any { it.startsWith(q) } -> if (place.district != null) 0 else 1
                keys.any { it.contains(q) } -> 2
                else -> null
            }
        }

        /**
         * The time zone of a place in [countryCode]: India is always Kashmir time; a country with
         * one zone uses it; for wider countries the zone whose offset best fits the longitude.
         */
        fun zoneFor(countryCode: String?, longitude: Double): String? {
            val cc = countryCode?.uppercase(Locale.ROOT)?.takeIf { it.length == 2 } ?: return null
            if (cc == "IN") return KASHMIR_ZONE
            val ids = runCatching {
                android.icu.util.TimeZone.getAvailableIDs(
                    android.icu.util.TimeZone.SystemTimeZoneType.CANONICAL_LOCATION,
                    cc,
                    null
                ).toList()
            }.getOrDefault(emptyList())
                .filter { id -> runCatching { ZoneId.of(id) }.isSuccess }
                .sorted()
            if (ids.isEmpty()) return null
            if (ids.size == 1) return ids.first()
            val phoneZone = ZoneId.systemDefault().id
            if (phoneZone in ids) return phoneZone
            val solarHours = longitude / 15.0
            return ids.minByOrNull { id ->
                val offsetHours = android.icu.util.TimeZone.getTimeZone(id).rawOffset / 3_600_000.0
                abs(offsetHours - solarHours)
            }
        }

        private enum class Region(val english: String, val urdu: String) {
            KASHMIR("Kashmir", "کشمیر"),
            JAMMU("Jammu", "جموں"),
            LADAKH("Ladakh", "لداخ")
        }

        private fun town(en: String, ur: String, lat: Double, lon: Double, region: Region) = PlaceResult(
            name = en,
            nameUrdu = ur,
            detail = region.english,
            detailUrdu = region.urdu,
            latitude = lat,
            longitude = lon,
            zoneId = KASHMIR_ZONE
        )

        /** Built-in districts first, then towns across Jammu, Kashmir and Ladakh. */
        val builtInPlaces: List<PlaceResult> by lazy {
            KashmirDistrict.entries.map { d ->
                PlaceResult(
                    name = d.englishName,
                    nameUrdu = d.urduName,
                    detail = "District · Kashmir",
                    detailUrdu = "ضلع · کشمیر",
                    latitude = d.latitude,
                    longitude = d.longitude,
                    zoneId = KASHMIR_ZONE,
                    district = d
                )
            } + listOf(
                town("Sopore", "سوپور", 34.2867, 74.4703, Region.KASHMIR),
                town("Pahalgam", "پہلگام", 34.0161, 75.3150, Region.KASHMIR),
                town("Gulmarg", "گلمرگ", 34.0484, 74.3805, Region.KASHMIR),
                town("Tangmarg", "ٹنگمرگ", 34.0600, 74.4250, Region.KASHMIR),
                town("Sonamarg", "سونمرگ", 34.3036, 75.2931, Region.KASHMIR),
                town("Kangan", "کنگن", 34.2620, 74.9050, Region.KASHMIR),
                town("Pampore", "پانپور", 34.0153, 74.9335, Region.KASHMIR),
                town("Awantipora", "اونتی پورہ", 33.9197, 75.0128, Region.KASHMIR),
                town("Tral", "ترال", 33.9277, 75.1155, Region.KASHMIR),
                town("Bijbehara", "بجبہاڑہ", 33.7930, 75.1070, Region.KASHMIR),
                town("Kokernag", "کوکرناگ", 33.5868, 75.3110, Region.KASHMIR),
                town("Qazigund", "قاضی گنڈ", 33.5904, 75.1650, Region.KASHMIR),
                town("Charar-e-Sharief", "چرارِ شریف", 33.8626, 74.7700, Region.KASHMIR),
                town("Beerwah", "بیروہ", 34.0105, 74.5950, Region.KASHMIR),
                town("Pattan", "پٹن", 34.1600, 74.5560, Region.KASHMIR),
                town("Handwara", "ہندواڑہ", 34.3996, 74.2817, Region.KASHMIR),
                town("Uri", "اوڑی", 34.0833, 74.0500, Region.KASHMIR),
                town("Banihal", "بانہال", 33.4370, 75.1950, Region.JAMMU),
                town("Jammu", "جموں", 32.7266, 74.8570, Region.JAMMU),
                town("Udhampur", "ادھمپور", 32.9160, 75.1416, Region.JAMMU),
                town("Kathua", "کٹھوعہ", 32.3863, 75.5173, Region.JAMMU),
                town("Rajouri", "راجوری", 33.3780, 74.3090, Region.JAMMU),
                town("Poonch", "پونچھ", 33.7700, 74.0925, Region.JAMMU),
                town("Doda", "ڈوڈہ", 33.1458, 75.5480, Region.JAMMU),
                town("Kishtwar", "کشتواڑ", 33.3116, 75.7662, Region.JAMMU),
                town("Kargil", "کرگل", 34.5539, 76.1349, Region.LADAKH),
                town("Leh", "لیہ", 34.1526, 77.5771, Region.LADAKH)
            )
        }
    }
}
