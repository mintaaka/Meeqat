package com.ken.meeqat.ui.i18n

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import com.ken.meeqat.domain.model.AlertSoundOption
import com.ken.meeqat.domain.model.AppFontOption
import com.ken.meeqat.domain.model.AppLanguageOption
import com.ken.meeqat.domain.model.AppThemeOption
import com.ken.meeqat.domain.model.CalculationMethodOption
import com.ken.meeqat.domain.model.KashmirDistrict
import com.ken.meeqat.domain.model.PrayerType
import com.ken.meeqat.domain.model.ProhibitedTimeType
import com.ken.meeqat.domain.model.TasbihBeadStyle
import com.ken.meeqat.domain.model.VibrationStrength

/**
 * Every piece of UI text, in English ([MeeqatStrings.English]) and Urdu ([MeeqatStrings.Urdu]).
 *
 * Each language is an object that overrides every string. This was once a data class taking
 * every string as a constructor parameter, but Android allows at most 255 parameters per
 * method; past that, ART refuses to load the class and the app crashes on launch. As
 * properties there is no such limit, so new strings can be added freely.
 */
@Immutable
abstract class MeeqatStrings {
    abstract val language: AppLanguageOption
    abstract val appTitle: String
    abstract val openMenuDesc: String
    abstract val tabPrayerTimings: String
    abstract val tabIslamicCalendar: String
    abstract val tabQibla: String
    abstract val tabDhikr: String
    abstract val menuTitle: String
    abstract val closeMenuDesc: String
    abstract val backLabel: String
    abstract val drawerHome: String
    abstract val drawerPrayerCalendar: String
    abstract val drawerPrivacyPolicy: String
    abstract val drawerDistrict: String
    abstract val drawerCalculationMethod: String
    abstract val drawerCustomize: String
    abstract val drawerLanguage: String
    abstract val drawer24HourToggle: String
    abstract val drawerRefreshHijri: String
    abstract val drawerHijriLastUpdatedPrefix: String
    abstract val drawerHijriNeverUpdated: String
    abstract val drawerSettings: String
    abstract val drawerFooter: String
    abstract val fontsLabel: String
    abstract val hijriRefreshUpdatedFormat: String
    abstract val hijriRefreshRejectedFormat: String
    abstract val hijriRefreshOfflineFallback: String
    abstract val hijriRefreshFailedFallback: String
    abstract val moonVisibleFormat: String
    abstract val moonNotVisibleTonight: String
    abstract val moonPeakLabel: String
    abstract val previousMonthLabel: String
    abstract val nextMonthLabel: String
    abstract val sunPathLabel: String
    abstract val sunriseLabel: String
    abstract val sunsetLabel: String
    abstract val dayProgressNight: String
    abstract val nextPrayerLabel: String
    abstract val tomorrowSuffix: String
    abstract val timeUntilIftar: String
    abstract val timeUntilSahurEnds: String
    abstract val ramadanBadge: String
    abstract val dailyMeeqatTitle: String
    abstract val tapBellHint: String
    abstract val nowBadge: String
    abstract val nextBadge: String
    abstract val streakLabelFormat: String
    abstract val todayPrayedFormat: String
    abstract val markPrayedLabel: String
    abstract val prayedDoneLabel: String
    abstract val longPressMarkHint: String
    abstract val endsAtPrefix: String
    abstract val endsInPrefix: String
    abstract val bracketPrayersTitle: String
    abstract val bracketSaumTitle: String
    abstract val bracketProhibitedTitle: String
    abstract val sahurEndLabel: String
    abstract val mashallahTitle: String
    abstract val mashallahStreakFormat: String
    abstract val mashallahDismissLabel: String
    abstract val moonSheetTitle: String
    abstract val moonPhaseLabel: String
    abstract val moonAgeLabel: String
    abstract val moonAgeDaysFormat: String
    abstract val moonIlluminationLabel: String
    abstract val moonriseLabel: String
    abstract val moonsetLabel: String
    abstract val moonBestTimeLabel: String
    abstract val moonDirectionLabel: String
    abstract val moonHeightLabel: String
    abstract val moonSightingCommitteeNote: String
    abstract val sunSheetTitle: String
    abstract val solarNoonLabel: String
    abstract val dayLengthLabel: String
    abstract val dragSunHint: String
    abstract val sunElevationLabel: String
    abstract val sunAzimuthLabel: String
    abstract val prayerCalendarTitle: String
    abstract val prayerCalendarSubtitle: String
    abstract val privacyPolicyTitle: String
    abstract val privacyPolicySubtitle: String
    abstract val privacySummaryBody: String
    abstract val vibrationStrengthTitle: String
    abstract val vibrationStrengthDesc: String
    abstract val ishaEndsAtMidnightTitle: String
    abstract val ishaEndsAtMidnightDesc: String
    abstract val dhikrTitle: String
    abstract val dhikrSubtitle: String
    abstract val dhikrTabCounter: String
    abstract val dhikrTabDuas: String
    abstract val duasSearchHint: String
    abstract val duasCopyLabel: String
    abstract val duasCopiedMessage: String
    abstract val duasShareLabel: String
    abstract val duasSourcePrefix: String
    abstract val duasScholarVerifyBadge: String
    abstract val preReminderShortFormat: String
    abstract val preReminderLeadFormat: String
    abstract val extraTimingsToggle: String
    abstract val eventTodayFormat: String
    abstract val eventOneDayFormat: String
    abstract val eventDaysToFormat: String
    abstract val allowLabel: String
    abstract val allowNotifTitle: String
    abstract val allowNotifDesc: String
    abstract val allowExactTitle: String
    abstract val allowExactDesc: String
    abstract val islamicCalendarTitle: String
    abstract val tapCardForHistoryHint: String
    abstract val eventHistoryHeading: String
    abstract val eventImportanceHeading: String
    abstract val moonSightingTitle: String
    abstract val moonSightingDesc: String
    abstract val todayLabel: String
    abstract val oneDayLeft: String
    abstract val daysLeftFormat: String
    abstract val dayOffsetZero: String
    abstract val dayOffsetNegOne: String
    abstract val dayOffsetPosOne: String
    abstract val qiblaTitle: String
    abstract val useGps: String
    abstract val gpsActive: String
    abstract val locating: String
    abstract val noMagnetometerTitle: String
    abstract val noMagnetometerDesc: String
    abstract val calibrateTitle: String
    abstract val calibrateDesc: String
    abstract val alignedQibla: String
    abstract val rotateToAlign: String
    abstract val turnRightFormat: String
    abstract val turnLeftFormat: String
    abstract val calculatedBearingOnly: String
    abstract val qiblaTapToStart: String
    abstract val qiblaBearingLabel: String
    abstract val headingLabel: String
    abstract val distanceLabel: String
    abstract val coordinatesLabel: String
    abstract val grantGps: String
    abstract val tasbihTitle: String
    abstract val tasbihSubtitle: String
    abstract val cycleTotalLabel: String
    abstract val lifetimeTotalLabel: String
    abstract val resetCycle: String
    abstract val resetCycleConfirm: String
    abstract val createTasbih: String
    abstract val editTasbih: String
    abstract val deleteTasbih: String
    abstract val tasbihNameLabel: String
    abstract val phasesHeader: String
    abstract val addPhase: String
    abstract val arabicTextLabel: String
    abstract val transliterationLabel: String
    abstract val targetCountLabel: String
    abstract val saveLabel: String
    abstract val cancelLabel: String
    abstract val cycleCompletedMessage: String
    abstract val volumeButtonsToggle: String
    abstract val beadStyleLabel: String
    abstract val onboardingWelcomeTitle: String
    abstract val onboardingSubtitle: String
    abstract val onboardingPrivacyNote: String
    abstract val onboardingStepMethod: String
    abstract val onboardingStepLocation: String
    abstract val onboardingContinue: String
    abstract val customizeTitle: String
    abstract val customizeSubtitle: String
    abstract val livePreviewLabel: String
    abstract val themeColorsLabel: String
    abstract val interfaceScaleLabel: String
    abstract val boldTextLabel: String
    abstract val boldTextDesc: String
    abstract val fontFamilyLabel: String
    abstract val urduNastaliqNote: String
    abstract val languageTitle: String
    abstract val languageSubtitle: String
    abstract val districtSheetTitle: String
    abstract val districtSheetSubtitle: String
    abstract val autoGpsOption: String
    abstract val autoGpsDesc: String
    abstract val methodSheetTitle: String
    abstract val methodSheetSubtitle: String
    abstract val settingsTitle: String
    abstract val settingsSubtitle: String
    abstract val displayCalendarSection: String
    abstract val format24HourTitle: String
    abstract val format24HourDesc: String
    abstract val hapticsTitle: String
    abstract val hapticsDesc: String
    abstract val preReminderSectionTitle: String
    abstract val preReminderLeadLabel: String
    abstract val extraTimingsSettingTitle: String
    abstract val extraTimingsSettingDesc: String
    abstract val hideStatusBarTitle: String
    abstract val hideStatusBarDesc: String
    abstract val autoHideTabBarTitle: String
    abstract val autoHideTabBarDesc: String
    abstract val englishMeaningLabel: String
    abstract val urduMeaningLabel: String
    abstract val partLabelFormat: String
    abstract val streakModalTitle: String
    abstract val streakModalCurrentDaysFormat: String
    abstract val streakModalTodayCountFormat: String
    abstract val streakModalMotivationZero: String
    abstract val streakModalMotivationActive: String
    abstract val streakModalDismiss: String
    abstract val menuSectionScreens: String
    abstract val menuSectionLocationMethod: String
    abstract val menuSectionDateTime: String
    abstract val menuSectionLanguageAppearance: String
    abstract val notificationsSoundSection: String
    abstract val testAlert: String
    abstract val prayerRemindersTitle: String
    abstract val prayerRemindersDesc: String
    abstract val alertSoundLabel: String
    abstract val offsetsSection: String
    abstract val resetOffsets: String
    abstract val resetOffsetsConfirm: String
    abstract val offsetsDesc: String
    abstract val timetableLoadedFormat: String
    abstract val timetableEmptyFormat: String
    abstract val reliabilitySection: String
    abstract val notifPermTitle: String
    abstract val exactAlarmTitle: String
    abstract val batteryUnrestrictedTitle: String
    abstract val grantedText: String
    abstract val allowedText: String
    abstract val unrestrictedText: String
    abstract val actionRecommended: String
    abstract val grantAction: String
    abstract val enableAction: String
    abstract val disableBatteryRestrictions: String
    abstract val batteryTip: String
    abstract val bannerPrayerTime: String
    abstract val turnOff: String
    // Saum tab
    abstract val tabSaum: String
    /** The Saum tab's name while the Iftar countdown runs (the fasting day). */
    abstract val tabIftar: String
    /** The Saum tab's name while the Sahur countdown runs (the night). */
    abstract val tabSahur: String
    abstract val saumTitle: String
    abstract val saumSubtitle: String
    abstract val fastProgressLabel: String
    abstract val fastLengthLabel: String
    abstract val hoursMinutesFormat: String
    abstract val tapForDetailsLabel: String
    abstract val tomorrowLabel: String
    abstract val sunLabel: String
    abstract val moonLabel: String
    abstract val streakDaysFormat: String
    // Menu
    abstract val menuSectionFeatures: String
    abstract val menuSectionSettingsMore: String
    abstract val menuIslamicCalendarDesc: String
    abstract val menuDuasDesc: String
    abstract val menuPrayerCalendarDesc: String
    abstract val menuSettingsDesc: String
    abstract val menuCustomizeDesc: String
    abstract val menuPrivacyDesc: String
    abstract val duasTitle: String
    abstract val duasSubtitle: String
    // Location picker
    abstract val locationPickerTitle: String
    abstract val locationSearchHint: String
    abstract val searchLocationLabel: String
    abstract val changeLocationDesc: String
    abstract val useCurrentLocationLabel: String
    abstract val districtsSectionLabel: String
    abstract val searchResultsLabel: String
    abstract val searchingOnlineLabel: String
    abstract val noPlacesFound: String
    abstract val onlineSearchNote: String
    abstract val onlineSearchUnavailable: String
    abstract val clearSearchDesc: String
    abstract val selectedLabel: String
    // Next prayer card
    abstract val countdownCaption: String
    // Masjid nearby
    abstract val masjidNearbyTitle: String
    // Sadqa-e-Fitr calculator
    abstract val sadqaFitrTitle: String
    abstract val sadqaFitrSubtitle: String
    abstract val menuSadqaFitrDesc: String
    abstract val sadqaPerPerson: String
    abstract val sadqaTotal: String
    /** people, kg per person, total kg */
    abstract val sadqaQuantityFormat: String
    abstract val sadqaPeople: String
    abstract val sadqaPeopleHint: String
    abstract val sadqaAddPerson: String
    abstract val sadqaRemovePerson: String
    abstract val sadqaStapleTitle: String
    abstract val sadqaQuantityHint: String
    abstract val sadqaQuantityPerPerson: String
    abstract val sadqaKg: String
    abstract val sadqaWheat: String
    abstract val sadqaBarley: String
    abstract val sadqaDates: String
    abstract val sadqaRaisins: String
    abstract val sadqaRice: String
    abstract val sadqaPriceTitle: String
    abstract val sadqaPriceHint: String
    abstract val sadqaPricePerKg: String
    abstract val sadqaExchangeRate: String
    abstract val sadqaNote: String
    abstract val sadqaFixedAmount: String
    abstract val sadqaFixedAmountHint: String
    abstract val sadqaAmountPerPerson: String
    abstract val sadqaTypicalPrice: String
    abstract val sadqaCurrencyHint: String
    abstract val zakatTitle: String
    abstract val zakatSubtitle: String
    abstract val menuZakatDesc: String
    abstract val zakatDue: String
    abstract val zakatNetWealth: String
    abstract val zakatNisab: String
    abstract val zakatAboveNisab: String
    abstract val zakatBelowNisab: String
    abstract val zakatNeedSilverPrice: String
    abstract val zakatNeedGoldPrice: String
    abstract val zakatPricesTitle: String
    abstract val zakatPricesHint: String
    abstract val zakatGoldPerGram: String
    abstract val zakatSilverPerGram: String
    abstract val zakatNisabTitle: String
    abstract val zakatNisabHint: String
    abstract val zakatSilver: String
    abstract val zakatGold: String
    abstract val zakatOwnTitle: String
    abstract val zakatOwnHint: String
    abstract val zakatCash: String
    abstract val zakatGoldGrams: String
    abstract val zakatSilverGrams: String
    abstract val zakatGrams: String
    abstract val zakatBusiness: String
    abstract val zakatReceivable: String
    abstract val zakatInvestments: String
    abstract val zakatOweTitle: String
    abstract val zakatOweHint: String
    abstract val zakatDebts: String
    abstract val zakatNote: String
    abstract val masjidNearbySubtitle: String
    abstract val menuMasjidNearbyDesc: String
    abstract val masjidFindingLabel: String
    abstract val masjidNearCurrentLocation: String
    abstract val masjidNearPlaceFormat: String
    abstract val masjidUseMyLocation: String
    abstract val masjidRefreshDesc: String
    abstract val masjidDirectionsDesc: String
    abstract val masjidOpenInMapsDesc: String
    abstract val masjidSearchInMaps: String
    abstract val masjidRetry: String
    abstract val masjidNearestBadge: String
    abstract val masjidUnnamed: String
    abstract val masjidOfflineTitle: String
    abstract val masjidOfflineDesc: String
    abstract val masjidFailedTitle: String
    abstract val masjidFailedDesc: String
    abstract val masjidNoneFoundTitle: String
    abstract val masjidNoneFoundDesc: String
    abstract val masjidFootnote: String
    abstract val masjidSourceFormat: String
    abstract val masjidSourceOverpass: String
    abstract val masjidSourcePhoton: String
    abstract val masjidDistanceMetersFormat: String
    abstract val masjidDistanceKmFormat: String
    // Tasbih
    abstract val fullScreenDesc: String
    abstract val exitFullScreenDesc: String
    abstract val tasbihRingDescriptionFormat: String
    abstract val masjidRangeTitle: String
    abstract val masjidRangeButtonFormat: String
    abstract val masjidRangeNearestFormat: String
    abstract val masjidRangeNearestDesc: String
    abstract val masjidRangeWithinFormat: String
    abstract val masjidRangeMetersFormat: String
    abstract val masjidRangeKmFormat: String
    abstract val masjidNoneInRangeFormat: String
    abstract val tasbihChooseTitle: String
    abstract val tasbihNewLabel: String
    abstract val tasbihColourTitle: String
    abstract val tasbihVibrationTitle: String
    abstract val tasbihVibrationToggle: String
    abstract val tasbihVibrationDesc: String
    abstract val volumeButtonsDesc: String
    // Widgets
    abstract val widgetNextFormat: String
    abstract val widgetTapToCount: String
    abstract val widgetStreakDaysFormat: String
    abstract val widgetStreakTitle: String
    abstract val widgetTodayFormat: String
    abstract val widgetOpenAppHint: String

