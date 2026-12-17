package com.ken.meeqat.ui.settings

import android.content.Context
import android.os.PowerManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ken.meeqat.alarms.PrayerAlarmScheduler
import com.ken.meeqat.core.time.TimeProvider
import com.ken.meeqat.data.prayer.PrayerRepository
import com.ken.meeqat.data.preferences.UserPreferencesRepository
import com.ken.meeqat.domain.model.AlertSoundOption
import com.ken.meeqat.domain.model.PrayerType
import com.ken.meeqat.domain.model.UserPreferences
import com.ken.meeqat.domain.model.VibrationStrength
import com.ken.meeqat.notifications.InAppBannerCoordinator
import com.ken.meeqat.notifications.NotificationHelper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.format.DateTimeFormatter
import java.util.Locale

data class ReliabilityStatus(
    val notificationsGranted: Boolean = true,
    val exactAlarmsAllowed: Boolean = true,
    val ignoringBatteryOptimizations: Boolean = false
)

data class SettingsUiState(
    val preferences: UserPreferences = UserPreferences(),
    val reliability: ReliabilityStatus = ReliabilityStatus(),
    val timetableAssetName: String? = null,
    val timetableEntriesCount: Int = 0
)

class SettingsViewModel(
    context: Context,
    private val preferencesRepository: UserPreferencesRepository,
    private val prayerRepository: PrayerRepository,
    private val alarmScheduler: PrayerAlarmScheduler,
    private val notificationHelper: NotificationHelper,
    private val inAppBannerCoordinator: InAppBannerCoordinator,
    private val timeProvider: TimeProvider
) : ViewModel() {

    private val appContext = context.applicationContext
    private val refreshTick = MutableStateFlow(0)

    val uiState: StateFlow<SettingsUiState> = combine(
        preferencesRepository.preferencesFlow,
        refreshTick
    ) { prefs, _ ->
        val powerManager = appContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
        val batteryExempt = powerManager?.isIgnoringBatteryOptimizations(appContext.packageName) ?: false
        val method = prefs.calculationMethod

        SettingsUiState(
            preferences = prefs,
            reliability = ReliabilityStatus(
                notificationsGranted = notificationHelper.hasNotificationPermission(),
                exactAlarmsAllowed = alarmScheduler.canScheduleExactAlarms(),
                ignoringBatteryOptimizations = batteryExempt
            ),
            timetableAssetName = prayerRepository.timetableAssetName(method) ?: method.jsonAssetName,
            timetableEntriesCount = prayerRepository.timetableLoadedCount(method)
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = SettingsUiState()
    )

    fun refreshDiagnostics() {
        refreshTick.value += 1
        viewModelScope.launch {
            alarmScheduler.rescheduleAllAlarms()
        }
    }

    fun setUse24HourFormat(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setUse24HourFormat(enabled)
            alarmScheduler.rescheduleAllAlarms()
        }
    }

    fun setHapticsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setHapticsEnabled(enabled)
        }
    }

    fun setVibrationStrength(strength: VibrationStrength) {
        viewModelScope.launch {
            preferencesRepository.setVibrationStrength(strength)
        }
    }

    fun setShowExtraTimings(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setShowExtraTimings(enabled)
        }
    }

    fun setHideStatusBar(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setHideStatusBar(enabled)
        }
    }

    fun setAutoHideTabBar(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setAutoHideTabBar(enabled)
        }
    }

    fun setIshaEndsAtMidnight(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setIshaEndsAtMidnight(enabled)
            alarmScheduler.rescheduleAllAlarms()
        }
    }

    fun setPreReminderMinutes(minutes: Int) {
        viewModelScope.launch {
            preferencesRepository.setPreReminderMinutes(minutes)
            alarmScheduler.rescheduleAllAlarms()
        }
    }

    fun setHijriAdjustment(days: Int) {
        viewModelScope.launch {
            preferencesRepository.setHijriAdjustmentDays(days)
            alarmScheduler.rescheduleAllAlarms()
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setNotificationsEnabled(enabled)
            alarmScheduler.rescheduleAllAlarms()
        }
    }

    fun setAlertSound(option: AlertSoundOption, customUri: String? = null) {
        viewModelScope.launch {
            preferencesRepository.setAlertSound(option, customUri)
        }
    }

    fun adjustPrayerOffset(prayerType: PrayerType, deltaMinutes: Int) {
        val current = when (prayerType) {
            PrayerType.FAJR -> uiState.value.preferences.prayerOffsets.fajrMinutes
            PrayerType.SUNRISE -> uiState.value.preferences.prayerOffsets.sunriseMinutes
            PrayerType.ZUHR -> uiState.value.preferences.prayerOffsets.zuhrMinutes
            PrayerType.ASR -> uiState.value.preferences.prayerOffsets.asrMinutes
            PrayerType.MAGHRIB -> uiState.value.preferences.prayerOffsets.maghribMinutes
            PrayerType.ISHA -> uiState.value.preferences.prayerOffsets.ishaMinutes
            PrayerType.TAHAJJUD,
            PrayerType.NISF_UN_NAHAR,
            PrayerType.SUNSET,
            PrayerType.IFTAR,
            PrayerType.ISLAMIC_MIDNIGHT -> return
        }
        viewModelScope.launch {
            preferencesRepository.setPrayerOffset(prayerType, current + deltaMinutes)
            alarmScheduler.rescheduleAllAlarms()
        }
    }

    fun resetOffsets() {
        viewModelScope.launch {
            preferencesRepository.resetPrayerOffsets()
            alarmScheduler.rescheduleAllAlarms()
        }
    }

    fun triggerTestBanner() {
        val prefs = uiState.value.preferences
        val pattern = if (prefs.use24HourFormat) "HH:mm" else "h:mm a"
        val nowFormatted = timeProvider.nowZoned().format(DateTimeFormatter.ofPattern(pattern, Locale.US))
        inAppBannerCoordinator.postBanner(
            prayerType = PrayerType.ASR,
            title = if (prefs.language.tag == "ur") PrayerType.ASR.urduName else PrayerType.ASR.englishName,
            formattedTime = nowFormatted,
            soundOption = prefs.alertSoundOption,
            customSoundUri = prefs.customSoundUri
        )
    }
}
