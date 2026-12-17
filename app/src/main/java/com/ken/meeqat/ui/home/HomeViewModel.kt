package com.ken.meeqat.ui.home

import android.content.Context
import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ken.meeqat.alarms.PrayerAlarmScheduler
import com.ken.meeqat.core.time.TimeProvider
import com.ken.meeqat.data.calendar.HijriCalendarService
import com.ken.meeqat.data.calendar.HijriDateInfo
import com.ken.meeqat.data.calendar.HijriSyncManager
import com.ken.meeqat.data.calendar.IslamicEventCountdown
import com.ken.meeqat.data.location.LocationRepository
import com.ken.meeqat.data.prayer.PrayerCalculationConfig
import com.ken.meeqat.data.prayer.PrayerRepository
import com.ken.meeqat.data.prayer.SunMoonCalculator
import com.ken.meeqat.data.prayer.SunMoonInfo
import com.ken.meeqat.data.preferences.UserPreferencesRepository
import com.ken.meeqat.domain.model.DailyPrayerSchedule
import com.ken.meeqat.domain.model.IftarSahurMode
import com.ken.meeqat.domain.model.LocationConfig
import com.ken.meeqat.domain.model.PrayerDashboardState
import com.ken.meeqat.domain.model.PrayerStreakPolicy
import com.ken.meeqat.domain.model.PrayerType
import com.ken.meeqat.domain.model.UserPreferences
import com.ken.meeqat.notifications.NotificationHelper
import com.ken.meeqat.widget.MeeqatWidgetUpdater
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.Instant
import java.time.LocalDate

data class HomeUiState(
    val dashboard: PrayerDashboardState? = null,
    val hijriDate: HijriDateInfo? = null,
    val sunMoonInfo: SunMoonInfo? = null,
    val nearestEvent: IslamicEventCountdown? = null,
    val nowInstant: Instant = Instant.EPOCH,
    val latitude: Double = PrayerCalculationConfig.DEFAULT_LATITUDE,
    val longitude: Double = PrayerCalculationConfig.DEFAULT_LONGITUDE,
    val todayCompletedPrayers: Set<PrayerType> = emptySet(),
    val effectiveStreakDays: Int = 0,
    val lastSevenDaysCompleted: List<Boolean> = List(7) { false },
    val preferences: UserPreferences = UserPreferences(),
    val exactAlarmMissing: Boolean = false,
    val notificationPermissionMissing: Boolean = false
)

private data class DayComputationBundle(
    val localDate: LocalDate,
    val location: LocationConfig,
    val preferences: UserPreferences,
    val todaySchedule: DailyPrayerSchedule,
    val tomorrowSchedule: DailyPrayerSchedule,
    val sunMoonInfo: SunMoonInfo,
    val preMaghribHijri: HijriDateInfo,
    val postMaghribHijri: HijriDateInfo,
    val preMaghribEvents: List<IslamicEventCountdown>,
    val postMaghribEvents: List<IslamicEventCountdown>
)

