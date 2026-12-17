package com.ken.meeqat.data.prayer

import com.ken.meeqat.domain.model.CalculationMethodOption
import com.ken.meeqat.domain.model.DailyPrayerSchedule
import com.ken.meeqat.domain.model.IftarSahurMode
import com.ken.meeqat.domain.model.IftarSahurState
import com.ken.meeqat.domain.model.LocationConfig
import com.ken.meeqat.domain.model.PrayerDashboardState
import com.ken.meeqat.domain.model.PrayerOffsets
import com.ken.meeqat.domain.model.PrayerTimeEntry
import com.ken.meeqat.domain.model.PrayerType
import com.ken.meeqat.domain.model.ProhibitedTimeType
import com.ken.meeqat.domain.model.ProhibitedTimeWindow
import com.ken.meeqat.domain.model.ScheduleSource
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.abs

interface PrayerRepository {
    val onlineCacheVersion: StateFlow<Int>

    fun timetableLoadedCount(method: CalculationMethodOption): Int
    fun timetableAssetName(method: CalculationMethodOption): String?

    suspend fun prefetchOnlineIfNeeded(
        date: LocalDate,
        location: LocationConfig,
        method: CalculationMethodOption
    ): Boolean

    fun getScheduleForDate(
        date: LocalDate,
        location: LocationConfig,
        method: CalculationMethodOption,
        offsets: PrayerOffsets,
        enabledReminders: Set<PrayerType>,
        enabledPreReminders: Set<PrayerType> = emptySet(),
        showExtraTimings: Boolean = false,
        ishaEndsAtMidnight: Boolean = false
    ): DailyPrayerSchedule

    fun getDashboardState(
        now: Instant,
        location: LocationConfig,
        method: CalculationMethodOption,
        offsets: PrayerOffsets,
        enabledReminders: Set<PrayerType>,
        enabledPreReminders: Set<PrayerType> = emptySet(),
        isRamadan: Boolean,
        use24HourFormat: Boolean,
        showExtraTimings: Boolean = false,
        ishaEndsAtMidnight: Boolean = false
    ): PrayerDashboardState
}

