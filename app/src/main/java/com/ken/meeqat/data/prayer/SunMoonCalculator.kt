package com.ken.meeqat.data.prayer

import org.shredzone.commons.suncalc.MoonIllumination
import org.shredzone.commons.suncalc.MoonPhase
import org.shredzone.commons.suncalc.MoonPosition
import org.shredzone.commons.suncalc.MoonTimes
import org.shredzone.commons.suncalc.SunPosition
import org.shredzone.commons.suncalc.SunTimes
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

data class SunMoonInfo(
    val sunrise: ZonedDateTime?,
    val sunset: ZonedDateTime?,
    val solarNoon: ZonedDateTime?,
    val dayLength: Duration?,
    val moonrise: ZonedDateTime?,
    val moonset: ZonedDateTime?,
    val moonVisibleStart: ZonedDateTime?,
    val moonVisibleEnd: ZonedDateTime?,
    val moonPeakVisibleTime: ZonedDateTime?,
    val moonLookAzimuthDeg: Double,
    val moonLookAltitudeDeg: Double,
    val moonIsCurrentlyUp: Boolean,
    val illuminationFraction: Double,
    val moonAgeDays: Double,
    val isWaxing: Boolean,
    val phaseNameEn: String,
    val phaseNameUr: String
) {
    val isMoonVisibleTonight: Boolean
        get() = moonVisibleStart != null && moonVisibleEnd != null
}

data class CelestialCoordinates(
    val altitudeDeg: Double,
    val azimuthDeg: Double
)

object SunMoonCalculator {

    private const val SYNODIC_MONTH_DAYS = 29.530588

    private data class CachedDayAstro(
        val sunrise: ZonedDateTime?,
        val sunset: ZonedDateTime?,
        val solarNoon: ZonedDateTime?,
        val dayLength: Duration?,
        val moonrise: ZonedDateTime?,
        val moonset: ZonedDateTime?,
        val moonVisibleStart: ZonedDateTime?,
        val moonVisibleEnd: ZonedDateTime?,
        val moonPeakVisibleTime: ZonedDateTime?,
        val moonPeakAzimuthDeg: Double,
        val moonPeakAltitudeDeg: Double
    )

    private val dayCache = ConcurrentHashMap<String, CachedDayAstro>()

