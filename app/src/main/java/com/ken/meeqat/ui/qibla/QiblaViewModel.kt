package com.ken.meeqat.ui.qibla

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ken.meeqat.data.location.LocationRepository
import com.ken.meeqat.data.prayer.PrayerCalculationConfig
import com.ken.meeqat.data.preferences.UserPreferencesRepository
import com.ken.meeqat.data.qibla.QiblaCalculator
import com.ken.meeqat.domain.model.AppLanguageOption
import com.ken.meeqat.domain.model.KashmirDistrict
import com.ken.meeqat.domain.model.VibrationStrength
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class QiblaUiState(
    val district: KashmirDistrict = PrayerCalculationConfig.DEFAULT_DISTRICT,
    val gpsLabel: String? = null,
    val latitude: Double = PrayerCalculationConfig.DEFAULT_LATITUDE,
    val longitude: Double = PrayerCalculationConfig.DEFAULT_LONGITUDE,
    val qiblaBearingDegrees: Double = QiblaCalculator.calculateBearingDegrees(
        PrayerCalculationConfig.DEFAULT_LATITUDE,
        PrayerCalculationConfig.DEFAULT_LONGITUDE
    ),
    val distanceToKaabaKm: Double = QiblaCalculator.distanceToKaabaKm(
        PrayerCalculationConfig.DEFAULT_LATITUDE,
        PrayerCalculationConfig.DEFAULT_LONGITUDE
    ),
    val usingGps: Boolean = false,
    val permissionGranted: Boolean = false,
    val isRefreshingLocation: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val vibrationStrength: VibrationStrength = VibrationStrength.MEDIUM,
    val language: AppLanguageOption = AppLanguageOption.ENGLISH
)

class QiblaViewModel(
    private val preferencesRepository: UserPreferencesRepository,
    private val locationRepository: LocationRepository
) : ViewModel() {

    private val gpsSnapshot = MutableStateFlow<GpsOverride?>(null)
    private val refreshing = MutableStateFlow(false)
    private val permissionGranted = MutableStateFlow(locationRepository.hasLocationPermission())

    private data class GpsOverride(
        val latitude: Double,
        val longitude: Double,
        val label: String,
        val fromLiveGps: Boolean
    )

    val uiState: StateFlow<QiblaUiState> = combine(
        preferencesRepository.preferencesFlow,
        gpsSnapshot,
        refreshing,
        permissionGranted
    ) { prefs, gps, isRefreshing, hasPerm ->
        val activePrefLoc = locationRepository.resolveActiveLocation(prefs)
        val lat = gps?.latitude ?: activePrefLoc.latitude
        val lon = gps?.longitude ?: activePrefLoc.longitude
        val usingGps = gps?.fromLiveGps ?: activePrefLoc.isUsingLiveGps

        QiblaUiState(
            district = prefs.selectedDistrict,
            gpsLabel = when {
                usingGps -> gps?.label ?: activePrefLoc.englishName
                activePrefLoc.isSearchedPlace && gps == null -> if (prefs.language == AppLanguageOption.URDU) {
                    activePrefLoc.urduName
                } else {
                    activePrefLoc.englishName
                }
                else -> null
            },
            latitude = lat,
            longitude = lon,
            qiblaBearingDegrees = QiblaCalculator.calculateBearingDegrees(lat, lon),
            distanceToKaabaKm = QiblaCalculator.distanceToKaabaKm(lat, lon),
            usingGps = usingGps,
            permissionGranted = hasPerm,
            isRefreshingLocation = isRefreshing,
            hapticsEnabled = prefs.hapticsEnabled,
            vibrationStrength = prefs.vibrationStrength,
            language = prefs.language
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = QiblaUiState()
    )

    fun refreshLocation() {
        val granted = locationRepository.hasLocationPermission()
        permissionGranted.value = granted
        viewModelScope.launch {
            refreshing.value = true
            try {
                val selectedDistrict = preferencesRepository.preferencesFlow.first().selectedDistrict
                val res = locationRepository.fetchBestOfflineLocation(fallbackDistrict = selectedDistrict)
                gpsSnapshot.value = GpsOverride(
                    latitude = res.latitude,
                    longitude = res.longitude,
                    label = res.label,
                    fromLiveGps = res.fromLiveGps
                )
            } finally {
                refreshing.value = false
            }
        }
    }
}
