package com.ken.meeqat.ui.saum

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ken.meeqat.core.haptics.AppHaptics
import com.ken.meeqat.data.prayer.SunMoonInfo
import com.ken.meeqat.domain.model.AppLanguageOption
import com.ken.meeqat.domain.model.DailyPrayerSchedule
import com.ken.meeqat.domain.model.IftarSahurMode
import com.ken.meeqat.domain.model.PrayerDashboardState
import com.ken.meeqat.domain.model.PrayerType
import com.ken.meeqat.ui.components.GlassScreenHeader
import com.ken.meeqat.ui.components.GlassSurface
import com.ken.meeqat.ui.components.LocalTabShown
import com.ken.meeqat.ui.components.TabBarClearance
import com.ken.meeqat.ui.components.TimeFormatters
import com.ken.meeqat.ui.home.HomeUiState
import com.ken.meeqat.ui.home.HomeViewModel
import com.ken.meeqat.ui.home.MoonDetailsFullScreenSheet
import com.ken.meeqat.ui.home.SunDetailsFullScreenSheet
import com.ken.meeqat.ui.i18n.LocalMeeqatStrings
import com.ken.meeqat.ui.theme.LocalMeeqatPalette
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime

private enum class SaumSheet { MOON, SUN }

@Composable
fun SaumRoute(viewModel: HomeViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val view = LocalView.current

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshAlarmsAndPermissions()
    }

    SaumScreen(
        state = state,
        onToggleReminder = { prayerType ->
            AppHaptics.pulseTab(context, view, state.preferences.hapticsEnabled, state.preferences.vibrationStrength)
            val enabling = prayerType !in state.preferences.enabledReminders
            viewModel.toggleReminder(prayerType)
            if (enabling &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                state.notificationPermissionMissing
            ) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        },
        onTapHaptic = {
            AppHaptics.pulseTab(context, view, state.preferences.hapticsEnabled, state.preferences.vibrationStrength)
        }
    )
}

