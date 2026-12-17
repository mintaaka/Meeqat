package com.ken.meeqat.data.prayer

import com.batoulapps.adhan.CalculationMethod
import com.batoulapps.adhan.CalculationParameters
import com.batoulapps.adhan.Coordinates
import com.batoulapps.adhan.HighLatitudeRule
import com.batoulapps.adhan.Madhab
import com.batoulapps.adhan.PrayerAdjustments
import com.batoulapps.adhan.PrayerTimes
import com.batoulapps.adhan.data.DateComponents
import com.batoulapps.adhan.data.TimeComponents
import com.batoulapps.adhan.internal.SolarTime
import com.ken.meeqat.domain.model.CalculationMethodOption
import com.ken.meeqat.domain.model.PrayerOffsets
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

data class CalculatedRawDayTimes(
    val fajr: ZonedDateTime,
    val sunrise: ZonedDateTime,
    val zawal: ZonedDateTime?,
    val zuhr: ZonedDateTime,
    val asr: ZonedDateTime,
    val sunset: ZonedDateTime,
    val maghrib: ZonedDateTime,
    val isha: ZonedDateTime
)

interface AstronomicalPrayerCalculator {
    fun calculateDay(
        date: LocalDate,
        latitude: Double,
        longitude: Double,
        zoneId: ZoneId,
        method: CalculationMethodOption,
        offsets: PrayerOffsets
    ): CalculatedRawDayTimes
}

