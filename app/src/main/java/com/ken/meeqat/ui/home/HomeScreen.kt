package com.ken.meeqat.ui.home

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocalFlorist
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ken.meeqat.core.haptics.AppHaptics
import com.ken.meeqat.data.calendar.IslamicEventCountdown
import com.ken.meeqat.domain.model.AppLanguageOption
import com.ken.meeqat.domain.model.PrayerDashboardState
import com.ken.meeqat.domain.model.PrayerTimeEntry
import com.ken.meeqat.domain.model.PrayerType
import com.ken.meeqat.domain.model.ProhibitedTimeWindow
import com.ken.meeqat.ui.components.Frost
import com.ken.meeqat.ui.components.FrostChip
import com.ken.meeqat.ui.components.GlassSurface
import com.ken.meeqat.ui.components.LocalTabShown
import com.ken.meeqat.ui.components.TabBarClearance
import com.ken.meeqat.ui.components.TimeFormatters
import com.ken.meeqat.ui.i18n.LocalMeeqatStrings
import com.ken.meeqat.ui.theme.LocalMeeqatPalette
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun HomeRoute(
    viewModel: HomeViewModel,
    onOpenCalendarTab: () -> Unit,
    onOpenLocationPicker: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val view = LocalView.current
    // The state changes every second (countdown). Callbacks read it through this holder so they
    // stay the same objects, which lets unchanged prayer rows skip recomposition.
    val latestState by rememberUpdatedState(state)
    var mashallahStreakCount by remember { mutableStateOf<Int?>(null) }

    LaunchedEffect(viewModel) {
        viewModel.mashallahStreakEvents.collect { newStreak ->
            val prefs = latestState.preferences
            AppHaptics.pulseCycleComplete(context, view, prefs.hapticsEnabled, prefs.vibrationStrength)
            mashallahStreakCount = newStreak
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshAlarmsAndPermissions()
    }

    val onToggleReminder: (PrayerType) -> Unit = remember(viewModel, context, view, notificationPermissionLauncher) {
        { prayerType ->
            val current = latestState
            AppHaptics.pulseTab(context, view, current.preferences.hapticsEnabled, current.preferences.vibrationStrength)
            val enabling = prayerType !in current.preferences.enabledReminders
            viewModel.toggleReminder(prayerType)
            if (enabling &&
                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                current.notificationPermissionMissing
            ) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }
    val onToggleMarkPrayed: (PrayerType) -> Unit = remember(viewModel, context, view) {
        { prayerType ->
            val prefs = latestState.preferences
            AppHaptics.pulsePhaseComplete(
                context = context,
                view = view,
                enabled = prefs.hapticsEnabled,
                strength = prefs.vibrationStrength
            )
            viewModel.markPrayerCompleted(prayerType)
        }
    }
    val onOpenLocation: () -> Unit = remember(context, view, onOpenLocationPicker) {
        {
            val prefs = latestState.preferences
            AppHaptics.pulseTab(context, view, prefs.hapticsEnabled, prefs.vibrationStrength)
            onOpenLocationPicker()
        }
    }

    HomeScreen(
        state = state,
        mashallahPopupStreak = mashallahStreakCount,
        onDismissMashallah = { mashallahStreakCount = null },
        onOpenCalendarTab = onOpenCalendarTab,
        onOpenLocationPicker = onOpenLocation,
        onToggleReminder = onToggleReminder,
        onToggleMarkPrayed = onToggleMarkPrayed,
        onRequestNotificationPermission = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        },
        onRequestExactAlarm = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                runCatching {
                    context.startActivity(
                        Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
                    )
                }
            }
        }
    )
}