    fun themeMood(theme: AppThemeOption): String =
        when (language) {
            AppLanguageOption.ENGLISH -> theme.englishMood
            AppLanguageOption.URDU -> theme.urduMood
        }

    /** "13h 42m" style duration for fasting lengths and similar spans. */
    fun formatHoursMinutes(totalMinutes: Long): String {
        val safe = totalMinutes.coerceAtLeast(0L)
        return String.format(java.util.Locale.US, hoursMinutesFormat, safe / 60L, safe % 60L)
    }

    fun prayerName(type: PrayerType, overrideEn: String? = null, overrideUr: String? = null): String =
        when (language) {
            AppLanguageOption.ENGLISH -> overrideEn ?: type.englishName
            AppLanguageOption.URDU -> overrideUr ?: type.urduName
        }

    fun districtName(district: KashmirDistrict): String =
        when (language) {
            AppLanguageOption.ENGLISH -> district.englishName
            AppLanguageOption.URDU -> district.urduName
        }

    fun methodTitle(method: CalculationMethodOption): String =
        when (language) {
            AppLanguageOption.ENGLISH -> method.englishTitle
            AppLanguageOption.URDU -> method.urduTitle
        }

    fun methodSubtitle(method: CalculationMethodOption): String =
        when (language) {
            AppLanguageOption.ENGLISH -> method.englishSubtitle
            AppLanguageOption.URDU -> method.urduSubtitle
        }

    fun themeName(theme: AppThemeOption): String =
        when (language) {
            AppLanguageOption.ENGLISH -> theme.englishName
            AppLanguageOption.URDU -> theme.urduName
        }

    fun fontLabel(font: AppFontOption): String =
        when (language) {
            AppLanguageOption.ENGLISH -> font.englishLabel
            AppLanguageOption.URDU -> font.urduLabel
        }

    fun alertSoundLabel(option: AlertSoundOption): String =
        when (language) {
            AppLanguageOption.ENGLISH -> option.englishLabel
            AppLanguageOption.URDU -> option.urduLabel
        }

    fun beadStyleLabel(style: TasbihBeadStyle): String =
        when (language) {
            AppLanguageOption.ENGLISH -> style.englishLabel
            AppLanguageOption.URDU -> style.urduLabel
        }

    fun vibrationStrengthLabel(strength: VibrationStrength): String =
        when (language) {
            AppLanguageOption.ENGLISH -> strength.englishLabel
            AppLanguageOption.URDU -> strength.urduLabel
        }

    fun prohibitedTitle(type: ProhibitedTimeType): String = when (type) {
        ProhibitedTimeType.AFTER_SUNRISE -> if (language == AppLanguageOption.URDU) "طلوعِ آفتاب کے بعد" else "After Sunrise (Ishraq)"
        ProhibitedTimeType.ZAWAL -> if (language == AppLanguageOption.URDU) "زوال (نصف النہار)" else "Zawal (Mid-day)"
        ProhibitedTimeType.BEFORE_SUNSET -> if (language == AppLanguageOption.URDU) "غروبِ آفتاب سے قبل" else "Before Sunset"
    }

    fun prohibitedDesc(type: ProhibitedTimeType): String = when (type) {
        ProhibitedTimeType.AFTER_SUNRISE -> if (language == AppLanguageOption.URDU) "مکروہ وقتِ طلوع" else "Sunrise makruh window"
        ProhibitedTimeType.ZAWAL -> if (language == AppLanguageOption.URDU) "سورج سر کے عین اوپر" else "Zenith makruh window"
        ProhibitedTimeType.BEFORE_SUNSET -> if (language == AppLanguageOption.URDU) "مکروہ وقتِ غروب" else "Sunset makruh window"
    }

