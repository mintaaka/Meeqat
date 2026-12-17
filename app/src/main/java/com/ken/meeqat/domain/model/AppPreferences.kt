package com.ken.meeqat.domain.model

import com.ken.meeqat.data.prayer.PrayerCalculationConfig
import java.time.LocalDate

/**
 * Kashmir-inspired multi-tone frosted themes. Each theme blends three hues (background orbs)
 * and exposes three accents (primary, secondary, tertiary) so the UI carries several tones.
 */
enum class AppThemeOption(
    val id: String,
    val englishName: String,
    val urduName: String,
    /** One-line hint of what the theme evokes, shown under the theme name in Customize. */
    val englishMood: String,
    val urduMood: String
) {
    SHIKARA("shikara", "Shikara", "شکارا", "Painted boats on teal water", "فیروزی پانی پر رنگین کشتیاں"),
    DAL_LAKE("dal_lake", "Dal Lake", "ڈل جھیل", "Blue water, mountain shadows", "نیلا پانی، پہاڑوں کا عکس"),
    CHINAR("chinar", "Chinar", "چنار", "Autumn reds, ambers and gold", "خزاں کے سرخ، نارنجی اور سنہری پتے"),
    GULMARG("gulmarg", "Gulmarg", "گلمرگ", "Meadow of flowers", "پھولوں کا میدان"),
    TULIP_GARDEN("tulip_garden", "Tulip Garden", "باغِ گلِ لالہ", "Tulip rows below Zabarwan", "زبرون کے دامن میں گلِ لالہ"),
    SAFFRON("saffron", "Pampore Saffron", "پانپور زعفران", "Crocus purple, saffron, leaf", "کیسر کا ارغوانی پھول اور سنہری ریشے"),
    SNOWY("snowy", "Snowy", "برفانی", "Fresh snow, ice blue, silver", "تازہ برف، برفیلا نیلا اور چاندی"),
    CHERRY("cherry", "Cherry", "گیلاس", "Ripe cherries and blossom", "پکے گیلاس اور شگوفے"),
    ALMOND("almond", "Almond Blossom", "بادام", "Badamwari in early spring", "بہار کی آمد پر بادام واری"),
    JEHLUM("jehlum", "Jehlum", "جہلم", "River blue-green under poplars", "سفیدوں تلے دریا کا نیلا سبز پانی"),
    KAHWA("kahwa", "Kahwa", "قہوہ", "Saffron tea, cinnamon, cardamom", "زعفرانی قہوہ، دار چینی اور الائچی"),
    PASHMINA("pashmina", "Pashmina", "پشمینہ", "Soft wool in rose and fawn", "گلابی اور بادامی نرم اون"),
    WALNUT("walnut", "Walnut", "اخروٹ", "Carved walnut wood and cream", "نقش دار اخروٹ کی لکڑی اور کریم"),
    SHALIMAR_NIGHT("shalimar_night", "Shalimar Night", "شالیمار کی رات", "Lit fountains after dark", "رات کو روشن فوارے"),
    CHILLAI_KALAN("chillai_kalan", "Chillai Kalan", "چلّہ کلاں", "Deep winter night", "سخت سردی کی رات"),
    PLUM("plum", "Plum", "آلو بخارا", "Deep plum and wine at dusk", "شام کا گہرا آلو بخارا رنگ"),
    DEODAR("deodar", "Deodar", "دیودار", "Pine forest by lantern light", "لالٹین کی روشنی میں دیودار کا جنگل"),
    KANGRI("kangri", "Kangri", "کانگڑی", "Embers on a winter night", "سردیوں کی رات میں دہکتے انگارے"),
    FOLLOW_SYSTEM("system", "Follow system", "سسٹم کے مطابق", "Shikara by day, Shalimar by night", "دن میں شکارا، رات میں شالیمار");

    companion object {
        /** Ids of earlier themes, mapped to the closest Kashmir theme so saved choices survive updates. */
        private val legacyIds: Map<String, AppThemeOption> = mapOf(
            // Previous multi-tone set
            "aurora" to SHIKARA, "lagoon" to DAL_LAKE, "sunset" to CHINAR, "meadow" to GULMARG,
            "orchid" to TULIP_GARDEN, "desert_rose" to SAFFRON, "twilight" to SHALIMAR_NIGHT,
            "midnight" to CHILLAI_KALAN,
            // Original single-tone set
            "teal" to SHIKARA, "mint" to SHIKARA, "off_white" to SHIKARA, "white" to SHIKARA,
            "rose" to CHINAR, "amber" to CHINAR, "peach" to CHINAR, "lemon_cream" to CHINAR,
            "crimson" to CHINAR, "pastel_crimson" to SAFFRON, "beige" to SAFFRON,
            "blush" to TULIP_GARDEN, "rose_quartz" to TULIP_GARDEN,
            "blue" to DAL_LAKE, "sky_blue" to DAL_LAKE, "powder_blue" to DAL_LAKE, "slate" to DAL_LAKE,
            "emerald" to GULMARG, "sage" to GULMARG,
            "purple" to TULIP_GARDEN, "lavender" to TULIP_GARDEN, "lilac" to TULIP_GARDEN, "lilac_mist" to TULIP_GARDEN,
            "indigo" to SHALIMAR_NIGHT,
            "black" to CHILLAI_KALAN
        )

        fun fromId(id: String?): AppThemeOption =
            entries.firstOrNull { it.id == id } ?: legacyIds[id] ?: SHIKARA
    }
}

