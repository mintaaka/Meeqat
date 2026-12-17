package com.ken.meeqat.ui.components

import com.ken.meeqat.domain.model.AppLanguageOption
import java.time.Duration
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

object TimeFormatters {
    private val formatter12Hour = DateTimeFormatter.ofPattern("h:mm a", Locale.US)
    private val formatter24Hour = DateTimeFormatter.ofPattern("HH:mm", Locale.US)
    private val formatter12HourCompact = DateTimeFormatter.ofPattern("h:mm", Locale.US)
    // Short weekday ("Tue, 15 Dec 2026") keeps the Home date line on one row.
    private val gregorianHeaderEn = DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale.US)
    private val gregorianCompactEn = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.US)
    private val gregorianHeaderUr = DateTimeFormatter.ofPattern("EEEE، d MMMM yyyy", Locale.forLanguageTag("ur"))
    private val gregorianCompactUr = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.forLanguageTag("ur"))

    fun formatTime(
        dateTime: ZonedDateTime,
        use24Hour: Boolean,
        language: AppLanguageOption = AppLanguageOption.ENGLISH
    ): String {
        val raw = dateTime.format(if (use24Hour) formatter24Hour else formatter12Hour)
        return if (!use24Hour && language == AppLanguageOption.URDU) {
            raw.replace("AM", "صبح").replace("PM", "شام")
        } else {
            raw
        }
    }

    /** Time without AM/PM, for small spaces such as widget tiles (the prayer name gives the half of the day). */
    fun formatTimeCompact(dateTime: ZonedDateTime, use24Hour: Boolean): String =
        dateTime.format(if (use24Hour) formatter24Hour else formatter12HourCompact)

    fun formatGregorianHeader(
        date: LocalDate,
        language: AppLanguageOption = AppLanguageOption.ENGLISH
    ): String = date.format(
        if (language == AppLanguageOption.URDU) gregorianHeaderUr else gregorianHeaderEn
    )

    fun formatGregorianCompact(
        date: LocalDate,
        language: AppLanguageOption = AppLanguageOption.ENGLISH
    ): String = date.format(
        if (language == AppLanguageOption.URDU) gregorianCompactUr else gregorianCompactEn
    )

    fun formatCountdownHms(duration: Duration): String {
        val totalSeconds = duration.seconds.coerceAtLeast(0L)
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
    }
}
