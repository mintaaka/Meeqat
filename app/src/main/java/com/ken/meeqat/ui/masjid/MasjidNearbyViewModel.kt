package com.ken.meeqat.ui.masjid

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ken.meeqat.data.location.LocationRepository
import com.ken.meeqat.data.masjid.NearbyMasjid
import com.ken.meeqat.data.masjid.NearbyMasjidRepository
import com.ken.meeqat.data.masjid.NearbyMasjidResult
import com.ken.meeqat.data.masjid.MasjidSource
import com.ken.meeqat.data.preferences.UserPreferencesRepository
import com.ken.meeqat.domain.model.AppLanguageOption
import com.ken.meeqat.domain.model.MasjidRange
import com.ken.meeqat.domain.model.UserPreferences
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Where the search was made from: the phone's position, or the location chosen in the app. */
data class MasjidSearchOrigin(
    val latitude: Double,
    val longitude: Double,
    /** Place name when not searching from GPS (e.g. "Srinagar"); null for the phone's position. */
    val placeName: String?
)

enum class MasjidProblem { OFFLINE, FAILED, NONE_FOUND }

data class MasjidNearbyUiState(
    val isLoading: Boolean = false,
    val origin: MasjidSearchOrigin? = null,
    val masjids: List<NearbyMasjid> = emptyList(),
    /** The open map service that found [masjids]. */
    val source: MasjidSource? = null,
    val problem: MasjidProblem? = null,
    /** Technical detail for a FAILED problem, such as the server's HTTP status. */
    val problemDetail: String? = null,
    val hasLocationPermission: Boolean = false,
    /** How far to look: a set distance, or the nearest few. */
    val range: MasjidRange = MasjidRange.NEAREST
)

class MasjidNearbyViewModel(
    private val preferencesRepository: UserPreferencesRepository,
    private val locationRepository: LocationRepository,
    private val masjidRepository: NearbyMasjidRepository
) : ViewModel() {

    // Starts in the loading state: the first onScreenShown() always searches.
    private val _state = MutableStateFlow(
        MasjidNearbyUiState(
            isLoading = true,
            hasLocationPermission = locationRepository.hasLocationPermission()
        )
    )
    val state: StateFlow<MasjidNearbyUiState> = _state.asStateFlow()

    private var searchJob: Job? = null
    private var lastSearchAtMillis: Long = 0L

    /**
     * Called each time the screen opens. This model outlives the screen, so search again when
     * there is no result yet or the last search is a few minutes old (the user may have moved).
     */
    fun onScreenShown() {
        val stale = SystemClock.elapsedRealtime() - lastSearchAtMillis > STALE_AFTER_MILLIS
        if (lastSearchAtMillis == 0L || stale) refresh()
    }

    /** Shows masjids within [range] (or the nearest few), remembers the choice and searches again. */
    fun setRange(range: MasjidRange) {
        if (range == _state.value.range && !_state.value.isLoading && _state.value.problem == null) return
        // Clear the old list, so the loading card shows while the new range is searched.
        _state.update { it.copy(range = range, masjids = emptyList(), source = null) }
        viewModelScope.launch { preferencesRepository.setMasjidRange(range) }
        refresh(rangeOverride = range)
    }

    /** Finds the nearest masjids again, from a fresh position. Cancels a search in progress. */
    fun refresh() = refresh(rangeOverride = null)

    private fun refresh(rangeOverride: MasjidRange?) {
        searchJob?.cancel()
        lastSearchAtMillis = SystemClock.elapsedRealtime()
        searchJob = viewModelScope.launch {
            val hasPermission = locationRepository.hasLocationPermission()
            _state.update {
                it.copy(isLoading = true, problem = null, problemDetail = null, hasLocationPermission = hasPermission)
            }

            val prefs = preferencesRepository.preferencesFlow.first()
            // A range just chosen may not be saved yet, so it wins over the stored one.
            val range = rangeOverride ?: prefs.masjidRange
            _state.update { it.copy(range = range) }
            val origin = resolveOrigin(prefs, hasPermission)
            _state.update { it.copy(origin = origin) }

            val preferUrdu = prefs.language == AppLanguageOption.URDU
            when (val result = masjidRepository.findNearby(origin.latitude, origin.longitude, preferUrdu, range)) {
                is NearbyMasjidResult.Found -> _state.update {
                    it.copy(
                        isLoading = false,
                        masjids = result.masjids,
                        source = result.source,
                        problem = if (result.masjids.isEmpty()) MasjidProblem.NONE_FOUND else null
                    )
                }
                // Keep the last list on screen; the problem card explains why it didn't refresh.
                NearbyMasjidResult.Offline -> _state.update {
                    it.copy(isLoading = false, problem = MasjidProblem.OFFLINE)
                }
                is NearbyMasjidResult.Failed -> _state.update {
                    it.copy(isLoading = false, problem = MasjidProblem.FAILED, problemDetail = result.detail)
                }
            }
        }
    }

    /**
     * "Nearby" means where the phone is: use a fresh GPS fix when location is allowed. Otherwise
     * fall back to the location chosen in the app (district, searched place or last GPS fix).
     */
    private suspend fun resolveOrigin(prefs: UserPreferences, hasPermission: Boolean): MasjidSearchOrigin {
        if (hasPermission) {
            val fix = locationRepository.fetchBestOfflineLocation(fallbackDistrict = prefs.selectedDistrict)
            if (fix.fromLiveGps) {
                return MasjidSearchOrigin(fix.latitude, fix.longitude, placeName = null)
            }
        }
        val active = locationRepository.resolveActiveLocation(prefs)
        val name = when {
            active.isUsingLiveGps -> null
            prefs.language == AppLanguageOption.URDU -> active.urduName
            else -> active.englishName
        }
        return MasjidSearchOrigin(active.latitude, active.longitude, placeName = name)
    }

    private companion object {
        const val STALE_AFTER_MILLIS = 2 * 60 * 1000L
    }
}
