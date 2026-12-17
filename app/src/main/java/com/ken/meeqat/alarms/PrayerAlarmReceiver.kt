package com.ken.meeqat.alarms

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.ken.meeqat.MeeqatApplication
import com.ken.meeqat.domain.model.PrayerType
import com.ken.meeqat.ui.components.TimeFormatters
import com.ken.meeqat.ui.i18n.MeeqatStrings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class PrayerAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val container = (context.applicationContext as MeeqatApplication).container
        val pendingResult = goAsync()

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                when (action) {
                    ACTION_DAILY_RESCHEDULE,
                    ACTION_WIDGET_REFRESH -> {
                        container.alarmScheduler.rescheduleAllAlarms()
                    }
                    ACTION_TURN_OFF_PRAYER -> {
                        val prayerType = PrayerType.fromId(intent.getStringExtra(EXTRA_PRAYER_ID))
                            ?: return@launch
                        container.notificationHelper.dismissPrayerNotification(prayerType)
                        container.inAppBannerCoordinator.dismissBanner()
                        container.preferencesRepository.setReminderEnabled(prayerType, false)
                        container.alarmScheduler.cancelAlarm(prayerType)
                        container.alarmScheduler.rescheduleAllAlarms()
                    }
                    ACTION_TURN_OFF_PRE_PRAYER -> {
                        val prayerType = PrayerType.fromId(intent.getStringExtra(EXTRA_PRAYER_ID))
                            ?: return@launch
                        container.notificationHelper.dismissPrayerNotification(prayerType)
                        container.inAppBannerCoordinator.dismissBanner()
                        container.preferencesRepository.setPreReminderEnabled(prayerType, false)
                        container.alarmScheduler.cancelPreAlarm(prayerType)
                        container.alarmScheduler.rescheduleAllAlarms()
                    }
                    ACTION_PRAYER_ALARM,
                    ACTION_PRE_PRAYER_ALARM -> {
                        val isPre = action == ACTION_PRE_PRAYER_ALARM
                        val prayerType = PrayerType.fromId(intent.getStringExtra(EXTRA_PRAYER_ID))
                            ?: return@launch
                        val prefs = container.preferencesRepository.preferencesFlow.first()
                        val allowed = if (isPre) {
                            prayerType in prefs.enabledPreReminders
                        } else {
                            prayerType in prefs.enabledReminders
                        }
                        if (prefs.notificationsEnabled && allowed) {
                            val location = container.locationRepository.resolveActiveLocation(prefs)
                            val today = container.timeProvider.today(location.zoneId)
                            val schedule = container.prayerRepository.getScheduleForDate(
                                date = today,
                                location = location,
                                method = prefs.calculationMethod,
                                offsets = prefs.prayerOffsets,
                                enabledReminders = prefs.enabledReminders,
                                enabledPreReminders = prefs.enabledPreReminders,
                                showExtraTimings = true
                            )
                            val entry = schedule.items.firstOrNull { it.type == prayerType }
                            if (entry != null) {
                                val strings = MeeqatStrings.forLanguage(prefs.language)
                                val prayerTitle = strings.prayerName(
                                    entry.type,
                                    entry.displayNameOverrideEn,
                                    entry.displayNameOverrideUr
                                )
                                val formattedTime = TimeFormatters.formatTime(
                                    dateTime = entry.dateTime,
                                    use24Hour = prefs.use24HourFormat,
                                    language = prefs.language
                                )

                                if (container.inAppBannerCoordinator.isForeground.value) {
                                    container.inAppBannerCoordinator.postBanner(
                                        prayerType = prayerType,
                                        title = prayerTitle,
                                        formattedTime = formattedTime,
                                        soundOption = prefs.alertSoundOption,
                                        customSoundUri = prefs.customSoundUri,
                                        isPreReminder = isPre,
                                        preReminderMinutes = prefs.preReminderMinutes
                                    )
                                } else {
                                    container.notificationHelper.showPrayerNotification(
                                        prayerType = prayerType,
                                        prayerTitle = prayerTitle,
                                        formattedTime = formattedTime,
                                        language = prefs.language,
                                        soundOption = prefs.alertSoundOption,
                                        customSoundUri = prefs.customSoundUri,
                                        isPreReminder = isPre,
                                        preReminderMinutes = prefs.preReminderMinutes
                                    )
                                }
                            }
                        }
                        container.alarmScheduler.rescheduleAllAlarms()
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_PRAYER_ALARM = "com.ken.meeqat.action.PRAYER_ALARM"
        const val ACTION_PRE_PRAYER_ALARM = "com.ken.meeqat.action.PRE_PRAYER_ALARM"
        const val ACTION_TURN_OFF_PRAYER = "com.ken.meeqat.action.TURN_OFF_PRAYER"
        const val ACTION_TURN_OFF_PRE_PRAYER = "com.ken.meeqat.action.TURN_OFF_PRE_PRAYER"
        const val ACTION_DAILY_RESCHEDULE = "com.ken.meeqat.action.DAILY_RESCHEDULE"
        const val ACTION_WIDGET_REFRESH = "com.ken.meeqat.action.WIDGET_REFRESH"
        const val EXTRA_PRAYER_ID = "extra_prayer_id"
    }
}
