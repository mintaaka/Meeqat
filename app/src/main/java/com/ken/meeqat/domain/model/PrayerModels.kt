package com.ken.meeqat.domain.model

import java.time.Duration
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime

enum class CalculationMethodOption(
    val id: String,
    val englishTitle: String,
    val englishSubtitle: String,
    val urduTitle: String,
    val urduSubtitle: String,
    val jsonAssetName: String?,
    val alAdhanMethodId: Int,
    val alAdhanSchool: Int
) {
    HANAFI_RAHEEMIYAH(
        id = "hanafi_raheemiyah",
        englishTitle = "Hanafi — Darul Uloom Raheemiyah",
        englishSubtitle = "Meeqat us Salaat • Double-shadow Asr",
        urduTitle = "حنفی — دارالعلوم رحیمیہ",
        urduSubtitle = "میقات الصلوٰۃ سرینگر • عصر مثلین",
        jsonAssetName = "raheemiyah_timetable.json",
        alAdhanMethodId = 1,
        alAdhanSchool = 1
    ),
    AHLE_HADEES_JK(
        id = "ahle_hadees_jk",
        englishTitle = "Jamiat Ahle Hadees J&K",
        englishSubtitle = "Single-shadow Asr",
        urduTitle = "جمعیت اہل حدیث جموں و کشمیر",
        urduSubtitle = "عصر مثل اول",
        jsonAssetName = "ahle_hadees_timetable.json",
        alAdhanMethodId = 1,
        alAdhanSchool = 0
    ),
    JAFFARIA_QUM(
        id = "jaffaria_qum",
        englishTitle = "Fiqh Jaffaria — Leva Institute, Qum",
        englishSubtitle = "Fajr 16°, Maghrib 4°, Isha 14°",
        urduTitle = "فقہ جعفریہ — لیوا انسٹی ٹیوٹ، قم",
        urduSubtitle = "فجر 16°، مغرب 4°، عشاء 14°",
        jsonAssetName = "jaffaria_timetable.json",
        alAdhanMethodId = 0,
        alAdhanSchool = 0
    ),
    MUSLIM_WORLD_LEAGUE(
        id = "mwl",
        englishTitle = "Muslim World League",
        englishSubtitle = "Fajr 18°, Isha 17°",
        urduTitle = "رابطۂ عالمِ اسلامی",
        urduSubtitle = "فجر 18°، عشاء 17°",
        jsonAssetName = null,
        alAdhanMethodId = 3,
        alAdhanSchool = 0
    ),
    UMM_AL_QURA(
        id = "umm_al_qura",
        englishTitle = "Umm al-Qura (Makkah)",
        englishSubtitle = "Fajr 18.5°, Isha 90m after Maghrib",
        urduTitle = "ام القریٰ (مکہ مکرمہ)",
        urduSubtitle = "فجر 18.5°، عشاء 90 منٹ بعد از مغرب",
        jsonAssetName = null,
        alAdhanMethodId = 4,
        alAdhanSchool = 0
    ),
    EGYPTIAN(
        id = "egyptian",
        englishTitle = "Egyptian General Authority",
        englishSubtitle = "Fajr 19.5°, Isha 17.5°",
        urduTitle = "مصری جنرل اتھارٹی",
        urduSubtitle = "فجر 19.5°، عشاء 17.5°",
        jsonAssetName = null,
        alAdhanMethodId = 5,
        alAdhanSchool = 0
    ),
    KARACHI(
        id = "karachi",
        englishTitle = "University of Islamic Sciences, Karachi",
        englishSubtitle = "Fajr 18°, Isha 18°",
        urduTitle = "جامعۃ العلوم الاسلامیہ کراچی",
        urduSubtitle = "فجر 18°، عشاء 18°",
        jsonAssetName = null,
        alAdhanMethodId = 1,
        alAdhanSchool = 0
    ),
    ISNA(
        id = "isna",
        englishTitle = "ISNA (North America)",
        englishSubtitle = "Fajr 15°, Isha 15°",
        urduTitle = "اسنا (شمالی امریکہ)",
        urduSubtitle = "فجر 15°، عشاء 15°",
        jsonAssetName = null,
        alAdhanMethodId = 2,
        alAdhanSchool = 0
    ),
    MOON_SIGHTING_COMMITTEE(
        id = "moonsighting",
        englishTitle = "Moonsighting Committee",
        englishSubtitle = "Seasonal twilight adjustment",
        urduTitle = "مون سائیٹنگ کمیٹی",
        urduSubtitle = "موسمی شفق حساب",
        jsonAssetName = null,
        alAdhanMethodId = 15,
        alAdhanSchool = 0
    ),
    KUWAIT(
        id = "kuwait",
        englishTitle = "Kuwait",
        englishSubtitle = "Fajr 18°, Isha 17.5°",
        urduTitle = "کویت",
        urduSubtitle = "فجر 18°، عشاء 17.5°",
        jsonAssetName = null,
        alAdhanMethodId = 9,
        alAdhanSchool = 0
    ),
    QATAR(
        id = "qatar",
        englishTitle = "Qatar",
        englishSubtitle = "Fajr 18°, Isha 90m",
        urduTitle = "قطر",
        urduSubtitle = "فجر 18°، عشاء 90 منٹ",
        jsonAssetName = null,
        alAdhanMethodId = 10,
        alAdhanSchool = 0
    ),
    DUBAI(
        id = "dubai",
        englishTitle = "Dubai",
        englishSubtitle = "Fajr 18.2°, Isha 18.2°",
        urduTitle = "دبئی",
        urduSubtitle = "فجر 18.2°، عشاء 18.2°",
        jsonAssetName = null,
        alAdhanMethodId = 16,
        alAdhanSchool = 0
    ),
    SINGAPORE(
        id = "singapore",
        englishTitle = "Singapore (MUIS)",
        englishSubtitle = "Fajr 20°, Isha 18°",
        urduTitle = "سنگاپور",
        urduSubtitle = "فجر 20°، عشاء 18°",
        jsonAssetName = null,
        alAdhanMethodId = 11,
        alAdhanSchool = 0
    ),
    TURKEY_DIYANET(
        id = "turkey",
        englishTitle = "Turkey (Diyanet)",
        englishSubtitle = "Fajr 18°, Isha 17°",
        urduTitle = "ترکی (دیانت)",
        urduSubtitle = "فجر 18°، عشاء 17°",
        jsonAssetName = null,
        alAdhanMethodId = 13,
        alAdhanSchool = 0
    ),
    TEHRAN(
        id = "tehran",
        englishTitle = "Tehran (Institute of Geophysics)",
        englishSubtitle = "Fajr 17.7°, Maghrib 4.5°, Isha 14°",
        urduTitle = "تہران (انسٹی ٹیوٹ آف جیو فزکس)",
        urduSubtitle = "فجر 17.7°، مغرب 4.5°، عشاء 14°",
        jsonAssetName = null,
        alAdhanMethodId = 7,
        alAdhanSchool = 0
    );

    companion object {
        fun fromId(id: String?): CalculationMethodOption =
            entries.firstOrNull { it.id == id } ?: HANAFI_RAHEEMIYAH
    }
}