@Composable
fun HomeScreen(
    state: HomeUiState,
    mashallahPopupStreak: Int?,
    onDismissMashallah: () -> Unit,
    onOpenCalendarTab: () -> Unit,
    onOpenLocationPicker: () -> Unit,
    onToggleReminder: (PrayerType) -> Unit,
    onToggleMarkPrayed: (PrayerType) -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onRequestExactAlarm: () -> Unit
) {
    val palette = LocalMeeqatPalette.current
    val strings = LocalMeeqatStrings.current
    val prefs = state.preferences
    val statusTop = WindowInsets.statusBars.union(WindowInsets.displayCutout)
        .asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val dashboard = state.dashboard
    val context = LocalContext.current
    val view = LocalView.current

    var showStreakDialog by remember { mutableStateOf(false) }
    // The tab is kept alive behind the others: leaving it closes the streak window, as before.
    val tabShown = LocalTabShown.current
    LaunchedEffect(tabShown) {
        if (!tabShown) showStreakDialog = false
    }
    // Keeps the number on the Mashallah popup steady while it fades out.
    var lastMashallahStreak by remember { mutableIntStateOf(1) }
    LaunchedEffect(mashallahPopupStreak) {
        if (mashallahPopupStreak != null) lastMashallahStreak = mashallahPopupStreak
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
            item(key = "top_bar") {
                val location = dashboard?.location
                val locationLabel = when {
                    location == null -> strings.districtName(prefs.selectedDistrict)
                    location.isUsingLiveGps || location.isSearchedPlace ->
                        if (prefs.language == AppLanguageOption.URDU) {
                            location.urduName
                        } else {
                            location.englishName
                        }
                    else -> strings.districtName(location.district)
                }
                HomeTopBar(
                    locationLabel = locationLabel,
                    isGps = location?.isUsingLiveGps == true,
                    streakDays = state.effectiveStreakDays,
                    todayCompleted = state.todayCompletedPrayers.size,
                    onOpenLocationPicker = onOpenLocationPicker,
                    onOpenStreakDialog = {
                        AppHaptics.pulseTab(context, view, prefs.hapticsEnabled, prefs.vibrationStrength)
                        showStreakDialog = true
                    }
                )
            }

            if (dashboard != null && state.hijriDate != null) {
                item(key = "hero") {
                    NextPrayerHeroCard(
                        dashboard = dashboard,
                        hijriFormatted = state.hijriDate.format(prefs.language),
                        gregorianFormatted = TimeFormatters.formatGregorianHeader(
                            date = dashboard.todaySchedule.date,
                            language = prefs.language
                        ),
                        showInlineClock = prefs.hideStatusBar,
                        use24Hour = prefs.use24HourFormat,
                        language = prefs.language
                    )
                }

                val nearestEvent = state.nearestEvent
                if (nearestEvent != null) {
                    item(key = "event_chip") {
                        Box(
                            modifier = Modifier.fillMaxWidth(),
                            contentAlignment = Alignment.Center
                        ) {
                            IslamicEventChip(
                                event = nearestEvent,
                                language = prefs.language,
                                onClick = onOpenCalendarTab
                            )
                        }
                    }
                }

                if (state.notificationPermissionMissing ||
                    (state.exactAlarmMissing && (prefs.enabledReminders.isNotEmpty() || prefs.enabledPreReminders.isNotEmpty()))
                ) {
                    item(key = "permission_hint") {
                        PermissionHintCard(
                            notificationMissing = state.notificationPermissionMissing,
                            exactAlarmMissing = state.exactAlarmMissing,
                            onRequestNotifications = onRequestNotificationPermission,
                            onRequestExactAlarm = onRequestExactAlarm
                        )
                    }
                }

                // Prayers (Tahajjud, Fajr, Zuhr, Asr, Maghrib, Isha) on the tab bar's clear frost
                item(key = "bracket_prayers") {
                    val prayerItems = remember(dashboard.todaySchedule.items) {
                        dashboard.todaySchedule.items.filterNot { it.type in EXCLUDED_HOME_PRAYER_TYPES }
                    }
                    val doneCount = state.todayCompletedPrayers.size
                    val allDone = doneCount >= PrayerType.obligatoryOrder.size
                    GlassSurface(
                        cornerRadius = 30.dp,
                        contentPadding = PaddingValues(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.bracketPrayersTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = palette.textPrimary
                            )
                            val pillTone = if (allDone) palette.successGlow else palette.accent
                            Text(
                                text = String.format(strings.todayPrayedFormat, doneCount),
                                style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                                fontWeight = FontWeight.SemiBold,
                                color = pillTone,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(pillTone.copy(alpha = if (palette.isDark) 0.20f else 0.12f))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Text(
                            text = strings.longPressMarkHint,
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textMuted,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                        )

                        Spacer(modifier = Modifier.height(8.dp))

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            prayerItems.forEach { entry ->
                                val isObligatory = entry.type.isDailyObligatory
                                val isMarkedPrayed = isObligatory && entry.type in state.todayCompletedPrayers

                                PrayerTimingRowCard(
                                    entry = entry,
                                    isFeatured = entry.type == dashboard.featuredPrayerType,
                                    activeRemaining = if (entry.type == dashboard.currentActivePrayer) {
                                        dashboard.currentPrayerRemaining
                                    } else {
                                        null
                                    },
                                    use24Hour = prefs.use24HourFormat,
                                    language = prefs.language,
                                    isMarkedPrayed = isMarkedPrayed,
                                    canMarkPrayed = isObligatory,
                                    onTogglePrayed = { onToggleMarkPrayed(entry.type) },
                                    onToggleReminder = { onToggleReminder(entry.type) }
                                )
                            }
                        }
                    }
                }

                // Prohibited times as three equal columns
                item(key = "bracket_prohibited") {
                    ProhibitedTimesGrid(
                        windows = dashboard.todaySchedule.prohibitedWindows,
                        use24Hour = prefs.use24HourFormat,
                        language = prefs.language
                    )
                }
            }
        }

        // Flower Streak Motivation Window
        AnimatedVisibility(
            visible = showStreakDialog,
            enter = fadeIn(tween(200)) + scaleIn(initialScale = 0.88f),
            exit = fadeOut(tween(160)) + scaleOut(targetScale = 0.92f),
            modifier = Modifier.fillMaxSize()
        ) {
            StreakDetailsDialog(
                streakDays = state.effectiveStreakDays,
                todayCompletedCount = state.todayCompletedPrayers.size,
                onDismiss = { showStreakDialog = false }
            )
        }

        // Mashallah 5-Prayer Completion Celebration Popup
        AnimatedVisibility(
            visible = mashallahPopupStreak != null,
            enter = scaleIn(initialScale = 0.82f) + fadeIn(),
            exit = scaleOut(targetScale = 0.90f) + fadeOut(),
            modifier = Modifier
                .align(Alignment.Center)
                .padding(24.dp)
        ) {
            MashallahCelebrationPopup(
                streakDays = mashallahPopupStreak ?: lastMashallahStreak,
                onDismiss = onDismissMashallah
            )
        }
    }
}

