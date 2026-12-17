package com.ken.meeqat.widget

import android.content.Context
import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.actionStartActivity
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
import com.ken.meeqat.AppContainer
import com.ken.meeqat.MainActivity
import com.ken.meeqat.MeeqatApplication
import com.ken.meeqat.data.prayer.SunMoonCalculator
import com.ken.meeqat.domain.model.AppLanguageOption
import com.ken.meeqat.domain.model.UserPreferences
import com.ken.meeqat.ui.components.TimeFormatters
import com.ken.meeqat.ui.i18n.MeeqatStrings
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.time.ZonedDateTime
import kotlin.math.roundToInt

class MoonSunWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = MoonSunWidget()
}

private data class MoonSunWidgetState(
    val look: WidgetLook,
    val moonBitmap: Bitmap,
    val sunBitmap: Bitmap,
    val phaseName: String,
    val illumination: String,
    val moonrise: String,
    val moonset: String,
    val sunrise: String,
    val sunset: String,
    val dayLength: String?
)

class MoonSunWidget : GlanceAppWidget() {

    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val container = (context.applicationContext as MeeqatApplication).container
        val firstPrefs = container.preferencesRepository.preferencesFlow.first()
        val firstState = withContext(Dispatchers.Default) {
            runCatching { loadMoonSunState(context, container, firstPrefs) }.getOrNull()
        }

        provideContent {
            val tick by WidgetRefreshSignal.ticks.collectAsState()
            val prefs by container.preferencesRepository.preferencesFlow.collectAsState(initial = firstPrefs)
            val state by produceState(initialValue = firstState, tick, prefs) {
                value = withContext(Dispatchers.Default) {
                    runCatching { loadMoonSunState(context, container, prefs) }.getOrNull()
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
                MoonSunWidgetContent(current)
            }
        }
    }
}

private fun loadMoonSunState(
    context: Context,
    container: AppContainer,
    prefs: UserPreferences
): MoonSunWidgetState {
    val strings = MeeqatStrings.forLanguage(prefs.language)
    val look = widgetLook(context, prefs)
    val location = container.locationRepository.resolveActiveLocation(prefs)
    val now = container.timeProvider.now()
    val localDate = now.atZone(location.zoneId).toLocalDate()
    val sunMoon = SunMoonCalculator.calculate(
        now = now,
        date = localDate,
        latitude = location.latitude,
        longitude = location.longitude,
        zoneId = location.zoneId
    )

    fun fmt(dateTime: ZonedDateTime?): String =
        dateTime?.let { TimeFormatters.formatTime(it, prefs.use24HourFormat, prefs.language) } ?: "--:--"

    val percent = (sunMoon.illuminationFraction.coerceIn(0.0, 1.0) * 100).roundToInt()
    // Drawn to the nearest percent, so the same moon is reused until it visibly changes.
    val litFraction = percent / 100.0
    return MoonSunWidgetState(
        look = look,
        moonBitmap = WidgetGlassRenderer.cached(listOf("moon", percent, sunMoon.isWaxing, look.palette)) {
            WidgetGlassRenderer.renderMoonPhaseBitmap(
                fraction = litFraction,
                isWaxing = sunMoon.isWaxing,
                palette = look.palette
            )
        },
        sunBitmap = WidgetGlassRenderer.cached(listOf("sun", look.palette)) {
            WidgetGlassRenderer.renderSunIconBitmap(look.palette)
        },
        phaseName = if (prefs.language == AppLanguageOption.URDU) sunMoon.phaseNameUr else sunMoon.phaseNameEn,
        illumination = "${strings.moonIlluminationLabel} $percent%",
        moonrise = fmt(sunMoon.moonrise),
        moonset = fmt(sunMoon.moonset),
        sunrise = fmt(sunMoon.sunrise),
        sunset = fmt(sunMoon.sunset),
        dayLength = sunMoon.dayLength?.let { "${strings.dayLengthLabel} ${strings.formatHoursMinutes(it.toMinutes())}" }
    )
}

@Composable
private fun MoonSunWidgetContent(state: MoonSunWidgetState) {
    val look = state.look
    val compact = LocalSize.current.height < 140.dp
    GlassWidgetCard(
        look = look,
        onClick = actionStartActivity<MainActivity>(),
        contentPadding = if (compact) 10.dp else 12.dp
    ) {
        Column(
            modifier = GlanceModifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Moon: phase, how much is lit, rise and set
            CelestialRow(
                look = look,
                image = state.moonBitmap,
                imageSize = if (compact) 30.dp else 38.dp,
                title = state.phaseName,
                subtitle = state.illumination,
                rise = state.moonrise,
                set = state.moonset,
                compact = compact
            )
            Spacer(modifier = GlanceModifier.height(if (compact) 6.dp else 8.dp))
            // Sun: rise, set and length of the day, on a tile
            GlassTile(
                look = look,
                modifier = GlanceModifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = if (compact) 4.dp else 6.dp)
            ) {
                CelestialRow(
                    look = look,
                    image = state.sunBitmap,
                    imageSize = if (compact) 22.dp else 26.dp,
                    title = null,
                    subtitle = state.dayLength,
                    rise = state.sunrise,
                    set = state.sunset,
                    compact = compact
                )
            }
        }
    }
}

@Composable
private fun CelestialRow(
    look: WidgetLook,
    image: Bitmap,
    imageSize: androidx.compose.ui.unit.Dp,
    title: String?,
    subtitle: String?,
    rise: String,
    set: String,
    compact: Boolean
) {
    Row(
        modifier = GlanceModifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            provider = ImageProvider(image),
            contentDescription = title,
            modifier = GlanceModifier.size(imageSize)
        )
        Spacer(modifier = GlanceModifier.width(8.dp))
        Column(modifier = GlanceModifier.defaultWeight()) {
            if (title != null) {
                WidgetText(
                    text = title,
                    color = look.accent,
                    size = if (compact) 11.sp else 12.sp,
                    weight = FontWeight.Bold
                )
            }
            WidgetText(
                text = "↑ $rise   ↓ $set",
                color = look.textPrimary,
                size = if (compact) 10.sp else 11.sp,
                weight = FontWeight.Medium
            )
            if (subtitle != null && !(compact && title != null)) {
                WidgetText(
                    text = subtitle,
                    color = look.textMuted,
                    size = 10.sp
                )
            }
        }
    }
}