    companion object {
        fun forLanguage(language: AppLanguageOption): MeeqatStrings =
            when (language) {
                AppLanguageOption.ENGLISH -> English
                AppLanguageOption.URDU -> Urdu
            }

        // Getters, not stored fields: loading this class never has to load a language object.
        val English: MeeqatStrings get() = EnglishStrings
        val Urdu: MeeqatStrings get() = UrduStrings
    }
}

private object EnglishStrings : MeeqatStrings() {
    override val language: AppLanguageOption = AppLanguageOption.ENGLISH
    override val appTitle: String = "Meeqat"
    override val openMenuDesc: String = "Open navigation menu"
    override val tabPrayerTimings: String = "Timings"
    override val tabIslamicCalendar: String = "Calendar"
    override val tabQibla: String = "Qibla"
    override val tabDhikr: String = "Dhikr"
    override val menuTitle: String = "Menu"
    override val closeMenuDesc: String = "Close menu"
    override val backLabel: String = "Back"
    override val drawerHome: String = "Home"
    override val drawerPrayerCalendar: String = "Prayer Calendar"
    override val drawerPrivacyPolicy: String = "Privacy Policy"
    override val drawerDistrict: String = "District"
    override val drawerCalculationMethod: String = "Calculation Method"
    override val drawerCustomize: String = "Customize"
    override val drawerLanguage: String = "Language"
    override val drawer24HourToggle: String = "24-hour time"
    override val drawerRefreshHijri: String = "Refresh Hijri date"
    override val drawerHijriLastUpdatedPrefix: String = "Updated %s"
    override val drawerHijriNeverUpdated: String = "Not synced online yet"
    override val drawerSettings: String = "Settings"
    override val drawerFooter: String = "Private & local-first • No ads, no analytics, no account"
    override val fontsLabel: String = "Fonts"
    override val hijriRefreshUpdatedFormat: String = "Hijri date updated: %s"
    override val hijriRefreshRejectedFormat: String = "Online date (%s) was >2 days from local calendar; using local calculation."
    override val hijriRefreshOfflineFallback: String = "Offline: using local Umm al-Qura calculation."
    override val hijriRefreshFailedFallback: String = "Could not read online Hijri date; using local calculation."
    override val moonVisibleFormat: String = "%s – %s"
    override val moonNotVisibleTonight: String = "Not visible tonight"
    override val moonPeakLabel: String = "Peak"
    override val previousMonthLabel: String = "Previous month"
    override val nextMonthLabel: String = "Next month"
    override val sunPathLabel: String = "Daylight Arc"
    override val sunriseLabel: String = "Sunrise"
    override val sunsetLabel: String = "Sunset"
    override val dayProgressNight: String = "Night • Waiting for dawn"
    override val nextPrayerLabel: String = "NEXT PRAYER"
    override val tomorrowSuffix: String = "TOMORROW"
    override val timeUntilIftar: String = "Time until Iftar"
    override val timeUntilSahurEnds: String = "Time until Sahur ends"
    override val ramadanBadge: String = "Ramadan"
    override val dailyMeeqatTitle: String = "Daily Meeqat"
    override val tapBellHint: String = "Tap bell for alerts"
    override val nowBadge: String = "Now"
    override val nextBadge: String = "Up Next"
    override val streakLabelFormat: String = "Streak %dd"
    override val todayPrayedFormat: String = "%d/5 prayed"
    override val markPrayedLabel: String = "Prayed"
    override val prayedDoneLabel: String = "Prayed"
    override val longPressMarkHint: String = "Tap checkbox on a prayer row to mark prayed"
    override val endsAtPrefix: String = "Ends"
    override val endsInPrefix: String = "Ends in"
    override val bracketPrayersTitle: String = "Prayers"
    override val bracketSaumTitle: String = "Saum"
    override val bracketProhibitedTitle: String = "Prohibited Times"
    override val sahurEndLabel: String = "Sahur end"
    override val mashallahTitle: String = "Mashallah!"
    override val mashallahStreakFormat: String = "All 5 daily prayers completed! Current streak: %d days"
    override val mashallahDismissLabel: String = "Alhamdulillah"
    override val moonSheetTitle: String = "Tonight's Moon"
    override val moonPhaseLabel: String = "Moon Phase"
    override val moonAgeLabel: String = "Lunar Age"
    override val moonAgeDaysFormat: String = "%.1f days"
    override val moonIlluminationLabel: String = "Illumination"
    override val moonriseLabel: String = "Moonrise"
    override val moonsetLabel: String = "Moonset"
    override val moonBestTimeLabel: String = "Best Time to Look"
    override val moonDirectionLabel: String = "Azimuth"
    override val moonHeightLabel: String = "Altitude"
    override val moonSightingCommitteeNote: String = "Note: Official start of Islamic months (Hilal) is decided by local moon sighting committees, not astronomical calculations alone."
    override val sunSheetTitle: String = "Solar Arc & Day"
    override val solarNoonLabel: String = "Solar Noon"
    override val dayLengthLabel: String = "Day Length"
    override val dragSunHint: String = "Drag sun along the arc to explore time & solar angle"
    override val sunElevationLabel: String = "Elevation"
    override val sunAzimuthLabel: String = "Azimuth"
    override val prayerCalendarTitle: String = "Prayer Calendar"
    override val prayerCalendarSubtitle: String = "Monthly schedule for active location & method"
    override val privacyPolicyTitle: String = "Privacy Policy"
    override val privacyPolicySubtitle: String = "100% local-first & private by design"
    override val privacySummaryBody: String = "Meeqat contains no ads, no third-party analytics, no tracking SDKs, and requires no account. Your prayer settings, streaks, and Dhikr counts stay strictly on your device in local DataStore.\n\nLocation permission (GPS) is optional and used exclusively on-device to calculate Qibla direction and local prayer timings (or when explicitly querying the AlAdhan prayer API if you select an online calculation). You can also switch to any of the 10 Kashmir Valley districts manually without granting location permission.\n\nThe app uses the network only for optional features: syncing today's Hijri date and fetching AlAdhan API timings (both fall back silently when offline); location search, which sends the name you type to your phone's location service; and Masjid Nearby, which sends your location to OpenStreetMap search services (Overpass, or komoot's Photon and Nominatim as backup) only when you open it, to find the closest masjids."
    override val vibrationStrengthTitle: String = "Vibration strength"
    override val vibrationStrengthDesc: String = "Uses device amplitude control where supported (default 22ms)"
    override val ishaEndsAtMidnightTitle: String = "Isha ends at Islamic midnight"
    override val ishaEndsAtMidnightDesc: String = "When off, Isha prayer window extends until Fajr"
    override val dhikrTitle: String = "Dhikr"
    override val dhikrSubtitle: String = "Tap or swipe the beads · each = +1"
    override val dhikrTabCounter: String = "Counter"
    override val dhikrTabDuas: String = "Duas"
    override val duasSearchHint: String = "Search authentic duas..."
    override val duasCopyLabel: String = "Copy"
    override val duasCopiedMessage: String = "Dua copied to clipboard"
    override val duasShareLabel: String = "Share"
    override val duasSourcePrefix: String = "Reference"
    override val duasScholarVerifyBadge: String = "Verify Urdu / grading with scholar"
    override val preReminderShortFormat: String = "-%dm"
    override val preReminderLeadFormat: String = "%d min before prayer"
    override val extraTimingsToggle: String = "Extra timings"
    override val eventTodayFormat: String = "Today: %s"
    override val eventOneDayFormat: String = "1 day to %s"
    override val eventDaysToFormat: String = "%d days to %s"
    override val allowLabel: String = "Allow"
    override val allowNotifTitle: String = "Allow notifications for prayer alerts"
    override val allowNotifDesc: String = "Required on Android 13+ so prayer bells ring on time."
    override val allowExactTitle: String = "Allow exact alarms for timely reminders"
    override val allowExactDesc: String = "Grants exact wake-up scheduling for Adhan & prayer alerts."
    override val islamicCalendarTitle: String = "Islamic Calendar"
    override val tapCardForHistoryHint: String = "Tap any date for history & significance"
    override val eventHistoryHeading: String = "History"
    override val eventImportanceHeading: String = "Importance & Practices"
    override val moonSightingTitle: String = "Moon Sighting Adjustment"
    override val moonSightingDesc: String = "Applies to both online and local Hijri dates."
    override val todayLabel: String = "Today"
    override val oneDayLeft: String = "1 day left"
    override val daysLeftFormat: String = "%d days left"
    override val dayOffsetZero: String = "0 days"
    override val dayOffsetNegOne: String = "-1 day"
    override val dayOffsetPosOne: String = "+1 day"
    override val qiblaTitle: String = "Qibla"
    override val useGps: String = "Use GPS"
    override val gpsActive: String = "GPS"
    override val locating: String = "Locating"
    override val noMagnetometerTitle: String = "No Magnetometer Detected"
    override val noMagnetometerDesc: String = "Use the calculated Qibla bearing (%s) with an external reference."
    override val calibrateTitle: String = "Calibrate Your Compass"
    override val calibrateDesc: String = "Move your phone slowly in a figure-8 (∞) motion away from metal."
    override val alignedQibla: String = "Aligned with Qibla (±3°)"
    override val rotateToAlign: String = "Rotate device to align Kaaba needle"
    override val turnRightFormat: String = "Turn right %d°"
    override val turnLeftFormat: String = "Turn left %d°"
    override val calculatedBearingOnly: String = "Calculated Qibla Bearing"
    override val qiblaTapToStart: String = "Tap the compass to start"
    override val qiblaBearingLabel: String = "Qibla Bearing"
    override val headingLabel: String = "Heading"
    override val distanceLabel: String = "Distance"
    override val coordinatesLabel: String = "Coordinates"
    override val grantGps: String = "Grant GPS"
    override val tasbihTitle: String = "Tasbih"
    override val tasbihSubtitle: String = "One swipe = +1 count"
    override val cycleTotalLabel: String = "Cycle"
    override val lifetimeTotalLabel: String = "Total"
    override val resetCycle: String = "Reset"
    override val resetCycleConfirm: String = "Reset the count for this cycle?"
    override val createTasbih: String = "New"
    override val editTasbih: String = "Edit Tasbih"
    override val deleteTasbih: String = "Delete"
    override val tasbihNameLabel: String = "Tasbih Name"
    override val phasesHeader: String = "Phases"
    override val addPhase: String = "Add Phase"
    override val arabicTextLabel: String = "Arabic Text"
    override val transliterationLabel: String = "Transliteration"
    override val targetCountLabel: String = "Target count"
    override val saveLabel: String = "Save"
    override val cancelLabel: String = "Cancel"
    override val cycleCompletedMessage: String = "MashaAllah! Cycle Completed"
    override val volumeButtonsToggle: String = "Volume keys"
    override val beadStyleLabel: String = "Bead style"
    override val onboardingWelcomeTitle: String = "Assalamu Alaikum • Meeqat"
    override val onboardingSubtitle: String = "Kashmir prayer timings, moon visibility, Qibla, and Tasbih crafted in light frost."
    override val onboardingPrivacyNote: String = "Offline-ready • Local storage only • No ads, analytics, or account."
    override val onboardingStepMethod: String = "1. Calculation Method"
    override val onboardingStepLocation: String = "2. Location or Kashmir District"
    override val onboardingContinue: String = "Continue to Meeqat"
    override val customizeTitle: String = "Customize"
    override val customizeSubtitle: String = "Themes, scale, bold & typography"
    override val livePreviewLabel: String = "Live Preview"
    override val themeColorsLabel: String = "Theme Colors"
    override val interfaceScaleLabel: String = "Interface Scale"
    override val boldTextLabel: String = "Bold Text"
    override val boldTextDesc: String = "Increase font weight across all screens"
    override val fontFamilyLabel: String = "App Font"
    override val urduNastaliqNote: String = "Urdu uses Noto Nastaliq Urdu in bold readable sizes unless overridden above."
    override val languageTitle: String = "Language"
    override val languageSubtitle: String = "Choose English or Urdu (full RTL)"
    override val districtSheetTitle: String = "Select District"
    override val districtSheetSubtitle: String = "Kashmir Valley (astronomically shifted from Srinagar)"
    override val autoGpsOption: String = "Auto (GPS)"
    override val autoGpsDesc: String = "Uses device GPS with fallback to selected district"
    override val methodSheetTitle: String = "Calculation Method"
    override val methodSheetSubtitle: String = "Local timetable source of truth • AlAdhan online • Adhan offline fallback"
    override val settingsTitle: String = "Settings"
    override val settingsSubtitle: String = "Haptics, alerts, offsets & timetable"
    override val displayCalendarSection: String = "Clock, Haptics & Timings"
    override val format24HourTitle: String = "24-hour time format"
    override val format24HourDesc: String = "Switch between 12-hour AM/PM and 24-hour clock"
    override val hapticsTitle: String = "Haptics"
    override val hapticsDesc: String = "Vibration feedback for tabs, tasbih beads, and Qibla alignment"
    override val preReminderSectionTitle: String = "Pre-prayer alert lead time"
    override val preReminderLeadLabel: String = "%d min before"
    override val extraTimingsSettingTitle: String = "Show extra timings"
    override val extraTimingsSettingDesc: String = "Show Sunrise, Islamic Midnight, and Last Third of Night in list"
    override val hideStatusBarTitle: String = "Hide status bar"
    override val hideStatusBarDesc: String = "Use immersive top bar and show a subtle clock beside the date on Home"
    override val autoHideTabBarTitle: String = "Auto-hide tab bar"
    override val autoHideTabBarDesc: String = "Hide bottom tabs after 5 seconds idle; tap the screen to show again"
    override val englishMeaningLabel: String = "English meaning (optional)"
    override val urduMeaningLabel: String = "Urdu translation (optional)"
    override val partLabelFormat: String = "Part %d"
    override val streakModalTitle: String = "Your Prayer Streak"
    override val streakModalCurrentDaysFormat: String = "%d Days"
    override val streakModalTodayCountFormat: String = "Today: %d / 5 prayers completed"
    override val streakModalMotivationZero: String = "Start your daily prayer streak today. Guarding all five obligatory prayers brings light to the day, peace to the heart, and closeness to Allah."
    override val streakModalMotivationActive: String = "MashaAllah! Guarding your five daily prayers anchors your day in remembrance of Allah and brings lasting barakah. Keep praying on time and protect your streak!"
    override val streakModalDismiss: String = "Close"
    override val menuSectionScreens: String = "Screens & Tools"
    override val menuSectionLocationMethod: String = "Location & Calculation Method"
    override val menuSectionDateTime: String = "Date & Time Format"
    override val menuSectionLanguageAppearance: String = "Language & Font"
    override val notificationsSoundSection: String = "Notifications & Alarm Sound"
    override val testAlert: String = "Test Alert"
    override val prayerRemindersTitle: String = "Prayer reminders"
    override val prayerRemindersDesc: String = "Master switch for scheduled prayer & pre-prayer alarms"
    override val alertSoundLabel: String = "Alert Sound"
    override val offsetsSection: String = "Per-Prayer Offsets (±min)"
    override val resetOffsets: String = "Reset"
    override val resetOffsetsConfirm: String = "Reset all prayer time offsets to 0?"
    override val offsetsDesc: String = "Fine-tune times to match any printed local timetable."
    override val timetableLoadedFormat: String = "%d entries loaded from %s"
    override val timetableEmptyFormat: String = "Using AlAdhan online / local astronomical fallback."
    override val reliabilitySection: String = "Alarm & Battery Reliability"
    override val notifPermTitle: String = "Notifications Permission"
    override val exactAlarmTitle: String = "Exact Alarm Scheduling"
    override val batteryUnrestrictedTitle: String = "Unrestricted Battery Usage"
    override val grantedText: String = "Granted"
    override val allowedText: String = "Allowed"
    override val unrestrictedText: String = "Unrestricted"
    override val actionRecommended: String = "Action recommended"
    override val grantAction: String = "Grant"
    override val enableAction: String = "Enable"
    override val disableBatteryRestrictions: String = "Disable Restrictions"
    override val batteryTip: String = "Recommended so prayer alarms fire reliably while the device sleeps."
    override val bannerPrayerTime: String = "Prayer Time"
    override val turnOff: String = "Turn off"
    override val tabSaum: String = "Saum"
    override val tabIftar: String = "Iftar"
    override val tabSahur: String = "Sahur"
    override val saumTitle: String = "Saum"
    override val saumSubtitle: String = "Sahur, Iftar, sun & moon"
    override val fastProgressLabel: String = "Fast progress"
    override val fastLengthLabel: String = "Fast length"
    override val hoursMinutesFormat: String = "%dh %02dm"
    override val tapForDetailsLabel: String = "Tap for details"
    override val tomorrowLabel: String = "Tomorrow"
    override val sunLabel: String = "Sun"
    override val moonLabel: String = "Moon"
    override val streakDaysFormat: String = "%d-day streak"
    override val menuSectionFeatures: String = "Features"
    override val menuSectionSettingsMore: String = "Settings & more"
    override val menuIslamicCalendarDesc: String = "Hijri dates, events & moon sighting"
    override val menuDuasDesc: String = "Daily masnoon duas with meaning"
    override val menuPrayerCalendarDesc: String = "Full month timetable"
    override val menuSettingsDesc: String = "Alerts, alarms & time offsets"
    override val menuCustomizeDesc: String = "Themes, fonts & text size"
    override val menuPrivacyDesc: String = "Your data stays on your phone"
    override val duasTitle: String = "Duas"
    override val duasSubtitle: String = "Duas for daily life"
    override val locationPickerTitle: String = "Choose location"
    override val locationSearchHint: String = "Search a city, town or village"
    override val searchLocationLabel: String = "Search location"
    override val changeLocationDesc: String = "Change location"
    override val useCurrentLocationLabel: String = "Use my location (GPS)"
    override val districtsSectionLabel: String = "Kashmir districts"
    override val searchResultsLabel: String = "Results"
    override val searchingOnlineLabel: String = "Searching online…"
    override val noPlacesFound: String = "No places found. Try another spelling."
    override val onlineSearchNote: String = "Places beyond Kashmir are found online by your phone's location service. Their times show in that place's local time."
    override val onlineSearchUnavailable: String = "Online search isn't available on this phone, so only Kashmir places can be found."
    override val clearSearchDesc: String = "Clear search"
    override val selectedLabel: String = "Selected"
    override val countdownCaption: String = "time left"
    override val masjidNearbyTitle: String = "Masjid Nearby"
    override val sadqaFitrTitle: String = "Sadqa-e-Fitr"
    override val sadqaFitrSubtitle: String = "Fitrah for you and your family"
    override val menuSadqaFitrDesc: String = "Calculator in rupees and dollars"
    override val sadqaPerPerson: String = "Per person"
    override val sadqaTotal: String = "Total"
    override val sadqaQuantityFormat: String = "%1${'$'}d × %2${'$'}s kg = %3${'$'}s kg"
    override val sadqaPeople: String = "People"
    override val sadqaPeopleHint: String = "Yourself and everyone you pay it for"
    override val sadqaAddPerson: String = "Add a person"
    override val sadqaRemovePerson: String = "Remove a person"
    override val sadqaStapleTitle: String = "Pay the value of"
    override val sadqaQuantityHint: String = "Half a sa' of wheat (about 1.75 kg), or a full sa' (about 3.5 kg) of barley, rice, dates or raisins"
    override val sadqaQuantityPerPerson: String = "Per person"
    override val sadqaKg: String = "kg"
    override val sadqaWheat: String = "Wheat"
    override val sadqaBarley: String = "Barley"
    override val sadqaDates: String = "Dates"
    override val sadqaRaisins: String = "Raisins"
    override val sadqaRice: String = "Rice"
    override val sadqaPriceTitle: String = "Price"
    override val sadqaPriceHint: String = "A typical price is filled in. Type today's price where you live and it is remembered on this phone."
    override val sadqaPricePerKg: String = "Price per kg"
    override val sadqaExchangeRate: String = "Exchange rate"
    override val sadqaNote: String = "Sadqa-e-Fitr is due before the Eid prayer from everyone who has the means, for themselves and those they support. Amounts are rounded up. Measures differ between scholars, so follow the rate announced where you live."
    override val sadqaFixedAmount: String = "Fixed amount"
    override val sadqaFixedAmountHint: String = "Type the amount per person announced where you live. It is remembered on this phone."
    override val sadqaAmountPerPerson: String = "Amount per person"
    override val sadqaTypicalPrice: String = "Use the typical price"
    override val sadqaCurrencyHint: String = "Type the amount in this currency: the result shows both"
    override val zakatTitle: String = "Zakat"
    override val zakatSubtitle: String = "2.5% of savings held for a lunar year"
    override val menuZakatDesc: String = "Calculator with your own gold and silver prices"
    override val zakatDue: String = "Zakat due"
    override val zakatNetWealth: String = "Net wealth"
    override val zakatNisab: String = "Nisab"
    override val zakatAboveNisab: String = "Above the nisab: zakat is due"
    override val zakatBelowNisab: String = "Below the nisab: no zakat is due"
    override val zakatNeedSilverPrice: String = "Type today's silver price to work out the nisab"
    override val zakatNeedGoldPrice: String = "Type today's gold price"
    override val zakatPricesTitle: String = "Today's prices"
    override val zakatPricesHint: String = "Type the prices where you live, for the purity you own. They are remembered on this phone."
    override val zakatGoldPerGram: String = "Gold, per gram"
    override val zakatSilverPerGram: String = "Silver, per gram"
    override val zakatNisabTitle: String = "Nisab measured by"
    override val zakatNisabHint: String = "The least wealth on which zakat is due. Silver gives the lower nisab, which many Hanafi scholars follow."
    override val zakatSilver: String = "Silver"
    override val zakatGold: String = "Gold"
    override val zakatOwnTitle: String = "What you own"
    override val zakatOwnHint: String = "Count what you have held for a full lunar year. These amounts are not saved."
    override val zakatCash: String = "Cash and bank"
    override val zakatGoldGrams: String = "Gold you own"
    override val zakatSilverGrams: String = "Silver you own"
    override val zakatGrams: String = "g"
    override val zakatBusiness: String = "Goods for sale"
    override val zakatReceivable: String = "Money owed to you"
    override val zakatInvestments: String = "Shares and other savings"
    override val zakatOweTitle: String = "What you owe"
    override val zakatOweHint: String = "Debts and bills due now are taken off"
    override val zakatDebts: String = "Debts due now"
    override val zakatNote: String = "Zakat is one fortieth (2.5%) of zakatable wealth held for a full lunar year above the nisab. Your home, car, clothes and household things are not counted. Amounts are rounded up. Ask a scholar about your own case."
    override val masjidNearbySubtitle: String = "Masjids around you, by distance"
    override val menuMasjidNearbyDesc: String = "Closest masjids with distance"
    override val masjidFindingLabel: String = "Finding masjids near you…"
    override val masjidNearCurrentLocation: String = "Near your current location"
    override val masjidNearPlaceFormat: String = "Near %s"
    override val masjidUseMyLocation: String = "Use my location"
    override val masjidRefreshDesc: String = "Refresh"
    override val masjidDirectionsDesc: String = "Walking directions"
    override val masjidOpenInMapsDesc: String = "Open in Google Maps"
    override val masjidSearchInMaps: String = "Search masjids in Google Maps"
    override val masjidRetry: String = "Try again"
    override val masjidNearestBadge: String = "Nearest"
    override val masjidUnnamed: String = "Masjid"
    override val masjidOfflineTitle: String = "No connection"
    override val masjidOfflineDesc: String = "Connect to the internet and try again."
    override val masjidFailedTitle: String = "Couldn't load masjids"
    override val masjidFailedDesc: String = "All the open map services are busy or didn't answer. Try again in a moment, or search in Google Maps."
    override val masjidNoneFoundTitle: String = "No masjids found"
    override val masjidNoneFoundDesc: String = "OpenStreetMap shows no masjid within 50 km of this location."
    override val masjidFootnote: String = "Masjid data © OpenStreetMap contributors, found through the Overpass API, with komoot's Photon and Nominatim as backup. Some masjids may not be on the map yet, and distances are straight-line estimates, so the walking route may be longer. Your location is sent to these services only to find masjids. Tapping one opens it in Google Maps."
    override val masjidSourceFormat: String = "Source: %s"
    override val masjidSourceOverpass: String = "OpenStreetMap (Overpass)"
    override val masjidSourcePhoton: String = "OpenStreetMap via Photon (backup)"
    override val masjidDistanceMetersFormat: String = "≈ %d m"
    override val masjidDistanceKmFormat: String = "≈ %s km"
    override val fullScreenDesc: String = "Full screen"
    override val exitFullScreenDesc: String = "Exit full screen"
    override val tasbihRingDescriptionFormat: String = "Tasbih beads, count %s"
    override val masjidRangeTitle: String = "Show masjids"
    override val masjidRangeButtonFormat: String = "Search range: %s"
    override val masjidRangeNearestFormat: String = "Nearest %d"
    override val masjidRangeNearestDesc: String = "However far they are"
    override val masjidRangeWithinFormat: String = "Within %s"
    override val masjidRangeMetersFormat: String = "%d m"
    override val masjidRangeKmFormat: String = "%d km"
    override val masjidNoneInRangeFormat: String = "OpenStreetMap shows no masjid within %s of this location. Try a wider range."
    override val tasbihChooseTitle: String = "Choose tasbih"
    override val tasbihNewLabel: String = "New tasbih"
    override val tasbihColourTitle: String = "Bead colour"
    override val tasbihVibrationTitle: String = "Vibration & volume keys"
    override val tasbihVibrationToggle: String = "Vibration"
    override val tasbihVibrationDesc: String = "A tap with each bead, longer on the last"
    override val volumeButtonsDesc: String = "Count with the volume keys"
    override val widgetNextFormat: String = "Next · %s"
    override val widgetTapToCount: String = "Tap +1"
    override val widgetStreakDaysFormat: String = "%d days"
    override val widgetStreakTitle: String = "Prayer streak"
    override val widgetTodayFormat: String = "Today %d/5"
    override val widgetOpenAppHint: String = "Open Meeqat to load"
}

