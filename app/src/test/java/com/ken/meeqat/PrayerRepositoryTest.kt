package com.ken.meeqat

import com.ken.meeqat.data.prayer.AdhanPrayerCalculator
import com.ken.meeqat.data.prayer.AlAdhanApiDataSource
import com.ken.meeqat.data.prayer.DefaultPrayerRepository
import com.ken.meeqat.data.prayer.PrayerCalculationConfig
import com.ken.meeqat.data.prayer.TimetableDataSource
import com.ken.meeqat.data.prayer.TimetableParser
import com.ken.meeqat.data.prayer.TimetableSnapshot
import com.ken.meeqat.domain.model.CalculationMethodOption
import com.ken.meeqat.domain.model.IftarSahurMode
import com.ken.meeqat.domain.model.KashmirDistrict
import com.ken.meeqat.domain.model.LocationConfig
import com.ken.meeqat.domain.model.PrayerOffsets
import com.ken.meeqat.domain.model.PrayerStreakPolicy
import com.ken.meeqat.domain.model.PrayerType
import com.ken.meeqat.domain.model.ProhibitedTimeType
import com.ken.meeqat.domain.model.ScheduleSource
import com.ken.meeqat.domain.model.TimetableDayEntry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

class PrayerRepositoryTest {

    private val kashmirZone = ZoneId.of(PrayerCalculationConfig.DEFAULT_TIMEZONE_ID)

    private fun districtLocation(district: KashmirDistrict) = LocationConfig(
        district = district,
        englishName = district.englishName,
        urduName = district.urduName,
        latitude = district.latitude,
        longitude = district.longitude,
        zoneId = kashmirZone,
        isAutoGps = false,
        isUsingLiveGps = false
    )

    private val srinagarLocation = districtLocation(KashmirDistrict.SRINAGAR)

    private class FakeTimetableDataSource(
        private val snapshots: Map<CalculationMethodOption, TimetableSnapshot> = emptyMap()
    ) : TimetableDataSource {
        override fun snapshot(method: CalculationMethodOption): TimetableSnapshot =
            snapshots[method] ?: TimetableSnapshot(emptyMap(), null)
    }

    @Test
    fun `hanafi timetable is source of truth, sets Maghrib 5m after Iftar, and orders exact 8 rows`() {
        val json = """
            {
              "entries": [
                {
                  "date": "12-12",
                  "fajr": "05:54",
                  "sunrise": "07:24",
                  "zawal": "12:12",
                  "zuhr": "12:24",
                  "asr": "15:12",
                  "maghrib": "17:18",
                  "isha": "18:48"
                },
                {
                  "date": "2026-12-13",
                  "fajr": "05:58",
                  "sunrise": "07:26",
                  "zawal": "12:15",
                  "zuhr": "12:26",
                  "asr": "15:15",
                  "maghrib": "17:20",
                  "isha": "18:50"
                }
              ]
            }
        """.trimIndent()

        val repo = DefaultPrayerRepository(
            timetableDataSource = FakeTimetableDataSource(
                mapOf(
                    CalculationMethodOption.HANAFI_RAHEEMIYAH to
                        TimetableSnapshot(TimetableParser.parseJson(json), "raheemiyah_timetable.json")
                )
            ),
            astronomicalCalculator = AdhanPrayerCalculator()
        )

        val date = LocalDate.of(2026, 12, 13)
        val schedule = repo.getScheduleForDate(
            date = date,
            location = srinagarLocation,
            method = CalculationMethodOption.HANAFI_RAHEEMIYAH,
            offsets = PrayerOffsets(fajrMinutes = 2),
            enabledReminders = setOf(PrayerType.FAJR, PrayerType.IFTAR)
        )

        assertEquals(ScheduleSource.TIMETABLE_EXACT, schedule.source)
        // Base 05:58 + 2 min manual offset = 06:00
        assertEquals(LocalTime.of(6, 0), schedule.fajrStart.toLocalTime())
        assertEquals(LocalTime.of(7, 26), schedule.sunrise.toLocalTime())
        assertEquals(LocalTime.of(12, 15), schedule.zawalStart?.toLocalTime())
        assertEquals(LocalTime.of(12, 23), schedule.nisfUnNahar.toLocalTime())
        assertEquals(LocalTime.of(17, 20), schedule.iftarStart.toLocalTime())
        assertEquals(
            schedule.iftarStart.plusMinutes(PrayerCalculationConfig.MAGHRIB_AFTER_IFTAR_MINUTES),
            schedule.maghribStart
        )
        // Night = 17:18 (Dec 12) -> 06:00 (Dec 13) = 12h 42m -> 1/3 = 4h 14m before 06:00 -> 01:46
        assertEquals(LocalTime.of(1, 46), schedule.tahajjudStart.toLocalTime())
        assertNull(schedule.jaffariMidnight)

        assertEquals(
            listOf(
                PrayerType.TAHAJJUD,
                PrayerType.FAJR,
                PrayerType.NISF_UN_NAHAR,
                PrayerType.ZUHR,
                PrayerType.ASR,
                PrayerType.IFTAR,
                PrayerType.MAGHRIB,
                PrayerType.ISHA
            ),
            schedule.items.map { it.type }
        )
        assertTrue(schedule.items.first { it.type == PrayerType.FAJR }.reminderEnabled)
        assertTrue(schedule.items.first { it.type == PrayerType.IFTAR }.reminderEnabled)
        assertFalse(schedule.items.first { it.type == PrayerType.MAGHRIB }.reminderEnabled)
    }

