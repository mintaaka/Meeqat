package com.ken.meeqat.ui.dates

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ken.meeqat.alarms.PrayerAlarmScheduler
import com.ken.meeqat.core.time.TimeProvider
import com.ken.meeqat.data.calendar.HijriCalendarService
import com.ken.meeqat.data.calendar.HijriDateInfo
import com.ken.meeqat.data.calendar.IslamicEventCountdown
import com.ken.meeqat.data.location.LocationRepository
import com.ken.meeqat.data.prayer.PrayerRepository
import com.ken.meeqat.data.preferences.UserPreferencesRepository
import com.ken.meeqat.domain.model.AppLanguageOption
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class IslamicDatesUiState(
    val todayHijri: HijriDateInfo? = null,
    val adjustmentDays: Int = 0,
    val language: AppLanguageOption = AppLanguageOption.ENGLISH,
    val events: List<IslamicEventCountdown> = emptyList()
)

class IslamicDatesViewModel(
    private val preferencesRepository: UserPreferencesRepository,
    private val locationRepository: LocationRepository,
    private val prayerRepository: PrayerRepository,
    private val hijriCalendarService: HijriCalendarService,
    private val alarmScheduler: PrayerAlarmScheduler,
    private val timeProvider: TimeProvider
) : ViewModel() {

    val uiState: StateFlow<IslamicDatesUiState> = preferencesRepository.preferencesFlow
        .map { prefs ->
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
            val rolledOver = !now.isBefore(schedule.iftarStart.toInstant())
            val todayHijri = hijriCalendarService.getHijriDate(
                gregorianDate = today,
                adjustmentDays = prefs.hijriAdjustmentDays,
                todayGregorian = today,
                cachedOnlineHijri = prefs.cachedOnlineHijri,
                rolledOverAtMaghrib = rolledOver
            )
            val events = hijriCalendarService.getUpcomingEvents(
                today = today,
                adjustmentDays = prefs.hijriAdjustmentDays,
                rolledOverAtMaghrib = rolledOver
            )
            IslamicDatesUiState(
                todayHijri = todayHijri,
                adjustmentDays = prefs.hijriAdjustmentDays,
                language = prefs.language,
                events = events
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = IslamicDatesUiState()
        )

    fun setHijriAdjustment(days: Int) {
        viewModelScope.launch {
            preferencesRepository.setHijriAdjustmentDays(days)
            alarmScheduler.rescheduleAllAlarms()
        }
    }
}