@Composable
private fun SaumScreen(
    state: HomeUiState,
    onToggleReminder: (PrayerType) -> Unit,
    onTapHaptic: () -> Unit
) {
    val strings = LocalMeeqatStrings.current
    val palette = LocalMeeqatPalette.current
    val prefs = state.preferences
    val dashboard = state.dashboard
    val statusTop = WindowInsets.statusBars.union(WindowInsets.displayCutout)
        .asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    var activeSheet by remember { mutableStateOf<SaumSheet?>(null) }
    // The tab is kept alive behind the others: leaving it closes an open sun or moon sheet, as before.
    val tabShown = LocalTabShown.current
    LaunchedEffect(tabShown) {
        if (!tabShown) activeSheet = null
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = statusTop + 8.dp,
                bottom = navBottom + TabBarClearance
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "header") {
                GlassScreenHeader(
                    title = strings.saumTitle,
                    subtitle = state.hijriDate?.format(prefs.language) ?: strings.saumSubtitle
                )
            }

            if (dashboard != null) {
                item(key = "hero") {
                    FastCountdownHero(
                        dashboard = dashboard,
                        nowInstant = state.nowInstant,
                        use24Hour = prefs.use24HourFormat,
                        language = prefs.language
                    )
                }

                item(key = "sahur_iftar") {
                    val fajr = dashboard.todaySchedule.items.firstOrNull { it.type == PrayerType.FAJR }
                    val iftar = dashboard.todaySchedule.items.firstOrNull { it.type == PrayerType.IFTAR }
                    val countdown = dashboard.iftarSahurState
                    val untilIftar = countdown.mode == IftarSahurMode.UNTIL_IFTAR
                    // After today's Iftar the countdown runs to tomorrow's Sahur (shown in the card
                    // below), so neither of today's tiles is next.
                    val sahurIsNext = !untilIftar &&
                        !countdown.targetTime.toLocalDate().isAfter(dashboard.todaySchedule.date)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SaumTimeTile(
                            icon = Icons.Rounded.NightsStay,
                            tint = palette.accentSecondary,
                            title = strings.sahurEndLabel,
                            time = fajr?.dateTime,
                            reminderOn = fajr?.reminderEnabled == true,
                            isNext = sahurIsNext,
                            use24Hour = prefs.use24HourFormat,
                            language = prefs.language,
                            onToggleReminder = { onToggleReminder(PrayerType.FAJR) },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                        SaumTimeTile(
                            icon = Icons.Rounded.WbTwilight,
                            tint = palette.accentTertiary,
                            title = strings.prayerName(PrayerType.IFTAR),
                            time = iftar?.dateTime,
                            reminderOn = iftar?.reminderEnabled == true,
                            isNext = untilIftar,
                            use24Hour = prefs.use24HourFormat,
                            language = prefs.language,
                            onToggleReminder = { onToggleReminder(PrayerType.IFTAR) },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }
                }

                val sunMoon = state.sunMoonInfo
                if (sunMoon != null) {
                    item(key = "sun_moon") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Min),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CelestialTile(
                                icon = Icons.Rounded.DarkMode,
                                tint = palette.accentSecondary,
                                title = strings.moonLabel,
                                rise = sunMoon.moonrise,
                                set = sunMoon.moonset,
                                footer = moonFooter(sunMoon, prefs.language),
                                use24Hour = prefs.use24HourFormat,
                                language = prefs.language,
                                description = strings.moonSheetTitle,
                                onClick = {
                                    onTapHaptic()
                                    activeSheet = SaumSheet.MOON
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                            CelestialTile(
                                icon = Icons.Rounded.WbSunny,
                                tint = palette.warningAccent,
                                title = strings.sunLabel,
                                rise = sunMoon.sunrise,
                                set = sunMoon.sunset,
                                footer = sunMoon.dayLength?.let {
                                    "${strings.dayLengthLabel} ${strings.formatHoursMinutes(it.toMinutes())}"
                                } ?: strings.tapForDetailsLabel,
                                use24Hour = prefs.use24HourFormat,
                                language = prefs.language,
                                description = strings.sunSheetTitle,
                                onClick = {
                                    onTapHaptic()
                                    activeSheet = SaumSheet.SUN
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight()
                            )
                        }
                    }
                }

                item(key = "tomorrow") {
                    TomorrowFastCard(
                        tomorrow = dashboard.tomorrowSchedule,
                        use24Hour = prefs.use24HourFormat,
                        language = prefs.language
                    )
                }
            }
        }

        val sunMoon = state.sunMoonInfo
        when (activeSheet) {
            SaumSheet.MOON -> if (sunMoon != null) {
                MoonDetailsFullScreenSheet(
                    sunMoonInfo = sunMoon,
                    use24Hour = prefs.use24HourFormat,
                    language = prefs.language,
                    onDismiss = { activeSheet = null }
                )
            }
            SaumSheet.SUN -> if (sunMoon != null) {
                SunDetailsFullScreenSheet(
                    sunMoonInfo = sunMoon,
                    schedule = dashboard?.todaySchedule,
                    latitude = state.latitude,
                    longitude = state.longitude,
                    zoneId = dashboard?.location?.zoneId ?: ZoneId.systemDefault(),
                    nowInstant = state.nowInstant,
                    use24Hour = prefs.use24HourFormat,
                    language = prefs.language,
                    onDismiss = { activeSheet = null }
                )
            }
            null -> Unit
        }
    }
}

private fun moonFooter(info: SunMoonInfo, language: AppLanguageOption): String {
    val phase = if (language == AppLanguageOption.URDU) info.phaseNameUr else info.phaseNameEn
    val pct = (info.illuminationFraction.coerceIn(0.0, 1.0) * 100).toInt()
    return "$phase · $pct%"
}