    @Test
    fun `ahle hadees single shadow Asr is earlier than Hanafi double shadow Asr and Maghrib is Iftar plus 5m`() {
        val repo = DefaultPrayerRepository(
            timetableDataSource = FakeTimetableDataSource(),
            astronomicalCalculator = AdhanPrayerCalculator()
        )

        val date = LocalDate.of(2026, 6, 15)
        val hanafi = repo.getScheduleForDate(
            date = date,
            location = srinagarLocation,
            method = CalculationMethodOption.HANAFI_RAHEEMIYAH,
            offsets = PrayerOffsets(),
            enabledReminders = emptySet()
        )
        val ahleHadees = repo.getScheduleForDate(
            date = date,
            location = srinagarLocation,
            method = CalculationMethodOption.AHLE_HADEES_JK,
            offsets = PrayerOffsets(),
            enabledReminders = emptySet()
        )

        assertEquals(ScheduleSource.ASTRONOMICAL_FALLBACK, ahleHadees.source)
        assertTrue(ahleHadees.asrStart.toInstant().isBefore(hanafi.asrStart.toInstant()))
        assertEquals(ahleHadees.sunset, ahleHadees.iftarStart)
        assertEquals(
            ahleHadees.iftarStart.plusMinutes(PrayerCalculationConfig.MAGHRIB_AFTER_IFTAR_MINUTES),
            ahleHadees.maghribStart
        )
    }

    @Test
    fun `jaffaria qum computes 4 degree Iftar after Sunset, Maghrib 5m after Iftar, and Jaffari midnight`() {
        val repo = DefaultPrayerRepository(
            timetableDataSource = FakeTimetableDataSource(),
            astronomicalCalculator = AdhanPrayerCalculator()
        )

        val date = LocalDate.of(2026, 12, 13)
        val jaffari = repo.getScheduleForDate(
            date = date,
            location = srinagarLocation,
            method = CalculationMethodOption.JAFFARIA_QUM,
            offsets = PrayerOffsets(),
            enabledReminders = emptySet()
        )

        val diffMinutes = Duration.between(jaffari.sunset, jaffari.iftarStart).toMinutes()
        assertTrue("Expected Jaffari Iftar 10-30m after Sunset, got $diffMinutes", diffMinutes in 10..30)
        assertEquals(
            jaffari.iftarStart.plusMinutes(PrayerCalculationConfig.MAGHRIB_AFTER_IFTAR_MINUTES),
            jaffari.maghribStart
        )
        assertNotNull(jaffari.jaffariMidnight)

        val betweenSunsetAndIftar = jaffari.sunset.plusMinutes(5).toInstant()
        val dashboard = repo.getDashboardState(
            now = betweenSunsetAndIftar,
            location = srinagarLocation,
            method = CalculationMethodOption.JAFFARIA_QUM,
            offsets = PrayerOffsets(),
            enabledReminders = emptySet(),
            isRamadan = true,
            use24HourFormat = false
        )
        assertEquals(IftarSahurMode.UNTIL_IFTAR, dashboard.iftarSahurState.mode)
        assertEquals(jaffari.iftarStart, dashboard.iftarSahurState.targetTime)
        // Next Prayer pill tracks daily obligatory prayers (Fajr, Zuhr, Asr, Maghrib, Isha)
        assertEquals(PrayerType.MAGHRIB, dashboard.nextPrayer.type)
    }

