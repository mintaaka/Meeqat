package com.ken.meeqat.notifications

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import com.ken.meeqat.R
import com.ken.meeqat.domain.model.AlertSoundOption
import com.ken.meeqat.domain.model.PrayerType
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class InAppPrayerAlert(
    val id: Long,
    val prayerType: PrayerType,
    val title: String,
    val formattedTime: String,
    val isPreReminder: Boolean = false,
    val preReminderMinutes: Int = 10
)

class InAppBannerCoordinator(
    context: Context
) {
    private val appContext = context.applicationContext
    private val _isForeground = MutableStateFlow(false)
    val isForeground: StateFlow<Boolean> = _isForeground.asStateFlow()

    private val _activeAlert = MutableStateFlow<InAppPrayerAlert?>(null)
    val activeAlert: StateFlow<InAppPrayerAlert?> = _activeAlert.asStateFlow()

    private var activePlayer: MediaPlayer? = null

    fun setForeground(foreground: Boolean) {
        _isForeground.value = foreground
    }

    fun postBanner(
        prayerType: PrayerType,
        title: String,
        formattedTime: String,
        soundOption: AlertSoundOption,
        customSoundUri: String?,
        isPreReminder: Boolean = false,
        preReminderMinutes: Int = 10
    ) {
        _activeAlert.value = InAppPrayerAlert(
            id = System.currentTimeMillis(),
            prayerType = prayerType,
            title = title,
            formattedTime = formattedTime,
            isPreReminder = isPreReminder,
            preReminderMinutes = preReminderMinutes
        )
        playAlertSound(soundOption, customSoundUri)
    }

    fun dismissBanner() {
        _activeAlert.value = null
        stopSound()
    }

    fun stopSound() {
        runCatching {
            activePlayer?.stop()
            activePlayer?.release()
        }
        activePlayer = null
    }

    private fun playAlertSound(option: AlertSoundOption, customUri: String?) {
        stopSound()
        val maybeUri: Uri? = when (option) {
            AlertSoundOption.SILENT -> null
            AlertSoundOption.DEFAULT -> defaultPhoneAlarmUri()
            AlertSoundOption.GENTLE_CHIME ->
                Uri.parse("android.resource://${appContext.packageName}/${R.raw.gentle_chime}")
            AlertSoundOption.CUSTOM_URI ->
                customUri?.let { runCatching { Uri.parse(it) }.getOrNull() }
                    ?: defaultPhoneAlarmUri()
        }
        val uri = maybeUri ?: return

        runCatching {
            val player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(
                            if (option == AlertSoundOption.DEFAULT) {
                                AudioAttributes.USAGE_ALARM
                            } else {
                                AudioAttributes.USAGE_NOTIFICATION_EVENT
                            }
                        )
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setDataSource(appContext, uri)
                setOnCompletionListener { mp ->
                    runCatching { mp.release() }
                    if (activePlayer === mp) activePlayer = null
                }
                prepare()
                start()
            }
            activePlayer = player
        }
    }

    private fun defaultPhoneAlarmUri(): Uri? {
        val resolvedAlarm = RingtoneManager.getActualDefaultRingtoneUri(
            appContext,
            RingtoneManager.TYPE_ALARM
        )
        return resolvedAlarm ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
    }
}