private object UrduStrings : MeeqatStrings() {
    override val language: AppLanguageOption = AppLanguageOption.URDU
    override val appTitle: String = "Meeqat"
    override val openMenuDesc: String = "مینیو کھولیں"
    override val tabPrayerTimings: String = "اوقات"
    override val tabIslamicCalendar: String = "کیلنڈر"
    override val tabQibla: String = "قبلہ"
    override val tabDhikr: String = "ذکر"
    override val menuTitle: String = "مینیو"
    override val closeMenuDesc: String = "بند کریں"
    override val backLabel: String = "واپس"
    override val drawerHome: String = "ہوم"
    override val drawerPrayerCalendar: String = "ماہانہ اوقات"
    override val drawerPrivacyPolicy: String = "رازداری کی پالیسی"
    override val drawerDistrict: String = "ضلع"
    override val drawerCalculationMethod: String = "طریقۂ حساب"
    override val drawerCustomize: String = "تخصیص"
    override val drawerLanguage: String = "زبان"
    override val drawer24HourToggle: String = "24 گھنٹے کی گھڑی"
    override val drawerRefreshHijri: String = "ہجری تاریخ تازہ کریں"
    override val drawerHijriLastUpdatedPrefix: String = "تازہ کاری: %s"
    override val drawerHijriNeverUpdated: String = "ابھی آن لائن تازہ نہیں ہوئی"
    override val drawerSettings: String = "ترتیبات"
    override val drawerFooter: String = "مکمل رازداری • کوئی اشتہار یا اکاؤنٹ نہیں"
    override val fontsLabel: String = "فونٹس"
    override val hijriRefreshUpdatedFormat: String = "ہجری تاریخ تازہ ہوگئی: %s"
    override val hijriRefreshRejectedFormat: String = "آن لائن تاریخ (%s) مقامی حساب سے 2 دن سے زیادہ مختلف تھی؛ مقامی تاریخ برقرار رکھی گئی۔"
    override val hijriRefreshOfflineFallback: String = "انٹرنیٹ دستیاب نہیں: مقامی ام القریٰ حساب استعمال ہو رہا ہے۔"
    override val hijriRefreshFailedFallback: String = "آن لائن ہجری تاریخ حاصل نہ ہوسکی؛ مقامی حساب استعمال ہو رہا ہے۔"
    override val moonVisibleFormat: String = "%s – %s"
    override val moonNotVisibleTonight: String = "آج رات نظر نہیں آئے گا"
    override val moonPeakLabel: String = "سب سے بلند"
    override val previousMonthLabel: String = "پچھلا مہینہ"
    override val nextMonthLabel: String = "اگلا مہینہ"
    override val sunPathLabel: String = "سورج کا سفر"
    override val sunriseLabel: String = "طلوع"
    override val sunsetLabel: String = "غروب"
    override val dayProgressNight: String = "رات • فجر کا انتظار"
    override val nextPrayerLabel: String = "اگلی نماز"
    override val tomorrowSuffix: String = "کل"
    override val timeUntilIftar: String = "افطار میں باقی وقت"
    override val timeUntilSahurEnds: String = "اختتامِ سحر میں باقی وقت"
    override val ramadanBadge: String = "رمضان"
    override val dailyMeeqatTitle: String = "آج کے اوقاتِ نماز"
    override val tapBellHint: String = "یاددہانی کے لیے گھنٹی دبائیں"
    override val nowBadge: String = "جاری"
    override val nextBadge: String = "اگلی"
    override val streakLabelFormat: String = "مسلسل %d دن"
    override val todayPrayedFormat: String = "%d/5 ادا"
    override val markPrayedLabel: String = "ادا کی"
    override val prayedDoneLabel: String = "ادا"
    override val longPressMarkHint: String = "نماز ادا ہونے پر قطار میں موجود چیک باکس پر نشان لگائیں"
    override val endsAtPrefix: String = "اختتام"
    override val endsInPrefix: String = "باقی"
    override val bracketPrayersTitle: String = "نمازیں"
    override val bracketSaumTitle: String = "صوم (روزہ)"
    override val bracketProhibitedTitle: String = "ممنوعہ اوقاتِ نماز"
    override val sahurEndLabel: String = "اختتامِ سحر"
    override val mashallahTitle: String = "ما شاء اللہ!"
    override val mashallahStreakFormat: String = "آج کی پانچوں نمازیں مکمل ہوئیں! مسلسل سلسلہ: %d دن"
    override val mashallahDismissLabel: String = "الحمد للہ"
    override val moonSheetTitle: String = "آج کا چاند"
    override val moonPhaseLabel: String = "چاند کی منزل"
    override val moonAgeLabel: String = "چاند کی عمر"
    override val moonAgeDaysFormat: String = "%.1f دن"
    override val moonIlluminationLabel: String = "روشنی"
    override val moonriseLabel: String = "طلوعِ قمر"
    override val moonsetLabel: String = "غروبِ قمر"
    override val moonBestTimeLabel: String = "دیکھنے کا بہترین وقت"
    override val moonDirectionLabel: String = "سمت"
    override val moonHeightLabel: String = "بلندی (افق سے)"
    override val moonSightingCommitteeNote: String = "نوٹ: اسلامی مہینے کے آغاز کا باضابطہ فیصلہ مقامی رویتِ ہلال کمیٹیاں کرتی ہیں، محض فلکیاتی حساب پر انحصار نہیں کیا جاتا۔"
    override val sunSheetTitle: String = "سورج کا سفر اور دن"
    override val solarNoonLabel: String = "نصف النہار (زوالِ شمس)"
    override val dayLengthLabel: String = "دن کی لمبائی"
    override val dragSunHint: String = "وقت اور سورج کی پوزیشن دیکھنے کے لیے سورج کو قوس پر گھسیٹیں"
    override val sunElevationLabel: String = "بلندی"
    override val sunAzimuthLabel: String = "سمت"
    override val prayerCalendarTitle: String = "ماہانہ اوقاتِ نماز"
    override val prayerCalendarSubtitle: String = "منتخب مقام اور طریقۂ حساب کے مطابق پورے مہینے کا نقشہ"
    override val privacyPolicyTitle: String = "رازداری کی پالیسی"
    override val privacyPolicySubtitle: String = "مکمل مقامی تحفظ • کوئی اشتہار یا ٹریکنگ نہیں"
    override val privacySummaryBody: String = "میقات ایپ میں کوئی اشتہار، اینالیٹکس یا ٹریکنگ شامل نہیں، اور کسی اکاؤنٹ کی ضرورت نہیں ہے۔ آپ کی تمام ترتیبات، نماز کا ریکارڈ اور ذکر صرف آپ کے فون میں محفوظ رہتا ہے۔\n\nمقام (GPS) کی اجازت اختیاری ہے اور صرف آپ کے فون پر سمتِ قبلہ اور مقامی اوقاتِ نماز معلوم کرنے کے لیے استعمال ہوتی ہے۔ آپ جی پی ایس کے بغیر بھی کشمیر کے دسوں اضلاع میں سے کسی کو منتخب کر سکتے ہیں۔\n\nانٹرنیٹ صرف اختیاری سہولیات کے لیے استعمال ہوتا ہے: آج کی ہجری تاریخ اور الاذان کے اوقات؛ مقام کی تلاش، جس میں آپ کا لکھا ہوا نام فون کی لوکیشن سروس کو جاتا ہے؛ اور قریبی مساجد، جس میں آپ کا مقام صرف اسی اسکرین کو کھولنے پر اوپن اسٹریٹ میپ کی تلاش سروسز (اوورپاس، یا متبادل کے طور پر komoot کی فوٹون اور نومیناٹم) کو بھیجا جاتا ہے۔"
    override val vibrationStrengthTitle: String = "کمپن کی شدت"
    override val vibrationStrengthDesc: String = "سپورٹڈ فونز پر ایمپلی ٹیوڈ کنٹرول کے ساتھ (ڈیفالٹ 22ms)"
    override val ishaEndsAtMidnightTitle: String = "عشاء کا وقت نصف شب تک"
    override val ishaEndsAtMidnightDesc: String = "بند ہونے پر عشاء کا وقت فجر تک جاری رہتا ہے"
    override val dhikrTitle: String = "ذکر"
    override val dhikrSubtitle: String = "دانوں پر ٹیپ یا سوائپ · ہر بار +1"
    override val dhikrTabCounter: String = "تسبیح کاؤنٹر"
    override val dhikrTabDuas: String = "مسنون دعائیں"
    override val duasSearchHint: String = "دعا تلاش کریں..."
    override val duasCopyLabel: String = "کاپی"
    override val duasCopiedMessage: String = "دعا کلپ بورڈ پر کاپی ہوگئی"
    override val duasShareLabel: String = "شیئر"
    override val duasSourcePrefix: String = "حوالہ"
    override val duasScholarVerifyBadge: String = "عالمِ دین سے تصدیق کریں"
    override val preReminderShortFormat: String = "-%dم"
    override val preReminderLeadFormat: String = "نماز سے %d منٹ قبل"
    override val extraTimingsToggle: String = "اضافی اوقات"
    override val eventTodayFormat: String = "آج: %s"
    override val eventOneDayFormat: String = "%s میں 1 دن باقی"
    override val eventDaysToFormat: String = "%2\$s میں %1\$d دن باقی"
    override val allowLabel: String = "اجازت دیں"
    override val allowNotifTitle: String = "نماز کی اطلاع کے لیے اجازت درکار ہے"
    override val allowNotifDesc: String = "اینڈرائیڈ 13+ پر وقت پر اذان اور یاددہانی کے لیے ضروری ہے۔"
    override val allowExactTitle: String = "عین وقت پر الارم کی اجازت دیں"
    override val allowExactDesc: String = "نماز کے صحیح وقت پر الارم بجانے کے لیے ضروری ہے۔"
    override val islamicCalendarTitle: String = "اسلامی کیلنڈر"
    override val tapCardForHistoryHint: String = "تاریخ اور اہمیت جاننے کے لیے کسی بھی دن پر ٹیپ کریں"
    override val eventHistoryHeading: String = "تاریخی پس منظر"
    override val eventImportanceHeading: String = "اہمیت اور فضیلت"
    override val moonSightingTitle: String = "رویتِ ہلال کی مطابقت"
    override val moonSightingDesc: String = "آن لائن اور مقامی دونوں ہجری تواریخ پر لاگو ہوتا ہے۔"
    override val todayLabel: String = "آج"
    override val oneDayLeft: String = "1 دن باقی"
    override val daysLeftFormat: String = "%d دن باقی"
    override val dayOffsetZero: String = "0 دن"
    override val dayOffsetNegOne: String = "-1 دن"
    override val dayOffsetPosOne: String = "+1 دن"
    override val qiblaTitle: String = "قبلہ نما"
    override val useGps: String = "جی پی ایس"
    override val gpsActive: String = "جی پی ایس"
    override val locating: String = "تلاش جاری"
    override val noMagnetometerTitle: String = "مقناطیسی سینسر موجود نہیں"
    override val noMagnetometerDesc: String = "حساب شدہ سمتِ قبلہ (%s) کو دستی قطب نما کے ساتھ استعمال کریں۔"
    override val calibrateTitle: String = "کمپس کیلیبریٹ کریں"
    override val calibrateDesc: String = "فون کو دھات سے دور رکھ کر آہستہ سے 8 (∞) کی شکل میں گھمائیں۔"
    override val alignedQibla: String = "سمتِ قبلہ درست ہے (±3°)"
    override val rotateToAlign: String = "کعبہ کی سوئی سیدھی کرنے کے لیے فون گھمائیں"
    override val turnRightFormat: String = "دائیں %d° گھمائیں"
    override val turnLeftFormat: String = "بائیں %d° گھمائیں"
    override val calculatedBearingOnly: String = "حساب شدہ سمتِ قبلہ"
    override val qiblaTapToStart: String = "شروع کرنے کے لیے کمپاس کو چھوئیں"
    override val qiblaBearingLabel: String = "سمتِ قبلہ"
    override val headingLabel: String = "رخ"
    override val distanceLabel: String = "فاصلہ"
    override val coordinatesLabel: String = "مقام کے نقاط"
    override val grantGps: String = "جی پی ایس اجازت"
    override val tasbihTitle: String = "تسبیح"
    override val tasbihSubtitle: String = "ایک سوائپ = +1 شمار"
    override val cycleTotalLabel: String = "چکر"
    override val lifetimeTotalLabel: String = "کل شمار"
    override val resetCycle: String = "ری سیٹ"
    override val resetCycleConfirm: String = "کیا اس دور کا شمار ری سیٹ کریں؟"
    override val createTasbih: String = "نئی"
    override val editTasbih: String = "ترمیم"
    override val deleteTasbih: String = "حذف کریں"
    override val tasbihNameLabel: String = "تسبیح کا نام"
    override val phasesHeader: String = "مراحل"
    override val addPhase: String = "مرحلہ شامل کریں"
    override val arabicTextLabel: String = "عربی عبارت"
    override val transliterationLabel: String = "تلفظ / نام"
    override val targetCountLabel: String = "ہدف تعداد"
    override val saveLabel: String = "محفوظ کریں"
    override val cancelLabel: String = "منسوخ"
    override val cycleCompletedMessage: String = "ما شاء اللہ! تسبیح مکمل ہوئی"
    override val volumeButtonsToggle: String = "والیوم بٹن"
    override val beadStyleLabel: String = "دانوں کا انداز"
    override val onboardingWelcomeTitle: String = "السلام علیکم • میقات"
    override val onboardingSubtitle: String = "کشمیر کے اوقاتِ نماز، رویتِ ہلال، قبلہ نما اور تسبیح۔"
    override val onboardingPrivacyNote: String = "آف لائن دستیاب • مقامی ڈیٹا • کوئی اشتہار یا اکاؤنٹ نہیں۔"
    override val onboardingStepMethod: String = "1. طریقۂ حساب منتخب کریں"
    override val onboardingStepLocation: String = "2. مقام یا کشمیر کا ضلع"
    override val onboardingContinue: String = "جاری رکھیں"
    override val customizeTitle: String = "تخصیص"
    override val customizeSubtitle: String = "تھیم، پیمانہ، جلی تحریر اور خطاطی"
    override val livePreviewLabel: String = "براہِ راست منظر"
    override val themeColorsLabel: String = "تھیم کے رنگ"
    override val interfaceScaleLabel: String = "انٹرفیس پیمانہ"
    override val boldTextLabel: String = "جلی تحریر (Bold)"
    override val boldTextDesc: String = "پوری ایپ میں حروف کو گہرا اور واضح بنائیں"
    override val fontFamilyLabel: String = "فونٹ"
    override val urduNastaliqNote: String = "اردو میں خودکار طور پر واضح اور جلی نوٹو نستعلیق اردو استعمال ہوتا ہے۔"
    override val languageTitle: String = "زبان"
    override val languageSubtitle: String = "انگریزی یا اردو (دائیں سے بائیں) منتخب کریں"
    override val districtSheetTitle: String = "ضلع منتخب کریں"
    override val districtSheetSubtitle: String = "وادیِ کشمیر (سرینگر کے اوقات میں فلکیاتی فرق شامل ہوگا)"
    override val autoGpsOption: String = "خودکار (جی پی ایس)"
    override val autoGpsDesc: String = "جی پی ایس دستیاب نہ ہونے پر منتخب ضلع استعمال ہوگا"
    override val methodSheetTitle: String = "طریقۂ حساب"
    override val methodSheetSubtitle: String = "مقامی نقشہ • آن لائن الاذان • آف لائن فلکیاتی حساب"
    override val settingsTitle: String = "ترتیبات"
    override val settingsSubtitle: String = "ہپٹکس، یاددہانی اور اوقات کا فرق"
    override val displayCalendarSection: String = "گھڑی، ہپٹکس اور اضافی اوقات"
    override val format24HourTitle: String = "24 گھنٹے کی گھڑی"
    override val format24HourDesc: String = "12 گھنٹے یا 24 گھنٹے کے نظام میں تبدیلی"
    override val hapticsTitle: String = "ہپٹکس (کمپن)"
    override val hapticsDesc: String = "ٹیب بار، تسبیح اور قبلہ کی تصدیق پر کمپن"
    override val preReminderSectionTitle: String = "نماز سے قبل یاددہانی"
    override val preReminderLeadLabel: String = "%d منٹ قبل"
    override val extraTimingsSettingTitle: String = "اضافی اوقات دکھائیں"
    override val extraTimingsSettingDesc: String = "طلوعِ آفتاب، نصف شب اور تہجد کا آخری تہائی حصہ فہرست میں دکھائیں"
    override val hideStatusBarTitle: String = "اسٹیٹس بار چھپائیں"
    override val hideStatusBarDesc: String = "اوپر کا سسٹم بار چھپائیں اور ہوم اسکرین پر تاریخ کے ساتھ مختصر گھڑی دکھائیں"
    override val autoHideTabBarTitle: String = "ٹیب بار خودکار چھپائیں"
    override val autoHideTabBarDesc: String = "5 سیکنڈ غیر فعال رہنے پر نیچے کا ٹیب بار چھپ جائے گا؛ واپس لانے کے لیے اسکرین پر ٹیپ کریں"
    override val englishMeaningLabel: String = "انگریزی معنی (اختیاری)"
    override val urduMeaningLabel: String = "اردو ترجمہ (اختیاری)"
    override val partLabelFormat: String = "حصہ %d"
    override val streakModalTitle: String = "نماز کا مسلسل سلسلہ"
    override val streakModalCurrentDaysFormat: String = "%d دن"
    override val streakModalTodayCountFormat: String = "آج کی مکمل نمازیں: %d / 5"
    override val streakModalMotivationZero: String = "آج کی پانچوں فرض نمازیں ادا کر کے اپنا سلسلہ شروع کریں۔ وقت پر نماز دل کا سکون، نور اور اللہ کے قرب کا بہترین ذریعہ ہے۔"
    override val streakModalMotivationActive: String = "ما شاء اللہ! پانچ وقت کی نماز کی پابندی زندگی میں برکت اور دل کے اطمینان کا باعث ہے۔ اسی استقامت سے نماز ادا کرتے رہیں اور اپنے سلسلے کو برقرار رکھیں!"
    override val streakModalDismiss: String = "بند کریں"
    override val menuSectionScreens: String = "اسکرینز اور سہولیات"
    override val menuSectionLocationMethod: String = "مقام اور طریقۂ حساب"
    override val menuSectionDateTime: String = "تاریخ اور وقت کا نظام"
    override val menuSectionLanguageAppearance: String = "زبان اور خطاطی"
    override val notificationsSoundSection: String = "اطلاعات اور الارم کی آواز"
    override val testAlert: String = "آزمائشی اطلاع"
    override val prayerRemindersTitle: String = "نماز کی یاددہانی"
    override val prayerRemindersDesc: String = "تمام مقررہ نمازوں کے الارم کا مرکزی سوئچ"
    override val alertSoundLabel: String = "اطلاع کی آواز"
    override val offsetsSection: String = "فی نماز منٹ کا فرق (±)"
    override val resetOffsets: String = "صفر کریں"
    override val resetOffsetsConfirm: String = "کیا تمام نمازوں کے وقت کی تبدیلیاں صفر کر دیں؟"
    override val offsetsDesc: String = "اپنے مقامی مطبوعہ نقشے سے بالکل مطابق کرنے کے لیے منٹ کم یا زیادہ کریں۔"
    override val timetableLoadedFormat: String = "%2\$s سے %1\$d اندراجات شامل ہیں"
    override val timetableEmptyFormat: String = "آن لائن الاذان / مقامی فلکیاتی حساب استعمال ہو رہا ہے۔"
    override val reliabilitySection: String = "الارم اور بیٹری کی پابندی"
    override val notifPermTitle: String = "اطلاعات کی اجازت"
    override val exactAlarmTitle: String = "درست وقت پر الارم"
    override val batteryUnrestrictedTitle: String = "بیٹری کی پابندی سے استثنیٰ"
    override val grantedText: String = "منظور شدہ"
    override val allowedText: String = "اجازت حاصل"
    override val unrestrictedText: String = "بلا پابندی"
    override val actionRecommended: String = "تجویز کردہ اقدام"
    override val grantAction: String = "اجازت دیں"
    override val enableAction: String = "فعال کریں"
    override val disableBatteryRestrictions: String = "پابندی ہٹائیں"
    override val batteryTip: String = "تاکہ فون سلیپ موڈ میں ہونے کے باوجود نماز کا الارم وقت پر بجے۔"
    override val bannerPrayerTime: String = "نماز کا وقت"
    override val turnOff: String = "بند کریں"
    override val tabSaum: String = "صوم"
    override val tabIftar: String = "افطار"
    override val tabSahur: String = "سحری"
    override val saumTitle: String = "صوم (روزہ)"
    override val saumSubtitle: String = "سحری، افطار، سورج اور چاند"
    override val fastProgressLabel: String = "روزے کی پیش رفت"
    override val fastLengthLabel: String = "روزے کا دورانیہ"
    override val hoursMinutesFormat: String = "%d گھنٹے %02d منٹ"
    override val tapForDetailsLabel: String = "تفصیل کے لیے ٹیپ کریں"
    override val tomorrowLabel: String = "کل"
    override val sunLabel: String = "سورج"
    override val moonLabel: String = "چاند"
    override val streakDaysFormat: String = "%d دن کا تسلسل"
    override val menuSectionFeatures: String = "سہولیات"
    override val menuSectionSettingsMore: String = "ترتیبات اور مزید"
    override val menuIslamicCalendarDesc: String = "اسلامی تاریخیں، واقعات اور رویتِ ہلال"
    override val menuDuasDesc: String = "روزمرہ کی مسنون دعائیں مع ترجمہ"
    override val menuPrayerCalendarDesc: String = "پورے مہینے کا نقشۂ اوقات"
    override val menuSettingsDesc: String = "اطلاعات، الارم اور منٹ کا فرق"
    override val menuCustomizeDesc: String = "تھیم، فونٹ اور تحریر کا سائز"
    override val menuPrivacyDesc: String = "آپ کا ڈیٹا صرف آپ کے فون پر"
    override val duasTitle: String = "مسنون دعائیں"
    override val duasSubtitle: String = "روزمرہ زندگی کی دعائیں"
    override val locationPickerTitle: String = "مقام منتخب کریں"
    override val locationSearchHint: String = "شہر، قصبہ یا گاؤں تلاش کریں"
    override val searchLocationLabel: String = "مقام تلاش کریں"
    override val changeLocationDesc: String = "مقام تبدیل کریں"
    override val useCurrentLocationLabel: String = "میرا مقام (جی پی ایس)"
    override val districtsSectionLabel: String = "کشمیر کے اضلاع"
    override val searchResultsLabel: String = "نتائج"
    override val searchingOnlineLabel: String = "آن لائن تلاش جاری ہے…"
    override val noPlacesFound: String = "کوئی مقام نہیں ملا۔ دوسرا ہجّہ آزمائیں۔"
    override val onlineSearchNote: String = "کشمیر سے باہر کے مقامات فون کی لوکیشن سروس سے آن لائن ملتے ہیں۔ ان کے اوقات اسی مقام کے مقامی وقت میں دکھائے جاتے ہیں۔"
    override val onlineSearchUnavailable: String = "اس فون پر آن لائن تلاش دستیاب نہیں، اس لیے صرف کشمیر کے مقامات مل سکتے ہیں۔"
    override val clearSearchDesc: String = "تلاش صاف کریں"
    override val selectedLabel: String = "منتخب"
    override val countdownCaption: String = "باقی وقت"
    override val masjidNearbyTitle: String = "قریبی مساجد"
    override val sadqaFitrTitle: String = "صدقۂ فطر"
    override val sadqaFitrSubtitle: String = "اپنا اور اپنے گھر والوں کا فطرانہ"
    override val menuSadqaFitrDesc: String = "روپے اور ڈالر میں حساب"
    override val sadqaPerPerson: String = "فی کس"
    override val sadqaTotal: String = "کل"
    override val sadqaQuantityFormat: String = "%1${'$'}d × %2${'$'}s کلو = %3${'$'}s کلو"
    override val sadqaPeople: String = "افراد"
    override val sadqaPeopleHint: String = "آپ خود اور وہ سب جن کی طرف سے آپ ادا کرتے ہیں"
    override val sadqaAddPerson: String = "ایک فرد بڑھائیں"
    override val sadqaRemovePerson: String = "ایک فرد کم کریں"
    override val sadqaStapleTitle: String = "کس چیز کی قیمت سے"
    override val sadqaQuantityHint: String = "گندم کا نصف صاع (تقریباً 1.75 کلو)، یا جو، چاول، کھجور یا کشمش کا ایک صاع (تقریباً 3.5 کلو)"
    override val sadqaQuantityPerPerson: String = "فی کس"
    override val sadqaKg: String = "کلو"
    override val sadqaWheat: String = "گندم"
    override val sadqaBarley: String = "جو"
    override val sadqaDates: String = "کھجور"
    override val sadqaRaisins: String = "کشمش"
    override val sadqaRice: String = "چاول"
    override val sadqaPriceTitle: String = "قیمت"
    override val sadqaPriceHint: String = "ایک اندازاً قیمت درج ہے۔ اپنے علاقے کی آج کی قیمت لکھیں، یہ اسی فون پر محفوظ رہے گی۔"
    override val sadqaPricePerKg: String = "فی کلو قیمت"
    override val sadqaExchangeRate: String = "شرحِ مبادلہ"
    override val sadqaNote: String = "صدقۂ فطر عید کی نماز سے پہلے ہر صاحبِ استطاعت پر اپنی اور اپنے زیرِ کفالت افراد کی طرف سے واجب ہے۔ رقم اوپر کی طرف پوری کی گئی ہے۔ مقدار میں علماء کی رائے مختلف ہے، اس لیے اپنے علاقے میں اعلان کردہ شرح پر عمل کریں۔"
    override val sadqaFixedAmount: String = "مقررہ رقم"
    override val sadqaFixedAmountHint: String = "اپنے علاقے میں اعلان کردہ فی کس رقم لکھیں۔ یہ اسی فون پر محفوظ رہے گی۔"
    override val sadqaAmountPerPerson: String = "فی کس رقم"
    override val sadqaTypicalPrice: String = "اندازاً قیمت لگائیں"
    override val sadqaCurrencyHint: String = "رقم اس کرنسی میں لکھیں: نتیجہ دونوں میں دکھے گا"
    override val zakatTitle: String = "زکوٰۃ"
    override val zakatSubtitle: String = "سال بھر رکھی بچت کا ڈھائی فیصد"
    override val menuZakatDesc: String = "سونے چاندی کی اپنی قیمتوں سے حساب"
    override val zakatDue: String = "واجب زکوٰۃ"
    override val zakatNetWealth: String = "خالص مال"
    override val zakatNisab: String = "نصاب"
    override val zakatAboveNisab: String = "نصاب سے زیادہ: زکوٰۃ واجب ہے"
    override val zakatBelowNisab: String = "نصاب سے کم: زکوٰۃ واجب نہیں"
    override val zakatNeedSilverPrice: String = "نصاب جاننے کے لیے آج کی چاندی کی قیمت لکھیں"
    override val zakatNeedGoldPrice: String = "آج کی سونے کی قیمت لکھیں"
    override val zakatPricesTitle: String = "آج کی قیمتیں"
    override val zakatPricesHint: String = "اپنے علاقے کی قیمتیں، اپنے سونے کے قیراط کے مطابق لکھیں۔ یہ اسی فون پر محفوظ رہیں گی۔"
    override val zakatGoldPerGram: String = "سونا، فی گرام"
    override val zakatSilverPerGram: String = "چاندی، فی گرام"
    override val zakatNisabTitle: String = "نصاب کس سے"
    override val zakatNisabHint: String = "وہ کم سے کم مال جس پر زکوٰۃ واجب ہوتی ہے۔ چاندی سے نصاب کم بنتا ہے، اور بہت سے حنفی علماء اسی پر فتویٰ دیتے ہیں۔"
    override val zakatSilver: String = "چاندی"
    override val zakatGold: String = "سونا"
    override val zakatOwnTitle: String = "آپ کی ملکیت"
    override val zakatOwnHint: String = "وہ مال گنیں جو پورا قمری سال آپ کے پاس رہا۔ یہ رقمیں محفوظ نہیں کی جاتیں۔"
    override val zakatCash: String = "نقد اور بینک"
    override val zakatGoldGrams: String = "آپ کا سونا"
    override val zakatSilverGrams: String = "آپ کی چاندی"
    override val zakatGrams: String = "گرام"
    override val zakatBusiness: String = "تجارتی مال"
    override val zakatReceivable: String = "واپس ملنے والا قرض"
    override val zakatInvestments: String = "حصص اور دیگر بچت"
    override val zakatOweTitle: String = "آپ کے ذمے"
    override val zakatOweHint: String = "فوری واجب الادا قرض اور بل منہا ہوتے ہیں"
    override val zakatDebts: String = "واجب الادا قرض"
    override val zakatNote: String = "زکوٰۃ نصاب سے زیادہ اُس مال کا چالیسواں حصہ (ڈھائی فیصد) ہے جو پورا قمری سال پاس رہا ہو۔ رہائشی مکان، گاڑی، کپڑے اور گھریلو سامان شامل نہیں۔ رقم اوپر کی طرف پوری کی گئی ہے۔ اپنے معاملے میں کسی عالم سے پوچھ لیں۔"
    override val masjidNearbySubtitle: String = "آپ کے آس پاس کی مساجد، فاصلے کے لحاظ سے"
    override val menuMasjidNearbyDesc: String = "قریبی مساجد اور ان کا فاصلہ"
    override val masjidFindingLabel: String = "آپ کے قریب مساجد تلاش ہو رہی ہیں…"
    override val masjidNearCurrentLocation: String = "آپ کے موجودہ مقام کے قریب"
    override val masjidNearPlaceFormat: String = "%s کے قریب"
    override val masjidUseMyLocation: String = "میرا مقام استعمال کریں"
    override val masjidRefreshDesc: String = "تازہ کریں"
    override val masjidDirectionsDesc: String = "پیدل راستہ"
    override val masjidOpenInMapsDesc: String = "گوگل میپس میں کھولیں"
    override val masjidSearchInMaps: String = "گوگل میپس میں مساجد تلاش کریں"
    override val masjidRetry: String = "دوبارہ کوشش کریں"
    override val masjidNearestBadge: String = "سب سے قریب"
    override val masjidUnnamed: String = "مسجد"
    override val masjidOfflineTitle: String = "انٹرنیٹ دستیاب نہیں"
    override val masjidOfflineDesc: String = "انٹرنیٹ سے جڑیں اور دوبارہ کوشش کریں۔"
    override val masjidFailedTitle: String = "مساجد لوڈ نہیں ہو سکیں"
    override val masjidFailedDesc: String = "تمام اوپن نقشہ سروسز مصروف ہیں یا جواب نہیں دے رہیں۔ تھوڑی دیر بعد دوبارہ کوشش کریں یا گوگل میپس میں تلاش کریں۔"
    override val masjidNoneFoundTitle: String = "کوئی مسجد نہیں ملی"
    override val masjidNoneFoundDesc: String = "اس مقام کے 50 کلومیٹر کے اندر اوپن اسٹریٹ میپ پر کوئی مسجد درج نہیں۔"
    override val masjidFootnote: String = "مساجد کا ڈیٹا © اوپن اسٹریٹ میپ کے معاونین، جو اوورپاس API سے اور متبادل کے طور پر komoot کی فوٹون اور نومیناٹم سروس سے حاصل کیا جاتا ہے۔ کچھ مساجد شاید ابھی نقشے پر درج نہ ہوں، اور فاصلہ سیدھی لکیر کا اندازہ ہے، پیدل راستہ کچھ لمبا ہو سکتا ہے۔ آپ کا مقام صرف مساجد کی تلاش کے لیے ان سروسز کو بھیجا جاتا ہے۔ کسی مسجد پر ٹیپ کرنے سے وہ گوگل میپس میں کھلتی ہے۔"
    override val masjidSourceFormat: String = "ذریعہ: %s"
    override val masjidSourceOverpass: String = "اوپن اسٹریٹ میپ (اوورپاس)"
    override val masjidSourcePhoton: String = "اوپن اسٹریٹ میپ بذریعہ فوٹون (متبادل)"
    override val masjidDistanceMetersFormat: String = "تقریباً %d میٹر"
    override val masjidDistanceKmFormat: String = "تقریباً %s کلومیٹر"
    override val fullScreenDesc: String = "پوری اسکرین"
    override val exitFullScreenDesc: String = "پوری اسکرین سے باہر"
    override val tasbihRingDescriptionFormat: String = "تسبیح کے دانے، گنتی %s"
    override val masjidRangeTitle: String = "مساجد دکھائیں"
    override val masjidRangeButtonFormat: String = "تلاش کا دائرہ: %s"
    override val masjidRangeNearestFormat: String = "قریب ترین %d"
    override val masjidRangeNearestDesc: String = "فاصلہ کچھ بھی ہو"
    override val masjidRangeWithinFormat: String = "%s کے اندر"
    override val masjidRangeMetersFormat: String = "%d میٹر"
    override val masjidRangeKmFormat: String = "%d کلومیٹر"
    override val masjidNoneInRangeFormat: String = "اس مقام کے %s کے اندر اوپن اسٹریٹ میپ پر کوئی مسجد درج نہیں۔ بڑا دائرہ آزمائیں۔"
    override val tasbihChooseTitle: String = "تسبیح منتخب کریں"
    override val tasbihNewLabel: String = "نئی تسبیح"
    override val tasbihColourTitle: String = "دانوں کا رنگ"
    override val tasbihVibrationTitle: String = "کمپن اور والیوم بٹن"
    override val tasbihVibrationToggle: String = "کمپن"
    override val tasbihVibrationDesc: String = "ہر دانے پر ہلکی دھڑکن، آخری پر لمبی"
    override val volumeButtonsDesc: String = "والیوم بٹن سے گنیں"
    override val widgetNextFormat: String = "اگلی: %s"
    override val widgetTapToCount: String = "ٹیپ = +1"
    override val widgetStreakDaysFormat: String = "%d دن"
    override val widgetStreakTitle: String = "نماز کا سلسلہ"
    override val widgetTodayFormat: String = "آج %d/5"
    override val widgetOpenAppHint: String = "لوڈ کرنے کے لیے میقات کھولیں"
}

val LocalMeeqatStrings = staticCompositionLocalOf { MeeqatStrings.English }