    @Test
    fun `other districts shift Srinagar timetable astronomically using latitude and longitude`() {
        val json = """
            {
              "entries": [
                {
                  "date": "2026-12-13",
                  "fajr": "05:55",
                  "sunrise": "07:25",
                  "zawal": "12:14",
                  "zuhr": "12:25",
                  "asr": "15:13",
                  "maghrib": "17:19",
                  "isha": "18:49"
                }
              ]
            }
        """.trimIndent()

        val repo = DefaultPrayerRepository(
            timetableDataSource = FakeTimetableDataSource(
                mapOf(
                    CalculationMethodOption.HANAFI_RAHEEMIYAH to
                        TimetableSnapshot(TimetableParser.parseJson(json), "raheemiyah_timetable.json")
                )
            ),
            astronomicalCalculator = AdhanPrayerCalculator()
        )

        val date = LocalDate.of(2026, 12, 13)
        val srinagar = repo.getScheduleForDate(
            date = date,
            location = srinagarLocation,
            method = CalculationMethodOption.HANAFI_RAHEEMIYAH,
            offsets = PrayerOffsets(),
            enabledReminders = emptySet()
        )
        val kupwara = repo.getScheduleForDate(
            date = date,
            location = districtLocation(KashmirDistrict.KUPWARA),
            method = CalculationMethodOption.HANAFI_RAHEEMIYAH,
            offsets = PrayerOffsets(),
            enabledReminders = emptySet()
        )

        assertEquals(ScheduleSource.TIMETABLE_SHIFTED_FOR_DISTRICT, kupwara.source)
        assertTrue(kupwara.zuhrStart.toInstant().isAfter(srinagar.zuhrStart.toInstant()))
        assertTrue(kupwara.iftarStart.toInstant().isAfter(srinagar.iftarStart.toInstant()))
        assertEquals(
            kupwara.iftarStart.plusMinutes(PrayerCalculationConfig.MAGHRIB_AFTER_IFTAR_MINUTES),
            kupwara.maghribStart
        )
    }

    @Test
    fun `after Isha next prayer and Sahur timer roll over to tomorrow Fajr`() {
        val repo = DefaultPrayerRepository(
            timetableDataSource = FakeTimetableDataSource(),
            astronomicalCalculator = AdhanPrayerCalculator()
        )

        val date = LocalDate.of(2026, 12, 13)
        val afterIshaNow = ZonedDateTime.of(date, LocalTime.of(21, 30), kashmirZone).toInstant()

        val dashboard = repo.getDashboardState(
            now = afterIshaNow,
            location = srinagarLocation,
            method = CalculationMethodOption.HANAFI_RAHEEMIYAH,
            offsets = PrayerOffsets(),
            enabledReminders = setOf(PrayerType.FAJR),
            isRamadan = false,
            use24HourFormat = false
        )

        assertEquals(PrayerType.FAJR, dashboard.nextPrayer.type)
        assertEquals(date.plusDays(1), dashboard.nextPrayer.dateTime.toLocalDate())
        assertEquals(PrayerType.ISHA, dashboard.currentActivePrayer)
        assertEquals(IftarSahurMode.UNTIL_SAHUR_END, dashboard.iftarSahurState.mode)
        assertEquals(date.plusDays(1), dashboard.iftarSahurState.targetTime.toLocalDate())
        assertFalse(dashboard.todaySchedule.items.first { it.type == PrayerType.ISHA }.isPassed)
        assertTrue(dashboard.todaySchedule.items.first { it.type == PrayerType.MAGHRIB }.isPassed)
        assertTrue(dashboard.todaySchedule.items.first { it.type == PrayerType.IFTAR }.isPassed)
    }