enum class AppFontOption(val id: String, val englishLabel: String, val urduLabel: String) {
    GOOGLE_SANS("google_sans", "Google Sans", "گوگل سانس"),
    VAZIRMATN("vazirmatn", "Vazirmatn", "وزیرمتن"),
    SYSTEM_DEFAULT("system", "System Default", "سسٹم ڈیفالٹ");

    companion object {
        fun fromId(id: String?): AppFontOption =
            entries.firstOrNull { it.id == id } ?: SYSTEM_DEFAULT
    }
}

enum class VibrationStrength(
    val id: String,
    val englishLabel: String,
    val urduLabel: String,
    val tabDurationMs: Long,
    val beadDurationMs: Long,
    val amplitude: Int
) {
    OFF("off", "Off", "بند", 0L, 0L, 0),
    LIGHT("light", "Light", "ہلکا", 15L, 14L, 95),
    MEDIUM("medium", "Medium", "درمیانہ", 22L, 22L, 175),
    STRONG("strong", "Strong", "تیز", 28L, 28L, 255);

    companion object {
        fun fromId(id: String?): VibrationStrength =
            entries.firstOrNull { it.id == id } ?: MEDIUM
    }
}

enum class AppLanguageOption(val tag: String, val englishLabel: String, val nativeLabel: String) {
    ENGLISH("en", "English", "English"),
    URDU("ur", "Urdu", "اردو");

    companion object {
        fun fromTag(tag: String?): AppLanguageOption =
            entries.firstOrNull { it.tag == tag } ?: ENGLISH
    }
}

enum class AlertSoundOption(val id: String, val englishLabel: String, val urduLabel: String) {
    DEFAULT("default", "Default Alarm", "ڈیفالٹ الارم"),
    GENTLE_CHIME("gentle_chime", "Gentle Chime", "نرم گھنٹی"),
    CUSTOM_URI("custom", "Custom Audio", "اپنی آڈیو"),
    SILENT("silent", "Silent", "خاموش");

    companion object {
        fun fromId(id: String?): AlertSoundOption =
            entries.firstOrNull { it.id == id } ?: DEFAULT
    }
}

/**
 * Glossy glass tasbih beads: a clear shell around a coloured core, every bead the same colour.
 * The colours come from the user's reference picture of nine glass spheres.
 */
enum class TasbihBeadStyle(val id: String, val englishLabel: String, val urduLabel: String) {
    AMBER("amber", "Amber", "عنبری"),
    MAGENTA("magenta", "Magenta", "ارغوانی"),
    EMERALD("jade", "Emerald", "زمردی"),
    SAPPHIRE("sapphire", "Sapphire", "نیلم"),
    RUBY("ruby", "Ruby", "یاقوتی"),
    MARIGOLD("marigold", "Marigold", "سنہرا"),
    AQUA("aqua", "Aqua", "فیروزی"),
    LIME("lime", "Lime", "دھانی"),
    TANGERINE("tangerine", "Tangerine", "نارنجی"),
    CRYSTAL("glass", "Crystal", "بلوری");

    companion object {
        fun fromId(id: String?): TasbihBeadStyle = when (id) {
            "pearl" -> CRYSTAL // an earlier style, closest to clear glass
            // "rainbow" (removed) and anything unknown fall back to the first colour.
            else -> entries.firstOrNull { it.id == id } ?: AMBER
        }
    }
}

/**
 * How far Masjid Nearby looks: every masjid within a set distance, or (the default) the nearest
 * [NEAREST_COUNT] however far they are.
 */
