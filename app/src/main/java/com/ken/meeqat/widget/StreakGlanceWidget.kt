package com.ken.meeqat.widget

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.TextAlign
import com.ken.meeqat.AppContainer
import com.ken.meeqat.MainActivity
import com.ken.meeqat.MeeqatApplication
import com.ken.meeqat.domain.model.AppLanguageOption
import com.ken.meeqat.domain.model.PrayerStreakPolicy
import com.ken.meeqat.domain.model.PrayerType
import com.ken.meeqat.domain.model.UserPreferences
import com.ken.meeqat.ui.i18n.MeeqatStrings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

class StreakGlanceWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = StreakGlanceWidget()
}

private data class StreakPrayerPill(
    val type: PrayerType,
    val letter: String,
    val done: Boolean
)

private data class StreakWidgetState(
    val look: WidgetLook,
    val flower: Bitmap,
    val title: String,
    val daysText: String,
    val todayText: String,
    val allDone: Boolean,
    val pills: List<StreakPrayerPill>
)

class StreakGlanceWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val container = (context.applicationContext as MeeqatApplication).container
        val firstPrefs = container.preferencesRepository.preferencesFlow.first()
        val firstState = withContext(Dispatchers.Default) {
            runCatching { loadStreakWidgetState(context, container, firstPrefs) }.getOrNull()
        }

        provideContent {
            val tick by WidgetRefreshSignal.ticks.collectAsState()
            val prefs by container.preferencesRepository.preferencesFlow.collectAsState(initial = firstPrefs)
            val state by produceState(initialValue = firstState, tick, prefs) {
                value = withContext(Dispatchers.Default) {
                    runCatching { loadStreakWidgetState(context, container, prefs) }.getOrNull()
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
                StreakWidgetContent(current)
            }
        }
    }
}

private fun loadStreakWidgetState(
    context: Context,
    container: AppContainer,
    prefs: UserPreferences
): StreakWidgetState {
    val strings = MeeqatStrings.forLanguage(prefs.language)
    val look = widgetLook(context, prefs)
    val location = container.locationRepository.resolveActiveLocation(prefs)
    val today = container.timeProvider.today(location.zoneId)
    val doneToday = if (prefs.completedPrayersDateIso == today.toString()) {
        prefs.completedPrayersForDate
    } else {
        emptySet()
    }
    val streakDays = PrayerStreakPolicy.effectiveStreak(
        storedStreak = prefs.prayerStreakDays,
        lastCompletedFullDayIso = prefs.lastCompletedFullDayIso,
        today = today
    )
    val pills = PrayerType.obligatoryOrder.map { type ->
        val name = strings.prayerName(type)
        StreakPrayerPill(
            type = type,
            // Urdu names are short, and عصر / عشاء share a first letter, so Urdu shows the whole name.
            letter = if (prefs.language == AppLanguageOption.URDU) name else name.take(1).uppercase(),
            done = type in doneToday
        )
    }
    return StreakWidgetState(
        look = look,
        flower = WidgetGlassRenderer.cached(listOf("flower", look.palette)) {
            WidgetGlassRenderer.renderFlowerBitmap(look.palette, sizePx = 96)
        },
        title = strings.widgetStreakTitle,
        daysText = String.format(strings.widgetStreakDaysFormat, streakDays),
        todayText = String.format(strings.widgetTodayFormat, doneToday.size),
        allDone = doneToday.size >= PrayerType.obligatoryOrder.size,
        pills = pills
    )
}

@Composable
private fun StreakWidgetContent(state: StreakWidgetState) {
    val look = state.look
    val compact = LocalSize.current.height < 140.dp
    GlassWidgetCard(look = look, contentPadding = if (compact) 10.dp else 12.dp) {
        Column(
            modifier = GlanceModifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .clickable(actionStartActivity<MainActivity>()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        provider = ImageProvider(state.flower),
                        contentDescription = null,
                        modifier = GlanceModifier.size(if (compact) 18.dp else 22.dp)
                    )
                    Spacer(modifier = GlanceModifier.width(6.dp))
                    WidgetText(
                        text = state.title,
                        color = look.textSecondary,
                        size = 11.sp,
                        weight = FontWeight.Medium
                    )
                }
                Spacer(modifier = GlanceModifier.height(if (compact) 2.dp else 6.dp))
                WidgetText(
                    text = state.daysText,
                    color = look.accent,
                    size = if (compact) 22.sp else 26.sp,
                    weight = FontWeight.Bold,
                    align = TextAlign.Center
                )
                WidgetText(
                    text = state.todayText,
                    color = if (state.allDone) look.success else look.textPrimary,
                    size = 11.sp,
                    weight = FontWeight.Medium,
                    align = TextAlign.Center
                )
            }

            Spacer(modifier = GlanceModifier.height(if (compact) 6.dp else 10.dp))

            // One pill per daily prayer; tap to mark it prayed (or undo)
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                state.pills.forEachIndexed { index, pill ->
                    GlassTile(
                        look = look,
                        modifier = GlanceModifier
                            .defaultWeight()
                            .clickable(togglePrayerAction(pill.type))
                            .padding(vertical = if (compact) 4.dp else 6.dp),
                        tint = if (pill.done) look.success else Color.White,
                        alpha = if (pill.done) look.highlightAlpha else look.tileAlpha,
                        outline = if (pill.done) look.success else null
                    ) {
                        WidgetText(
                            text = pill.letter,
                            color = if (pill.done) look.success else look.textMuted,
                            size = if (pill.letter.length > 1) 9.sp else 11.sp,
                            weight = FontWeight.Bold,
                            align = TextAlign.Center
                        )
                    }
                    if (index < state.pills.lastIndex) {
                        Spacer(modifier = GlanceModifier.width(4.dp))
                    }
                }
            }
        }
    }
}
