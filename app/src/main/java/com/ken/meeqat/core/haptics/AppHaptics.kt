package com.ken.meeqat.core.haptics

import android.content.Context
import android.media.AudioAttributes
import android.os.Build
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View
import com.ken.meeqat.domain.model.VibrationStrength

object AppHaptics {

    @Suppress("DEPRECATION")
    private fun vibrator(context: Context): Vibrator? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }

    fun pulseOneShot(
        context: Context,
        view: View?,
        durationMs: Long,
        enabled: Boolean,
        strength: VibrationStrength = VibrationStrength.MEDIUM,
        fallbackConstant: Int = HapticFeedbackConstants.KEYBOARD_TAP
    ) {
        if (!enabled || strength == VibrationStrength.OFF || durationMs <= 0L) return

        val v = vibrator(context)
        if (v != null && v.hasVibrator()) {
            val resolvedAmplitude = if (v.hasAmplitudeControl()) {
                strength.amplitude.coerceIn(1, 255)
            } else {
                VibrationEffect.DEFAULT_AMPLITUDE
            }
            val effect = VibrationEffect.createOneShot(durationMs, resolvedAmplitude)
            val ok = runCatching {
                vibrateWithTouchAttributes(v, effect)
            }.isSuccess
            if (ok) return
        }

        val constant = when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1 -> fallbackConstant
            else -> HapticFeedbackConstants.VIRTUAL_KEY
        }
        view?.performHapticFeedback(constant)
    }

    fun pulseWaveform(
        context: Context,
        view: View?,
        timingsMs: LongArray,
        enabled: Boolean,
        strength: VibrationStrength = VibrationStrength.MEDIUM
    ) {
        if (!enabled || strength == VibrationStrength.OFF) return
        val v = vibrator(context)
        if (v != null && v.hasVibrator()) {
            val effect = if (v.hasAmplitudeControl()) {
                val amp = strength.amplitude.coerceIn(1, 255)
                val amps = IntArray(timingsMs.size) { index ->
                    if (index % 2 == 1) amp else 0
                }
                VibrationEffect.createWaveform(timingsMs, amps, -1)
            } else {
                VibrationEffect.createWaveform(timingsMs, -1)
            }
            val ok = runCatching {
                vibrateWithTouchAttributes(v, effect)
            }.isSuccess
            if (ok) return
        }
        view?.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
    }

    fun pulseTab(
        context: Context,
        view: View?,
        enabled: Boolean,
        strength: VibrationStrength = VibrationStrength.MEDIUM
    ) {
        val duration = if (strength == VibrationStrength.OFF) 0L else strength.tabDurationMs
        pulseOneShot(
            context = context,
            view = view,
            durationMs = duration,
            enabled = enabled,
            strength = strength,
            fallbackConstant = HapticFeedbackConstants.KEYBOARD_TAP
        )
    }

    /** One tasbih bead: a clear 40 ms tick. The vibration strength setting sets how firm it is. */
    fun pulseTasbihBead(
        context: Context,
        view: View?,
        enabled: Boolean,
        strength: VibrationStrength = VibrationStrength.MEDIUM
    ) {
        pulseOneShot(
            context = context,
            view = view,
            durationMs = TASBIH_BEAD_MS,
            enabled = enabled,
            strength = strength,
            fallbackConstant = HapticFeedbackConstants.CLOCK_TICK
        )
    }

    /**
     * The last bead of the tasbih (the 33rd bead of a round, or the target reached): a longer
     * 80 ms pulse, so it can be felt without looking.
     */
    fun pulseTasbihLastBead(
        context: Context,
        view: View?,
        enabled: Boolean,
        strength: VibrationStrength = VibrationStrength.MEDIUM
    ) {
        pulseOneShot(
            context = context,
            view = view,
            durationMs = TASBIH_LAST_BEAD_MS,
            enabled = enabled,
            strength = strength,
            fallbackConstant = HapticFeedbackConstants.LONG_PRESS
        )
    }

    private const val TASBIH_BEAD_MS = 40L
    private const val TASBIH_LAST_BEAD_MS = 80L

    fun pulsePhaseComplete(
        context: Context,
        view: View?,
        enabled: Boolean,
        strength: VibrationStrength = VibrationStrength.MEDIUM
    ) {
        val base = when (strength) {
            VibrationStrength.OFF -> 0L
            VibrationStrength.LIGHT -> 26L
            VibrationStrength.MEDIUM -> 38L
            VibrationStrength.STRONG -> 52L
        }
        pulseOneShot(
            context = context,
            view = view,
            durationMs = base,
            enabled = enabled,
            strength = strength,
            fallbackConstant = HapticFeedbackConstants.LONG_PRESS
        )
    }

    fun pulseCycleComplete(
        context: Context,
        view: View?,
        enabled: Boolean,
        strength: VibrationStrength = VibrationStrength.MEDIUM
    ) {
        pulseWaveform(
            context = context,
            view = view,
            timingsMs = longArrayOf(0L, 42L, 55L, 70L),
            enabled = enabled,
            strength = strength
        )
    }

    @Suppress("DEPRECATION")
    private fun vibrateWithTouchAttributes(vibrator: Vibrator, effect: VibrationEffect) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val attrs = VibrationAttributes.Builder()
                .setUsage(VibrationAttributes.USAGE_TOUCH)
                .build()
            vibrator.vibrate(effect, attrs)
        } else {
            val audioAttrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            vibrator.vibrate(effect, audioAttrs)
        }
    }
}