/**
 * Two equal pills: where the times are for (left, tap to change or search the location)
 * and the prayer streak (right).
 */
@Composable
private fun HomeTopBar(
    locationLabel: String,
    isGps: Boolean,
    streakDays: Int,
    todayCompleted: Int,
    onOpenLocationPicker: () -> Unit,
    onOpenStreakDialog: () -> Unit
) {
    val palette = LocalMeeqatPalette.current
    val strings = LocalMeeqatStrings.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TopInfoPill(
            icon = if (isGps) Icons.Rounded.MyLocation else Icons.Rounded.LocationOn,
            tint = palette.accent,
            title = locationLabel,
            subtitle = null,
            description = "$locationLabel. ${strings.changeLocationDesc}",
            trailingIcon = Icons.Rounded.UnfoldMore,
            onClick = onOpenLocationPicker,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        )
        TopInfoPill(
            icon = Icons.Rounded.LocalFlorist,
            tint = palette.accentTertiary,
            title = String.format(strings.streakDaysFormat, streakDays),
            subtitle = String.format(strings.todayPrayedFormat, todayCompleted),
            description = String.format(strings.streakLabelFormat, streakDays),
            onClick = onOpenStreakDialog,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        )
    }
}

@Composable
private fun TopInfoPill(
    icon: ImageVector,
    tint: Color,
    title: String,
    /** Second line; null shows the title alone, on up to two lines. */
    subtitle: String?,
    description: String,
    modifier: Modifier = Modifier,
    trailingIcon: ImageVector? = null,
    onClick: (() -> Unit)? = null
) {
    val palette = LocalMeeqatPalette.current
    GlassSurface(
        modifier = modifier.semantics { contentDescription = description },
        // A capsule, like the tab bar.
        capsule = true,
        contentPadding = PaddingValues(
            start = 10.dp,
            end = if (trailingIcon != null) 10.dp else 14.dp,
            top = 9.dp,
            bottom = 9.dp
        ),
        onClick = onClick
    ) {
        Spacer(modifier = Modifier.weight(1f))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (trailingIcon != null) 8.dp else 10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.textPrimary,
                    maxLines = if (subtitle == null) 2 else 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            if (trailingIcon != null) {
                // Signals the pill opens a chooser.
                Icon(
                    imageVector = trailingIcon,
                    contentDescription = null,
                    tint = palette.textMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Spacer(modifier = Modifier.weight(1f))
    }
}


@Composable
internal fun MoonPhaseCanvas(
    fraction: Double,
    isWaxing: Boolean,
    litColor: Color,
    shadowColor: Color,
    borderColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val r = size.minDimension / 2f - 1.dp.toPx()
        val cx = size.width / 2f
        val cy = size.height / 2f

        val circlePath = Path().apply {
            addOval(Rect(left = cx - r, top = cy - r, right = cx + r, bottom = cy + r))
        }

        drawCircle(color = shadowColor, radius = r, center = Offset(cx, cy))

        val clampedF = fraction.coerceIn(0.0, 1.0).toFloat()
        if (clampedF > 0.01f) {
            val steps = 28
            val tx = (1f - 2f * clampedF) * r
            val dir = if (isWaxing) 1f else -1f

            val litPath = Path().apply {
                for (i in 0..steps) {
                    val t = (-PI / 2.0 + PI * i / steps).toFloat()
                    val x = cx + dir * r * cos(t)
                    val y = cy + r * sin(t)
                    if (i == 0) moveTo(x, y) else lineTo(x, y)
                }
                for (i in steps downTo 0) {
                    val t = (-PI / 2.0 + PI * i / steps).toFloat()
                    val x = cx + dir * tx * cos(t)
                    val y = cy + r * sin(t)
                    lineTo(x, y)
                }
                close()
            }

            clipPath(circlePath) {
                drawPath(path = litPath, color = litColor)
            }
        }

        drawCircle(
            color = borderColor.copy(alpha = 0.65f),
            radius = r,
            center = Offset(cx, cy),
            style = Stroke(width = 1.dp.toPx())
        )
    }
}

/** Centered chip with the next Islamic event; opens the Islamic calendar. */
@Composable
private fun IslamicEventChip(
    event: IslamicEventCountdown,
    language: AppLanguageOption,
    onClick: () -> Unit
) {
    val palette = LocalMeeqatPalette.current
    val strings = LocalMeeqatStrings.current
    val eventTitle = if (language == AppLanguageOption.URDU) event.urduTitle else event.englishTitle
    val eventChipText = when (event.daysLeft) {
        0L -> String.format(strings.eventTodayFormat, eventTitle)
        1L -> String.format(strings.eventOneDayFormat, eventTitle)
        else -> String.format(strings.eventDaysToFormat, event.daysLeft, eventTitle)
    }
    GlassSurface(
        capsule = true,
        // Within a week of the event its colour catches the rim, as the open tab does.
        borderColor = if (event.daysLeft <= 7L) palette.ramadanAccent.copy(alpha = 0.6f) else null,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        onClick = onClick
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.AutoAwesome,
                contentDescription = null,
                tint = palette.ramadanAccent,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = eventChipText,
                style = MaterialTheme.typography.labelMedium,
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}


@Composable
private fun MinimalStatusClockText(
    use24Hour: Boolean,
    language: AppLanguageOption,
    modifier: Modifier = Modifier,
    style: TextStyle = MaterialTheme.typography.bodyMedium
) {
    val context = LocalContext.current
    val palette = LocalMeeqatPalette.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var currentTime by remember { mutableStateOf(LocalTime.now()) }

    DisposableEffect(context, lifecycleOwner) {
        fun refresh() {
            currentTime = LocalTime.now()
        }
        refresh()
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                refresh()
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_TIME_TICK)
            addAction(Intent.ACTION_TIME_CHANGED)
            addAction(Intent.ACTION_TIMEZONE_CHANGED)
        }
        // Only system broadcasts, so the receiver needs no export.
        ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        val lifecycleObserver = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) refresh()
        }
        lifecycleOwner.lifecycle.addObserver(lifecycleObserver)
        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
            lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
        }
    }

    val formatted = remember(currentTime, use24Hour, language) {
        val todayZoned = ZonedDateTime.of(LocalDate.now(), currentTime, ZoneId.systemDefault())
        TimeFormatters.formatTime(todayZoned, use24Hour = use24Hour, language = language)
    }

    Text(
        text = formatted,
        style = style.copy(fontFeatureSettings = "tnum"),
        color = palette.textSecondary,
        maxLines = 1,
        modifier = modifier
    )
}