    @Test
    fun `global calculation methods compute valid ordered prayer schedules offline`() {
        val repo = DefaultPrayerRepository(
            timetableDataSource = FakeTimetableDataSource(),
            astronomicalCalculator = AdhanPrayerCalculator()
        )
        val date = LocalDate.of(2026, 8, 10)
        val methodsToCheck = listOf(
            CalculationMethodOption.MUSLIM_WORLD_LEAGUE,
            CalculationMethodOption.UMM_AL_QURA,
            CalculationMethodOption.EGYPTIAN,
            CalculationMethodOption.KARACHI,
            CalculationMethodOption.ISNA,
            CalculationMethodOption.MOON_SIGHTING_COMMITTEE,
            CalculationMethodOption.KUWAIT,
            CalculationMethodOption.QATAR,
            CalculationMethodOption.DUBAI,
            CalculationMethodOption.SINGAPORE,
            CalculationMethodOption.TURKEY_DIYANET,
            CalculationMethodOption.TEHRAN
        )

        methodsToCheck.forEach { method ->
            val schedule = repo.getScheduleForDate(
                date = date,
                location = srinagarLocation,
                method = method,
                offsets = PrayerOffsets(),
                enabledReminders = emptySet()
            )
            assertEquals(ScheduleSource.ASTRONOMICAL_FALLBACK, schedule.source)
            assertTrue(schedule.fajrStart.isBefore(schedule.sunrise))
            assertTrue(schedule.sunrise.isBefore(schedule.zuhrStart))
            assertTrue(schedule.zuhrStart.isBefore(schedule.asrStart))
            assertTrue(schedule.asrStart.isBefore(schedule.iftarStart))
            assertTrue(schedule.iftarStart.isBefore(schedule.maghribStart))
            assertTrue(schedule.maghribStart.isBefore(schedule.ishaStart))
            assertNotNull(schedule.islamicMidnight)
        }
    }

    @Test
    fun `aladhan online cache is used when timetable absent and extra timings toggle adds sunrise and midnight`() {
        val date = LocalDate.of(2026, 9, 5)
        val cachedEntry = TimetableDayEntry(
            dateKey = date.toString(),
            fajr = LocalTime.of(4, 52),
            sunrise = LocalTime.of(6, 12),
            zawal = null,
            zuhr = LocalTime.of(12, 31),
            asr = LocalTime.of(16, 4),
            sunset = LocalTime.of(18, 50),
            maghrib = LocalTime.of(18, 50),
            isha = LocalTime.of(20, 6)
        )
        val fakeOnlineSource = object : AlAdhanApiDataSource {
            override val cacheVersion: StateFlow<Int> = MutableStateFlow(1)
            override fun getCachedDay(
                date: LocalDate,
                latitude: Double,
                longitude: Double,
                method: CalculationMethodOption
            ): TimetableDayEntry? = if (method == CalculationMethodOption.MUSLIM_WORLD_LEAGUE) cachedEntry else null

            override suspend fun fetchDayIfOnline(
                date: LocalDate,
                latitude: Double,
                longitude: Double,
                method: CalculationMethodOption
            ): Boolean = true
        }

        val repo = DefaultPrayerRepository(
            timetableDataSource = FakeTimetableDataSource(),
            astronomicalCalculator = AdhanPrayerCalculator(),
            alAdhanDataSource = fakeOnlineSource
        )

        val mwl = repo.getScheduleForDate(
            date = date,
            location = srinagarLocation,
            method = CalculationMethodOption.MUSLIM_WORLD_LEAGUE,
            offsets = PrayerOffsets(),
            enabledReminders = emptySet(),
            showExtraTimings = true
        )
        assertEquals(ScheduleSource.ALADHAN_ONLINE, mwl.source)
        assertEquals(LocalTime.of(4, 52), mwl.fajrStart.toLocalTime())
        assertEquals(LocalTime.of(18, 55), mwl.maghribStart.toLocalTime())
        assertTrue(mwl.items.any { it.type == PrayerType.SUNRISE })
        assertTrue(mwl.items.any { it.type == PrayerType.ISLAMIC_MIDNIGHT })

        val karachiFallback = repo.getScheduleForDate(
            date = date,
            location = srinagarLocation,
            method = CalculationMethodOption.KARACHI,
            offsets = PrayerOffsets(),
            enabledReminders = emptySet(),
            showExtraTimings = false
        )
        assertEquals(ScheduleSource.ASTRONOMICAL_FALLBACK, karachiFallback.source)
        assertFalse(karachiFallback.items.any { it.type == PrayerType.SUNRISE })
        assertFalse(karachiFallback.items.any { it.type == PrayerType.ISLAMIC_MIDNIGHT })
    }

