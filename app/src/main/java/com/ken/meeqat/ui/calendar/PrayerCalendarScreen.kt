package com.ken.meeqat.ui.calendar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ken.meeqat.core.haptics.AppHaptics
import com.ken.meeqat.data.calendar.HijriCalendarService
import com.ken.meeqat.data.location.LocationRepository
import com.ken.meeqat.data.prayer.PrayerRepository
import com.ken.meeqat.domain.model.AppLanguageOption
import com.ken.meeqat.domain.model.DailyPrayerSchedule
import com.ken.meeqat.domain.model.PrayerType
import com.ken.meeqat.domain.model.UserPreferences
import com.ken.meeqat.ui.components.GlassScreenHeader
import com.ken.meeqat.ui.components.GlassSurface
import com.ken.meeqat.ui.components.TimeFormatters
import com.ken.meeqat.ui.i18n.LocalMeeqatStrings
import com.ken.meeqat.ui.theme.LocalMeeqatPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

private data class MonthCalendarDayRow(
    val date: LocalDate,
    val isToday: Boolean,
    val hijriLabel: String,
    val schedule: DailyPrayerSchedule
)

@Composable
fun PrayerCalendarScreen(
    preferences: UserPreferences,
    locationRepository: LocationRepository,
    prayerRepository: PrayerRepository,
    hijriCalendarService: HijriCalendarService,
    todayDate: LocalDate,
    onBack: () -> Unit
) {
    val palette = LocalMeeqatPalette.current
    val strings = LocalMeeqatStrings.current
    val context = LocalContext.current
    val view = LocalView.current

    var displayedMonth by remember { mutableStateOf(YearMonth.from(todayDate)) }
    val activeLocation = remember(preferences) { locationRepository.resolveActiveLocation(preferences) }

    val monthRows by produceState(
        initialValue = emptyList(),
        key1 = displayedMonth,
        key2 = preferences,
        key3 = todayDate
    ) {
        value = withContext(Dispatchers.Default) {
            val totalDays = displayedMonth.lengthOfMonth()
            (1..totalDays).map { day ->
                val d = displayedMonth.atDay(day)
                val sched = prayerRepository.getScheduleForDate(
                    date = d,
                    location = activeLocation,
                    method = preferences.calculationMethod,
                    offsets = preferences.prayerOffsets,
                    enabledReminders = preferences.enabledReminders,
                    enabledPreReminders = preferences.enabledPreReminders,
                    showExtraTimings = false,
                    ishaEndsAtMidnight = preferences.ishaEndsAtMidnight
                )
                val hijri = hijriCalendarService.getHijriDate(
                    gregorianDate = d,
                    adjustmentDays = preferences.hijriAdjustmentDays,
                    todayGregorian = todayDate
                )
                MonthCalendarDayRow(
                    date = d,
                    isToday = d == todayDate,
                    hijriLabel = if (preferences.language == AppLanguageOption.URDU) {
                        "${hijri.day} ${hijri.urduMonthName}"
                    } else {
                        "${hijri.day} ${hijri.englishMonthName}"
                    },
                    schedule = sched
                )
            }
        }
    }

    val monthTitle = remember(displayedMonth, preferences.language) {
        val locale = if (preferences.language == AppLanguageOption.URDU) {
            Locale.forLanguageTag("ur")
        } else {
            Locale.US
        }
        displayedMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy", locale))
    }

    val statusTop = WindowInsets.statusBars.union(WindowInsets.displayCutout)
        .asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 720.dp),
            contentPadding = PaddingValues(
                start = 14.dp,
                end = 14.dp,
                top = statusTop + 8.dp,
                bottom = navBottom + 28.dp
            ),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            item(key = "header") {
                GlassScreenHeader(
                    title = strings.prayerCalendarTitle,
                    subtitle = "${strings.methodTitle(preferences.calculationMethod)} • ${activeLocation.englishName}",
                    onBack = onBack
                )
            }

            item(key = "month_nav") {
                GlassSurface(
                    cornerRadius = 22.dp,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = {
                            AppHaptics.pulseTab(context, view, preferences.hapticsEnabled, preferences.vibrationStrength)
                            displayedMonth = displayedMonth.minusMonths(1)
                        }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowLeft,
                                contentDescription = strings.previousMonthLabel,
                                tint = palette.textPrimary
                            )
                        }
                        Text(
                            text = monthTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.accent,
                            fontWeight = FontWeight.Bold
                        )
                        IconButton(onClick = {
                            AppHaptics.pulseTab(context, view, preferences.hapticsEnabled, preferences.vibrationStrength)
                            displayedMonth = displayedMonth.plusMonths(1)
                        }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = strings.nextMonthLabel,
                                tint = palette.textPrimary
                            )
                        }
                    }
                }
            }

            items(
                items = monthRows,
                key = { it.date.toEpochDay() }
            ) { row ->
                val s = row.schedule
                fun fmt(dt: java.time.ZonedDateTime): String =
                    TimeFormatters.formatTime(dt, preferences.use24HourFormat, preferences.language)

                GlassSurface(
                    cornerRadius = 22.dp,
                    borderColor = if (row.isToday) palette.accent.copy(alpha = 0.6f) else null,
                    fillTint = if (row.isToday) palette.accent.copy(alpha = if (palette.isDark) 0.20f else 0.12f) else null,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = TimeFormatters.formatGregorianCompact(row.date, preferences.language),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (row.isToday) FontWeight.Bold else FontWeight.SemiBold,
                            color = if (row.isToday) palette.accent else palette.textPrimary
                        )
                        Text(
                            text = row.hijriLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = palette.textSecondary
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        CalendarPrayerMiniCell(strings.prayerName(PrayerType.FAJR), fmt(s.fajrStart), Modifier.weight(1f))
                        CalendarPrayerMiniCell(strings.sunriseLabel, fmt(s.sunrise), Modifier.weight(1f))
                        CalendarPrayerMiniCell(strings.prayerName(PrayerType.ZUHR), fmt(s.zuhrStart), Modifier.weight(1f))
                        CalendarPrayerMiniCell(strings.prayerName(PrayerType.ASR), fmt(s.asrStart), Modifier.weight(1f))
                        CalendarPrayerMiniCell(strings.prayerName(PrayerType.MAGHRIB), fmt(s.maghribStart), Modifier.weight(1f))
                        CalendarPrayerMiniCell(strings.prayerName(PrayerType.ISHA), fmt(s.ishaStart), Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun CalendarPrayerMiniCell(
    label: String,
    time: String,
    modifier: Modifier = Modifier
) {
    val palette = LocalMeeqatPalette.current
    Column(
        modifier = modifier.padding(horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp),
            color = palette.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
        Text(
            text = time,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 9.5.sp,
                fontWeight = FontWeight.SemiBold,
                fontFeatureSettings = "tnum"
            ),
            color = palette.textPrimary,
            maxLines = 1,
            textAlign = TextAlign.Center
        )
    }
}