private val EXCLUDED_HOME_PRAYER_TYPES = setOf(
    PrayerType.IFTAR,
    PrayerType.SUNRISE,
    PrayerType.NISF_UN_NAHAR,
    PrayerType.ISLAMIC_MIDNIGHT,
    PrayerType.SUNSET
)

/**
 * Hero card: the dates on one line (short weekday), then a progress ring for the time since
 * the last prayer, the next prayer's name and start time, and a large live countdown.
 */
@Composable
private fun NextPrayerHeroCard(
    dashboard: PrayerDashboardState,
    hijriFormatted: String,
    gregorianFormatted: String,
    showInlineClock: Boolean,
    use24Hour: Boolean,
    language: AppLanguageOption
) {
    val palette = LocalMeeqatPalette.current
    val strings = LocalMeeqatStrings.current
    val nextPrayer = dashboard.nextPrayer
    val schedule = dashboard.todaySchedule
    val isTomorrow = nextPrayer.dateTime.toLocalDate().isAfter(schedule.date)
    val prayerTitle = strings.prayerName(
        nextPrayer.type,
        nextPrayer.displayNameOverrideEn,
        nextPrayer.displayNameOverrideUr
    )
    val formattedNextTime = remember(nextPrayer.dateTime, use24Hour, language) {
        TimeFormatters.formatTime(
            dateTime = nextPrayer.dateTime,
            use24Hour = use24Hour,
            language = language
        )
    }
    val countdown = TimeFormatters.formatCountdownHms(dashboard.nextPrayerRemaining)

    // The ring fills from the previous obligatory prayer to the next one.
    val previousStart = remember(nextPrayer.dateTime, schedule) {
        schedule.items
            .filter { it.type.isDailyObligatory && it.dateTime.isBefore(nextPrayer.dateTime) }
            .maxByOrNull { it.dateTime.toInstant() }
            ?.dateTime
            ?: schedule.ishaStart.minusDays(1) // before Fajr: last night's Isha
    }
    val totalSeconds = Duration.between(previousStart, nextPrayer.dateTime).seconds.coerceAtLeast(1L)
    val progress = (1f - dashboard.nextPrayerRemaining.seconds.toFloat() / totalSeconds).coerceIn(0f, 1f)

    val textShadow = remember(palette.isDark) {
        if (palette.isDark) {
            Shadow(
                color = Color.Black.copy(alpha = 0.45f),
                offset = Offset(0f, 1f),
                blurRadius = 4f
            )
        } else {
            null
        }
    }
    val dividerBrush = remember(palette) {
        Brush.horizontalGradient(
            listOf(Color.Transparent) + palette.tones.map { it.copy(alpha = 0.5f) } + Color.Transparent
        )
    }

    GlassSurface(
        modifier = Modifier.semantics {
            contentDescription = "${strings.nextPrayerLabel}: $prayerTitle, $formattedNextTime, $countdown"
        },
        cornerRadius = 30.dp,
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 16.dp)
    ) {
        // Dates: Hijri on the start side, short Gregorian (and optional clock) on the end side.
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.NightsStay,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = hijriFormatted,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.accent,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = gregorianFormatted,
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (showInlineClock) {
                    Text(
                        text = " · ",
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.textMuted
                    )
                    MinimalStatusClockText(
                        use24Hour = use24Hour,
                        language = language,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(9.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.5.dp)
                .background(dividerBrush)
        )
        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PrayerProgressRing(
                progress = progress,
                icon = prayerIcon(nextPrayer.type),
                modifier = Modifier.size(74.dp)
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isTomorrow) {
                        "${strings.nextPrayerLabel} · ${strings.tomorrowSuffix}"
                    } else {
                        strings.nextPrayerLabel
                    },
                    style = MaterialTheme.typography.labelSmall.copy(
                        // Spacing would break the joined letters of Urdu script.
                        letterSpacing = if (language == AppLanguageOption.URDU) 0.sp else 1.sp
                    ),
                    fontWeight = FontWeight.Bold,
                    color = palette.accentSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = prayerTitle,
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Bold,
                            shadow = textShadow
                        ),
                        color = palette.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = formattedNextTime,
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.SemiBold,
                        color = palette.textSecondary,
                        maxLines = 1,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(palette.glassFillTop)
                            .border(0.8.dp, Frost.rim(palette), RoundedCornerShape(50))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = countdown,
                        style = MaterialTheme.typography.displaySmall.copy(
                            fontSize = MaterialTheme.typography.displaySmall.fontSize * 0.80f,
                            fontWeight = FontWeight.Bold,
                            fontFeatureSettings = "tnum",
                            shadow = textShadow
                        ),
                        color = palette.accent,
                        maxLines = 1,
                        modifier = Modifier.alignByBaseline()
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = strings.countdownCaption,
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.alignByBaseline()
                    )
                }
            }
        }

        val activeType = dashboard.currentActivePrayer
        if (activeType != null && dashboard.currentPrayerEnd != null) {
            val activeName = strings.prayerName(activeType)
            val endRem = TimeFormatters.formatCountdownHms(dashboard.currentPrayerRemaining)
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(palette.accent.copy(alpha = if (palette.isDark) 0.20f else 0.12f))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(palette.accent)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "$activeName · ${strings.endsInPrefix} $endRem",
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/** A ring that fills as the next prayer approaches, with the prayer's icon in the middle. */
@Composable
private fun PrayerProgressRing(
    progress: Float,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    val palette = LocalMeeqatPalette.current
    Box(
        modifier = modifier.drawWithCache {
            val stroke = 5.dp.toPx()
            val inset = stroke / 2f + 1.dp.toPx()
            val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
            val topLeft = Offset(inset, inset)
            val center = Offset(size.width / 2f, size.height / 2f)
            val innerRadius = size.minDimension / 2f - stroke - 3.dp.toPx()
            val arcBrush = Brush.sweepGradient(
                listOf(palette.accentSecondary, palette.accent, palette.accentTertiary, palette.accentSecondary),
                center = center
            )
            val innerBrush = Brush.radialGradient(
                listOf(
                    palette.accent.copy(alpha = if (palette.isDark) 0.28f else 0.16f),
                    palette.accent.copy(alpha = 0.04f)
                ),
                center = center,
                radius = innerRadius.coerceAtLeast(1f)
            )
            val track = palette.accent.copy(alpha = if (palette.isDark) 0.20f else 0.14f)
            val sweep = 360f * progress
            val angle = Math.toRadians((sweep - 90f).toDouble())
            val ringRadius = arcSize.width / 2f
            val knob = Offset(
                center.x + ringRadius * cos(angle).toFloat(),
                center.y + ringRadius * sin(angle).toFloat()
            )
            onDrawBehind {
                drawCircle(innerBrush, radius = innerRadius, center = center)
                drawArc(
                    color = track,
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = stroke)
                )
                // Rotate so the sweep gradient's seam sits at the top, where the arc starts.
                rotate(-90f, pivot = center) {
                    drawArc(
                        brush = arcBrush,
                        startAngle = 0f,
                        sweepAngle = sweep.coerceAtLeast(0.5f),
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                    )
                }
                drawCircle(Color.White.copy(alpha = 0.9f), radius = stroke * 0.42f, center = knob)
            }
        },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = palette.accent,
            modifier = Modifier.size(30.dp)
        )
    }
}

