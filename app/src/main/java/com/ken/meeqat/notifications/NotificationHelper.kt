package com.ken.meeqat.notifications

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.ken.meeqat.MainActivity
import com.ken.meeqat.R
import com.ken.meeqat.alarms.PrayerAlarmReceiver
import com.ken.meeqat.domain.model.AlertSoundOption
import com.ken.meeqat.domain.model.AppLanguageOption
import com.ken.meeqat.domain.model.PrayerType
import com.ken.meeqat.ui.i18n.MeeqatStrings
import kotlin.math.abs

class NotificationHelper(
    context: Context
) {
    private val appContext = context.applicationContext
    private val notificationManager: NotificationManager by lazy {
        appContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
    }

    fun hasNotificationPermission(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun ensureDefaultChannels() {
        notificationManager.deleteNotificationChannel(LEGACY_CHANNEL_DEFAULT)
        notificationManager.deleteNotificationChannel(LEGACY_CHANNEL_ADHAN)
        ensurePrayerChannel(AlertSoundOption.DEFAULT, null)
        ensurePrayerChannel(AlertSoundOption.GENTLE_CHIME, null)
        ensurePrayerChannel(AlertSoundOption.SILENT, null)
    }

    private fun channelIdFor(soundOption: AlertSoundOption, customUri: String?): String =
        when (soundOption) {
            AlertSoundOption.DEFAULT -> CHANNEL_DEFAULT
            AlertSoundOption.GENTLE_CHIME -> CHANNEL_CHIME
            AlertSoundOption.SILENT -> CHANNEL_SILENT
            AlertSoundOption.CUSTOM_URI -> {
                val suffix = customUri?.let { abs(it.hashCode()).toString() } ?: "fallback"
                "meeqat_prayer_custom_$suffix"
            }
        }

    private fun ensurePrayerChannel(soundOption: AlertSoundOption, customUri: String?): String {
        val channelId = channelIdFor(soundOption, customUri)
        if (notificationManager.getNotificationChannel(channelId) != null) {
            return channelId
        }

        val name = when (soundOption) {
            AlertSoundOption.DEFAULT -> "Meeqat Prayer Alerts (Default Alarm)"
            AlertSoundOption.GENTLE_CHIME -> "Meeqat Prayer Alerts (Gentle Chime)"
            AlertSoundOption.CUSTOM_URI -> "Meeqat Prayer Alerts (Custom Audio)"
            AlertSoundOption.SILENT -> "Meeqat Prayer Alerts (Silent)"
        }

        val channel = NotificationChannel(
            channelId,
            name,
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Heads-up reminders for daily prayer times"
            enableLights(true)
            enableVibration(soundOption != AlertSoundOption.SILENT)
            lockscreenVisibility = NotificationCompat.VISIBILITY_PUBLIC

            val audioAttributes = AudioAttributes.Builder()
                .setUsage(
                    if (soundOption == AlertSoundOption.DEFAULT) {
                        AudioAttributes.USAGE_ALARM
                    } else {
                        AudioAttributes.USAGE_NOTIFICATION
                    }
                )
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            val soundUri: Uri? = when (soundOption) {
                AlertSoundOption.DEFAULT -> defaultPhoneAlarmUri()
                AlertSoundOption.GENTLE_CHIME ->
                    Uri.parse("android.resource://${appContext.packageName}/${R.raw.gentle_chime}")
                AlertSoundOption.CUSTOM_URI ->
                    customUri?.let { runCatching { Uri.parse(it) }.getOrNull() }
                        ?: defaultPhoneAlarmUri()
                AlertSoundOption.SILENT -> null
            }

            if (soundUri != null) {
                setSound(soundUri, audioAttributes)
            } else {
                setSound(null, null)
            }
        }

        notificationManager.createNotificationChannel(channel)
        return channelId
    }

    private fun defaultPhoneAlarmUri(): Uri? {
        val resolvedAlarm = RingtoneManager.getActualDefaultRingtoneUri(
            appContext,
            RingtoneManager.TYPE_ALARM
        )
        return when {
            resolvedAlarm != null -> RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM) ?: resolvedAlarm
            else -> RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        }
    }

    @SuppressLint("MissingPermission")
    fun showPrayerNotification(
        prayerType: PrayerType,
        prayerTitle: String,
        formattedTime: String,
        language: AppLanguageOption,
        soundOption: AlertSoundOption,
        customSoundUri: String?,
        isPreReminder: Boolean = false,
        preReminderMinutes: Int = 10
    ) {
        if (!hasNotificationPermission()) return

        val strings = MeeqatStrings.forLanguage(language)
        val channelId = ensurePrayerChannel(soundOption, customSoundUri)
        val notificationId = if (isPreReminder) {
            PRE_PRAYER_NOTIFICATION_BASE_ID + prayerType.ordinal
        } else {
            PRAYER_NOTIFICATION_BASE_ID + prayerType.ordinal
        }

        val subtitleText = if (isPreReminder) {
            if (language == AppLanguageOption.URDU) {
                "میقات • $preReminderMinutes منٹ قبل یاددہانی"
            } else {
                "Meeqat • $preReminderMinutes min before"
            }
        } else {
            "Meeqat • ${strings.bannerPrayerTime}"
        }

        val bodyText = if (isPreReminder) {
            if (language == AppLanguageOption.URDU) {
                "$prayerTitle میں $preReminderMinutes منٹ باقی ہیں ($formattedTime)"
            } else {
                "$prayerTitle starts in $preReminderMinutes min ($formattedTime)"
            }
        } else {
            if (language == AppLanguageOption.URDU) {
                "$prayerTitle کا وقت ($formattedTime)"
            } else {
                "It is time for $prayerTitle ($formattedTime)"
            }
        }

        val launchIntent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            appContext,
            notificationId,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val turnOffAction = if (isPreReminder) {
            PrayerAlarmReceiver.ACTION_TURN_OFF_PRE_PRAYER
        } else {
            PrayerAlarmReceiver.ACTION_TURN_OFF_PRAYER
        }
        val turnOffIntent = Intent(appContext, PrayerAlarmReceiver::class.java).apply {
            action = turnOffAction
            putExtra(PrayerAlarmReceiver.EXTRA_PRAYER_ID, prayerType.id)
        }
        val turnOffPendingIntent = PendingIntent.getBroadcast(
            appContext,
            (if (isPreReminder) 3500 else 3000) + prayerType.ordinal,
            turnOffIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val remoteViews = RemoteViews(appContext.packageName, R.layout.notification_prayer_heads_up).apply {
            setTextViewText(R.id.notif_subtitle, subtitleText)
            setTextViewText(R.id.notif_title, prayerTitle)
            setTextViewText(R.id.notif_body, bodyText)
            setTextViewText(R.id.notif_time, formattedTime)
        }

        val notification = NotificationCompat.Builder(appContext, channelId)
            .setSmallIcon(R.drawable.ic_meeqat_bell)
            .setContentTitle(prayerTitle)
            .setContentText(bodyText)
            .setCustomContentView(remoteViews)
            .setCustomBigContentView(remoteViews)
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .addAction(0, strings.turnOff, turnOffPendingIntent)
            .build()

        NotificationManagerCompat.from(appContext).notify(notificationId, notification)
    }

    fun dismissPrayerNotification(prayerType: PrayerType) {
        NotificationManagerCompat.from(appContext).cancel(PRAYER_NOTIFICATION_BASE_ID + prayerType.ordinal)
        NotificationManagerCompat.from(appContext).cancel(PRE_PRAYER_NOTIFICATION_BASE_ID + prayerType.ordinal)
    }

    companion object {
        private const val LEGACY_CHANNEL_DEFAULT = "meeqat_prayer_default_v1"
        private const val LEGACY_CHANNEL_ADHAN = "meeqat_prayer_adhan_v1"
        private const val CHANNEL_DEFAULT = "meeqat_prayer_alarm_default_v2"
        private const val CHANNEL_CHIME = "meeqat_prayer_chime_v1"
        private const val CHANNEL_SILENT = "meeqat_prayer_silent_v1"
        private const val PRAYER_NOTIFICATION_BASE_ID = 7100
        private const val PRE_PRAYER_NOTIFICATION_BASE_ID = 7500
    }
}