    fun calculate(
        now: Instant,
        date: LocalDate,
        latitude: Double,
        longitude: Double,
        zoneId: ZoneId
    ): SunMoonInfo {
        val key = "${date}_${zoneId.id}_" +
            "${String.format(Locale.US, "%.3f", latitude)}_" +
            String.format(Locale.US, "%.3f", longitude)

        val cached = dayCache.getOrPut(key) {
            if (dayCache.size > 64) dayCache.clear()

            val sunToday = SunTimes.compute()
                .on(date)
                .timezone(zoneId)
                .at(latitude, longitude)
                .execute()

            val sunTomorrow = SunTimes.compute()
                .on(date.plusDays(1))
                .timezone(zoneId)
                .at(latitude, longitude)
                .execute()

            val moon = MoonTimes.compute()
                .on(date)
                .timezone(zoneId)
                .at(latitude, longitude)
                .execute()

            val visWindow = computeTonightVisibilityWindow(
                sunsetToday = sunToday.set,
                sunriseTomorrow = sunTomorrow.rise,
                latitude = latitude,
                longitude = longitude
            )

            val dayLength = if (sunToday.rise != null && sunToday.set != null &&
                sunToday.set!!.isAfter(sunToday.rise)
            ) {
                Duration.between(sunToday.rise, sunToday.set)
            } else {
                null
            }

            CachedDayAstro(
                sunrise = sunToday.rise,
                sunset = sunToday.set,
                solarNoon = sunToday.noon,
                dayLength = dayLength,
                moonrise = moon.rise,
                moonset = moon.set,
                moonVisibleStart = visWindow.start,
                moonVisibleEnd = visWindow.end,
                moonPeakVisibleTime = visWindow.peakTime,
                moonPeakAzimuthDeg = visWindow.peakAzimuthDeg,
                moonPeakAltitudeDeg = visWindow.peakAltitudeDeg
            )
        }

        val illumination = MoonIllumination.compute()
            .on(now)
            .at(latitude, longitude)
            .execute()

        val liveMoonPos = MoonPosition.compute()
            .on(now)
            .at(latitude, longitude)
            .execute()
        val moonIsUpNow = liveMoonPos.altitude > 0.0

        // Point to the moon's live sky coordinates when up; otherwise to tonight's peak visible direction.
        val lookAzimuth = if (moonIsUpNow || cached.moonPeakVisibleTime == null) {
            (liveMoonPos.azimuth + 360.0) % 360.0
        } else {
            cached.moonPeakAzimuthDeg
        }
        val lookAltitude = if (moonIsUpNow || cached.moonPeakVisibleTime == null) {
            liveMoonPos.altitude
        } else {
            cached.moonPeakAltitudeDeg
        }

        val normalizedPhaseDeg = (((illumination.phase + 180.0) % 360.0) + 360.0) % 360.0
        val moonAge = (normalizedPhaseDeg / 360.0) * SYNODIC_MONTH_DAYS
        val (phaseEn, phaseUr) = localizedPhaseName(illumination.closestPhase)

        return SunMoonInfo(
            sunrise = cached.sunrise,
            sunset = cached.sunset,
            solarNoon = cached.solarNoon,
            dayLength = cached.dayLength,
            moonrise = cached.moonrise,
            moonset = cached.moonset,
            moonVisibleStart = cached.moonVisibleStart,
            moonVisibleEnd = cached.moonVisibleEnd,
            moonPeakVisibleTime = cached.moonPeakVisibleTime,
            moonLookAzimuthDeg = lookAzimuth,
            moonLookAltitudeDeg = lookAltitude,
            moonIsCurrentlyUp = moonIsUpNow,
            illuminationFraction = illumination.fraction.coerceIn(0.0, 1.0),
            moonAgeDays = moonAge,
            isWaxing = illumination.phase < 0.0,
            phaseNameEn = phaseEn,
            phaseNameUr = phaseUr
        )
    }

    fun sunPositionAt(instant: Instant, latitude: Double, longitude: Double): CelestialCoordinates {
        val pos = SunPosition.compute()
            .on(instant)
            .at(latitude, longitude)
            .execute()
        return CelestialCoordinates(
            altitudeDeg = pos.altitude,
            azimuthDeg = (pos.azimuth + 360.0) % 360.0
        )
    }

    fun moonPositionAt(instant: Instant, latitude: Double, longitude: Double): CelestialCoordinates {
        val pos = MoonPosition.compute()
            .on(instant)
            .at(latitude, longitude)
            .execute()
        return CelestialCoordinates(
            altitudeDeg = pos.altitude,
            azimuthDeg = (pos.azimuth + 360.0) % 360.0
        )
    }

    private fun localizedPhaseName(phase: MoonPhase.Phase): Pair<String, String> = when (phase) {
        MoonPhase.Phase.NEW_MOON -> "New Moon" to "نیا چاند"
        MoonPhase.Phase.WAXING_CRESCENT -> "Waxing Crescent" to "بڑھتا ہلال"
        MoonPhase.Phase.FIRST_QUARTER -> "First Quarter" to "پہلی تہائی"
        MoonPhase.Phase.WAXING_GIBBOUS -> "Waxing Gibbous" to "بڑھتا چاند"
        MoonPhase.Phase.FULL_MOON -> "Full Moon" to "پورا چاند"
        MoonPhase.Phase.WANING_GIBBOUS -> "Waning Gibbous" to "گھٹتا چاند"
        MoonPhase.Phase.LAST_QUARTER -> "Last Quarter" to "آخری تہائی"
        MoonPhase.Phase.WANING_CRESCENT -> "Waning Crescent" to "گھٹتا ہلال"
    }