    @Test
    fun `every prayer has accurate end time, prohibited windows, and active remaining time`() {
        val repo = DefaultPrayerRepository(
            timetableDataSource = FakeTimetableDataSource(),
            astronomicalCalculator = AdhanPrayerCalculator()
        )
        val date = LocalDate.of(2026, 10, 15)
        val fajrEndingAtTomorrow = repo.getScheduleForDate(
            date = date,
            location = srinagarLocation,
            method = CalculationMethodOption.HANAFI_RAHEEMIYAH,
            offsets = PrayerOffsets(),
            enabledReminders = emptySet(),
            ishaEndsAtMidnight = false
        )
        val tomorrowFajr = repo.getScheduleForDate(
            date = date.plusDays(1),
            location = srinagarLocation,
            method = CalculationMethodOption.HANAFI_RAHEEMIYAH,
            offsets = PrayerOffsets(),
            enabledReminders = emptySet(),
            ishaEndsAtMidnight = false
        ).fajrStart

        fun endOf(type: PrayerType) = fajrEndingAtTomorrow.items.first { it.type == type }.endDateTime
        assertEquals(fajrEndingAtTomorrow.sunrise, endOf(PrayerType.FAJR))
        assertEquals(fajrEndingAtTomorrow.asrStart, endOf(PrayerType.ZUHR))
        assertEquals(fajrEndingAtTomorrow.sunset, endOf(PrayerType.ASR))
        assertEquals(fajrEndingAtTomorrow.ishaStart, endOf(PrayerType.MAGHRIB))
        assertEquals(tomorrowFajr, endOf(PrayerType.ISHA))
        assertEquals(fajrEndingAtTomorrow.fajrStart, endOf(PrayerType.TAHAJJUD))

        val ishaAtMidnight = repo.getScheduleForDate(
            date = date,
            location = srinagarLocation,
            method = CalculationMethodOption.HANAFI_RAHEEMIYAH,
            offsets = PrayerOffsets(),
            enabledReminders = emptySet(),
            ishaEndsAtMidnight = true
        )
        assertEquals(
            ishaAtMidnight.islamicMidnight,
            ishaAtMidnight.items.first { it.type == PrayerType.ISHA }.endDateTime
        )

        // Check prohibited windows
        val prohibited = fajrEndingAtTomorrow.prohibitedWindows
        assertEquals(3, prohibited.size)
        val afterSunrise = prohibited.first { it.type == ProhibitedTimeType.AFTER_SUNRISE }
        val zawal = prohibited.first { it.type == ProhibitedTimeType.ZAWAL }
        val beforeSunset = prohibited.first { it.type == ProhibitedTimeType.BEFORE_SUNSET }
        assertEquals(fajrEndingAtTomorrow.sunrise, afterSunrise.start)
        assertEquals(fajrEndingAtTomorrow.zuhrStart, zawal.end)
        assertEquals(fajrEndingAtTomorrow.sunset, beforeSunset.end)
        assertTrue(afterSunrise.start.isBefore(afterSunrise.end))
        assertTrue(zawal.start.isBefore(zawal.end))
        assertTrue(beforeSunset.start.isBefore(beforeSunset.end))

        // Check live active prayer & time remaining until end during Asr
        val duringAsr = fajrEndingAtTomorrow.asrStart.plusMinutes(20).toInstant()
        val dashboardAsr = repo.getDashboardState(
            now = duringAsr,
            location = srinagarLocation,
            method = CalculationMethodOption.HANAFI_RAHEEMIYAH,
            offsets = PrayerOffsets(),
            enabledReminders = emptySet(),
            isRamadan = false,
            use24HourFormat = false
        )
        assertEquals(PrayerType.ASR, dashboardAsr.currentActivePrayer)
        assertEquals(fajrEndingAtTomorrow.sunset, dashboardAsr.currentPrayerEnd)
        assertEquals(
            Duration.between(duringAsr, fajrEndingAtTomorrow.sunset.toInstant()),
            dashboardAsr.currentPrayerRemaining
        )

        // Check post-midnight (00:30 AM) still reports Isha active until Fajr
        val postMidnight = ZonedDateTime.of(date, LocalTime.of(0, 30), kashmirZone).toInstant()
        val dashboardNight = repo.getDashboardState(
            now = postMidnight,
            location = srinagarLocation,
            method = CalculationMethodOption.HANAFI_RAHEEMIYAH,
            offsets = PrayerOffsets(),
            enabledReminders = emptySet(),
            isRamadan = false,
            use24HourFormat = false
        )
        assertEquals(PrayerType.ISHA, dashboardNight.currentActivePrayer)
        assertEquals(fajrEndingAtTomorrow.fajrStart, dashboardNight.currentPrayerEnd)
    }

