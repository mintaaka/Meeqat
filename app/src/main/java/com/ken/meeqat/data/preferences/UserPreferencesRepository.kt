package com.ken.meeqat.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.ken.meeqat.domain.model.AlertSoundOption
import com.ken.meeqat.domain.model.AppFontOption
import com.ken.meeqat.domain.model.AppLanguageOption
import com.ken.meeqat.domain.model.AppThemeOption
import com.ken.meeqat.domain.model.CachedOnlineHijri
import com.ken.meeqat.domain.model.CalculationMethodOption
import com.ken.meeqat.domain.model.KashmirDistrict
import com.ken.meeqat.domain.model.LocationMode
import com.ken.meeqat.domain.model.MasjidRange
import com.ken.meeqat.domain.model.PrayerOffsets
import com.ken.meeqat.domain.model.PrayerStreakPolicy
import com.ken.meeqat.domain.model.PrayerType
import com.ken.meeqat.domain.model.SavedPlace
import com.ken.meeqat.domain.model.TasbihBeadStyle
import com.ken.meeqat.domain.model.UserPreferences
import com.ken.meeqat.domain.model.VibrationStrength
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.time.LocalDate

internal val Context.meeqatDataStore: DataStore<Preferences> by preferencesDataStore(name = "meeqat_preferences")

interface UserPreferencesRepository {
    val preferencesFlow: Flow<UserPreferences>

    suspend fun completeOnboarding(
        method: CalculationMethodOption,
        locationMode: LocationMode,
        district: KashmirDistrict
    )

    suspend fun setCalculationMethod(method: CalculationMethodOption)
    suspend fun setSelectedDistrict(district: KashmirDistrict)
    suspend fun setLocationMode(mode: LocationMode)
    suspend fun updateLastGpsLocation(latitude: Double, longitude: Double, label: String)
    /** Saves a searched place and switches the location mode to [LocationMode.SEARCHED] in one write. */
    suspend fun setSearchedPlace(place: SavedPlace)

    suspend fun setTheme(theme: AppThemeOption)
    suspend fun setInterfaceScale(scale: Float)
    suspend fun setBoldTextEnabled(enabled: Boolean)
    suspend fun setFontOption(font: AppFontOption)
    suspend fun setLanguage(language: AppLanguageOption)

    suspend fun setUse24HourFormat(use24Hour: Boolean)
    suspend fun setHijriAdjustmentDays(days: Int)
    suspend fun setPrayerOffset(prayerType: PrayerType, minutes: Int)
    suspend fun resetPrayerOffsets()
    suspend fun toggleReminder(prayerType: PrayerType)
    suspend fun setReminderEnabled(prayerType: PrayerType, enabled: Boolean)
    suspend fun togglePreReminder(prayerType: PrayerType)
    suspend fun setPreReminderEnabled(prayerType: PrayerType, enabled: Boolean)
    suspend fun setPreReminderMinutes(minutes: Int)
    suspend fun setIshaEndsAtMidnight(enabled: Boolean)
    suspend fun setNotificationsEnabled(enabled: Boolean)
    suspend fun setAlertSound(option: AlertSoundOption, customUri: String? = null)

    suspend fun setHapticsEnabled(enabled: Boolean)
    suspend fun setVibrationStrength(strength: VibrationStrength)
    suspend fun setVolumeButtonCounting(enabled: Boolean)
    suspend fun setTasbihBeadStyle(style: TasbihBeadStyle)
    suspend fun setTasbihVibrationEnabled(enabled: Boolean)
    suspend fun setMasjidRange(range: MasjidRange)
    suspend fun setShowExtraTimings(enabled: Boolean)
    suspend fun setHideStatusBar(enabled: Boolean)
    suspend fun setAutoHideTabBar(enabled: Boolean)

    suspend fun markPrayerCompleted(date: LocalDate, prayerType: PrayerType)
    suspend fun syncDayStateIfNeeded(today: LocalDate)

    /**
     * Prayer bells used to start on for the five daily prayers and now start off. For someone
     * already using the app, write down the bells they had by default, once, so an update never
     * silences them.
     */
    suspend fun keepEarlierDefaultBells()

    suspend fun saveCachedOnlineHijri(cached: CachedOnlineHijri)
    suspend fun clearCachedOnlineHijri()
}

