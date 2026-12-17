package com.ken.meeqat

import android.app.LocaleManager
import android.content.Context
import android.os.Build
import android.os.LocaleList
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ken.meeqat.alarms.PrayerAlarmScheduler
import com.ken.meeqat.core.time.TimeProvider
import com.ken.meeqat.data.calendar.HijriCalendarService
import com.ken.meeqat.data.calendar.HijriRefreshResult
import com.ken.meeqat.data.calendar.HijriSyncManager
import com.ken.meeqat.data.location.LocationRepository
import com.ken.meeqat.data.location.isCoordinateLabel
import com.ken.meeqat.data.prayer.PrayerRepository
import com.ken.meeqat.data.preferences.UserPreferencesRepository
import com.ken.meeqat.domain.model.AppFontOption
import com.ken.meeqat.domain.model.AppLanguageOption
import com.ken.meeqat.domain.model.CalculationMethodOption
import com.ken.meeqat.domain.model.KashmirDistrict
import com.ken.meeqat.domain.model.LocationMode
import com.ken.meeqat.domain.model.PrayerType
import com.ken.meeqat.domain.model.SavedPlace
import com.ken.meeqat.domain.model.UserPreferences
import com.ken.meeqat.notifications.InAppBannerCoordinator
import com.ken.meeqat.notifications.InAppPrayerAlert
import com.ken.meeqat.ui.components.TimeFormatters
import com.ken.meeqat.ui.i18n.MeeqatStrings
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant

