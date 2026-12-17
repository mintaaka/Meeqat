package com.ken.meeqat.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.TextAlign
import com.ken.meeqat.AppContainer
import com.ken.meeqat.MainActivity
import com.ken.meeqat.MeeqatApplication
import com.ken.meeqat.domain.model.AppLanguageOption
import com.ken.meeqat.domain.model.PrayerType
import com.ken.meeqat.domain.model.UserPreferences
import com.ken.meeqat.ui.components.TimeFormatters
import com.ken.meeqat.ui.i18n.MeeqatStrings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

private val PRAYER_TYPE_ID_KEY = ActionParameters.Key<String>("prayer_type_id")

/** Every timing of the day, in order, as two rows of four. */
private val WIDGET_TIMINGS = listOf(
    PrayerType.TAHAJJUD,
    PrayerType.FAJR,
    PrayerType.SUNRISE,
    PrayerType.ZUHR,
    PrayerType.ASR,
    PrayerType.IFTAR,
    PrayerType.MAGHRIB,
    PrayerType.ISHA
)

class PrayerTimesWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = PrayerTimesWidget()
}

/** Tapping one of the five daily prayers on a widget marks it prayed, or unmarks it. */
class ToggleWidgetPrayerAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val prayerId = parameters[PRAYER_TYPE_ID_KEY] ?: return
        val prayerType = PrayerType.fromId(prayerId) ?: return
        if (!prayerType.isDailyObligatory) return

        val container = (context.applicationContext as MeeqatApplication).container
        val prefs = container.preferencesRepository.preferencesFlow.first()
        val location = container.locationRepository.resolveActiveLocation(prefs)
        val today = container.timeProvider.today(location.zoneId)

        container.preferencesRepository.syncDayStateIfNeeded(today)
        container.preferencesRepository.markPrayerCompleted(today, prayerType)
        MeeqatWidgetUpdater.updatePrayerAndStreakWidgets(context)
    }
}

/** Builds the action that toggles [type] as prayed from a widget. */
internal fun togglePrayerAction(type: PrayerType) =
    actionRunCallback<ToggleWidgetPrayerAction>(actionParametersOf(PRAYER_TYPE_ID_KEY to type.id))

private data class PrayerWidgetTile(
    val type: PrayerType,
    val label: String,
    val time: String,
    val isNext: Boolean,
    val isPassed: Boolean,
    val isPrayed: Boolean
)

private data class PrayerWidgetState(
    val look: WidgetLook,
    val nextLabel: String,
    val nextTime: String,
    val hijriText: String,
    val tiles: List<PrayerWidgetTile>
)

class PrayerTimesWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val container = (context.applicationContext as MeeqatApplication).container
        val firstPrefs = container.preferencesRepository.preferencesFlow.first()
        val firstState = withContext(Dispatchers.Default) {
            runCatching { loadPrayerWidgetState(context, container, firstPrefs) }.getOrNull()
        }

        provideContent {
            // Reload whenever the app refreshes widgets or a setting changes, so a running widget
            // never keeps showing old times or an old "prayed" state.
            val tick by WidgetRefreshSignal.ticks.collectAsState()
            val prefs by container.preferencesRepository.preferencesFlow.collectAsState(initial = firstPrefs)
            val state by produceState(initialValue = firstState, tick, prefs) {
                value = withContext(Dispatchers.Default) {
                    runCatching { loadPrayerWidgetState(context, container, prefs) }.getOrNull()
                } ?: value
            }

            val current = state
            if (current == null) {
                WidgetMessage(
                    look = widgetLook(context, prefs),
                    message = MeeqatStrings.forLanguage(prefs.language).widgetOpenAppHint,
                    onClick = actionStartActivity<MainActivity>()
                )
            } else {
                PrayerTimesWidgetContent(current)
            }
        }
    }
}

private fun loadPrayerWidgetState(
    context: Context,
    container: AppContainer,
    prefs: UserPreferences
): PrayerWidgetState {
    val strings = MeeqatStrings.forLanguage(prefs.language)
    val location = container.locationRepository.resolveActiveLocation(prefs)
    val now = container.timeProvider.now()
    val localDate = now.atZone(location.zoneId).toLocalDate()

    val preSchedule = container.prayerRepository.getScheduleForDate(
        date = localDate,
        location = location,
        method = prefs.calculationMethod,
        offsets = prefs.prayerOffsets,
        enabledReminders = prefs.enabledReminders,
        ishaEndsAtMidnight = prefs.ishaEndsAtMidnight
    )
    val rolledOver = !now.isBefore(preSchedule.iftarStart.toInstant())
    val hijri = container.hijriCalendarService.getHijriDate(
        gregorianDate = localDate,
        adjustmentDays = prefs.hijriAdjustmentDays,
        todayGregorian = localDate,
        cachedOnlineHijri = prefs.cachedOnlineHijri,
        rolledOverAtMaghrib = rolledOver
    )
    val dashboard = container.prayerRepository.getDashboardState(
        now = now,
        location = location,
        method = prefs.calculationMethod,
        offsets = prefs.prayerOffsets,
        enabledReminders = prefs.enabledReminders,
        isRamadan = hijri.monthNumber == 9,
        use24HourFormat = prefs.use24HourFormat,
        showExtraTimings = true,
        ishaEndsAtMidnight = prefs.ishaEndsAtMidnight
    )

    val prayedToday = if (prefs.completedPrayersDateIso == localDate.toString()) {
        prefs.completedPrayersForDate
    } else {
        emptySet()
    }
    val tiles = WIDGET_TIMINGS.mapNotNull { type ->
        val entry = dashboard.todaySchedule.items.firstOrNull { it.type == type } ?: return@mapNotNull null
        PrayerWidgetTile(
            type = type,
            label = strings.prayerName(type, entry.displayNameOverrideEn, entry.displayNameOverrideUr),
            time = TimeFormatters.formatTimeCompact(entry.dateTime, prefs.use24HourFormat),
            isNext = entry.isNextPrayer,
            isPassed = entry.isPassed,
            isPrayed = type in prayedToday
        )
    }

    val next = dashboard.nextPrayer
    val monthName = if (prefs.language == AppLanguageOption.URDU) hijri.urduMonthName else hijri.englishMonthName
    return PrayerWidgetState(
        look = widgetLook(context, prefs),
        nextLabel = String.format(
            strings.widgetNextFormat,
            strings.prayerName(next.type, next.displayNameOverrideEn, next.displayNameOverrideUr)
        ),
        nextTime = TimeFormatters.formatTime(next.dateTime, prefs.use24HourFormat, prefs.language),
        hijriText = "${hijri.day} $monthName",
        tiles = tiles
    )
}