class HomeViewModel(
    private val appContext: Context,
    private val preferencesRepository: UserPreferencesRepository,
    private val locationRepository: LocationRepository,
    private val prayerRepository: PrayerRepository,
    private val hijriCalendarService: HijriCalendarService,
    private val hijriSyncManager: HijriSyncManager,
    private val alarmScheduler: PrayerAlarmScheduler,
    private val notificationHelper: NotificationHelper,
    private val timeProvider: TimeProvider
) : ViewModel() {

    @Volatile
    private var lastPostMaghribSyncEpochSeconds: Long = 0L

    @Volatile
    private var lastSyncedDate: LocalDate? = null

    private val _mashallahStreakEvents = MutableSharedFlow<Int>(extraBufferCapacity = 4)
    val mashallahStreakEvents: SharedFlow<Int> = _mashallahStreakEvents.asSharedFlow()

    private val dayKeyFlow = combine(
        timeProvider.tickerFlow(15_000L),
        preferencesRepository.preferencesFlow
    ) { now, prefs ->
        val location = locationRepository.resolveActiveLocation(prefs)
        now.atZone(location.zoneId).toLocalDate() to location
    }.distinctUntilChanged { a, b ->
        a.first == b.first &&
            a.second.latitude == b.second.latitude &&
            a.second.longitude == b.second.longitude &&
            a.second.zoneId == b.second.zoneId
    }

    private val dayBundleFlow = combine(
        dayKeyFlow,
        preferencesRepository.preferencesFlow,
        prayerRepository.onlineCacheVersion
    ) { (localDate, location), prefs, _ ->
        val todaySchedule = prayerRepository.getScheduleForDate(
            date = localDate,
            location = location,
            method = prefs.calculationMethod,
            offsets = prefs.prayerOffsets,
            enabledReminders = prefs.enabledReminders,
            enabledPreReminders = prefs.enabledPreReminders,
            showExtraTimings = prefs.showExtraTimings,
            ishaEndsAtMidnight = prefs.ishaEndsAtMidnight
        )
        val tomorrowSchedule = prayerRepository.getScheduleForDate(
            date = localDate.plusDays(1),
            location = location,
            method = prefs.calculationMethod,
            offsets = prefs.prayerOffsets,
            enabledReminders = prefs.enabledReminders,
            enabledPreReminders = prefs.enabledPreReminders,
            showExtraTimings = prefs.showExtraTimings,
            ishaEndsAtMidnight = prefs.ishaEndsAtMidnight
        )
        val sunMoonInfo = SunMoonCalculator.calculate(
            now = timeProvider.now(),
            date = localDate,
            latitude = location.latitude,
            longitude = location.longitude,
            zoneId = location.zoneId
        )
        val preHijri = hijriCalendarService.getHijriDate(
            gregorianDate = localDate,
            adjustmentDays = prefs.hijriAdjustmentDays,
            todayGregorian = localDate,
            cachedOnlineHijri = prefs.cachedOnlineHijri,
            rolledOverAtMaghrib = false
        )
        val postHijri = hijriCalendarService.getHijriDate(
            gregorianDate = localDate,
            adjustmentDays = prefs.hijriAdjustmentDays,
            todayGregorian = localDate,
            cachedOnlineHijri = prefs.cachedOnlineHijri,
            rolledOverAtMaghrib = true
        )
        val preEvents = hijriCalendarService.getUpcomingEvents(
            today = localDate,
            adjustmentDays = prefs.hijriAdjustmentDays,
            rolledOverAtMaghrib = false
        )
        val postEvents = hijriCalendarService.getUpcomingEvents(
            today = localDate,
            adjustmentDays = prefs.hijriAdjustmentDays,
            rolledOverAtMaghrib = true
        )

        DayComputationBundle(
            localDate = localDate,
            location = location,
            preferences = prefs,
            todaySchedule = todaySchedule,
            tomorrowSchedule = tomorrowSchedule,
            sunMoonInfo = sunMoonInfo,
            preMaghribHijri = preHijri,
            postMaghribHijri = postHijri,
            preMaghribEvents = preEvents,
            postMaghribEvents = postEvents
        )
    }.flowOn(Dispatchers.Default)
        // One computation of the day shared by the screen state and the tab-bar label.
        .shareIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), replay = 1)

    // Permission look-ups are system calls: checked every few seconds (and at once after
    // refreshAlarmsAndPermissions), not on every one-second tick.
    @Volatile
    private var permissionsCheckedAtMs = 0L
    private var exactAlarmMissing = false
    private var notificationPermissionMissing = false

    private fun refreshPermissionFlagsIfDue() {
        val nowMs = SystemClock.elapsedRealtime()
        if (permissionsCheckedAtMs != 0L && nowMs - permissionsCheckedAtMs < PERMISSION_RECHECK_MS) return
        permissionsCheckedAtMs = nowMs
        exactAlarmMissing = !alarmScheduler.canScheduleExactAlarms()
        notificationPermissionMissing = !notificationHelper.hasNotificationPermission()
    }

    // The streak and the week's history change only with the day or the saved preferences.
    private var streakMemoKey: Pair<UserPreferences, LocalDate>? = null
    private var streakMemo: Pair<Int, List<Boolean>> = 0 to emptyList()

    private fun streakFor(prefs: UserPreferences, localDate: LocalDate): Pair<Int, List<Boolean>> {
        val key = prefs to localDate
        if (streakMemoKey != key) {
            val effective = PrayerStreakPolicy.effectiveStreak(
                storedStreak = prefs.prayerStreakDays,
                lastCompletedFullDayIso = prefs.lastCompletedFullDayIso,
                today = localDate
            )
            val sevenDays = (6 downTo 0).map { daysAgo ->
                val d = localDate.minusDays(daysAgo.toLong()).toString()
                d in prefs.completedDayHistoryIso
            }
            streakMemo = effective to sevenDays
            streakMemoKey = key
        }
        return streakMemo
    }

    /**
     * Which fast countdown is running, Iftar by day and Sahur by night, for the Saum tab's name.
     * It wakes only at Fajr and at Iftar (and when the day changes), not every second.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    val fastTimerMode: StateFlow<IftarSahurMode?> = dayBundleFlow
        .transformLatest { bundle ->
            while (true) {
                val now = timeProvider.now()
                val fajr = bundle.todaySchedule.fajrStart.toInstant()
                val iftar = bundle.todaySchedule.iftarStart.toInstant()
                val next = when {
                    now.isBefore(fajr) -> fajr
                    now.isBefore(iftar) -> iftar
                    else -> null
                }
                emit(if (next == iftar) IftarSahurMode.UNTIL_IFTAR else IftarSahurMode.UNTIL_SAHUR_END)
                // After Iftar the Sahur countdown runs until tomorrow's bundle arrives.
                if (next == null) awaitCancellation()
                delay(Duration.between(now, next).toMillis().coerceAtLeast(0L) + 250L)
            }
        }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), null)

    val uiState: StateFlow<HomeUiState> = combine(
        timeProvider.tickerFlow(1_000L),
        dayBundleFlow
    ) { now, bundle ->
        val prefs = bundle.preferences
        val localDate = now.atZone(bundle.location.zoneId).toLocalDate()

        if (lastSyncedDate != localDate) {
            lastSyncedDate = localDate
            viewModelScope.launch(Dispatchers.IO) {
                preferencesRepository.syncDayStateIfNeeded(localDate)
            }
        }

        val rolledOverAtMaghrib = !now.isBefore(bundle.todaySchedule.iftarStart.toInstant())
        val hijriDate = if (rolledOverAtMaghrib) bundle.postMaghribHijri else bundle.preMaghribHijri
        val isRamadan = hijriDate.monthNumber == 9
        val nearestEvent = (if (rolledOverAtMaghrib) bundle.postMaghribEvents else bundle.preMaghribEvents)
            .firstOrNull()

        // Cached in PrayerRepository -> fast O(1) lookup each second without re-running astronomy
        val dashboard = prayerRepository.getDashboardState(
            now = now,
            location = bundle.location,
            method = prefs.calculationMethod,
            offsets = prefs.prayerOffsets,
            enabledReminders = prefs.enabledReminders,
            enabledPreReminders = prefs.enabledPreReminders,
            isRamadan = isRamadan,
            use24HourFormat = prefs.use24HourFormat,
            showExtraTimings = prefs.showExtraTimings,
            ishaEndsAtMidnight = prefs.ishaEndsAtMidnight
        )

        val maghribPlus10Min = dashboard.todaySchedule.maghribStart
            .plusMinutes(PrayerCalculationConfig.POST_MAGHRIB_HIJRI_SYNC_DELAY_MINUTES)
            .toInstant()
        if (!now.isBefore(maghribPlus10Min)) {
            maybeTriggerPostMaghribHijriSync(maghribPlus10Min)
        }

        val todayIso = localDate.toString()
        val todayDone = if (prefs.completedPrayersDateIso == todayIso) {
            prefs.completedPrayersForDate
        } else {
            emptySet()
        }
        val (effectiveStreak, sevenDays) = streakFor(prefs, localDate)
        refreshPermissionFlagsIfDue()

        HomeUiState(
            dashboard = dashboard,
            hijriDate = hijriDate,
            sunMoonInfo = bundle.sunMoonInfo,
            nearestEvent = nearestEvent,
            nowInstant = now,
            latitude = bundle.location.latitude,
            longitude = bundle.location.longitude,
            todayCompletedPrayers = todayDone,
            effectiveStreakDays = effectiveStreak,
            lastSevenDaysCompleted = sevenDays,
            preferences = prefs,
            exactAlarmMissing = exactAlarmMissing,
            notificationPermissionMissing = notificationPermissionMissing
        )
    }
        // Runs every second: keep the schedule work and the two permission look-ups (system
        // calls) off the main thread, so they never compete with drawing frames.
        .flowOn(Dispatchers.Default)
        .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = HomeUiState()
    )

    init {
        syncOnlineHijriAtLaunch()
        observeAlAdhanPrefetchTriggers()
    }

    private fun observeAlAdhanPrefetchTriggers() {
        viewModelScope.launch(Dispatchers.IO) {
            preferencesRepository.preferencesFlow
                .map { prefs ->
                    val loc = locationRepository.resolveActiveLocation(prefs)
                    Triple(prefs.calculationMethod, loc.latitude, loc.longitude)
                }
                .distinctUntilChanged()
                .collect { (method, _, _) ->
                    val prefs = preferencesRepository.preferencesFlow.first()
                    val location = locationRepository.resolveActiveLocation(prefs)
                    val today = timeProvider.today(location.zoneId)
                    val updated = prayerRepository.prefetchOnlineIfNeeded(today, location, method)
                    if (updated) {
                        alarmScheduler.rescheduleAllAlarms()
                    }
                }
        }
    }

    private fun syncOnlineHijriAtLaunch() {
        viewModelScope.launch(Dispatchers.IO) {
            val prefs = preferencesRepository.preferencesFlow.first()
            val location = locationRepository.resolveActiveLocation(prefs)
            val now = timeProvider.now()
            val today = now.atZone(location.zoneId).toLocalDate()
            preferencesRepository.syncDayStateIfNeeded(today)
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
            hijriSyncManager.syncAtLaunchIfStale(today, effectiveRefDate)
        }
    }

    private fun maybeTriggerPostMaghribHijriSync(maghribPlusDelayInstant: Instant) {
        val targetEpoch = maghribPlusDelayInstant.epochSecond
        if (lastPostMaghribSyncEpochSeconds == targetEpoch) return
        lastPostMaghribSyncEpochSeconds = targetEpoch
        viewModelScope.launch {
            val prefs = preferencesRepository.preferencesFlow.first()
            val location = locationRepository.resolveActiveLocation(prefs)
            val now = timeProvider.now()
            val today = now.atZone(location.zoneId).toLocalDate()
            val effectiveRefDate = today.plusDays(1)
            hijriSyncManager.syncAfterMaghribIfNeeded(
                todayCivilDate = today,
                referenceIslamicCivilDate = effectiveRefDate,
                maghribPlusDelayInstant = maghribPlusDelayInstant
            )
        }
    }

    fun toggleReminder(prayerType: PrayerType) {
        viewModelScope.launch {
            preferencesRepository.toggleReminder(prayerType)
            alarmScheduler.rescheduleAllAlarms()
        }
    }

    fun togglePreReminder(prayerType: PrayerType) {
        viewModelScope.launch {
            preferencesRepository.togglePreReminder(prayerType)
            alarmScheduler.rescheduleAllAlarms()
        }
    }

    fun markPrayerCompleted(prayerType: PrayerType) {
        viewModelScope.launch {
            val beforePrefs = preferencesRepository.preferencesFlow.first()
            val location = locationRepository.resolveActiveLocation(beforePrefs)
            val today = timeProvider.today(location.zoneId)
            val beforeCount = if (beforePrefs.completedPrayersDateIso == today.toString()) {
                beforePrefs.completedPrayersForDate.size
            } else {
                0
            }
            preferencesRepository.markPrayerCompleted(today, prayerType)
            MeeqatWidgetUpdater.updatePrayerAndStreakWidgets(appContext)
            val afterPrefs = preferencesRepository.preferencesFlow.first()
            val afterDone = if (afterPrefs.completedPrayersDateIso == today.toString()) {
                afterPrefs.completedPrayersForDate
            } else {
                emptySet()
            }
            if (beforeCount < PrayerType.obligatoryOrder.size &&
                afterDone.size == PrayerType.obligatoryOrder.size
            ) {
                val updatedStreak = PrayerStreakPolicy.effectiveStreak(
                    storedStreak = afterPrefs.prayerStreakDays,
                    lastCompletedFullDayIso = afterPrefs.lastCompletedFullDayIso,
                    today = today
                )
                _mashallahStreakEvents.tryEmit(updatedStreak)
            }
        }
    }

    fun toggleExtraTimings() {
        viewModelScope.launch {
            val current = uiState.value.preferences.showExtraTimings
            preferencesRepository.setShowExtraTimings(!current)
        }
    }

    fun refreshAlarmsAndPermissions() {
        // Look the permissions up again on the next tick (the user may have just granted one).
        permissionsCheckedAtMs = 0L
        viewModelScope.launch {
            alarmScheduler.rescheduleAllAlarms()
        }
    }

    private companion object {
        const val PERMISSION_RECHECK_MS = 5_000L
    }
}