class AdhanPrayerCalculator : AstronomicalPrayerCalculator {
    override fun calculateDay(
        date: LocalDate,
        latitude: Double,
        longitude: Double,
        zoneId: ZoneId,
        method: CalculationMethodOption,
        offsets: PrayerOffsets
    ): CalculatedRawDayTimes {
        val coordinates = Coordinates(latitude, longitude)
        val dateComponents = DateComponents(date.year, date.monthValue, date.dayOfMonth)

        val baseParams: CalculationParameters = when (method) {
            CalculationMethodOption.HANAFI_RAHEEMIYAH -> {
                val (f, i) = PrayerCalculationConfig.anglesFor(method)
                CalculationParameters(f, i).apply { madhab = Madhab.HANAFI }
            }
            CalculationMethodOption.AHLE_HADEES_JK,
            CalculationMethodOption.JAFFARIA_QUM,
            CalculationMethodOption.TURKEY_DIYANET,
            CalculationMethodOption.TEHRAN -> {
                val (f, i) = PrayerCalculationConfig.anglesFor(method)
                CalculationParameters(f, i).apply { madhab = Madhab.SHAFI }
            }
            CalculationMethodOption.MUSLIM_WORLD_LEAGUE ->
                CalculationMethod.MUSLIM_WORLD_LEAGUE.parameters
            CalculationMethodOption.UMM_AL_QURA ->
                CalculationMethod.UMM_AL_QURA.parameters
            CalculationMethodOption.EGYPTIAN ->
                CalculationMethod.EGYPTIAN.parameters
            CalculationMethodOption.KARACHI ->
                CalculationMethod.KARACHI.parameters
            CalculationMethodOption.ISNA ->
                CalculationMethod.NORTH_AMERICA.parameters
            CalculationMethodOption.MOON_SIGHTING_COMMITTEE ->
                CalculationMethod.MOON_SIGHTING_COMMITTEE.parameters
            CalculationMethodOption.KUWAIT ->
                CalculationMethod.KUWAIT.parameters
            CalculationMethodOption.QATAR ->
                CalculationMethod.QATAR.parameters
            CalculationMethodOption.DUBAI ->
                CalculationMethod.DUBAI.parameters
            CalculationMethodOption.SINGAPORE ->
                CalculationMethod.SINGAPORE.parameters
        }.apply {
            highLatitudeRule = HighLatitudeRule.MIDDLE_OF_THE_NIGHT
            adjustments = PrayerAdjustments(
                offsets.fajrMinutes,
                offsets.sunriseMinutes,
                offsets.zuhrMinutes,
                offsets.asrMinutes,
                offsets.maghribMinutes,
                offsets.ishaMinutes
            )
        }

        val result = PrayerTimes(coordinates, dateComponents, baseParams)
        val solarFallback = SolarTime(dateComponents, coordinates)

        fun fallbackZone(hours: Double, defaultHour: Int, defaultMin: Int): ZonedDateTime {
            if (!hours.isNaN() && hours.isFinite()) {
                val tc = TimeComponents.fromDouble(hours)
                val zdt = tc?.dateComponents(dateComponents)
                    ?.toInstant()
                    ?.atZone(zoneId)
                    ?.truncatedTo(ChronoUnit.SECONDS)
                if (zdt != null) return zdt
            }
            return ZonedDateTime.of(date, java.time.LocalTime.of(defaultHour, defaultMin), zoneId)
        }

        val rawSunrise = result.sunrise?.toInstant()?.atZone(zoneId)?.truncatedTo(ChronoUnit.SECONDS)
            ?: fallbackZone(solarFallback.sunrise, 6, 0).plusMinutes(offsets.sunriseMinutes.toLong())
        val rawZuhr = result.dhuhr?.toInstant()?.atZone(zoneId)?.truncatedTo(ChronoUnit.SECONDS)
            ?: fallbackZone(solarFallback.transit, 12, 30).plusMinutes(offsets.zuhrMinutes.toLong())
        val rawSunsetBase = result.maghrib?.toInstant()?.atZone(zoneId)?.truncatedTo(ChronoUnit.SECONDS)
            ?: fallbackZone(solarFallback.sunset, 18, 0).plusMinutes(offsets.maghribMinutes.toLong())
        val rawAsr = result.asr?.toInstant()?.atZone(zoneId)?.truncatedTo(ChronoUnit.SECONDS)
            ?: rawZuhr.plusHours(3).plusMinutes(offsets.asrMinutes.toLong())
        val rawFajr = result.fajr?.toInstant()?.atZone(zoneId)?.truncatedTo(ChronoUnit.SECONDS)
            ?: rawSunrise.minusMinutes(90).plusMinutes(offsets.fajrMinutes.toLong())
        val rawIsha = result.isha?.toInstant()?.atZone(zoneId)?.truncatedTo(ChronoUnit.SECONDS)
            ?: rawSunsetBase.plusMinutes(90).plusMinutes(offsets.ishaMinutes.toLong())

        val maghribDepressionDeg: Double? = when (method) {
            CalculationMethodOption.JAFFARIA_QUM ->
                PrayerCalculationConfig.JAFFARIA_MAGHRIB_ANGLE_DEGREES
            CalculationMethodOption.TEHRAN ->
                PrayerCalculationConfig.TEHRAN_MAGHRIB_ANGLE_DEGREES
            else -> null
        }

        val solarTime = if (maghribDepressionDeg != null) solarFallback else null

        val maghribResolved = if (maghribDepressionDeg != null && solarTime != null) {
            val maghribHours = solarTime.hourAngle(-maghribDepressionDeg, true)
            val customBase = if (!maghribHours.isNaN() && maghribHours.isFinite()) {
                TimeComponents.fromDouble(maghribHours)
                    ?.dateComponents(dateComponents)
                    ?.toInstant()
                    ?.atZone(zoneId)
                    ?.truncatedTo(ChronoUnit.SECONDS)
            } else {
                null
            } ?: rawSunsetBase.plusMinutes(16)
            customBase.plusMinutes(offsets.maghribMinutes.toLong())
        } else {
            rawSunsetBase
        }

        val sunsetEffective = if (solarTime != null) {
            val sunsetHours = solarTime.sunset
            if (!sunsetHours.isNaN() && sunsetHours.isFinite()) {
                TimeComponents.fromDouble(sunsetHours)
                    ?.dateComponents(dateComponents)
                    ?.toInstant()
                    ?.atZone(zoneId)
                    ?.truncatedTo(ChronoUnit.SECONDS)
                    ?.plusMinutes(offsets.maghribMinutes.toLong())
                    ?: rawSunsetBase
            } else {
                rawSunsetBase
            }
        } else {
            rawSunsetBase
        }

        return CalculatedRawDayTimes(
            fajr = rawFajr,
            sunrise = rawSunrise,
            zawal = null,
            zuhr = rawZuhr,
            asr = rawAsr,
            sunset = sunsetEffective,
            maghrib = maghribResolved,
            isha = rawIsha
        )
    }
}
