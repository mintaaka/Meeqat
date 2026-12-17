# Meeqat

**Meeqat** is a local-first Islamic prayer times, Islamic calendar, Qibla compass, and Dhikr Android app built for the Kashmir Valley and worldwide travelers using Kotlin, Jetpack Compose (Material 3, min SDK 26), Preferences DataStore, `adhan`, `commons-suncalc`, and Jetpack Glance.

---

## 1. Where to Put Method Timetable Files

Each Kashmir calculation method treats its local JSON timetable asset in `app/src/main/assets/` as the **source of truth**:

| Calculation Method | JSON Asset Path |
|---|---|
| **Hanafi — Meeqat us Salaat, Darul Uloom Raheemiyah** (default) | `app/src/main/assets/raheemiyah_timetable.json` |
| **Jamiat Ahle Hadees J&K** | `app/src/main/assets/ahle_hadees_timetable.json` |
| **Fiqh Jaffaria — Leva Institute, Qum** | `app/src/main/assets/jaffaria_timetable.json` |

### Supported JSON Format

Both `{ "entries": [...] }` and a top-level JSON array `[...]` are accepted:

```json
{
  "source": "Darul Uloom Raheemiyah — Srinagar",
  "entries": [
    {
      "date": "12-13",
      "fajr": "05:55",
      "sunrise": "07:25",
      "zawal": "12:14",
      "zuhr": "12:25",
      "asr": "15:13",
      "sunset": null,
      "maghrib": "17:19",
      "isha": "18:49"
    }
  ]
}
```

- **Date keys**: Use `MM-dd` for perpetual annual dates or `yyyy-MM-dd` for year-specific overrides (`yyyy-MM-dd` takes priority).
- **Times**: Accepts 24-hour (`"15:13"`) or 12-hour (`"3:13 PM"`) strings.
- **Iftar & Maghrib Rule**: `Iftar` equals sunset / method Maghrib base time; `Maghrib` prayer time is `Iftar + 5 minutes` every day (`MAGHRIB_AFTER_IFTAR_MINUTES` in `PrayerCalculationConfig.kt`).
- **Prayers, Saum & Prohibited Times**: Prayers show start & end times plus live remaining time until the current prayer ends. Prohibited (Makruh) windows cover After Sunrise, Zawal (Mid-day), and Before Sunset.
- **15 Supported Methods**: In addition to the 3 Kashmir methods, Meeqat supports Muslim World League, Umm al-Qura (Makkah), Egyptian General Authority, University of Islamic Sciences Karachi, ISNA, Moonsighting Committee, Kuwait, Qatar, Dubai, Singapore, Turkey (Diyanet), and Tehran (Institute of Geophysics), using the AlAdhan API online (cached locally) and `AdhanPrayerCalculator` + configurable angle constants in `PrayerCalculationConfig.kt` offline.
- **Celestial Moon & Sun Explorer**: Computed locally via `org.shredzone.commons:commons-suncalc`, including moon phase, age, illumination %, visibility window, live compass finder arrow (azimuth & horizon elevation), and an interactive draggable solar arc sheet.

---

## 2. Font Bundling & Licensing Notes

All fonts bundled in `app/src/main/res/font/` are licensed under the **SIL Open Font License 1.1 (OFL 1.1)**:

- **Google Sans Flex** (`google_sans_flex.ttf`) — SIL Open Font License 1.1.
- **Vazirmatn** (`vazirmatn.ttf`) — SIL Open Font License 1.1.
- **Noto Nastaliq Urdu** (`noto_nastaliq_urdu.ttf`) — SIL Open Font License 1.1 (used automatically in Urdu mode for clear, large Nastaliq typography unless overridden in **Customize**).

---

## 3. Adaptive Icon, Home Widgets & Privacy

- **Adaptive icon layers** (`app/src/main/res/drawable/` & `mipmap-anydpi/`): frosted masjid dome & crescent with monochrome Android 13+ layer.
- **Jetpack Glance widgets**: `PrayerTimesWidget` (4×2) & `MoonSunWidget` (2×2), refreshed on prayer boundaries, midnight, reboot, and setting changes.
- **Privacy-first**: Zero ads, zero analytics, zero user accounts; location is used strictly on-device (or for optional AlAdhan timing queries when chosen) and documented in the built-in **Privacy Policy** screen.

---

## 4. Verification

- **Run unit tests**: `.\gradlew.bat :app:testDebugUnitTest`
- **Build debug / release APK**: `.\gradlew.bat :app:assembleDebug` / `.\gradlew.bat :app:assembleRelease`