    private data class VisibilityWindowResult(
        val start: ZonedDateTime? = null,
        val end: ZonedDateTime? = null,
        val peakTime: ZonedDateTime? = null,
        val peakAzimuthDeg: Double = 0.0,
        val peakAltitudeDeg: Double = 0.0
    )

    private fun computeTonightVisibilityWindow(
        sunsetToday: ZonedDateTime?,
        sunriseTomorrow: ZonedDateTime?,
        latitude: Double,
        longitude: Double
    ): VisibilityWindowResult {
        if (sunsetToday == null || sunriseTomorrow == null) return VisibilityWindowResult()
        if (!sunriseTomorrow.isAfter(sunsetToday)) return VisibilityWindowResult()

        val nightMid = sunsetToday.toInstant().plus(
            Duration.between(sunsetToday.toInstant(), sunriseTomorrow.toInstant()).dividedBy(2L)
        )
        val nightIllum = MoonIllumination.compute()
            .on(nightMid)
            .at(latitude, longitude)
            .execute()
        if (nightIllum.fraction < 0.015) return VisibilityWindowResult()

        val totalMinutes = Duration.between(sunsetToday, sunriseTomorrow).toMinutes().toInt()
        if (totalMinutes <= 5) return VisibilityWindowResult()

        var firstCoarseMinute: Int? = null
        var lastCoarseMinute: Int? = null
        var bestMinute: Int? = null
        var bestAlt = Double.NEGATIVE_INFINITY
        var bestAz = 0.0

        var min = 0
        while (min <= totalMinutes) {
            val sampleTime = sunsetToday.plusMinutes(min.toLong())
            val pos = MoonPosition.compute()
                .on(sampleTime)
                .at(latitude, longitude)
                .execute()
            if (pos.altitude > 0.0) {
                if (firstCoarseMinute == null) firstCoarseMinute = min
                lastCoarseMinute = min
                if (pos.altitude > bestAlt) {
                    bestAlt = pos.altitude
                    bestAz = (pos.azimuth + 360.0) % 360.0
                    bestMinute = min
                }
            }
            min += 5
        }

        val coarseStart = firstCoarseMinute ?: return VisibilityWindowResult()
        val coarseEnd = lastCoarseMinute ?: return VisibilityWindowResult()

        var exactStartMin = coarseStart
        if (coarseStart > 0) {
            for (m in (coarseStart - 4).coerceAtLeast(0)..coarseStart) {
                val alt = MoonPosition.compute()
                    .on(sunsetToday.plusMinutes(m.toLong()))
                    .at(latitude, longitude)
                    .execute()
                    .altitude
                if (alt > 0.0) {
                    exactStartMin = m
                    break
                }
            }
        }

        var exactEndMin = coarseEnd
        val upperLimit = (coarseEnd + 4).coerceAtMost(totalMinutes)
        for (m in upperLimit downTo coarseEnd) {
            val alt = MoonPosition.compute()
                .on(sunsetToday.plusMinutes(m.toLong()))
                .at(latitude, longitude)
                .execute()
                .altitude
            if (alt > 0.0) {
                exactEndMin = m
                break
            }
        }

        if (exactEndMin - exactStartMin < 5) return VisibilityWindowResult()
        val peakT = bestMinute?.let { sunsetToday.plusMinutes(it.toLong()) }
        return VisibilityWindowResult(
            start = sunsetToday.plusMinutes(exactStartMin.toLong()),
            end = sunsetToday.plusMinutes(exactEndMin.toLong()),
            peakTime = peakT,
            peakAzimuthDeg = bestAz,
            peakAltitudeDeg = bestAlt.coerceAtLeast(0.0)
        )
    }
}