enum class MasjidRange(val id: String, val meters: Int?) {
    M100("100m", 100),
    M200("200m", 200),
    M500("500m", 500),
    KM1("1km", 1_000),
    KM2("2km", 2_000),
    NEAREST("nearest", null);

    companion object {
        /** How many masjids [NEAREST] shows. */
        const val NEAREST_COUNT = 7

        fun fromId(id: String?): MasjidRange = entries.firstOrNull { it.id == id } ?: NEAREST
    }
}

enum class LocationMode(val id: String) {
    DISTRICT("district"),
    AUTO_GPS("auto"),
    /** A place found through location search, stored in [UserPreferences.searchedPlace]. */
    SEARCHED("searched");

    companion object {
        fun fromId(id: String?): LocationMode =
            entries.firstOrNull { it.id == id } ?: DISTRICT
    }
}

/**
 * A place the user chose through location search.
 * [zoneId] is the place's own time zone when known; null means "use the phone's time zone".
 */
data class SavedPlace(
    val name: String,
    val nameUrdu: String?,
    val latitude: Double,
    val longitude: Double,
    val zoneId: String?
)

data class CachedOnlineHijri(
    val gregorianDateIso: String,
    val day: Int,
    val month: Int,
    val year: Int,
    val fetchedAtMillis: Long = 0L
)

data class UserPreferences(
    val hasCompletedOnboarding: Boolean = false,
    val calculationMethod: CalculationMethodOption = CalculationMethodOption.HANAFI_RAHEEMIYAH,
    val selectedDistrict: KashmirDistrict = PrayerCalculationConfig.DEFAULT_DISTRICT,
    val locationMode: LocationMode = LocationMode.DISTRICT,
    val lastGpsLatitude: Double? = null,
    val lastGpsLongitude: Double? = null,
    val lastGpsLabel: String? = null,
    val searchedPlace: SavedPlace? = null,

    val themeOption: AppThemeOption = AppThemeOption.SHIKARA,
    val interfaceScale: Float = 1.0f,
    val boldTextEnabled: Boolean = false,
    val fontOption: AppFontOption = AppFontOption.SYSTEM_DEFAULT,

    val language: AppLanguageOption = AppLanguageOption.ENGLISH,

    val use24HourFormat: Boolean = false,
    val hijriAdjustmentDays: Int = 0,
    val prayerOffsets: PrayerOffsets = PrayerOffsets(),
    val enabledReminders: Set<PrayerType> = PrayerType.entries
        .filter { it.defaultReminderEnabled }
        .toSet(),
    val enabledPreReminders: Set<PrayerType> = emptySet(),
    val preReminderMinutes: Int = 10,
    val ishaEndsAtMidnight: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val alertSoundOption: AlertSoundOption = AlertSoundOption.DEFAULT,
    val customSoundUri: String? = null,

    val hapticsEnabled: Boolean = true,
    val vibrationStrength: VibrationStrength = VibrationStrength.MEDIUM,
    val volumeButtonCounting: Boolean = true,
    val tasbihBeadStyle: TasbihBeadStyle = TasbihBeadStyle.AMBER,
    /** A very small sound of real tasbih beads moving, on every count. Off by default (quiet in the masjid). */
    /** Vibration on each tasbih bead (40 ms, 80 ms on the last bead). */
    val tasbihVibrationEnabled: Boolean = true,
    val masjidRange: MasjidRange = MasjidRange.NEAREST,
    val showExtraTimings: Boolean = false,
    val hideStatusBar: Boolean = false,
    val autoHideTabBar: Boolean = false,

    val completedPrayersDateIso: String? = null,
    val completedPrayersForDate: Set<PrayerType> = emptySet(),
    val prayerStreakDays: Int = 0,
    val lastCompletedFullDayIso: String? = null,
    val completedDayHistoryIso: Set<String> = emptySet(),

    val cachedOnlineHijri: CachedOnlineHijri? = null
)

object PrayerStreakPolicy {
    /**
     * Keeps the stored streak only when the user completed all 5 prayers either today
     * or yesterday; resets to 0 immediately if at least one full day was missed.
     */
    fun effectiveStreak(
        storedStreak: Int,
        lastCompletedFullDayIso: String?,
        today: LocalDate
    ): Int {
        if (storedStreak <= 0 || lastCompletedFullDayIso.isNullOrBlank()) return 0
        val lastFullDate = runCatching { LocalDate.parse(lastCompletedFullDayIso) }.getOrNull() ?: return 0
        val yesterday = today.minusDays(1)
        return if (lastFullDate == today || lastFullDate == yesterday) storedStreak else 0
    }
}