@Composable
private fun PrayerTimesWidgetContent(state: PrayerWidgetState) {
    val look = state.look
    val compact = LocalSize.current.height < 150.dp
    val gap = if (compact) 5.dp else 6.dp
    val openApp = actionStartActivity<MainActivity>()

    GlassWidgetCard(look = look, contentPadding = if (compact) 10.dp else 12.dp) {
        Column(modifier = GlanceModifier.fillMaxSize()) {
            // Next prayer on one side, today's Hijri date on the other
            Row(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .clickable(openApp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GlassTile(
                    look = look,
                    modifier = GlanceModifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    tint = look.accent,
                    alpha = look.highlightAlpha,
                    pill = true
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        WidgetText(
                            text = state.nextLabel,
                            color = look.accent,
                            size = if (compact) 11.sp else 12.sp,
                            weight = FontWeight.Bold
                        )
                        Spacer(modifier = GlanceModifier.width(6.dp))
                        WidgetText(
                            text = state.nextTime,
                            color = look.textPrimary,
                            size = if (compact) 11.sp else 12.sp,
                            weight = FontWeight.Bold
                        )
                    }
                }
                Spacer(modifier = GlanceModifier.defaultWeight())
                WidgetText(
                    text = state.hijriText,
                    color = look.textSecondary,
                    size = 11.sp,
                    weight = FontWeight.Medium
                )
            }

            Spacer(modifier = GlanceModifier.height(gap + 2.dp))

            val rows = state.tiles.chunked(4)
            rows.forEachIndexed { rowIndex, row ->
                Row(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .defaultWeight()
                ) {
                    row.forEachIndexed { index, tile ->
                        PrayerTileCell(
                            look = look,
                            tile = tile,
                            compact = compact,
                            modifier = GlanceModifier
                                .defaultWeight()
                                .fillMaxHeight()
                        )
                        if (index < row.lastIndex) {
                            Spacer(modifier = GlanceModifier.width(gap))
                        }
                    }
                }
                if (rowIndex < rows.lastIndex) {
                    Spacer(modifier = GlanceModifier.height(gap))
                }
            }
        }
    }
}

@Composable
private fun PrayerTileCell(
    look: WidgetLook,
    tile: PrayerWidgetTile,
    compact: Boolean,
    modifier: GlanceModifier
) {
    // The five daily prayers toggle "prayed"; the other timings open the app.
    val action = if (tile.type.isDailyObligatory) {
        togglePrayerAction(tile.type)
    } else {
        actionStartActivity<MainActivity>()
    }
    val tint: Color
    val alpha: Float
    val outline: Color?
    when {
        tile.isNext -> {
            tint = look.accent
            alpha = look.highlightAlpha
            outline = look.accent
        }
        tile.isPrayed -> {
            tint = look.success
            alpha = look.highlightAlpha * 0.8f
            outline = null
        }
        else -> {
            tint = Color.White
            alpha = look.tileAlpha
            outline = null
        }
    }
    val labelColor = when {
        tile.isNext -> look.accent
        tile.isPrayed -> look.success
        tile.isPassed -> look.textMuted
        else -> look.textSecondary
    }
    val timeColor = when {
        tile.isNext -> look.accent
        tile.isPassed && !tile.isPrayed -> look.textMuted
        else -> look.textPrimary
    }

    GlassTile(
        look = look,
        modifier = modifier
            .clickable(action)
            .padding(horizontal = 2.dp, vertical = 2.dp),
        tint = tint,
        alpha = alpha,
        outline = outline
    ) {
        Column(
            verticalAlignment = Alignment.CenterVertically,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            WidgetText(
                text = (if (tile.isPrayed) "✓ " else "") + tile.label,
                color = labelColor,
                size = if (compact) 9.sp else 10.sp,
                weight = FontWeight.Medium,
                align = TextAlign.Center
            )
            WidgetText(
                text = tile.time,
                color = timeColor,
                size = if (compact) 12.sp else 14.sp,
                weight = FontWeight.Bold,
                align = TextAlign.Center
            )
        }
    }
}