    @Test
    fun `high latitude and DST transitions compute safely without crashes`() {
        val repo = DefaultPrayerRepository(
            timetableDataSource = FakeTimetableDataSource(),
            astronomicalCalculator = AdhanPrayerCalculator()
        )
        val osloLocation = LocationConfig(
            district = KashmirDistrict.SRINAGAR,
            englishName = "Oslo",
            urduName = "Oslo",
            latitude = 59.9139,
            longitude = 10.7522,
            zoneId = ZoneId.of("Europe/Oslo"),
            isAutoGps = true,
            isUsingLiveGps = true
        )
        val solstice = LocalDate.of(2026, 6, 21)
        val highLatSchedule = repo.getScheduleForDate(
            date = solstice,
            location = osloLocation,
            method = CalculationMethodOption.MUSLIM_WORLD_LEAGUE,
            offsets = PrayerOffsets(),
            enabledReminders = emptySet()
        )
        assertTrue(highLatSchedule.fajrStart.isBefore(highLatSchedule.sunrise))
        assertTrue(highLatSchedule.zuhrStart.isBefore(highLatSchedule.asrStart))
        assertTrue(highLatSchedule.maghribStart.isBefore(highLatSchedule.ishaStart))

        val londonLocation = osloLocation.copy(
            englishName = "London",
            latitude = 51.5072,
            longitude = -0.1276,
            zoneId = ZoneId.of("Europe/London")
        )
        val springDst = LocalDate.of(2026, 3, 29)
        val dstSchedule = repo.getScheduleForDate(
            date = springDst,
            location = londonLocation,
            method = CalculationMethodOption.MOON_SIGHTING_COMMITTEE,
            offsets = PrayerOffsets(),
            enabledReminders = emptySet()
        )
        assertTrue(dstSchedule.fajrStart.isBefore(dstSchedule.zuhrStart))
        assertTrue(dstSchedule.zuhrStart.isBefore(dstSchedule.maghribStart))
    }

    @Test
    fun `prayer streak keeps continuous days and resets when a full day is missed`() {
        val today = LocalDate.of(2026, 12, 14)
        assertEquals(5, PrayerStreakPolicy.effectiveStreak(5, today.toString(), today))
        assertEquals(5, PrayerStreakPolicy.effectiveStreak(5, today.minusDays(1).toString(), today))
        assertEquals(0, PrayerStreakPolicy.effectiveStreak(5, today.minusDays(2).toString(), today))
        assertEquals(0, PrayerStreakPolicy.effectiveStreak(5, null, today))
    }
}