/**
 * Centered countdown to Iftar (or to the end of Sahur), with today's fast progress
 * from Fajr to Iftar underneath.
 */
@Composable
private fun FastCountdownHero(
    dashboard: PrayerDashboardState,
    nowInstant: Instant,
    use24Hour: Boolean,
    language: AppLanguageOption
) {
    val palette = LocalMeeqatPalette.current
    val strings = LocalMeeqatStrings.current
    val state = dashboard.iftarSahurState
    val untilIftar = state.mode == IftarSahurMode.UNTIL_IFTAR
    val tone = if (state.isRamadan) palette.ramadanAccent else if (untilIftar) palette.accentTertiary else palette.accentSecondary

    val fastStart = dashboard.todaySchedule.fajrStart
    val fastEnd = dashboard.todaySchedule.iftarStart
    val fastLength = Duration.between(fastStart, fastEnd)
    val rawProgress = when {
        nowInstant.isBefore(fastStart.toInstant()) -> 0f
        !nowInstant.isBefore(fastEnd.toInstant()) -> 1f
        else -> {
            val total = fastLength.toMillis().coerceAtLeast(1L).toFloat()
            Duration.between(fastStart.toInstant(), nowInstant).toMillis() / total
        }
    }.coerceIn(0f, 1f)
    val progress by animateFloatAsState(rawProgress, tween(600), label = "fastProgress")

    GlassSurface(
        cornerRadius = 28.dp,
        borderColor = tone.copy(alpha = 0.6f),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 18.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(tone.copy(alpha = 0.18f))
                    .border(1.dp, tone.copy(alpha = 0.5f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (untilIftar) Icons.Rounded.WbTwilight else Icons.Rounded.NightsStay,
                    contentDescription = null,
                    tint = tone,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = if (untilIftar) strings.timeUntilIftar else strings.timeUntilSahurEnds,
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.textSecondary
                )
                if (state.isRamadan) {
                    Text(
                        text = strings.ramadanBadge,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = palette.ramadanAccent,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(palette.ramadanAccent.copy(alpha = 0.16f))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
            Text(
                text = TimeFormatters.formatCountdownHms(state.remaining),
                style = MaterialTheme.typography.displaySmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = tone,
                modifier = Modifier.semantics {
                    contentDescription = "${if (untilIftar) strings.timeUntilIftar else strings.timeUntilSahurEnds} " +
                        TimeFormatters.formatCountdownHms(state.remaining)
                }
            )
            Text(
                text = TimeFormatters.formatTime(state.targetTime, use24Hour, language),
                style = MaterialTheme.typography.titleSmall.copy(fontFeatureSettings = "tnum"),
                color = palette.textPrimary
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Fast progress: Fajr (left) → Iftar (right)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(10.dp)
                    .clip(RoundedCornerShape(50))
                    .background(palette.textMuted.copy(alpha = 0.18f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(50))
                        .background(
                            Brush.horizontalGradient(
                                listOf(palette.accentSecondary, palette.accent, palette.accentTertiary)
                            )
                        )
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = TimeFormatters.formatTime(fastStart, use24Hour, language),
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    color = palette.textSecondary,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Start
                )
                Text(
                    text = "${strings.fastProgressLabel} ${(progress * 100).toInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.textPrimary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = TimeFormatters.formatTime(fastEnd, use24Hour, language),
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    color = palette.textSecondary,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.End
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "${strings.fastLengthLabel}: ${strings.formatHoursMinutes(fastLength.toMinutes())}",
                style = MaterialTheme.typography.labelSmall,
                color = palette.textMuted
            )
        }
    }
}

@Composable
private fun SaumTimeTile(
    icon: ImageVector,
    tint: Color,
    title: String,
    time: ZonedDateTime?,
    reminderOn: Boolean,
    isNext: Boolean,
    use24Hour: Boolean,
    language: AppLanguageOption,
    onToggleReminder: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalMeeqatPalette.current
    val strings = LocalMeeqatStrings.current
    val bellTint by animateColorAsState(
        targetValue = if (reminderOn) tint else palette.textMuted,
        animationSpec = tween(250),
        label = "saumBell"
    )
    val timeText = time?.let { TimeFormatters.formatTime(it, use24Hour, language) } ?: "--:--"

    GlassSurface(
        modifier = modifier,
        cornerRadius = 24.dp,
        borderColor = if (isNext) tint.copy(alpha = 0.6f) else null,
        fillTint = if (isNext) tint.copy(alpha = if (palette.isDark) 0.20f else 0.12f) else null,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = palette.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
            Text(
                text = timeText,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontFeatureSettings = "tnum"
                ),
                color = if (isNext) tint else palette.textPrimary,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(4.dp))
            IconButton(
                onClick = onToggleReminder,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = if (reminderOn) Icons.Rounded.NotificationsActive else Icons.Outlined.Notifications,
                    contentDescription = "${strings.prayerRemindersTitle}: $title",
                    tint = bellTint,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
private fun CelestialTile(
    icon: ImageVector,
    tint: Color,
    title: String,
    rise: ZonedDateTime?,
    set: ZonedDateTime?,
    footer: String,
    use24Hour: Boolean,
    language: AppLanguageOption,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalMeeqatPalette.current
    fun fmt(dt: ZonedDateTime?): String = dt?.let { TimeFormatters.formatTime(it, use24Hour, language) } ?: "--:--"
    val timeStyle = MaterialTheme.typography.titleSmall.copy(
        fontWeight = FontWeight.SemiBold,
        fontFeatureSettings = "tnum",
        fontSize = 15.sp
    )

    GlassSurface(
        modifier = modifier.semantics { contentDescription = description },
        cornerRadius = 24.dp,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 14.dp),
        onClick = onClick
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(22.dp))
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = palette.textSecondary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(text = "↑ ${fmt(rise)}", style = timeStyle, color = palette.textPrimary, maxLines = 1)
            Text(text = "↓ ${fmt(set)}", style = timeStyle, color = palette.textMuted, maxLines = 1)
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = footer,
                style = MaterialTheme.typography.labelSmall,
                color = tint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun TomorrowFastCard(
    tomorrow: DailyPrayerSchedule,
    use24Hour: Boolean,
    language: AppLanguageOption
) {
    val palette = LocalMeeqatPalette.current
    val strings = LocalMeeqatStrings.current
    val length = Duration.between(tomorrow.fajrStart, tomorrow.iftarStart)

    GlassSurface(
        cornerRadius = 24.dp,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "${strings.tomorrowLabel} · ${TimeFormatters.formatGregorianCompact(tomorrow.date, language)}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = palette.textPrimary
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(modifier = Modifier.fillMaxWidth()) {
                TomorrowColumn(
                    label = strings.sahurEndLabel,
                    value = TimeFormatters.formatTime(tomorrow.fajrStart, use24Hour, language),
                    tint = palette.accentSecondary,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(40.dp)
                        .background(palette.glassBorderStart.copy(alpha = 0.6f))
                        .align(Alignment.CenterVertically)
                )
                TomorrowColumn(
                    label = strings.prayerName(PrayerType.IFTAR),
                    value = TimeFormatters.formatTime(tomorrow.iftarStart, use24Hour, language),
                    tint = palette.accentTertiary,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "${strings.fastLengthLabel}: ${strings.formatHoursMinutes(length.toMinutes())}",
                style = MaterialTheme.typography.labelSmall,
                color = palette.textMuted
            )
        }
    }
}

@Composable
private fun TomorrowColumn(
    label: String,
    value: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    val palette = LocalMeeqatPalette.current
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = palette.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(
                fontWeight = FontWeight.Bold,
                fontFeatureSettings = "tnum"
            ),
            color = tint
        )
    }
}