private fun prayerIcon(type: PrayerType): ImageVector = when (type) {
    PrayerType.TAHAJJUD, PrayerType.ISLAMIC_MIDNIGHT -> Icons.Rounded.Bedtime
    PrayerType.FAJR, PrayerType.SUNRISE -> Icons.Rounded.WbTwilight
    PrayerType.NISF_UN_NAHAR, PrayerType.ZUHR -> Icons.Rounded.LightMode
    PrayerType.ASR -> Icons.Rounded.WbSunny
    PrayerType.SUNSET, PrayerType.IFTAR, PrayerType.MAGHRIB -> Icons.Rounded.WbTwilight
    PrayerType.ISHA -> Icons.Rounded.NightsStay
}


@Composable
private fun PrayerTimingRowCard(
    entry: PrayerTimeEntry,
    isFeatured: Boolean,
    activeRemaining: Duration?,
    use24Hour: Boolean,
    language: AppLanguageOption,
    isMarkedPrayed: Boolean,
    canMarkPrayed: Boolean,
    onTogglePrayed: () -> Unit,
    onToggleReminder: () -> Unit
) {
    val palette = LocalMeeqatPalette.current
    val strings = LocalMeeqatStrings.current
    val primaryLabel = remember(entry.type, entry.displayNameOverrideEn, entry.displayNameOverrideUr, language) {
        strings.prayerName(
            entry.type,
            entry.displayNameOverrideEn,
            entry.displayNameOverrideUr
        )
    }
    val startFormatted = remember(entry.dateTime, use24Hour, language) {
        TimeFormatters.formatTime(
            dateTime = entry.dateTime,
            use24Hour = use24Hour,
            language = language
        )
    }
    val endFormatted = remember(entry.endDateTime, use24Hour, language) {
        entry.endDateTime?.let {
            TimeFormatters.formatTime(dateTime = it, use24Hour = use24Hour, language = language)
        }
    }

    val bellTint by animateColorAsState(
        targetValue = if (entry.reminderEnabled) palette.accent else palette.textSecondary,
        animationSpec = tween(250),
        label = "bellTint"
    )

    val textShadow = remember(palette.isDark) {
        if (palette.isDark) {
            Shadow(
                color = Color.Black.copy(alpha = 0.50f),
                offset = Offset(0f, 1f),
                blurRadius = 4f
            )
        } else {
            null
        }
    }

    val a11yDescription = remember(primaryLabel, startFormatted, endFormatted, isMarkedPrayed, language) {
        buildString {
            append(primaryLabel).append(", ").append(startFormatted)
            if (endFormatted != null) append(", ").append(strings.endsAtPrefix).append(" ").append(endFormatted)
            if (isMarkedPrayed) append(", ").append(strings.prayedDoneLabel)
        }
    }

    Box(modifier = Modifier.fillMaxWidth()) {
        GlassSurface(
            modifier = Modifier
                .semantics { contentDescription = a11yDescription },
            // Capsules, like the tab bar's pills. The next/current prayer is lit like the open
            // tab (a light accent wash, the accent in its rim); a prayed one has a green rim.
            capsule = true,
            borderColor = when {
                isMarkedPrayed -> palette.successGlow.copy(alpha = 0.7f)
                isFeatured -> palette.accent.copy(alpha = 0.6f)
                else -> null
            },
            fillTint = if (isFeatured) palette.accent.copy(alpha = if (palette.isDark) 0.20f else 0.12f) else null,
            contentPadding = if (isFeatured) {
                PaddingValues(start = 8.dp, end = 4.dp, top = 8.dp, bottom = 8.dp)
            } else {
                PaddingValues(start = 8.dp, end = 4.dp, top = 4.dp, bottom = 4.dp)
            }
            // No row-wide onClick: reminders toggle only via the bell, so a stray tap
            // while scrolling can no longer switch an alarm on or off.
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (canMarkPrayed) {
                    Checkbox(
                        checked = isMarkedPrayed,
                        onCheckedChange = { onTogglePrayed() },
                        colors = CheckboxDefaults.colors(
                            checkedColor = palette.successGlow,
                            uncheckedColor = if (isFeatured) {
                                palette.accent.copy(alpha = 0.85f)
                            } else {
                                palette.textMuted.copy(alpha = 0.7f)
                            },
                            checkmarkColor = palette.textOnAccent
                        ),
                        modifier = Modifier
                            .size(44.dp)
                            .semantics {
                                contentDescription = "${strings.markPrayedLabel}: $primaryLabel"
                            }
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .padding(horizontal = 18.dp)
                            .size(if (isFeatured) 8.dp else 6.dp)
                            .clip(CircleShape)
                            .background(
                                if (isFeatured) palette.accent else palette.textMuted.copy(alpha = 0.35f)
                            )
                    )
                }

                Spacer(modifier = Modifier.width(4.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Text(
                            text = primaryLabel,
                            style = MaterialTheme.typography.titleMedium.copy(
                                // Prayer names read at a glance: noticeably larger than before.
                                fontSize = if (isFeatured) 18.sp else 16.5.sp,
                                fontWeight = if (isFeatured) FontWeight.Bold else FontWeight.SemiBold,
                                shadow = textShadow
                            ),
                            color = palette.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (entry.isCurrent) {
                            Text(
                                text = strings.nowBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.accent
                            )
                        } else if (isFeatured && entry.isNextPrayer) {
                            Text(
                                text = strings.nextBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.accent
                            )
                        }
                    }

                    if (activeRemaining != null) {
                        Text(
                            text = "${strings.endsInPrefix} ${TimeFormatters.formatCountdownHms(activeRemaining)}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.5.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            color = palette.accent
                        )
                    }
                }

                // Start Time + End Time beside it
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = startFormatted,
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontSize = if (isFeatured) 17.5.sp else 15.5.sp,
                            fontWeight = if (isFeatured) FontWeight.ExtraBold else FontWeight.Bold,
                            fontFeatureSettings = "tnum",
                            shadow = textShadow
                        ),
                        color = if (isFeatured) palette.accent else palette.textPrimary
                    )
                    if (endFormatted != null) {
                        Text(
                            text = "${strings.endsAtPrefix} $endFormatted",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 11.sp,
                                fontFeatureSettings = "tnum"
                            ),
                            color = palette.textMuted
                        )
                    }
                }

                IconButton(
                    onClick = onToggleReminder,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = if (entry.reminderEnabled) {
                            Icons.Rounded.NotificationsActive
                        } else {
                            Icons.Outlined.Notifications
                        },
                        contentDescription = "${strings.prayerRemindersTitle}: $primaryLabel",
                        tint = bellTint,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

/** The three makruh windows as equal columns: after sunrise · zawal · before sunset. */
@Composable
private fun ProhibitedTimesGrid(
    windows: List<ProhibitedTimeWindow>,
    use24Hour: Boolean,
    language: AppLanguageOption
) {
    val palette = LocalMeeqatPalette.current
    val strings = LocalMeeqatStrings.current
    if (windows.isEmpty()) return

    // A soft red marks these as times to avoid prayer: muted brick on light themes, gentle coral on dark.
    val prohibitedRed = if (palette.isDark) Color(0xFFFF9C94) else Color(0xFFB83A3A)
    val windowTitleTone = remember(palette, prohibitedRed) { lerp(palette.textPrimary, prohibitedRed, 0.45f) }

    GlassSurface(
        cornerRadius = 30.dp,
        contentPadding = PaddingValues(12.dp)
    ) {
        Text(
            text = strings.bracketProhibitedTitle,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = prohibitedRed,
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            windows.forEach { window ->
                val startStr = remember(window.start, use24Hour, language) {
                    TimeFormatters.formatTime(window.start, use24Hour, language)
                }
                val endStr = remember(window.end, use24Hour, language) {
                    TimeFormatters.formatTime(window.end, use24Hour, language)
                }
                val title = strings.prohibitedTitle(window.type)
                val tone = if (window.isActive) palette.warningAccent else palette.textPrimary
                GlassSurface(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .semantics {
                            contentDescription = "$title, $startStr – $endStr"
                        },
                    cornerRadius = 22.dp,
                    borderColor = if (window.isActive) palette.warningAccent.copy(alpha = 0.7f) else null,
                    fillTint = if (window.isActive) palette.warningAccent.copy(alpha = if (palette.isDark) 0.20f else 0.12f) else null,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = if (window.isActive) palette.warningAccent else windowTitleTone,
                            textAlign = TextAlign.Center,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = startStr,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontFeatureSettings = "tnum"
                            ),
                            color = tone,
                            maxLines = 1
                        )
                        Text(
                            text = "– $endStr",
                            style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                            color = palette.textMuted,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}


@Composable
private fun MashallahCelebrationPopup(
    streakDays: Int,
    onDismiss: () -> Unit
) {
    val palette = LocalMeeqatPalette.current
    val strings = LocalMeeqatStrings.current

    GlassSurface(
        cornerRadius = 30.dp,
        borderColor = palette.successGlow.copy(alpha = 0.7f),
        // The app's frost with a faint green wash.
        fillTint = palette.successGlow.copy(alpha = 0.10f),
        contentPadding = PaddingValues(24.dp),
        onClick = onDismiss
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(CircleShape)
                    .background(palette.successGlow.copy(alpha = 0.22f))
                    .border(1.5.dp, palette.successGlow, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Celebration,
                    contentDescription = null,
                    tint = palette.ramadanAccent,
                    modifier = Modifier.size(32.dp)
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = strings.mashallahTitle,
                style = MaterialTheme.typography.headlineLarge,
                color = palette.ramadanAccent,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = String.format(strings.mashallahStreakFormat, streakDays),
                style = MaterialTheme.typography.bodyLarge,
                color = palette.textPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(14.dp))
            FrostChip(
                label = strings.mashallahDismissLabel,
                selected = true,
                onClick = onDismiss
            )
        }
    }
}

@Composable
private fun PermissionHintCard(
    notificationMissing: Boolean,
    exactAlarmMissing: Boolean,
    onRequestNotifications: () -> Unit,
    onRequestExactAlarm: () -> Unit
) {
    val palette = LocalMeeqatPalette.current
    val strings = LocalMeeqatStrings.current

    GlassSurface(
        cornerRadius = 26.dp,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Alarm,
                contentDescription = null,
                tint = palette.warningAccent,
                modifier = Modifier.size(18.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = when {
                        notificationMissing -> strings.allowNotifTitle
                        exactAlarmMissing -> strings.allowExactTitle
                        else -> ""
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.textPrimary
                )
                Text(
                    text = when {
                        notificationMissing -> strings.allowNotifDesc
                        exactAlarmMissing -> strings.allowExactDesc
                        else -> ""
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary
                )
            }
            TextButton(
                onClick = if (notificationMissing) onRequestNotifications else onRequestExactAlarm
            ) {
                Text(
                    text = strings.allowLabel,
                    color = palette.accent,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun StreakDetailsDialog(
    streakDays: Int,
    todayCompletedCount: Int,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)

    val palette = LocalMeeqatPalette.current
    val strings = LocalMeeqatStrings.current

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = if (palette.isDark) 0.66f else 0.46f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.Center
    ) {
        GlassSurface(
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .widthIn(max = 420.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                ),
            cornerRadius = 30.dp,
            borderColor = palette.accentTertiary.copy(alpha = 0.7f),
            // Nearly opaque panel frost, so the streak reads clearly over the dimmed screen,
            // with a faint wash of the streak's colour.
            panel = true,
            fillTint = palette.accentTertiary.copy(alpha = 0.06f),
            contentPadding = PaddingValues(24.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(88.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(
                                    palette.accentTertiary.copy(alpha = 0.34f),
                                    palette.accentTertiary.copy(alpha = 0.12f)
                                )
                            )
                        )
                        .border(1.5.dp, palette.accentTertiary.copy(alpha = 0.78f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocalFlorist,
                        contentDescription = strings.streakModalTitle,
                        tint = palette.accentTertiary,
                        modifier = Modifier.size(56.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = strings.streakModalTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.accentTertiary,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = String.format(strings.streakModalCurrentDaysFormat, streakDays),
                    style = MaterialTheme.typography.displayMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontFeatureSettings = "tnum"
                    ),
                    color = palette.textPrimary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(6.dp))

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(palette.accent.copy(alpha = if (palette.isDark) 0.20f else 0.12f))
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = String.format(strings.streakModalTodayCountFormat, todayCompletedCount),
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        color = palette.accent,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = if (streakDays > 0) {
                        strings.streakModalMotivationActive
                    } else {
                        strings.streakModalMotivationZero
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = palette.textSecondary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(18.dp))

                FrostChip(
                    label = strings.streakModalDismiss,
                    selected = true,
                    onClick = onDismiss
                )
            }
        }
    }
}