class DefaultPrayerRepository(
    private val timetableDataSource: TimetableDataSource,
    private val astronomicalCalculator: AstronomicalPrayerCalculator,
    private val alAdhanDataSource: AlAdhanApiDataSource? = null
) : PrayerRepository {

    override val onlineCacheVersion: StateFlow<Int> =
        alAdhanDataSource?.cacheVersion ?: MutableStateFlow(0)

    private val rawDayCache = ConcurrentHashMap<String, RawDayResolution>()

    private val timetableZone: ZoneId =
        runCatching { ZoneId.of(PrayerCalculationConfig.DEFAULT_TIMEZONE_ID) }.getOrElse { ZoneId.systemDefault() }

    override fun timetableLoadedCount(method: CalculationMethodOption): Int =
        timetableDataSource.snapshot(method).size

    override fun timetableAssetName(method: CalculationMethodOption): String? =
        timetableDataSource.snapshot(method).loadedFrom

    override suspend fun prefetchOnlineIfNeeded(
        date: LocalDate,
        location: LocationConfig,
        method: CalculationMethodOption
    ): Boolean {
        val source = alAdhanDataSource ?: return false
        var updated = false
        listOf(date.minusDays(1), date, date.plusDays(1)).forEach { targetDate ->
            val hasLocalTimetable = timetableDataSource.snapshot(method).findForDate(targetDate) != null
            if (!hasLocalTimetable) {
                if (source.fetchDayIfOnline(targetDate, location.latitude, location.longitude, method)) {
                    updated = true
                }
            }
        }
        if (updated) rawDayCache.clear()
        return updated
    }

    override fun getScheduleForDate(
        date: LocalDate,
        location: LocationConfig,
        method: CalculationMethodOption,
        offsets: PrayerOffsets,
        enabledReminders: Set<PrayerType>,
        enabledPreReminders: Set<PrayerType>,
        showExtraTimings: Boolean,
        ishaEndsAtMidnight: Boolean
    ): DailyPrayerSchedule {
        return buildDailySchedule(
            date = date,
            location = location,
            method = method,
            offsets = offsets,
            enabledReminders = enabledReminders,
            enabledPreReminders = enabledPreReminders,
            showExtraTimings = showExtraTimings,
            ishaEndsAtMidnight = ishaEndsAtMidnight
        )
    }

    override fun getDashboardState(
        now: Instant,
        location: LocationConfig,
        method: CalculationMethodOption,
        offsets: PrayerOffsets,
        enabledReminders: Set<PrayerType>,
        enabledPreReminders: Set<PrayerType>,
        isRamadan: Boolean,
        use24HourFormat: Boolean,
        showExtraTimings: Boolean,
        ishaEndsAtMidnight: Boolean
    ): PrayerDashboardState {
        val todayDate = now.atZone(location.zoneId).toLocalDate()
        val rawYesterday = resolveRawDay(todayDate.minusDays(1), location, method, offsets)
        val rawToday = buildDailySchedule(
            date = todayDate,
            location = location,
            method = method,
            offsets = offsets,
            enabledReminders = enabledReminders,
            enabledPreReminders = enabledPreReminders,
            showExtraTimings = showExtraTimings,
            ishaEndsAtMidnight = ishaEndsAtMidnight
        )
        val rawTomorrow = buildDailySchedule(
            date = todayDate.plusDays(1),
            location = location,
            method = method,
            offsets = offsets,
            enabledReminders = enabledReminders,
            enabledPreReminders = enabledPreReminders,
            showExtraTimings = showExtraTimings,
            ishaEndsAtMidnight = ishaEndsAtMidnight
        )

        val yesterdayNightStart = if (method == CalculationMethodOption.JAFFARIA_QUM) {
            rawYesterday.times.sunset
        } else {
            rawYesterday.times.maghrib
        }
        val yesterdayIslamicMidnight = computeIslamicMidnight(yesterdayNightStart, rawToday.fajrStart)

        val (currentActivePrayer, currentPrayerEnd) = determineCurrentActivePrayerAndEnd(
            now = now,
            schedule = rawToday,
            yesterdayIslamicMidnight = yesterdayIslamicMidnight,
            ishaEndsAtMidnight = ishaEndsAtMidnight
        )
        val currentPrayerRemaining = if (currentPrayerEnd != null) {
            Duration.between(now, currentPrayerEnd.toInstant()).coerceAtLeast(Duration.ZERO)
        } else {
            Duration.ZERO
        }

        val fardToday = rawToday.items.filter { it.type.isDailyObligatory }
        val nextPrayerBase = fardToday.firstOrNull { it.dateTime.toInstant().isAfter(now) }
            ?: rawTomorrow.items.first { it.type == PrayerType.FAJR }

        val nextPrayerRemaining = Duration.between(now, nextPrayerBase.dateTime.toInstant())
            .coerceAtLeast(Duration.ZERO)

        val featuredPrayerType = currentActivePrayer ?: nextPrayerBase.type

        val enrichedTodayItems = rawToday.items.map { item ->
            val isCurrent = item.type == currentActivePrayer &&
                (!now.isBefore(item.dateTime.toInstant()) &&
                    item.endDateTime?.let { now.isBefore(it.toInstant()) } != false)
            val isPassed = !isCurrent && !item.dateTime.toInstant().isAfter(now) &&
                (item.endDateTime == null || !now.isBefore(item.endDateTime.toInstant()))
            val isNext = item.type == nextPrayerBase.type &&
                item.dateTime.toLocalDate() == todayDate &&
                item.dateTime.toInstant().isAfter(now)
            item.copy(
                isCurrent = isCurrent,
                isPassed = isPassed,
                isNextPrayer = isNext
            )
        }

        val enrichedProhibited = rawToday.prohibitedWindows.map { window ->
            val active = !now.isBefore(window.start.toInstant()) && now.isBefore(window.end.toInstant())
            val passed = !now.isBefore(window.end.toInstant())
            window.copy(isActive = active, isPassed = passed)
        }

        val todaySchedule = rawToday.copy(
            items = enrichedTodayItems,
            prohibitedWindows = enrichedProhibited
        )
        val nextPrayer = if (nextPrayerBase.dateTime.toLocalDate() == todayDate) {
            enrichedTodayItems.first { it.type == nextPrayerBase.type }
        } else {
            nextPrayerBase.copy(isNextPrayer = true)
        }

        val iftarSahurState = buildIftarSahurState(
            now = now,
            todaySchedule = todaySchedule,
            tomorrowSchedule = rawTomorrow,
            isRamadan = isRamadan
        )

        return PrayerDashboardState(
            todaySchedule = todaySchedule,
            tomorrowSchedule = rawTomorrow,
            nextPrayer = nextPrayer,
            nextPrayerRemaining = nextPrayerRemaining,
            iftarSahurState = iftarSahurState,
            currentActivePrayer = currentActivePrayer,
            currentPrayerEnd = currentPrayerEnd,
            currentPrayerRemaining = currentPrayerRemaining,
            featuredPrayerType = featuredPrayerType,
            location = location
        )
    }

    private fun buildDailySchedule(
        date: LocalDate,
        location: LocationConfig,
        method: CalculationMethodOption,
        offsets: PrayerOffsets,
        enabledReminders: Set<PrayerType>,
        enabledPreReminders: Set<PrayerType>,
        showExtraTimings: Boolean,
        ishaEndsAtMidnight: Boolean
    ): DailyPrayerSchedule {
        val yesterdayRaw = resolveRawDay(date.minusDays(1), location, method, offsets)
        val todayResolution = resolveRawDay(date, location, method, offsets)
        val tomorrowRaw = resolveRawDay(date.plusDays(1), location, method, offsets)
        val todayRaw = todayResolution.times

        val nisfUnNahar = computeNisfUnNahar(todayRaw.sunrise, todayRaw.sunset)
        val nightStartReference = if (method == CalculationMethodOption.JAFFARIA_QUM) {
            yesterdayRaw.times.sunset
        } else {
            yesterdayRaw.times.maghrib
        }
        val tahajjudStart = computeTahajjudStart(nightStartReference, todayRaw.fajr)

        val tonightStartReference = if (method == CalculationMethodOption.JAFFARIA_QUM) {
            todayRaw.sunset
        } else {
            todayRaw.maghrib
        }
        val islamicMidnight = computeIslamicMidnight(tonightStartReference, tomorrowRaw.times.fajr)
        val jaffariMidnight = if (method == CalculationMethodOption.JAFFARIA_QUM) {
            computeIslamicMidnight(yesterdayRaw.times.sunset, todayRaw.fajr)
        } else {
            null
        }

        val iftarStart = todayRaw.maghrib
        val maghribPrayerStart = iftarStart.plusMinutes(
            PrayerCalculationConfig.MAGHRIB_AFTER_IFTAR_MINUTES
        )
        val ishaEnd = if (ishaEndsAtMidnight) islamicMidnight else tomorrowRaw.times.fajr

        val postSunriseEnd = todayRaw.sunrise.plusMinutes(
            PrayerCalculationConfig.POST_SUNRISE_MAKRUH_MINUTES
        )
        val zawalWindowStart = when {
            todayRaw.zawal != null && todayRaw.zawal.isBefore(todayRaw.zuhr) -> todayRaw.zawal
            nisfUnNahar.isBefore(todayRaw.zuhr) -> nisfUnNahar
            else -> todayRaw.zuhr.minusMinutes(PrayerCalculationConfig.ZAWAL_FALLBACK_MINUTES_BEFORE_ZUHR)
        }
        val preSunsetStart = todayRaw.sunset.minusMinutes(
            PrayerCalculationConfig.PRE_SUNSET_MAKRUH_MINUTES
        )
        val prohibitedWindows = listOf(
            ProhibitedTimeWindow(
                type = ProhibitedTimeType.AFTER_SUNRISE,
                start = todayRaw.sunrise,
                end = postSunriseEnd
            ),
            ProhibitedTimeWindow(
                type = ProhibitedTimeType.ZAWAL,
                start = zawalWindowStart,
                end = todayRaw.zuhr
            ),
            ProhibitedTimeWindow(
                type = ProhibitedTimeType.BEFORE_SUNSET,
                start = preSunsetStart,
                end = todayRaw.sunset
            )
        )

        fun makeEntry(type: PrayerType, start: ZonedDateTime, end: ZonedDateTime?) = PrayerTimeEntry(
            type = type,
            dateTime = start,
            endDateTime = end,
            reminderEnabled = type in enabledReminders,
            preReminderEnabled = type in enabledPreReminders
        )

        val items = buildList {
            add(makeEntry(PrayerType.TAHAJJUD, tahajjudStart, todayRaw.fajr))
            add(makeEntry(PrayerType.FAJR, todayRaw.fajr, todayRaw.sunrise))
            if (showExtraTimings) {
                add(makeEntry(PrayerType.SUNRISE, todayRaw.sunrise, postSunriseEnd))
            }
            add(makeEntry(PrayerType.NISF_UN_NAHAR, nisfUnNahar, todayRaw.zuhr))
            add(makeEntry(PrayerType.ZUHR, todayRaw.zuhr, todayRaw.asr))
            add(makeEntry(PrayerType.ASR, todayRaw.asr, todayRaw.sunset))
            add(makeEntry(PrayerType.IFTAR, iftarStart, maghribPrayerStart))
            add(makeEntry(PrayerType.MAGHRIB, maghribPrayerStart, todayRaw.isha))
            add(makeEntry(PrayerType.ISHA, todayRaw.isha, ishaEnd))
            if (showExtraTimings) {
                add(makeEntry(PrayerType.ISLAMIC_MIDNIGHT, islamicMidnight, tomorrowRaw.times.fajr))
            }
        }

        return DailyPrayerSchedule(
            date = date,
            zoneId = location.zoneId,
            method = method,
            source = todayResolution.source,
            items = items,
            prohibitedWindows = prohibitedWindows,
            tahajjudStart = tahajjudStart,
            fajrStart = todayRaw.fajr,
            sunrise = todayRaw.sunrise,
            nisfUnNahar = nisfUnNahar,
            zawalStart = todayRaw.zawal,
            zuhrStart = todayRaw.zuhr,
            asrStart = todayRaw.asr,
            sunset = todayRaw.sunset,
            iftarStart = iftarStart,
            maghribStart = maghribPrayerStart,
            ishaStart = todayRaw.isha,
            islamicMidnight = islamicMidnight,
            jaffariMidnight = jaffariMidnight,
            tomorrowFajr = tomorrowRaw.times.fajr
        )
    }

    private data class RawDayResolution(
        val times: CalculatedRawDayTimes,
        val source: ScheduleSource
    )

    private fun resolveRawDay(
        date: LocalDate,
        location: LocationConfig,
        method: CalculationMethodOption,
        offsets: PrayerOffsets
    ): RawDayResolution {
        val key = "${onlineCacheVersion.value}_${date}_${location.zoneId.id}_${method.id}_" +
            "${String.format(Locale.US, "%.3f", location.latitude)}_" +
            "${String.format(Locale.US, "%.3f", location.longitude)}_" +
            "${offsets.fajrMinutes}_${offsets.sunriseMinutes}_${offsets.zuhrMinutes}_" +
            "${offsets.asrMinutes}_${offsets.maghribMinutes}_${offsets.ishaMinutes}"

        return rawDayCache.getOrPut(key) {
            if (rawDayCache.size > 128) rawDayCache.clear()
            computeRawDay(date, location, method, offsets)
        }
    }

    private fun computeRawDay(
        date: LocalDate,
        location: LocationConfig,
        method: CalculationMethodOption,
        offsets: PrayerOffsets
    ): RawDayResolution {
        val timetableEntry = timetableDataSource.snapshot(method).findForDate(date)
        if (timetableEntry != null) {
            val z = location.zoneId
            val isSrinagar = abs(location.latitude - PrayerCalculationConfig.DEFAULT_LATITUDE) < 0.001 &&
                abs(location.longitude - PrayerCalculationConfig.DEFAULT_LONGITUDE) < 0.001

            // The timetable is printed in Kashmir time. Read it as such, then show it in the
            // location's zone, so a searched place in another zone is not off by the zone gap.
            fun timetableTime(time: java.time.LocalTime): ZonedDateTime =
                ZonedDateTime.of(date, time, timetableZone).withZoneSameInstant(z)

            val baseSunset = timetableEntry.sunset ?: timetableEntry.maghrib
            var fajr = timetableTime(timetableEntry.fajr)
            var sunrise = timetableTime(timetableEntry.sunrise)
            var zawal = timetableEntry.zawal?.let { timetableTime(it) }
            var zuhr = timetableTime(timetableEntry.zuhr)
            var asr = timetableTime(timetableEntry.asr)
            var sunset = timetableTime(baseSunset)
            var maghrib = timetableTime(timetableEntry.maghrib)
            var isha = timetableTime(timetableEntry.isha)

            val source = if (isSrinagar) {
                ScheduleSource.TIMETABLE_EXACT
            } else {
                val srinagarAstro = astronomicalCalculator.calculateDay(
                    date = date,
                    latitude = PrayerCalculationConfig.DEFAULT_LATITUDE,
                    longitude = PrayerCalculationConfig.DEFAULT_LONGITUDE,
                    zoneId = z,
                    method = method,
                    offsets = PrayerOffsets()
                )
                val targetAstro = astronomicalCalculator.calculateDay(
                    date = date,
                    latitude = location.latitude,
                    longitude = location.longitude,
                    zoneId = z,
                    method = method,
                    offsets = PrayerOffsets()
                )

                fun shift(base: ZonedDateTime, srRef: ZonedDateTime, tgtRef: ZonedDateTime): ZonedDateTime {
                    val deltaSeconds = Duration.between(srRef, tgtRef).seconds
                    return base.plusSeconds(deltaSeconds)
                }

                fajr = shift(fajr, srinagarAstro.fajr, targetAstro.fajr)
                sunrise = shift(sunrise, srinagarAstro.sunrise, targetAstro.sunrise)
                zawal = zawal?.let { shift(it, srinagarAstro.zuhr, targetAstro.zuhr) }
                zuhr = shift(zuhr, srinagarAstro.zuhr, targetAstro.zuhr)
                asr = shift(asr, srinagarAstro.asr, targetAstro.asr)
                sunset = shift(sunset, srinagarAstro.sunset, targetAstro.sunset)
                maghrib = shift(maghrib, srinagarAstro.maghrib, targetAstro.maghrib)
                isha = shift(isha, srinagarAstro.isha, targetAstro.isha)
                ScheduleSource.TIMETABLE_SHIFTED_FOR_DISTRICT
            }

            return RawDayResolution(
                times = CalculatedRawDayTimes(
                    fajr = fajr.plusMinutes(offsets.fajrMinutes.toLong()),
                    sunrise = sunrise.plusMinutes(offsets.sunriseMinutes.toLong()),
                    zawal = zawal?.plusMinutes(offsets.zuhrMinutes.toLong()),
                    zuhr = zuhr.plusMinutes(offsets.zuhrMinutes.toLong()),
                    asr = asr.plusMinutes(offsets.asrMinutes.toLong()),
                    sunset = sunset.plusMinutes(offsets.maghribMinutes.toLong()),
                    maghrib = maghrib.plusMinutes(offsets.maghribMinutes.toLong()),
                    isha = isha.plusMinutes(offsets.ishaMinutes.toLong())
                ),
                source = source
            )
        }

        val alAdhanEntry = alAdhanDataSource?.getCachedDay(date, location.latitude, location.longitude, method)
        if (alAdhanEntry != null) {
            val z = location.zoneId
            val baseSunset = alAdhanEntry.sunset ?: alAdhanEntry.maghrib
            return RawDayResolution(
                times = CalculatedRawDayTimes(
                    fajr = ZonedDateTime.of(date, alAdhanEntry.fajr, z).plusMinutes(offsets.fajrMinutes.toLong()),
                    sunrise = ZonedDateTime.of(date, alAdhanEntry.sunrise, z).plusMinutes(offsets.sunriseMinutes.toLong()),
                    zawal = null,
                    zuhr = ZonedDateTime.of(date, alAdhanEntry.zuhr, z).plusMinutes(offsets.zuhrMinutes.toLong()),
                    asr = ZonedDateTime.of(date, alAdhanEntry.asr, z).plusMinutes(offsets.asrMinutes.toLong()),
                    sunset = ZonedDateTime.of(date, baseSunset, z).plusMinutes(offsets.maghribMinutes.toLong()),
                    maghrib = ZonedDateTime.of(date, alAdhanEntry.maghrib, z).plusMinutes(offsets.maghribMinutes.toLong()),
                    isha = ZonedDateTime.of(date, alAdhanEntry.isha, z).plusMinutes(offsets.ishaMinutes.toLong())
                ),
                source = ScheduleSource.ALADHAN_ONLINE
            )
        }

        val calculated = astronomicalCalculator.calculateDay(
            date = date,
            latitude = location.latitude,
            longitude = location.longitude,
            zoneId = location.zoneId,
            method = method,
            offsets = offsets
        )
        return RawDayResolution(
            times = calculated,
            source = ScheduleSource.ASTRONOMICAL_FALLBACK
        )
    }

    private fun determineCurrentActivePrayerAndEnd(
        now: Instant,
        schedule: DailyPrayerSchedule,
        yesterdayIslamicMidnight: ZonedDateTime,
        ishaEndsAtMidnight: Boolean
    ): Pair<PrayerType?, ZonedDateTime?> {
        val tomorrowFajr = schedule.tomorrowFajr ?: schedule.fajrStart.plusDays(1)
        val tonightIshaEnd = if (ishaEndsAtMidnight) schedule.islamicMidnight else tomorrowFajr
        val earlyMorningIshaEnd = if (ishaEndsAtMidnight) yesterdayIslamicMidnight else schedule.fajrStart

        return when {
            now.isBefore(schedule.tahajjudStart.toInstant()) -> {
                if (now.isBefore(earlyMorningIshaEnd.toInstant())) {
                    PrayerType.ISHA to earlyMorningIshaEnd
                } else {
                    null to null
                }
            }
            now.isBefore(schedule.fajrStart.toInstant()) ->
                PrayerType.TAHAJJUD to schedule.fajrStart
            now.isBefore(schedule.sunrise.toInstant()) ->
                PrayerType.FAJR to schedule.sunrise
            now.isBefore(schedule.nisfUnNahar.toInstant()) ->
                null to null
            now.isBefore(schedule.zuhrStart.toInstant()) ->
                PrayerType.NISF_UN_NAHAR to schedule.zuhrStart
            now.isBefore(schedule.asrStart.toInstant()) ->
                PrayerType.ZUHR to schedule.asrStart
            now.isBefore(schedule.iftarStart.toInstant()) ->
                PrayerType.ASR to schedule.sunset
            now.isBefore(schedule.maghribStart.toInstant()) ->
                PrayerType.IFTAR to schedule.maghribStart
            now.isBefore(schedule.ishaStart.toInstant()) ->
                PrayerType.MAGHRIB to schedule.ishaStart
            now.isBefore(tonightIshaEnd.toInstant()) ->
                PrayerType.ISHA to tonightIshaEnd
            else -> null to null
        }
    }

    private fun buildIftarSahurState(
        now: Instant,
        todaySchedule: DailyPrayerSchedule,
        tomorrowSchedule: DailyPrayerSchedule,
        isRamadan: Boolean
    ): IftarSahurState {
        val fajrToday = todaySchedule.fajrStart
        val iftarToday = todaySchedule.iftarStart
        return when {
            now.isBefore(fajrToday.toInstant()) -> IftarSahurState(
                mode = IftarSahurMode.UNTIL_SAHUR_END,
                targetTime = fajrToday,
                remaining = Duration.between(now, fajrToday.toInstant()).coerceAtLeast(Duration.ZERO),
                isRamadan = isRamadan
            )
            now.isBefore(iftarToday.toInstant()) -> IftarSahurState(
                mode = IftarSahurMode.UNTIL_IFTAR,
                targetTime = iftarToday,
                remaining = Duration.between(now, iftarToday.toInstant()).coerceAtLeast(Duration.ZERO),
                isRamadan = isRamadan
            )
            else -> {
                val fajrTomorrow = tomorrowSchedule.fajrStart
                IftarSahurState(
                    mode = IftarSahurMode.UNTIL_SAHUR_END,
                    targetTime = fajrTomorrow,
                    remaining = Duration.between(now, fajrTomorrow.toInstant()).coerceAtLeast(Duration.ZERO),
                    isRamadan = isRamadan
                )
            }
        }
    }

    companion object {
        fun computeNisfUnNahar(sunrise: ZonedDateTime, sunset: ZonedDateTime): ZonedDateTime {
            val dayMillis = Duration.between(sunrise, sunset).toMillis()
            return sunrise.plus(Duration.ofMillis(dayMillis / 2L))
        }

        fun computeTahajjudStart(
            nightStart: ZonedDateTime,
            fajr: ZonedDateTime
        ): ZonedDateTime {
            val nightDuration = Duration.between(nightStart, fajr)
            val safeDuration = if (nightDuration.isNegative) {
                Duration.between(nightStart, fajr.plusDays(1))
            } else {
                nightDuration
            }
            return fajr.minus(safeDuration.dividedBy(3L))
        }

        fun computeIslamicMidnight(
            sunsetOrMaghrib: ZonedDateTime,
            nextFajr: ZonedDateTime
        ): ZonedDateTime {
            val duration = Duration.between(sunsetOrMaghrib, nextFajr)
            val safeDuration = if (duration.isNegative) {
                Duration.between(sunsetOrMaghrib, nextFajr.plusDays(1))
            } else {
                duration
            }
            return sunsetOrMaghrib.plus(safeDuration.dividedBy(2L))
        }
    }
}