class DataStoreUserPreferencesRepository(
    private val context: Context
) : UserPreferencesRepository {

    internal object Keys {
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val BELL_DEFAULTS_KEPT = booleanPreferencesKey("bell_defaults_kept_v2")
        val CALC_METHOD = stringPreferencesKey("calculation_method")
        val DISTRICT = stringPreferencesKey("selected_district")
        val LOCATION_MODE = stringPreferencesKey("location_mode")
        val LAST_GPS_LAT = doublePreferencesKey("last_gps_lat")
        val LAST_GPS_LON = doublePreferencesKey("last_gps_lon")
        val LAST_GPS_LABEL = stringPreferencesKey("last_gps_label")
        val SEARCHED_NAME = stringPreferencesKey("searched_place_name")
        val SEARCHED_NAME_UR = stringPreferencesKey("searched_place_name_ur")
        val SEARCHED_LAT = doublePreferencesKey("searched_place_lat")
        val SEARCHED_LON = doublePreferencesKey("searched_place_lon")
        val SEARCHED_ZONE = stringPreferencesKey("searched_place_zone")

        val THEME = stringPreferencesKey("theme_option")
        val INTERFACE_SCALE = floatPreferencesKey("interface_scale")
        val BOLD_TEXT = booleanPreferencesKey("bold_text_enabled")
        val FONT_OPTION = stringPreferencesKey("font_option")
        val LANGUAGE = stringPreferencesKey("app_language")

        val USE_24H = booleanPreferencesKey("use_24h_format")
        val HIJRI_ADJ = intPreferencesKey("hijri_adjustment_days")

        val OFFSET_FAJR = intPreferencesKey("offset_fajr")
        val OFFSET_SUNRISE = intPreferencesKey("offset_sunrise")
        val OFFSET_ZUHR = intPreferencesKey("offset_zuhr")
        val OFFSET_ASR = intPreferencesKey("offset_asr")
        val OFFSET_MAGHRIB = intPreferencesKey("offset_maghrib")
        val OFFSET_ISHA = intPreferencesKey("offset_isha")

        val PRE_REMINDER_MINUTES = intPreferencesKey("pre_reminder_minutes")
        val ISHA_ENDS_AT_MIDNIGHT = booleanPreferencesKey("isha_ends_at_midnight")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val ALERT_SOUND = stringPreferencesKey("alert_sound_option")
        val CUSTOM_SOUND_URI = stringPreferencesKey("custom_sound_uri")

        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val VIBRATION_STRENGTH = stringPreferencesKey("vibration_strength")
        val VOLUME_COUNTING = booleanPreferencesKey("tasbih_volume_counting")
        val TASBIH_BEAD_STYLE = stringPreferencesKey("tasbih_bead_style")
        val TASBIH_VIBRATION = booleanPreferencesKey("tasbih_bead_vibration")
        val MASJID_RANGE = stringPreferencesKey("masjid_range")
        val SHOW_EXTRA_TIMINGS = booleanPreferencesKey("show_extra_timings")
        val HIDE_STATUS_BAR = booleanPreferencesKey("hide_status_bar")
        val AUTO_HIDE_TAB_BAR = booleanPreferencesKey("auto_hide_tab_bar")

        val COMPLETED_DATE_ISO = stringPreferencesKey("completed_prayers_date_iso")
        val COMPLETED_PRAYERS_SET = stringSetPreferencesKey("completed_prayers_set")
        val PRAYER_STREAK_DAYS = intPreferencesKey("prayer_streak_days")
        val LAST_FULL_DAY_ISO = stringPreferencesKey("last_full_completed_day_iso")
        val COMPLETED_DAY_HISTORY = stringSetPreferencesKey("completed_day_history_iso")

        val TASBIH_LIST_JSON = stringPreferencesKey("tasbih_list_json")
        val TASBIH_ACTIVE_ID = longPreferencesKey("tasbih_active_id")
        val DHIKR_BUILTIN_SEEDED = booleanPreferencesKey("dhikr_builtin_seeded")
        val DHIKR_MULTIPART_V2_SEEDED = booleanPreferencesKey("dhikr_multipart_v2_seeded")

        val CACHED_HIJRI_GREG = stringPreferencesKey("cached_hijri_greg")
        val CACHED_HIJRI_DAY = intPreferencesKey("cached_hijri_day")
        val CACHED_HIJRI_MONTH = intPreferencesKey("cached_hijri_month")
        val CACHED_HIJRI_YEAR = intPreferencesKey("cached_hijri_year")
        val CACHED_HIJRI_FETCHED_AT = longPreferencesKey("cached_hijri_fetched_at")

        val ALADHAN_CACHE_JSON = stringPreferencesKey("aladhan_cache_json")

        fun reminderKey(prayerType: PrayerType) =
            booleanPreferencesKey("reminder_${prayerType.id}")

        fun preReminderKey(prayerType: PrayerType) =
            booleanPreferencesKey("pre_reminder_${prayerType.id}")
    }

    override val preferencesFlow: Flow<UserPreferences> = context.meeqatDataStore.data.map { prefs ->
        val enabledReminders = PrayerType.entries.filter { type ->
            prefs[Keys.reminderKey(type)] ?: type.defaultReminderEnabled
        }.toSet()

        val enabledPreReminders = PrayerType.entries.filter { type ->
            prefs[Keys.preReminderKey(type)] ?: false
        }.toSet()

        val cachedGreg = prefs[Keys.CACHED_HIJRI_GREG]
        val cachedDay = prefs[Keys.CACHED_HIJRI_DAY]
        val cachedMonth = prefs[Keys.CACHED_HIJRI_MONTH]
        val cachedYear = prefs[Keys.CACHED_HIJRI_YEAR]
        val cachedFetchedAt = prefs[Keys.CACHED_HIJRI_FETCHED_AT] ?: 0L
        val cachedHijri = if (cachedGreg != null && cachedDay != null && cachedMonth != null && cachedYear != null) {
            CachedOnlineHijri(
                gregorianDateIso = cachedGreg,
                day = cachedDay,
                month = cachedMonth,
                year = cachedYear,
                fetchedAtMillis = cachedFetchedAt
            )
        } else {
            null
        }

        val completedSet = (prefs[Keys.COMPLETED_PRAYERS_SET] ?: emptySet())
            .mapNotNull { PrayerType.fromId(it) }
            .toSet()

        val searchedName = prefs[Keys.SEARCHED_NAME]
        val searchedLat = prefs[Keys.SEARCHED_LAT]
        val searchedLon = prefs[Keys.SEARCHED_LON]
        val searchedPlace = if (searchedName != null && searchedLat != null && searchedLon != null) {
            SavedPlace(
                name = searchedName,
                nameUrdu = prefs[Keys.SEARCHED_NAME_UR],
                latitude = searchedLat,
                longitude = searchedLon,
                zoneId = prefs[Keys.SEARCHED_ZONE]
            )
        } else {
            null
        }

        val rawHaptics = prefs[Keys.HAPTICS_ENABLED] ?: true
        val strength = VibrationStrength.fromId(prefs[Keys.VIBRATION_STRENGTH])

        UserPreferences(
            hasCompletedOnboarding = prefs[Keys.ONBOARDING_DONE] ?: false,
            calculationMethod = CalculationMethodOption.fromId(prefs[Keys.CALC_METHOD]),
            selectedDistrict = KashmirDistrict.fromId(prefs[Keys.DISTRICT]),
            locationMode = LocationMode.fromId(prefs[Keys.LOCATION_MODE]),
            lastGpsLatitude = prefs[Keys.LAST_GPS_LAT],
            lastGpsLongitude = prefs[Keys.LAST_GPS_LON],
            lastGpsLabel = prefs[Keys.LAST_GPS_LABEL],
            searchedPlace = searchedPlace,
            themeOption = AppThemeOption.fromId(prefs[Keys.THEME]),
            interfaceScale = (prefs[Keys.INTERFACE_SCALE] ?: 1.0f).coerceIn(0.80f, 1.10f),
            boldTextEnabled = prefs[Keys.BOLD_TEXT] ?: false,
            fontOption = AppFontOption.fromId(prefs[Keys.FONT_OPTION]),
            language = AppLanguageOption.fromTag(prefs[Keys.LANGUAGE]),
            use24HourFormat = prefs[Keys.USE_24H] ?: false,
            hijriAdjustmentDays = (prefs[Keys.HIJRI_ADJ] ?: 0).coerceIn(-2, 2),
            prayerOffsets = PrayerOffsets(
                fajrMinutes = prefs[Keys.OFFSET_FAJR] ?: 0,
                sunriseMinutes = prefs[Keys.OFFSET_SUNRISE] ?: 0,
                zuhrMinutes = prefs[Keys.OFFSET_ZUHR] ?: 0,
                asrMinutes = prefs[Keys.OFFSET_ASR] ?: 0,
                maghribMinutes = prefs[Keys.OFFSET_MAGHRIB] ?: 0,
                ishaMinutes = prefs[Keys.OFFSET_ISHA] ?: 0
            ),
            enabledReminders = enabledReminders,
            enabledPreReminders = enabledPreReminders,
            preReminderMinutes = (prefs[Keys.PRE_REMINDER_MINUTES] ?: 10).coerceIn(5, 30),
            ishaEndsAtMidnight = prefs[Keys.ISHA_ENDS_AT_MIDNIGHT] ?: false,
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            alertSoundOption = AlertSoundOption.fromId(prefs[Keys.ALERT_SOUND]),
            customSoundUri = prefs[Keys.CUSTOM_SOUND_URI],
            hapticsEnabled = rawHaptics && strength != VibrationStrength.OFF,
            vibrationStrength = if (!rawHaptics) VibrationStrength.OFF else strength,
            volumeButtonCounting = prefs[Keys.VOLUME_COUNTING] ?: true,
            tasbihBeadStyle = TasbihBeadStyle.fromId(prefs[Keys.TASBIH_BEAD_STYLE]),
            // Until it is set on the tasbih, it follows the app's vibration setting.
            tasbihVibrationEnabled = prefs[Keys.TASBIH_VIBRATION] ?: (rawHaptics && strength != VibrationStrength.OFF),
            masjidRange = MasjidRange.fromId(prefs[Keys.MASJID_RANGE]),
            showExtraTimings = prefs[Keys.SHOW_EXTRA_TIMINGS] ?: false,
            hideStatusBar = prefs[Keys.HIDE_STATUS_BAR] ?: false,
            autoHideTabBar = prefs[Keys.AUTO_HIDE_TAB_BAR] ?: false,
            completedPrayersDateIso = prefs[Keys.COMPLETED_DATE_ISO],
            completedPrayersForDate = completedSet,
            prayerStreakDays = prefs[Keys.PRAYER_STREAK_DAYS] ?: 0,
            lastCompletedFullDayIso = prefs[Keys.LAST_FULL_DAY_ISO],
            completedDayHistoryIso = prefs[Keys.COMPLETED_DAY_HISTORY] ?: emptySet(),
            cachedOnlineHijri = cachedHijri
        )
    }
        // The same DataStore also holds the tasbih counters: without this, every bead count
        // re-emitted identical preferences and made Home recompute the whole day's schedule.
        .distinctUntilChanged()

    override suspend fun completeOnboarding(
        method: CalculationMethodOption,
        locationMode: LocationMode,
        district: KashmirDistrict
    ) {
        context.meeqatDataStore.edit { prefs ->
            prefs[Keys.ONBOARDING_DONE] = true
            prefs[Keys.CALC_METHOD] = method.id
            prefs[Keys.LOCATION_MODE] = locationMode.id
            prefs[Keys.DISTRICT] = district.id
        }
    }

    override suspend fun setCalculationMethod(method: CalculationMethodOption) {
        context.meeqatDataStore.edit { it[Keys.CALC_METHOD] = method.id }
    }

    override suspend fun setSelectedDistrict(district: KashmirDistrict) {
        context.meeqatDataStore.edit { it[Keys.DISTRICT] = district.id }
    }

    override suspend fun setLocationMode(mode: LocationMode) {
        context.meeqatDataStore.edit { it[Keys.LOCATION_MODE] = mode.id }
    }

    override suspend fun updateLastGpsLocation(latitude: Double, longitude: Double, label: String) {
        context.meeqatDataStore.edit { prefs ->
            prefs[Keys.LAST_GPS_LAT] = latitude
            prefs[Keys.LAST_GPS_LON] = longitude
            prefs[Keys.LAST_GPS_LABEL] = label
        }
    }

    override suspend fun setSearchedPlace(place: SavedPlace) {
        context.meeqatDataStore.edit { prefs ->
            prefs[Keys.SEARCHED_NAME] = place.name
            if (place.nameUrdu != null) {
                prefs[Keys.SEARCHED_NAME_UR] = place.nameUrdu
            } else {
                prefs.remove(Keys.SEARCHED_NAME_UR)
            }
            prefs[Keys.SEARCHED_LAT] = place.latitude
            prefs[Keys.SEARCHED_LON] = place.longitude
            if (place.zoneId != null) {
                prefs[Keys.SEARCHED_ZONE] = place.zoneId
            } else {
                prefs.remove(Keys.SEARCHED_ZONE)
            }
            prefs[Keys.LOCATION_MODE] = LocationMode.SEARCHED.id
        }
    }

    override suspend fun setTheme(theme: AppThemeOption) {
        context.meeqatDataStore.edit { it[Keys.THEME] = theme.id }
    }

    override suspend fun setInterfaceScale(scale: Float) {
        context.meeqatDataStore.edit { it[Keys.INTERFACE_SCALE] = scale.coerceIn(0.80f, 1.10f) }
    }

    override suspend fun setBoldTextEnabled(enabled: Boolean) {
        context.meeqatDataStore.edit { it[Keys.BOLD_TEXT] = enabled }
    }

    override suspend fun setFontOption(font: AppFontOption) {
        context.meeqatDataStore.edit { it[Keys.FONT_OPTION] = font.id }
    }

    override suspend fun setLanguage(language: AppLanguageOption) {
        context.meeqatDataStore.edit { it[Keys.LANGUAGE] = language.tag }
    }

    override suspend fun setUse24HourFormat(use24Hour: Boolean) {
        context.meeqatDataStore.edit { it[Keys.USE_24H] = use24Hour }
    }

    override suspend fun setHijriAdjustmentDays(days: Int) {
        context.meeqatDataStore.edit { it[Keys.HIJRI_ADJ] = days.coerceIn(-2, 2) }
    }

    override suspend fun setPrayerOffset(prayerType: PrayerType, minutes: Int) {
        val clamped = minutes.coerceIn(-60, 60)
        context.meeqatDataStore.edit { prefs ->
            when (prayerType) {
                PrayerType.FAJR -> prefs[Keys.OFFSET_FAJR] = clamped
                PrayerType.SUNRISE -> prefs[Keys.OFFSET_SUNRISE] = clamped
                PrayerType.ZUHR -> prefs[Keys.OFFSET_ZUHR] = clamped
                PrayerType.ASR -> prefs[Keys.OFFSET_ASR] = clamped
                PrayerType.MAGHRIB -> prefs[Keys.OFFSET_MAGHRIB] = clamped
                PrayerType.ISHA -> prefs[Keys.OFFSET_ISHA] = clamped
                PrayerType.TAHAJJUD,
                PrayerType.NISF_UN_NAHAR,
                PrayerType.SUNSET,
                PrayerType.IFTAR,
                PrayerType.ISLAMIC_MIDNIGHT -> Unit
            }
        }
    }

    override suspend fun resetPrayerOffsets() {
        context.meeqatDataStore.edit { prefs ->
            prefs[Keys.OFFSET_FAJR] = 0
            prefs[Keys.OFFSET_SUNRISE] = 0
            prefs[Keys.OFFSET_ZUHR] = 0
            prefs[Keys.OFFSET_ASR] = 0
            prefs[Keys.OFFSET_MAGHRIB] = 0
            prefs[Keys.OFFSET_ISHA] = 0
        }
    }

    override suspend fun toggleReminder(prayerType: PrayerType) {
        context.meeqatDataStore.edit { prefs ->
            val key = Keys.reminderKey(prayerType)
            val current = prefs[key] ?: prayerType.defaultReminderEnabled
            prefs[key] = !current
        }
    }

    override suspend fun setReminderEnabled(prayerType: PrayerType, enabled: Boolean) {
        context.meeqatDataStore.edit { prefs ->
            prefs[Keys.reminderKey(prayerType)] = enabled
        }
    }

    override suspend fun togglePreReminder(prayerType: PrayerType) {
        context.meeqatDataStore.edit { prefs ->
            val key = Keys.preReminderKey(prayerType)
            val current = prefs[key] ?: false
            prefs[key] = !current
        }
    }

    override suspend fun setPreReminderEnabled(prayerType: PrayerType, enabled: Boolean) {
        context.meeqatDataStore.edit { prefs ->
            prefs[Keys.preReminderKey(prayerType)] = enabled
        }
    }

    override suspend fun setPreReminderMinutes(minutes: Int) {
        context.meeqatDataStore.edit { it[Keys.PRE_REMINDER_MINUTES] = minutes.coerceIn(5, 30) }
    }

    override suspend fun setIshaEndsAtMidnight(enabled: Boolean) {
        context.meeqatDataStore.edit { it[Keys.ISHA_ENDS_AT_MIDNIGHT] = enabled }
    }

    override suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.meeqatDataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    override suspend fun setAlertSound(option: AlertSoundOption, customUri: String?) {
        context.meeqatDataStore.edit { prefs ->
            prefs[Keys.ALERT_SOUND] = option.id
            if (customUri != null) {
                prefs[Keys.CUSTOM_SOUND_URI] = customUri
            }
        }
    }

    override suspend fun setHapticsEnabled(enabled: Boolean) {
        context.meeqatDataStore.edit { prefs ->
            prefs[Keys.HAPTICS_ENABLED] = enabled
            if (enabled && VibrationStrength.fromId(prefs[Keys.VIBRATION_STRENGTH]) == VibrationStrength.OFF) {
                prefs[Keys.VIBRATION_STRENGTH] = VibrationStrength.MEDIUM.id
            }
        }
    }

    override suspend fun setVibrationStrength(strength: VibrationStrength) {
        context.meeqatDataStore.edit { prefs ->
            prefs[Keys.VIBRATION_STRENGTH] = strength.id
            prefs[Keys.HAPTICS_ENABLED] = strength != VibrationStrength.OFF
        }
    }

    override suspend fun setVolumeButtonCounting(enabled: Boolean) {
        context.meeqatDataStore.edit { it[Keys.VOLUME_COUNTING] = enabled }
    }

    override suspend fun setTasbihBeadStyle(style: TasbihBeadStyle) {
        context.meeqatDataStore.edit { it[Keys.TASBIH_BEAD_STYLE] = style.id }
    }

    override suspend fun setTasbihVibrationEnabled(enabled: Boolean) {
        context.meeqatDataStore.edit { it[Keys.TASBIH_VIBRATION] = enabled }
    }

    override suspend fun setMasjidRange(range: MasjidRange) {
        context.meeqatDataStore.edit { it[Keys.MASJID_RANGE] = range.id }
    }

    override suspend fun setShowExtraTimings(enabled: Boolean) {
        context.meeqatDataStore.edit { it[Keys.SHOW_EXTRA_TIMINGS] = enabled }
    }

    override suspend fun setHideStatusBar(enabled: Boolean) {
        context.meeqatDataStore.edit { it[Keys.HIDE_STATUS_BAR] = enabled }
    }

    override suspend fun setAutoHideTabBar(enabled: Boolean) {
        context.meeqatDataStore.edit { it[Keys.AUTO_HIDE_TAB_BAR] = enabled }
    }

    override suspend fun markPrayerCompleted(date: LocalDate, prayerType: PrayerType) {
        if (!prayerType.isDailyObligatory) return
        val dateIso = date.toString()
        val sequence = PrayerType.obligatoryOrder

        context.meeqatDataStore.edit { prefs ->
            val savedDate = prefs[Keys.COMPLETED_DATE_ISO]
            val currentSet = if (savedDate == dateIso) {
                (prefs[Keys.COMPLETED_PRAYERS_SET] ?: emptySet())
                    .mapNotNull { PrayerType.fromId(it) }
                    .toMutableSet()
            } else {
                mutableSetOf()
            }

            val updatedSet = currentSet.toMutableSet()
            if (prayerType in updatedSet) {
                updatedSet.remove(prayerType)
            } else {
                updatedSet.add(prayerType)
            }

            prefs[Keys.COMPLETED_DATE_ISO] = dateIso
            prefs[Keys.COMPLETED_PRAYERS_SET] = updatedSet.map { it.id }.toSet()

            if (updatedSet.size == sequence.size) {
                val prevFullIso = prefs[Keys.LAST_FULL_DAY_ISO]
                if (prevFullIso != dateIso) {
                    val prevStreak = prefs[Keys.PRAYER_STREAK_DAYS] ?: 0
                    val yesterdayIso = date.minusDays(1).toString()
                    prefs[Keys.PRAYER_STREAK_DAYS] = if (prevFullIso == yesterdayIso) {
                        prevStreak + 1
                    } else {
                        1
                    }
                    prefs[Keys.LAST_FULL_DAY_ISO] = dateIso
                }
                val history = (prefs[Keys.COMPLETED_DAY_HISTORY] ?: emptySet()).toMutableSet()
                history.add(dateIso)
                val cutoff = date.minusDays(14)
                val trimmed = history.filter {
                    runCatching { !LocalDate.parse(it).isBefore(cutoff) }.getOrDefault(false)
                }.toSet()
                prefs[Keys.COMPLETED_DAY_HISTORY] = trimmed
            } else if (prefs[Keys.LAST_FULL_DAY_ISO] == dateIso) {
                // User unmarked one of today's 5 prayers after completing all 5 today: roll back today's +1 streak increment.
                val currentStreak = prefs[Keys.PRAYER_STREAK_DAYS] ?: 0
                val rolledBack = (currentStreak - 1).coerceAtLeast(0)
                prefs[Keys.PRAYER_STREAK_DAYS] = rolledBack
                if (rolledBack > 0) {
                    prefs[Keys.LAST_FULL_DAY_ISO] = date.minusDays(1).toString()
                } else {
                    prefs.remove(Keys.LAST_FULL_DAY_ISO)
                }
                val history = (prefs[Keys.COMPLETED_DAY_HISTORY] ?: emptySet()).toMutableSet()
                history.remove(dateIso)
                prefs[Keys.COMPLETED_DAY_HISTORY] = history
            }
        }
    }

    override suspend fun keepEarlierDefaultBells() {
        context.meeqatDataStore.edit { prefs ->
            if (prefs[Keys.BELL_DEFAULTS_KEPT] == true) return@edit
            prefs[Keys.BELL_DEFAULTS_KEPT] = true
            // A fresh install (not yet through onboarding) takes the new default: all off.
            if (prefs[Keys.ONBOARDING_DONE] != true) return@edit
            PrayerType.obligatoryOrder.forEach { type ->
                val key = Keys.reminderKey(type)
                if (prefs[key] == null) prefs[key] = true
            }
        }
    }

    override suspend fun syncDayStateIfNeeded(today: LocalDate) {
        val todayIso = today.toString()
        context.meeqatDataStore.edit { prefs ->
            val savedDate = prefs[Keys.COMPLETED_DATE_ISO]
            if (savedDate != null && savedDate != todayIso) {
                prefs[Keys.COMPLETED_DATE_ISO] = todayIso
                prefs[Keys.COMPLETED_PRAYERS_SET] = emptySet()
            }
            val storedStreak = prefs[Keys.PRAYER_STREAK_DAYS] ?: 0
            val effective = PrayerStreakPolicy.effectiveStreak(
                storedStreak = storedStreak,
                lastCompletedFullDayIso = prefs[Keys.LAST_FULL_DAY_ISO],
                today = today
            )
            if (storedStreak != effective) {
                prefs[Keys.PRAYER_STREAK_DAYS] = effective
            }
        }
    }

    override suspend fun saveCachedOnlineHijri(cached: CachedOnlineHijri) {
        context.meeqatDataStore.edit { prefs ->
            prefs[Keys.CACHED_HIJRI_GREG] = cached.gregorianDateIso
            prefs[Keys.CACHED_HIJRI_DAY] = cached.day
            prefs[Keys.CACHED_HIJRI_MONTH] = cached.month
            prefs[Keys.CACHED_HIJRI_YEAR] = cached.year
            prefs[Keys.CACHED_HIJRI_FETCHED_AT] = cached.fetchedAtMillis
        }
    }

    override suspend fun clearCachedOnlineHijri() {
        context.meeqatDataStore.edit { prefs ->
            prefs.remove(Keys.CACHED_HIJRI_GREG)
            prefs.remove(Keys.CACHED_HIJRI_DAY)
            prefs.remove(Keys.CACHED_HIJRI_MONTH)
            prefs.remove(Keys.CACHED_HIJRI_YEAR)
            prefs.remove(Keys.CACHED_HIJRI_FETCHED_AT)
        }
    }
}