enum class KashmirDistrict(
    val id: String,
    val englishName: String,
    val urduName: String,
    val latitude: Double,
    val longitude: Double
) {
    SRINAGAR("srinagar", "Srinagar", "سرینگر", 34.0837, 74.7973),
    ANANTNAG("anantnag", "Anantnag", "اننت ناگ", 33.7311, 75.1487),
    BUDGAM("budgam", "Budgam", "بڈگام", 34.0222, 74.7186),
    BANDIPORA("bandipora", "Bandipora", "بانڈی پورہ", 34.4225, 74.6431),
    BARAMULLA("baramulla", "Baramulla", "بارہمولہ", 34.1980, 74.3636),
    GANDERBAL("ganderbal", "Ganderbal", "گاندربل", 34.2268, 74.7715),
    KULGAM("kulgam", "Kulgam", "کولگام", 33.6400, 75.0194),
    KUPWARA("kupwara", "Kupwara", "کپواڑہ", 34.5262, 74.2546),
    PULWAMA("pulwama", "Pulwama", "پلوامہ", 33.8716, 74.8946),
    SHOPIAN("shopian", "Shopian", "شوپیاں", 33.7192, 74.8350);

    companion object {
        fun fromId(id: String?): KashmirDistrict =
            entries.firstOrNull { it.id == id } ?: SRINAGAR
    }
}

