package com.ken.meeqat.data.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import com.ken.meeqat.core.time.TimeProvider
import com.ken.meeqat.data.prayer.PrayerCalculationConfig
import com.ken.meeqat.data.preferences.UserPreferencesRepository
import com.ken.meeqat.domain.model.KashmirDistrict
import com.ken.meeqat.domain.model.LocationConfig
import com.ken.meeqat.domain.model.LocationMode
import com.ken.meeqat.domain.model.UserPreferences
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.time.ZoneId
import java.util.Locale
import kotlin.coroutines.resume

data class GpsLocationResult(
    val latitude: Double,
    val longitude: Double,
    val label: String,
    val fromLiveGps: Boolean
)

interface LocationRepository {
    fun resolveActiveLocation(preferences: UserPreferences): LocationConfig
    fun hasLocationPermission(): Boolean
    suspend fun fetchBestOfflineLocation(fallbackDistrict: KashmirDistrict): GpsLocationResult

    /** Looks up the place name of the saved GPS fix when it is still shown as coordinates. */
    suspend fun refreshGpsPlaceName(preferences: UserPreferences)
}

/** True for the coordinate label saved when no place name could be found. */
fun isCoordinateLabel(label: String?): Boolean =
    label.isNullOrBlank() || label.startsWith("GPS (")

class AndroidLocationRepository(
    private val context: Context,
    private val preferencesRepository: UserPreferencesRepository,
    private val timeProvider: TimeProvider,
    private val placeSearch: PlaceSearch
) : LocationRepository {

    override fun resolveActiveLocation(preferences: UserPreferences): LocationConfig {
        val district = preferences.selectedDistrict
        val kashmirZone = runCatching { ZoneId.of(PrayerCalculationConfig.DEFAULT_TIMEZONE_ID) }
            .getOrElse { timeProvider.systemZoneId() }
        val searched = preferences.searchedPlace

        return if (preferences.locationMode == LocationMode.SEARCHED && searched != null) {
            LocationConfig(
                district = district,
                englishName = searched.name,
                urduName = searched.nameUrdu ?: searched.name,
                latitude = searched.latitude,
                longitude = searched.longitude,
                zoneId = searched.zoneId
                    ?.let { id -> runCatching { ZoneId.of(id) }.getOrNull() }
                    ?: timeProvider.systemZoneId(),
                isAutoGps = false,
                isUsingLiveGps = false,
                isSearchedPlace = true
            )
        } else if (preferences.locationMode == LocationMode.AUTO_GPS &&
            preferences.lastGpsLatitude != null &&
            preferences.lastGpsLongitude != null
        ) {
            val label = preferences.lastGpsLabel
            LocationConfig(
                district = district,
                englishName = label ?: "GPS Location",
                urduName = label?.let { placeSearch.urduNameFor(it) ?: it } ?: "جی پی ایس مقام",
                latitude = preferences.lastGpsLatitude,
                longitude = preferences.lastGpsLongitude,
                zoneId = timeProvider.systemZoneId(),
                isAutoGps = true,
                isUsingLiveGps = true
            )
        } else {
            LocationConfig(
                district = district,
                englishName = district.englishName,
                urduName = district.urduName,
                latitude = district.latitude,
                longitude = district.longitude,
                zoneId = kashmirZone,
                isAutoGps = preferences.locationMode == LocationMode.AUTO_GPS,
                isUsingLiveGps = false
            )
        }
    }

    override fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    @SuppressLint("MissingPermission")
    override suspend fun fetchBestOfflineLocation(fallbackDistrict: KashmirDistrict): GpsLocationResult {
        if (!hasLocationPermission()) {
            return districtFallback(fallbackDistrict)
        }

        val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return districtFallback(fallbackDistrict)

        val providers = buildList {
            if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                add(LocationManager.GPS_PROVIDER)
            }
            if (locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) {
                add(LocationManager.NETWORK_PROVIDER)
            }
            add(LocationManager.PASSIVE_PROVIDER)
        }

        val lastKnown = providers.mapNotNull { provider ->
            runCatching { locationManager.getLastKnownLocation(provider) }.getOrNull()
        }.maxByOrNull { it.time }

        val activeProvider = when {
            locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER) -> LocationManager.GPS_PROVIDER
            locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) -> LocationManager.NETWORK_PROVIDER
            else -> null
        }

        val freshLocation: Location? = if (activeProvider != null) {
            withTimeoutOrNull(4_500L) {
                suspendCancellableCoroutine { continuation ->
                    val cancelSignal = android.os.CancellationSignal()
                    continuation.invokeOnCancellation { cancelSignal.cancel() }
                    runCatching {
                        LocationManagerCompat.getCurrentLocation(
                            locationManager,
                            activeProvider,
                            cancelSignal,
                            ContextCompat.getMainExecutor(context)
                        ) { loc ->
                            if (continuation.isActive) {
                                continuation.resume(loc)
                            }
                        }
                    }.onFailure {
                        if (continuation.isActive) continuation.resume(null)
                    }
                }
            }
        } else {
            null
        }

        val chosen = freshLocation ?: lastKnown
        if (chosen != null) {
            // Save the fix at once (timings update straight away), then name the place.
            val coordinates = coordinateLabel(chosen.latitude, chosen.longitude)
            preferencesRepository.updateLastGpsLocation(
                latitude = chosen.latitude,
                longitude = chosen.longitude,
                label = coordinates
            )
            val name = placeSearch.nameFor(chosen.latitude, chosen.longitude)?.english
            if (name != null) {
                preferencesRepository.updateLastGpsLocation(
                    latitude = chosen.latitude,
                    longitude = chosen.longitude,
                    label = name
                )
            }
            return GpsLocationResult(
                latitude = chosen.latitude,
                longitude = chosen.longitude,
                label = name ?: coordinates,
                fromLiveGps = true
            )
        }

        return districtFallback(fallbackDistrict)
    }

    override suspend fun refreshGpsPlaceName(preferences: UserPreferences) {
        val lat = preferences.lastGpsLatitude ?: return
        val lon = preferences.lastGpsLongitude ?: return
        if (!isCoordinateLabel(preferences.lastGpsLabel)) return
        val name = placeSearch.nameFor(lat, lon)?.english ?: return
        preferencesRepository.updateLastGpsLocation(latitude = lat, longitude = lon, label = name)
    }

    private fun coordinateLabel(latitude: Double, longitude: Double): String = String.format(
        Locale.US,
        "GPS (%.4f° %s, %.4f° %s)",
        kotlin.math.abs(latitude),
        if (latitude >= 0) "N" else "S",
        kotlin.math.abs(longitude),
        if (longitude >= 0) "E" else "W"
    )

    private fun districtFallback(district: KashmirDistrict): GpsLocationResult = GpsLocationResult(
        latitude = district.latitude,
        longitude = district.longitude,
        label = district.englishName,
        fromLiveGps = false
    )
}