class MainViewModel(
    context: Context,
    private val preferencesRepository: UserPreferencesRepository,
    private val locationRepository: LocationRepository,
    private val prayerRepository: PrayerRepository,
    private val hijriCalendarService: HijriCalendarService,
    private val hijriSyncManager: HijriSyncManager,
    private val alarmScheduler: PrayerAlarmScheduler,
    private val inAppBannerCoordinator: InAppBannerCoordinator,
    private val timeProvider: TimeProvider
) : ViewModel() {

    private val appContext = context.applicationContext

    val loadedPreferences: StateFlow<UserPreferences?> = preferencesRepository.preferencesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = null
        )

    val preferences: StateFlow<UserPreferences> = loadedPreferences
        .filterNotNull()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = UserPreferences()
        )

    val activeBanner: StateFlow<InAppPrayerAlert?> = inAppBannerCoordinator.activeAlert

    private val _isRefreshingHijri = MutableStateFlow(false)
    val isRefreshingHijri: StateFlow<Boolean> = _isRefreshingHijri.asStateFlow()

    private val _snackbarMessages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarMessages: SharedFlow<String> = _snackbarMessages.asSharedFlow()

    init {
        // A GPS fix saved before place names were looked up (or while offline) still reads as
        // coordinates: name it once the preferences have loaded.
        viewModelScope.launch {
            val prefs = loadedPreferences.filterNotNull().first()
            if (prefs.locationMode == LocationMode.AUTO_GPS && isCoordinateLabel(prefs.lastGpsLabel)) {
                runCatching { locationRepository.refreshGpsPlaceName(prefs) }
            }
        }
    }

    fun selectDistrict(district: KashmirDistrict) {
        viewModelScope.launch {
            preferencesRepository.setLocationMode(LocationMode.DISTRICT)
            preferencesRepository.setSelectedDistrict(district)
            alarmScheduler.rescheduleAllAlarms()
        }
    }

    fun selectAutoGps() {
        viewModelScope.launch {
            preferencesRepository.setLocationMode(LocationMode.AUTO_GPS)
            if (locationRepository.hasLocationPermission()) {
                locationRepository.fetchBestOfflineLocation(
                    fallbackDistrict = preferences.value.selectedDistrict
                )
            }
            alarmScheduler.rescheduleAllAlarms()
        }
    }

    fun selectSearchedPlace(place: SavedPlace) {
        viewModelScope.launch {
            preferencesRepository.setSearchedPlace(place)
            alarmScheduler.rescheduleAllAlarms()
        }
    }

    fun selectCalculationMethod(method: CalculationMethodOption) {
        viewModelScope.launch {
            preferencesRepository.setCalculationMethod(method)
            alarmScheduler.rescheduleAllAlarms()
        }
    }

    fun setUse24HourFormat(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setUse24HourFormat(enabled)
            alarmScheduler.rescheduleAllAlarms()
        }
    }

    fun selectLanguage(language: AppLanguageOption) {
        viewModelScope.launch {
            preferencesRepository.setLanguage(language)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                runCatching {
                    appContext.getSystemService(LocaleManager::class.java)
                        ?.applicationLocales = LocaleList.forLanguageTags(language.tag)
                }
            }
            alarmScheduler.rescheduleAllAlarms()
        }
    }

    fun setFontOption(font: AppFontOption) {
        viewModelScope.launch {
            preferencesRepository.setFontOption(font)
        }
    }

    fun completeOnboarding(
        method: CalculationMethodOption,
        locationMode: LocationMode,
        district: KashmirDistrict
    ) {
        viewModelScope.launch {
            preferencesRepository.completeOnboarding(method, locationMode, district)
            if (locationMode == LocationMode.AUTO_GPS && locationRepository.hasLocationPermission()) {
                locationRepository.fetchBestOfflineLocation(fallbackDistrict = district)
            }
            alarmScheduler.rescheduleAllAlarms()
        }
    }

    fun refreshHijriDateNow() {
        if (_isRefreshingHijri.value) return
        viewModelScope.launch {
            _isRefreshingHijri.value = true
            try {
                val prefs = preferences.value
                val strings = MeeqatStrings.forLanguage(prefs.language)
                val location = locationRepository.resolveActiveLocation(prefs)
                val now = timeProvider.now()
                val today = now.atZone(location.zoneId).toLocalDate()
                val schedule = prayerRepository.getScheduleForDate(
                    date = today,
                    location = location,
                    method = prefs.calculationMethod,
                    offsets = prefs.prayerOffsets,
                    enabledReminders = prefs.enabledReminders
                )
                val effectiveRefDate = hijriCalendarService.effectiveIslamicCivilDate(
                    gregorianDate = today,
                    now = now,
                    todayMaghribOrIftar = schedule.iftarStart.toInstant()
                )
                val outcome = hijriSyncManager.refreshNow(today, effectiveRefDate)
                val message = when (outcome) {
                    is HijriRefreshResult.Updated -> {
                        val updatedInfo = hijriCalendarService.getHijriDate(
                            gregorianDate = today,
                            adjustmentDays = prefs.hijriAdjustmentDays,
                            todayGregorian = today,
                            cachedOnlineHijri = com.ken.meeqat.domain.model.CachedOnlineHijri(
                                gregorianDateIso = today.toString(),
                                day = outcome.parsed.day,
                                month = outcome.parsed.monthNumber,
                                year = outcome.parsed.year,
                                fetchedAtMillis = outcome.fetchedAtMillis
                            )
                        )
                        val timeText = TimeFormatters.formatTime(
                            dateTime = Instant.ofEpochMilli(outcome.fetchedAtMillis).atZone(location.zoneId),
                            use24Hour = prefs.use24HourFormat,
                            language = prefs.language
                        )
                        String.format(strings.hijriRefreshUpdatedFormat, "${updatedInfo.format(prefs.language)} ($timeText)")
                    }
                    is HijriRefreshResult.ValidationRejected -> {
                        val rejectedLabel = "${outcome.rejected.day}/${outcome.rejected.monthNumber}/${outcome.rejected.year}"
                        String.format(strings.hijriRefreshRejectedFormat, rejectedLabel)
                    }
                    HijriRefreshResult.Offline -> strings.hijriRefreshOfflineFallback
                    HijriRefreshResult.FetchFailed -> strings.hijriRefreshFailedFallback
                }
                _snackbarMessages.tryEmit(message)
            } finally {
                _isRefreshingHijri.value = false
            }
        }
    }

    fun dismissBanner() {
        inAppBannerCoordinator.dismissBanner()
    }

    fun turnOffFromBanner(prayerType: PrayerType, isPreReminder: Boolean) {
        inAppBannerCoordinator.dismissBanner()
        viewModelScope.launch {
            if (isPreReminder) {
                preferencesRepository.setPreReminderEnabled(prayerType, false)
            } else {
                preferencesRepository.setReminderEnabled(prayerType, false)
            }
            alarmScheduler.cancelAlarm(prayerType)
            alarmScheduler.rescheduleAllAlarms()
        }
    }
}