enum class PrayerType(
    val id: String,
    val englishName: String,
    val urduName: String,
    val isDailyObligatory: Boolean,
    /** Every prayer bell starts off: the user turns on the ones they want. */
    val defaultReminderEnabled: Boolean = false
) {
    TAHAJJUD("tahajjud", "Tahajjud", "تہجد", false),
    FAJR("fajr", "Fajr", "فجر", true),
    SUNRISE("sunrise", "Sunrise", "طلوعِ آفتاب", false),
    NISF_UN_NAHAR("nisf_un_nahar", "Nisf un Nahar", "نصف النہار", false),
    ZUHR("zuhr", "Zuhr", "ظہر", true),
    ASR("asr", "Asr", "عصر", true),
    SUNSET("sunset", "Sunset", "غروبِ آفتاب", false),
    IFTAR("iftar", "Iftar", "افطار", false),
    MAGHRIB("maghrib", "Maghrib", "مغرب", true),
    ISHA("isha", "Isha", "عشاء", true),
    ISLAMIC_MIDNIGHT("islamic_midnight", "Islamic Midnight", "نصف شب", false);

    companion object {
        val obligatoryOrder: List<PrayerType> = listOf(FAJR, ZUHR, ASR, MAGHRIB, ISHA)
        fun fromId(id: String?): PrayerType? = entries.firstOrNull { it.id == id }
    }
}

enum class ScheduleSource {
    TIMETABLE_EXACT,
    TIMETABLE_SHIFTED_FOR_DISTRICT,
    ALADHAN_ONLINE,
    ASTRONOMICAL_FALLBACK
}

data class TimetableDayEntry(
    val dateKey: String,
    val fajr: LocalTime,
    val sunrise: LocalTime,
    val zawal: LocalTime?,
    val zuhr: LocalTime,
    val asr: LocalTime,
    val sunset: LocalTime?,
    val maghrib: LocalTime,
    val isha: LocalTime
)

data class PrayerOffsets(
    val fajrMinutes: Int = 0,
    val sunriseMinutes: Int = 0,
    val zuhrMinutes: Int = 0,
    val asrMinutes: Int = 0,
    val maghribMinutes: Int = 0,
    val ishaMinutes: Int = 0
)

data class LocationConfig(
    val district: KashmirDistrict,
    val englishName: String,
    val urduName: String,
    val latitude: Double,
    val longitude: Double,
    val zoneId: ZoneId,
    val isAutoGps: Boolean,
    val isUsingLiveGps: Boolean,
    /** A place the user picked through location search (not a district or GPS). */
    val isSearchedPlace: Boolean = false
)

data class PrayerTimeEntry(
    val type: PrayerType,
    val dateTime: ZonedDateTime,
    val endDateTime: ZonedDateTime? = null,
    val displayNameOverrideEn: String? = null,
    val displayNameOverrideUr: String? = null,
    val isPassed: Boolean = false,
    val isCurrent: Boolean = false,
    val isNextPrayer: Boolean = false,
    val reminderEnabled: Boolean = false,
    val preReminderEnabled: Boolean = false
)

enum class ProhibitedTimeType {
    AFTER_SUNRISE,
    ZAWAL,
    BEFORE_SUNSET
}

data class ProhibitedTimeWindow(
    val type: ProhibitedTimeType,
    val start: ZonedDateTime,
    val end: ZonedDateTime,
    val isActive: Boolean = false,
    val isPassed: Boolean = false
)

data class DailyPrayerSchedule(
    val date: LocalDate,
    val zoneId: ZoneId,
    val method: CalculationMethodOption,
    val source: ScheduleSource,
    val items: List<PrayerTimeEntry>,
    val prohibitedWindows: List<ProhibitedTimeWindow> = emptyList(),
    val tahajjudStart: ZonedDateTime,
    val fajrStart: ZonedDateTime,
    val sunrise: ZonedDateTime,
    val nisfUnNahar: ZonedDateTime,
    val zawalStart: ZonedDateTime?,
    val zuhrStart: ZonedDateTime,
    val asrStart: ZonedDateTime,
    val sunset: ZonedDateTime,
    val iftarStart: ZonedDateTime,
    val maghribStart: ZonedDateTime,
    val ishaStart: ZonedDateTime,
    val islamicMidnight: ZonedDateTime,
    val jaffariMidnight: ZonedDateTime?,
    val tomorrowFajr: ZonedDateTime? = null
)

enum class IftarSahurMode {
    UNTIL_IFTAR,
    UNTIL_SAHUR_END
}

data class IftarSahurState(
    val mode: IftarSahurMode,
    val targetTime: ZonedDateTime,
    val remaining: Duration,
    val isRamadan: Boolean
)

data class PrayerDashboardState(
    val todaySchedule: DailyPrayerSchedule,
    val tomorrowSchedule: DailyPrayerSchedule,
    val nextPrayer: PrayerTimeEntry,
    val nextPrayerRemaining: Duration,
    val iftarSahurState: IftarSahurState,
    val currentActivePrayer: PrayerType?,
    val currentPrayerEnd: ZonedDateTime? = null,
    val currentPrayerRemaining: Duration = Duration.ZERO,
    val featuredPrayerType: PrayerType,
    val location: LocationConfig
)
