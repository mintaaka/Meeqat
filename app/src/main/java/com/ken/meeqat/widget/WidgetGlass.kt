package com.ken.meeqat.widget

import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceModifier
import androidx.glance.ImageProvider
import androidx.glance.action.Action
import androidx.glance.action.clickable
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.ken.meeqat.R
import com.ken.meeqat.domain.model.UserPreferences
import com.ken.meeqat.ui.theme.MeeqatPalette
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Bumped every time the app asks the widgets to refresh. Widgets read their data inside the
 * composition keyed on this, so a running widget session reloads instead of redrawing old data.
 */
internal object WidgetRefreshSignal {
    private val _ticks = MutableStateFlow(0L)
    val ticks: StateFlow<Long> = _ticks.asStateFlow()

    fun bump() {
        _ticks.update { it + 1 }
    }
}

/**
 * How see-through widget glass is: 0 = fully frosted, 1 = clear. Fixed at the app's light frost
 * (there is no transparency setting any more), so widgets match the in-app glass.
 */
private const val WIDGET_GLASS_CLARITY = 0.5f

/** Colours and glass levels for one widget, from the theme. */
internal data class WidgetLook(
    val palette: MeeqatPalette,
    val glassColor: Color,
    val glassAlpha: Float,
    val tileAlpha: Float,
    val highlightAlpha: Float,
    val wash: Bitmap?
) {
    val isDark: Boolean get() = palette.isDark
    val textPrimary: Color get() = palette.textPrimary
    val textSecondary: Color get() = palette.textSecondary
    val textMuted: Color get() = palette.textMuted
    val accent: Color get() = palette.accent
    val success: Color get() = palette.successGlow
    val frameRes: Int
        get() = if (isDark) R.drawable.widget_glass_frame_dark else R.drawable.widget_glass_frame_light
}

private fun mix(start: Float, stop: Float, fraction: Float): Float = start + (stop - start) * fraction

internal fun widgetLook(context: Context, prefs: UserPreferences): WidgetLook {
    val palette = WidgetGlassRenderer.resolvePalette(context, prefs.themeOption)
    val clear = WIDGET_GLASS_CLARITY
    val dark = palette.isDark
    val glassColor = if (dark) {
        lerp(palette.backgroundBottom, Color.Black, 0.35f)
    } else {
        lerp(palette.backgroundTop, Color.White, 0.55f)
    }
    // The tone wash needs rounded clipping, which widgets only get from Android 12.
    val wash = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val washAlpha = if (dark) 0.30f else 0.22f
        WidgetGlassRenderer.cached(listOf("wash", palette, washAlpha)) {
            WidgetGlassRenderer.renderToneWash(palette, washAlpha)
        }
    } else {
        null
    }
    return WidgetLook(
        palette = palette,
        glassColor = glassColor,
        glassAlpha = if (dark) mix(0.80f, 0.26f, clear) else mix(0.74f, 0.16f, clear),
        tileAlpha = if (dark) mix(0.16f, 0.09f, clear) else mix(0.58f, 0.30f, clear),
        highlightAlpha = if (dark) 0.32f else 0.24f,
        wash = wash
    )
}

/** The see-through glass card every Meeqat widget sits on. */
@Composable
internal fun GlassWidgetCard(
    look: WidgetLook,
    onClick: Action? = null,
    contentPadding: Dp = 12.dp,
    content: @Composable () -> Unit
) {
    val base = GlanceModifier
        .fillMaxSize()
        .appWidgetBackground()
        .cornerRadius(24.dp)
        .background(
            ImageProvider(R.drawable.widget_glass_fill),
            look.glassAlpha,
            ContentScale.FillBounds,
            ColorFilter.tint(ColorProvider(look.glassColor))
        )
    Box(modifier = if (onClick != null) base.clickable(onClick) else base) {
        if (look.wash != null) {
            Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .cornerRadius(24.dp)
                    .background(ImageProvider(look.wash))
            ) {}
        }
        Box(modifier = GlanceModifier.fillMaxSize().background(ImageProvider(look.frameRes))) {}
        Box(modifier = GlanceModifier.fillMaxSize().padding(contentPadding)) {
            content()
        }
    }
}

/** A rounded glass tile inside a widget. */
@Composable
internal fun GlassTile(
    look: WidgetLook,
    modifier: GlanceModifier = GlanceModifier,
    tint: Color = Color.White,
    alpha: Float = look.tileAlpha,
    outline: Color? = null,
    pill: Boolean = false,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier.background(
            ImageProvider(if (pill) R.drawable.widget_pill_fill else R.drawable.widget_tile_fill),
            alpha,
            ContentScale.FillBounds,
            ColorFilter.tint(ColorProvider(tint))
        ),
        contentAlignment = contentAlignment
    ) {
        if (outline != null && !pill) {
            Box(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(
                        ImageProvider(R.drawable.widget_tile_frame),
                        1f,
                        ContentScale.FillBounds,
                        ColorFilter.tint(ColorProvider(outline))
                    )
            ) {}
        }
        content()
    }
}

@Composable
internal fun WidgetText(
    text: String,
    color: Color,
    size: TextUnit,
    modifier: GlanceModifier = GlanceModifier,
    weight: FontWeight = FontWeight.Normal,
    maxLines: Int = 1,
    align: TextAlign? = null
) {
    Text(
        text = text,
        style = TextStyle(
            color = ColorProvider(color),
            fontSize = size,
            fontWeight = weight,
            textAlign = align
        ),
        maxLines = maxLines,
        modifier = modifier
    )
}

/** Shown when a widget cannot load its data; a tap opens the app. */
@Composable
internal fun WidgetMessage(look: WidgetLook, message: String, onClick: Action) {
    GlassWidgetCard(look = look, onClick = onClick) {
        Column(
            modifier = GlanceModifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            WidgetText(
                text = message,
                color = look.textSecondary,
                size = 12.sp,
                weight = FontWeight.Medium,
                maxLines = 2,
                align = TextAlign.Center
            )
        }
    }
}
