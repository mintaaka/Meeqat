package com.ken.meeqat.ui.components

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import com.ken.meeqat.ui.theme.MeeqatPalette

/**
 * The app's one frosted-glass material, first made for the tab bar (after HackerTube's glass)
 * and shared by every glass section, so the whole app reads as one kind of frost:
 *
 * - a smooth, clear milky fill: near-white with a little of the theme's colour (light themes),
 *   or deep smoky glass (dark themes), with no texture;
 * - a sheen of light fading down from the top edge;
 * - a specular rim, brightest along the top where the light falls, softer underneath, plus a
 *   faint dark hairline on light themes so pale glass keeps its edge;
 * - a soft shadow, so sections float over the backdrop like the bar.
 *
 * The brushes stretch to whatever they are drawn on (their end points are left open), so one
 * brush per palette serves every size.
 */
internal object Frost {
    /** The frost's fill colour. */
    fun fill(palette: MeeqatPalette): Color =
        if (palette.isDark) {
            lerp(Color(0xFF121212), palette.backgroundBottom, 0.35f).copy(alpha = 0.80f)
        } else {
            lerp(Color(0xFFFAFAFA), palette.backgroundMid, 0.22f).copy(alpha = 0.84f)
        }

    /**
     * The same frost made nearly opaque, for dialogs and sheets that sit over a dimmed screen:
     * it keeps the frost's colour while their text stays easy to read.
     */
    fun panel(palette: MeeqatPalette): Color = fill(palette).copy(alpha = 0.96f)

    /** Light fading down from the top edge. */
    fun sheen(palette: MeeqatPalette): Brush = Brush.verticalGradient(
        0f to Color.White.copy(alpha = if (palette.isDark) 0.10f else 0.45f),
        0.55f to Color.Transparent,
        1f to Color.Transparent
    )

    /**
     * The specular rim: bright along the top, faint at the sides, softer along the bottom.
     * With a [tint] (a state colour such as done or active) the light in the rim takes that
     * colour and stays visible all round, still as glass rather than a painted outline.
     */
    fun rim(palette: MeeqatPalette, tint: Color? = null): Brush {
        val dark = palette.isDark
        if (tint == null) {
            return Brush.verticalGradient(
                0f to Color.White.copy(alpha = if (dark) 0.55f else 0.95f),
                0.5f to Color.White.copy(alpha = 0.12f),
                1f to Color.White.copy(alpha = if (dark) 0.28f else 0.60f)
            )
        }
        val light = lerp(Color.White, tint.copy(alpha = 1f), 0.6f)
        val strength = tint.alpha.coerceIn(0.35f, 1f)
        return Brush.verticalGradient(
            0f to light.copy(alpha = 0.95f * strength),
            0.5f to tint.copy(alpha = 0.40f * strength),
            1f to light.copy(alpha = 0.70f * strength)
        )
    }

    /**
     * The glossy reflection across a glass button's upper half, between [top] and [bottom]
     * (pixels): bright at the top edge, thinning towards the middle.
     */
    fun gloss(palette: MeeqatPalette, top: Float, bottom: Float): Brush = Brush.verticalGradient(
        0f to Color.White.copy(alpha = if (palette.isDark) 0.22f else 0.66f),
        0.8f to Color.White.copy(alpha = if (palette.isDark) 0.05f else 0.16f),
        1f to Color.White.copy(alpha = if (palette.isDark) 0.02f else 0.07f),
        startY = top,
        endY = bottom
    )

    /** Light gathering along a glass button's lower edge, the way a lens focuses it. */
    fun caustic(palette: MeeqatPalette, height: Float): Brush = Brush.verticalGradient(
        0f to Color.Transparent,
        0.58f to Color.Transparent,
        1f to Color.White.copy(alpha = if (palette.isDark) 0.12f else 0.34f),
        startY = 0f,
        endY = height
    )

    /** A faint dark edge on light themes (none on dark ones). */
    fun hairline(palette: MeeqatPalette): Color? =
        if (palette.isDark) null else Color.Black.copy(alpha = 0.10f)

    fun shadowColor(palette: MeeqatPalette): Color =
        Color.Black.copy(alpha = if (palette.isDark) 0.45f else 0.22f)

    /** Shadow depth for a glass section, close to the floating tab bar's. */
    val SectionElevation = 7.dp
    val BarElevation = 10.dp

    /** A glass surface inside another keeps this share of the frost, so frost doesn't pile up. */
    const val NESTED_FROST = 0.45f

    /** Pill buttons keep this share of the frost: clearer glass, with a gloss on top. */
    const val BUTTON_FROST = 0.68f
}

/** How many glass surfaces enclose this point: 0 for a section on the backdrop. */
internal val LocalGlassDepth = compositionLocalOf { 0 }
