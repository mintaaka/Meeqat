package com.ken.meeqat.widget

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.TextAlign
import com.ken.meeqat.MainActivity
import com.ken.meeqat.MeeqatApplication
import com.ken.meeqat.data.tasbih.TasbihCounterEngine
import com.ken.meeqat.data.tasbih.TasbihStoreState
import com.ken.meeqat.domain.model.UserPreferences
import com.ken.meeqat.ui.i18n.MeeqatStrings
import kotlinx.coroutines.flow.first

class TasbihGlanceWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TasbihGlanceWidget()
}

/** One bead: +1 on the active tasbih. */
class TasbihWidgetIncrementAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val repo = (context.applicationContext as MeeqatApplication).container.tasbihRepository
        repo.ensureBuiltInDhikrPresets()
        val store = repo.tasbihStateFlow.first()
        val activeId = store.items.firstOrNull { it.id == store.activeId }?.id
            ?: store.items.firstOrNull()?.id
            ?: return
        repo.incrementBeads(activeId, steps = 1)
    }
}

class TasbihWidgetResetAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val repo = (context.applicationContext as MeeqatApplication).container.tasbihRepository
        val store = repo.tasbihStateFlow.first()
        val activeId = store.items.firstOrNull { it.id == store.activeId }?.id
            ?: store.items.firstOrNull()?.id
            ?: return
        repo.resetCurrentCycle(activeId)
    }
}

private data class TasbihWidgetState(
    val look: WidgetLook,
    val ring: Bitmap,
    val title: String,
    val dhikr: String,
    val count: String,
    val target: String,
    val summary: String,
    val resetLabel: String
)

class TasbihGlanceWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val container = (context.applicationContext as MeeqatApplication).container
        container.tasbihRepository.ensureBuiltInDhikrPresets()
        val firstPrefs = container.preferencesRepository.preferencesFlow.first()
        val firstStore = container.tasbihRepository.tasbihStateFlow.first()

        provideContent {
            // Counts, presets and settings are read live, so every tap shows at once.
            val tick by WidgetRefreshSignal.ticks.collectAsState()
            val prefs by container.preferencesRepository.preferencesFlow.collectAsState(initial = firstPrefs)
            val store by container.tasbihRepository.tasbihStateFlow.collectAsState(initial = firstStore)
            val state = remember(prefs, store, tick) { buildTasbihWidgetState(context, prefs, store) }
            TasbihWidgetContent(state)
        }
    }
}

private fun buildTasbihWidgetState(
    context: Context,
    prefs: UserPreferences,
    store: TasbihStoreState
): TasbihWidgetState {
    val strings = MeeqatStrings.forLanguage(prefs.language)
    val look = widgetLook(context, prefs)
    val active = store.items.firstOrNull { it.id == store.activeId } ?: store.items.firstOrNull()
    val phases = active?.phases.orEmpty()
    val phaseIndex = active?.currentPhaseIndex?.coerceIn(0, (phases.size - 1).coerceAtLeast(0)) ?: 0
    val phase = phases.getOrNull(phaseIndex)

    val part = if (phases.size > 1) "  ·  ${phaseIndex + 1}/${phases.size}" else ""
    val dhikr = when {
        phase == null -> ""
        phase.arabicText.isNotBlank() && phase.arabicText.length <= 30 -> phase.arabicText
        phase.transliteration.isNotBlank() -> phase.transliteration
        else -> phase.arabicText
    }
    val target = phase?.targetCount?.takeIf { it > 0 }
    val cycleText = if (active != null && phases.size > 1) {
        val done = TasbihCounterEngine.completedInCycle(active)
        val total = TasbihCounterEngine.totalCycleTarget(active)
        if (total != null) "${strings.cycleTotalLabel} $done/$total" else "${strings.cycleTotalLabel} $done"
    } else {
        null
    }
    val lifetimeText = "${strings.lifetimeTotalLabel} ${active?.lifetimeCount ?: 0L}"

    return TasbihWidgetState(
        look = look,
        ring = WidgetGlassRenderer.cached(listOf("tasbih_ring", look.palette, prefs.tasbihBeadStyle)) {
            WidgetGlassRenderer.renderTasbihRingBitmap(look.palette, prefs.tasbihBeadStyle, sizePx = 240)
        },
        title = (active?.name ?: strings.dhikrTitle) + part,
        dhikr = dhikr,
        count = (active?.currentPhaseCount ?: 0).toString(),
        target = if (target != null) "/ $target" else strings.widgetTapToCount,
        summary = listOfNotNull(cycleText, lifetimeText).joinToString("  ·  "),
        resetLabel = "↺ ${strings.resetCycle}"
    )
}

@Composable
private fun TasbihWidgetContent(state: TasbihWidgetState) {
    val look = state.look
    val size = LocalSize.current
    val ringSize = minOf(size.height - 24.dp, size.width * 0.46f).coerceAtLeast(64.dp)
    val countSize = (ringSize.value * 0.2f).coerceIn(16f, 30f).sp
    val increment = actionRunCallback<TasbihWidgetIncrementAction>()

    GlassWidgetCard(look = look) {
        Row(
            modifier = GlanceModifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Name, dhikr and totals; tapping here also counts
            Column(
                modifier = GlanceModifier
                    .defaultWeight()
                    .fillMaxHeight()
                    .clickable(increment),
                verticalAlignment = Alignment.CenterVertically
            ) {
                WidgetText(
                    text = state.title,
                    color = look.accent,
                    size = 12.sp,
                    weight = FontWeight.Bold
                )
                if (state.dhikr.isNotBlank()) {
                    Spacer(modifier = GlanceModifier.height(4.dp))
                    WidgetText(
                        text = state.dhikr,
                        color = look.textPrimary,
                        size = 16.sp,
                        weight = FontWeight.Medium
                    )
                }
                Spacer(modifier = GlanceModifier.height(2.dp))
                WidgetText(
                    text = state.summary,
                    color = look.textMuted,
                    size = 10.sp
                )
                Spacer(modifier = GlanceModifier.height(8.dp))
                GlassTile(
                    look = look,
                    modifier = GlanceModifier
                        .clickable(actionRunCallback<TasbihWidgetResetAction>())
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    pill = true
                ) {
                    WidgetText(
                        text = state.resetLabel,
                        color = look.textSecondary,
                        size = 10.sp,
                        weight = FontWeight.Medium
                    )
                }
            }

            Spacer(modifier = GlanceModifier.width(8.dp))

            // The bead loop with the count in the middle: tap = +1
            Box(
                modifier = GlanceModifier
                    .size(ringSize)
                    .clickable(increment),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    provider = ImageProvider(state.ring),
                    contentDescription = state.target,
                    modifier = GlanceModifier.size(ringSize)
                )
                Column(
                    modifier = GlanceModifier.padding(bottom = ringSize * (TASBIH_RING_CENTER_SHIFT * 2f)),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    WidgetText(
                        text = state.count,
                        color = look.accent,
                        size = countSize,
                        weight = FontWeight.Bold,
                        align = TextAlign.Center
                    )
                    WidgetText(
                        text = state.target,
                        color = look.textSecondary,
                        size = 10.sp,
                        weight = FontWeight.Medium,
                        align = TextAlign.Center
                    )
                }
            }
        }
    }
}
