package com.ken.meeqat.alarms

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.ken.meeqat.core.time.TimeProvider
import com.ken.meeqat.data.calendar.HijriCalendarService
import com.ken.meeqat.data.location.LocationRepository
import com.ken.meeqat.data.prayer.PrayerRepository
import com.ken.meeqat.data.preferences.UserPreferencesRepository
import com.ken.meeqat.domain.model.PrayerType
import com.ken.meeqat.notifications.NotificationHelper
import com.ken.meeqat.widget.MeeqatWidgetUpdater
import kotlinx.coroutines.flow.first
import java.time.ZonedDateTime

class PrayerAlarmScheduler(
    context: Context,
    private val preferencesRepository: UserPreferencesRepository,
    private val locationRepository: LocationRepository,
    private val prayerRepository: PrayerRepository,
    private val hijriCalendarService: HijriCalendarService,
    private val notificationHelper: NotificationHelper,
    private val timeProvider: TimeProvider
) {
    private val appContext = context.applicationContext
    private val alarmManager: AlarmManager by lazy {
        appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    }

    fun canScheduleExactAlarms(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    suspend fun rescheduleAllAlarms() {
        notificationHelper.ensureDefaultChannels()
        val prefs = preferencesRepository.preferencesFlow.first()
        val location = locationRepository.resolveActiveLocation(prefs)
        val now = timeProvider.now()
        val today = now.atZone(location.zoneId).toLocalDate()

        val tempSchedule = prayerRepository.getScheduleForDate(
            date = today,
            location = location,
            method = prefs.calculationMethod,
            offsets = prefs.prayerOffsets,
            enabledReminders = prefs.enabledReminders,
            enabledPreReminders = prefs.enabledPreReminders,
            showExtraTimings = true
        )
        val rolledOver = !now.isBefore(tempSchedule.iftarStart.toInstant())
        val isRamadan = hijriCalendarService.isRamadan(
            gregorianDate = today,
            adjustmentDays = prefs.hijriAdjustmentDays,
            todayGregorian = today,
            cachedOnlineHijri = prefs.cachedOnlineHijri,
            rolledOverAtMaghrib = rolledOver
        )
        val dashboard = prayerRepository.getDashboardState(
            now = now,
            location = location,
            method = prefs.calculationMethod,
            offsets = prefs.prayerOffsets,
            enabledReminders = prefs.enabledReminders,
            enabledPreReminders = prefs.enabledPreReminders,
            isRamadan = isRamadan,
            use24HourFormat = prefs.use24HourFormat,
            showExtraTimings = true
        )

        val leadMinutes = prefs.preReminderMinutes.toLong()

        if (!prefs.notificationsEnabled) {
            PrayerType.entries.forEach {
                cancelAlarm(it)
                cancelPreAlarm(it)
            }
        } else {
            PrayerType.entries.forEach { prayerType ->
                val todayEntry = dashboard.todaySchedule.items.firstOrNull { it.type == prayerType }
                val tomorrowEntry = dashboard.tomorrowSchedule.items.firstOrNull { it.type == prayerType }

                if (prayerType in prefs.enabledReminders && todayEntry != null && tomorrowEntry != null) {
                    val targetDateTime: ZonedDateTime =
                        if (todayEntry.dateTime.toInstant().isAfter(now.plusSeconds(1))) {
                            todayEntry.dateTime
                        } else {
                            tomorrowEntry.dateTime
                        }
                    scheduleExactBroadcast(
                        requestCode = REQUEST_CODE_PRAYER_BASE + prayerType.ordinal,
                        action = PrayerAlarmReceiver.ACTION_PRAYER_ALARM,
                        triggerAtMillis = targetDateTime.toInstant().toEpochMilli(),
                        prayerType = prayerType
                    )
                } else {
                    cancelAlarm(prayerType)
                }

                if (prayerType in prefs.enabledPreReminders && todayEntry != null && tomorrowEntry != null) {
                    val todayPre = todayEntry.dateTime.minusMinutes(leadMinutes)
                    val tomorrowPre = tomorrowEntry.dateTime.minusMinutes(leadMinutes)
                    val preTarget = if (todayPre.toInstant().isAfter(now.plusSeconds(1))) {
                        todayPre
                    } else {
                        tomorrowPre
                    }
                    scheduleExactBroadcast(
                        requestCode = REQUEST_CODE_PRE_PRAYER_BASE + prayerType.ordinal,
                        action = PrayerAlarmReceiver.ACTION_PRE_PRAYER_ALARM,
                        triggerAtMillis = preTarget.toInstant().toEpochMilli(),
                        prayerType = prayerType
                    )
                } else {
                    cancelPreAlarm(prayerType)
                }
            }
        }

        val todaySchedule = dashboard.todaySchedule
        val tomorrowSchedule = dashboard.tomorrowSchedule
        val nextBoundary = listOf(
            todaySchedule.fajrStart,
            todaySchedule.sunrise,
            todaySchedule.nisfUnNahar,
            todaySchedule.zuhrStart,
            todaySchedule.asrStart,
            todaySchedule.iftarStart,
            todaySchedule.maghribStart,
            todaySchedule.ishaStart,
            tomorrowSchedule.fajrStart
        )
            .sortedBy { it.toInstant() }
            .firstOrNull { it.toInstant().isAfter(now.plusSeconds(2)) }

        if (nextBoundary != null) {
            scheduleExactBroadcast(
                requestCode = WIDGET_BOUNDARY_REQUEST_CODE,
                action = PrayerAlarmReceiver.ACTION_WIDGET_REFRESH,
                triggerAtMillis = nextBoundary.toInstant().toEpochMilli(),
                prayerType = null
            )
        }

        val nextMidnight = today.plusDays(1).atTime(0, 0, 2).atZone(location.zoneId)
        scheduleExactBroadcast(
            requestCode = MIDNIGHT_RESCHEDULE_REQUEST_CODE,
            action = PrayerAlarmReceiver.ACTION_DAILY_RESCHEDULE,
            triggerAtMillis = nextMidnight.toInstant().toEpochMilli(),
            prayerType = null
        )

        MeeqatWidgetUpdater.updateAllWidgets(appContext)
    }

    fun cancelAlarm(prayerType: PrayerType) {
        alarmManager.cancel(
            createPendingIntent(
                requestCode = REQUEST_CODE_PRAYER_BASE + prayerType.ordinal,
                action = PrayerAlarmReceiver.ACTION_PRAYER_ALARM,
                prayerType = prayerType
            )
        )
    }

    fun cancelPreAlarm(prayerType: PrayerType) {
        alarmManager.cancel(
            createPendingIntent(
                requestCode = REQUEST_CODE_PRE_PRAYER_BASE + prayerType.ordinal,
                action = PrayerAlarmReceiver.ACTION_PRE_PRAYER_ALARM,
                prayerType = prayerType
            )
        )
    }

    private fun scheduleExactBroadcast(
        requestCode: Int,
        action: String,
        triggerAtMillis: Long,
        prayerType: PrayerType?
    ) {
        val pendingIntent = createPendingIntent(requestCode, action, prayerType)
        if (canScheduleExactAlarms()) {
            try {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            } catch (_: SecurityException) {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
        } else {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        }
    }

    private fun createPendingIntent(
        requestCode: Int,
        action: String,
        prayerType: PrayerType?
    ): PendingIntent {
        val intent = Intent(appContext, PrayerAlarmReceiver::class.java).apply {
            this.action = action
            if (prayerType != null) {
                putExtra(PrayerAlarmReceiver.EXTRA_PRAYER_ID, prayerType.id)
            }
        }
        return PendingIntent.getBroadcast(
            appContext,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        private const val REQUEST_CODE_PRAYER_BASE = 1000
        private const val REQUEST_CODE_PRE_PRAYER_BASE = 2000
        private const val WIDGET_BOUNDARY_REQUEST_CODE = 1998
        private const val MIDNIGHT_RESCHEDULE_REQUEST_CODE = 1999
    }
}
