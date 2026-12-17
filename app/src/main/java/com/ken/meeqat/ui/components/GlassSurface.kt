package com.ken.meeqat.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.CornerRadius
import kotlin.math.min
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.ken.meeqat.ui.i18n.LocalMeeqatStrings
import com.ken.meeqat.ui.theme.LocalMeeqatPalette
import com.ken.meeqat.ui.theme.MeeqatPalette

/**
 * The frosted three-tone backdrop behind every screen: a vertical wash with three soft colour
 * orbs. The orbs are multi-stop radial gradients that look like blurred discs, so no
 * full-screen RenderEffect blur is needed, and nothing animates once the theme has settled.
 * The screen therefore draws a new frame only when something on it actually changes, which
 * keeps scrolling smooth at 90/120 Hz and saves battery.
 *
 * The gradients are drawn directly, not cached in an offscreen texture: on mobile (tile-based)
 * GPUs, shading them in tile memory is cheaper than reading a full-screen texture back from
 * memory every frame.
 */
@Composable
fun AnimatedLiquidBackground(
    modifier: Modifier = Modifier,
    palette: MeeqatPalette = LocalMeeqatPalette.current
) {
    // These only animate while switching themes.
    val topColor by animateColorAsState(palette.backgroundTop, tween(500), label = "bgTop")
    val midColor by animateColorAsState(palette.backgroundMid, tween(500), label = "bgMid")
    val botColor by animateColorAsState(palette.backgroundBottom, tween(500), label = "bgBot")
    val orb1Color by animateColorAsState(palette.orbPrimary, tween(500), label = "orb1")
    val orb2Color by animateColorAsState(palette.orbSecondary, tween(500), label = "orb2")
    val orb3Color by animateColorAsState(palette.orbTertiary, tween(500), label = "orb3")

    Spacer(
        modifier = modifier
            .fillMaxSize()
            .drawWithCache {
                val w = size.width
                val h = size.height
                val wash = Brush.verticalGradient(listOf(topColor, midColor, botColor))

                fun softOrb(color: Color, center: Offset, radius: Float): Brush =
                    Brush.radialGradient(
                        0f to color,
                        0.42f to color.copy(alpha = color.alpha * 0.82f),
                        0.72f to color.copy(alpha = color.alpha * 0.32f),
                        // Same hue at zero alpha, so the fade has no grey fringe.
                        1f to color.copy(alpha = 0f),
                        center = center,
                        radius = radius
                    )

                val c1 = Offset(w * 0.25f, h * 0.16f)
                val c2 = Offset(w * 0.81f, h * 0.37f)
                val c3 = Offset(w * 0.36f, h * 0.74f)
                val r1 = w * 0.78f
                val r2 = w * 0.82f
                val r3 = w * 0.86f
                val orb1 = softOrb(orb1Color, c1, r1)
                val orb2 = softOrb(orb2Color, c2, r2)
                val orb3 = softOrb(orb3Color, c3, r3)

                onDrawBehind {
                    drawRect(wash)
                    drawCircle(orb1, radius = r1, center = c1)
                    drawCircle(orb2, radius = r2, center = c2)
                    drawCircle(orb3, radius = r3, center = c3)
                }
            }
    )
}

/**
 * A glass section in the app's one frosted material ([Frost]), the same frost as the tab bar:
 * - the smooth milky frost fill, a sheen from the top and a specular rim (bright along
 *   the top, softer beneath), with a faint hairline on light themes
 * - an optional colour washed over the frost: a caller's [fillTint] or [fillBrush] (selected and
 *   active states, the tinted next-prayer and prayer cards)
 * - an optional soft accent glow in the top corner when [luminous]
 * - when tappable, a glass press: a white sheen and light rim that appear fast and fade slowly,
 *   with a gentle shrink
 *
 * A section on the backdrop floats on a soft shadow, like the tab bar. A surface inside another
 * glass surface takes a lighter frost and no shadow, so frost never piles up into a slab.
 *
 * Everything is drawn in one cached pass on the content column itself, so each surface adds a
 * single layout node and lists of glass rows stay cheap to scroll.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GlassSurface(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    /** A pill whose ends are fully round, like the tab bar ([cornerRadius] is then ignored). */
    capsule: Boolean = false,
    luminous: Boolean = false,
    @Suppress("UNUSED_PARAMETER") shimmering: Boolean = false,
    borderColor: Color? = null,
    borderBrush: Brush? = null,
    borderWidth: Dp = 1.dp,
    fillTint: Color? = null,
    fillBrush: Brush? = null,
    /** The nearly opaque frost of dialogs and popups, for text over busy content. */
    panel: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    onClick: (() -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
    onLongClickLabel: String? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = LocalMeeqatPalette.current
    val depth = LocalGlassDepth.current
    val nested = depth > 0 && !panel
    val shape: Shape = remember(cornerRadius, capsule) {
        if (capsule) RoundedCornerShape(50) else RoundedCornerShape(cornerRadius)
    }
    val isInteractive = onClick != null || onLongClick != null
    // A tappable pill is a button: clearer glass with a gloss across its top half.
    val glassButton = capsule && isInteractive && !panel

    val frostFill = remember(palette, nested, panel, glassButton) {
        val fill = if (panel) Frost.panel(palette) else Frost.fill(palette)
        val share = (if (nested) Frost.NESTED_FROST else 1f) * (if (glassButton) Frost.BUTTON_FROST else 1f)
        fill.copy(alpha = fill.alpha * share)
    }
    val frostSheen = remember(palette) { Frost.sheen(palette) }
    val hairline = if (nested) null else Frost.hairline(palette)
    // The tab bar's glass rim. A border colour (a state: done, active, selected) tints that rim
    // rather than drawing a hard coloured outline, so every surface keeps the bar's glass edge.
    val resolvedBorderBrush: Brush = borderBrush ?: remember(borderColor, palette) {
        Frost.rim(palette, tint = borderColor)
    }
    // Colour washed over the frost: the caller's brush, or its tint fading a little downwards.
    val tintWash = remember(fillTint) {
        fillTint?.let { Brush.verticalGradient(listOf(it, it.copy(alpha = it.alpha * 0.88f))) }
    }
    val wash: Brush? = fillBrush ?: tintWash
    val luminousLift = Color.White.copy(alpha = if (palette.isDark) 0.05f else 0.12f)
    val glowTint: Color? = if (luminous) borderColor ?: palette.accent else null

    // A section on the backdrop floats on the tab bar's soft shadow; nested glass does not.
    val floatModifier = if (nested) {
        Modifier
    } else {
        val shadowColor = Frost.shadowColor(palette)
        Modifier.shadow(
            elevation = Frost.SectionElevation,
            shape = shape,
            clip = false,
            ambientColor = shadowColor,
            spotColor = shadowColor
        )
    }

    // Glass press light: in quickly (90 ms), out slowly (380 ms). Read only while drawing.
    var pressLight: State<Float>? = null
    val frameModifier = if (isInteractive) {
        val interactionSource = remember { MutableInteractionSource() }
        val isPressed by interactionSource.collectIsPressedAsState()
        val scale by animateFloatAsState(
            targetValue = if (isPressed) 0.975f else 1f,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium
            ),
            label = "frostPressScale"
        )
        pressLight = animateFloatAsState(
            targetValue = if (isPressed) 1f else 0f,
            animationSpec = tween(if (isPressed) 90 else 380),
            label = "frostPressLight"
        )
        Modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .border(width = borderWidth, brush = resolvedBorderBrush, shape = shape)
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = { onClick?.invoke() },
                onLongClick = onLongClick,
                onLongClickLabel = onLongClickLabel
            )
    } else {
        Modifier
            .clip(shape)
            .border(width = borderWidth, brush = resolvedBorderBrush, shape = shape)
    }

    Column(
        modifier = modifier
            .then(floatModifier)
            .then(frameModifier)
            .drawWithCache {
                val glow: Brush?
                val glowRadius: Float
                val glowCenter: Offset
                if (glowTint != null) {
                    glowRadius = (size.maxDimension * 0.72f).coerceAtLeast(1f)
                    glowCenter = Offset(size.width * 0.85f, size.height * 0.15f)
                    glow = Brush.radialGradient(
                        colors = listOf(
                            glowTint.copy(alpha = if (palette.isDark) 0.20f else 0.14f),
                            glowTint.copy(alpha = if (palette.isDark) 0.06f else 0.04f),
                            Color.Transparent
                        ),
                        center = glowCenter,
                        radius = glowRadius
                    )
                } else {
                    glow = null
                    glowRadius = 0f
                    glowCenter = Offset.Zero
                }
                val cornerPx = if (capsule) size.minDimension / 2f else cornerRadius.toPx()
                val corner = CornerRadius(cornerPx)
                val hairlineWidth = 1.dp.toPx() // half of it shows inside the clip
                // Pressed glass lights up from the top, with a light rim.
                val pressSheen = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.24f), Color.White.copy(alpha = 0.08f)),
                    startY = 0f,
                    endY = size.height
                )
                val pressRim = Color.White.copy(alpha = 0.28f)
                val pressRimWidth = 1.dp.toPx()
                val pressRimCorner = CornerRadius((cornerPx - pressRimWidth / 2f).coerceAtLeast(0f))
                // A glass button's gloss: a rounded reflection over the upper half, inset from the rim.
                val glossInset = 1.5.dp.toPx()
                val glossTop = glossInset
                val glossHeight = (size.height * 0.48f - glossInset).coerceAtLeast(0f)
                val glossLeft = (cornerPx * 0.28f).coerceAtLeast(glossInset * 2f)
                val glossWidth = (size.width - 2f * glossLeft).coerceAtLeast(0f)
                val glossCorner = CornerRadius(min(glossHeight / 2f, cornerPx))
                val gloss = if (glassButton) Frost.gloss(palette, glossTop, glossTop + glossHeight) else null
                val caustic = if (glassButton) Frost.caustic(palette, size.height) else null
                onDrawBehind {
                    drawRect(frostFill)
                    if (wash != null) drawRect(wash)
                    if (luminous) drawRect(luminousLift)
                    if (glow != null) drawCircle(glow, radius = glowRadius, center = glowCenter)
                    drawRect(frostSheen, alpha = if (nested || glassButton) 0.6f else 1f)
                    if (caustic != null) drawRect(caustic)
                    if (gloss != null && glossHeight > 0f && glossWidth > 0f) {
                        drawRoundRect(
                            gloss,
                            topLeft = Offset(glossLeft, glossTop),
                            size = Size(glossWidth, glossHeight),
                            cornerRadius = glossCorner
                        )
                    }
                    if (hairline != null) {
                        drawRoundRect(hairline, cornerRadius = corner, style = Stroke(width = hairlineWidth))
                    }
                    val pressed = pressLight?.value ?: 0f
                    if (pressed > 0.01f) {
                        drawRect(pressSheen, alpha = pressed)
                        drawRoundRect(
                            pressRim,
                            topLeft = Offset(pressRimWidth / 2f, pressRimWidth / 2f),
                            size = Size(size.width - pressRimWidth, size.height - pressRimWidth),
                            cornerRadius = pressRimCorner,
                            style = Stroke(width = pressRimWidth),
                            alpha = pressed
                        )
                    }
                }
            }
            .padding(contentPadding)
    ) {
        // Glass placed inside this one knows it is nested.
        CompositionLocalProvider(LocalGlassDepth provides depth + 1) {
            content()
        }
    }
}

private fun MeeqatPalette.composeThemeGradientColors(
    tints: List<Color>,
    darkBases: List<Color>,
    lightStrength: Float,
    darkStrength: Float,
    lightBackdropMatch: Float = 0f
): List<Color> {
    if (isDark) {
        val baseAlpha = (glassFillTop.alpha * 3.4f).coerceIn(0.24f, 0.88f)
        val orbBoost = (orbPrimary.alpha / 0.40f).coerceIn(0.55f, 1.0f)
        val s = darkStrength * orbBoost
        return tints.mapIndexed { index, tint ->
            val bg = darkBases[index % darkBases.size].copy(alpha = baseAlpha)
            tint.copy(alpha = s).compositeOver(bg)
        }
    }
    val frostScale = (glassFillTop.alpha / 0.58f).coerceIn(0.35f, 1.45f)
    val s = (lightStrength * frostScale).coerceIn(0.06f, 0.45f)
    val base = glassFillTop
    return tints.mapIndexed { index, tint ->
        val tintedBase = if (lightBackdropMatch > 0f) {
            val bg = darkBases[index % darkBases.size].copy(alpha = base.alpha * lightBackdropMatch)
            bg.compositeOver(base)
        } else {
            base
        }
        tint.copy(alpha = s).compositeOver(tintedBase)
    }
}

/**
 * Frosted fill with a soft tint running across [first], [second] and [third]. Each tint is
 * composited over the theme's frost base so cards stay translucent and match the palette.
 */
fun MeeqatPalette.tintedGlassBrush(
    first: Color,
    second: Color? = null,
    third: Color? = null,
    strength: Float = if (isDark) 0.22f else 0.14f,
    diagonal: Boolean = false
): Brush {
    val stops = composeThemeGradientColors(
        tints = listOfNotNull(first, second, third),
        darkBases = listOf(backgroundTop, backgroundMid, backgroundBottom),
        lightStrength = strength,
        darkStrength = strength
    )
    return when {
        stops.size == 1 -> Brush.verticalGradient(listOf(stops[0], stops[0]))
        diagonal -> Brush.linearGradient(stops)
        else -> Brush.verticalGradient(stops)
    }
}

/**
 * Three-tone frosted gradient derived from the active theme's full backdrop and orb palette,
 * giving the prayer timings container a cohesive gradient across light and dark themes.
 */
fun MeeqatPalette.themeGradientGlassBrush(
    diagonal: Boolean = true,
    lightStrength: Float = 0.23f,
    darkStrength: Float = 0.26f
): Brush {
    val stops = composeThemeGradientColors(
        tints = listOf(orbPrimary, orbSecondary, orbTertiary),
        darkBases = listOf(backgroundTop, backgroundMid, backgroundBottom),
        lightStrength = lightStrength,
        darkStrength = darkStrength,
        lightBackdropMatch = 0.65f
    )
    return if (diagonal) Brush.linearGradient(stops) else Brush.verticalGradient(stops)
}

@Composable
fun GlassScreenHeader(
    title: String,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    trailingContent: (@Composable () -> Unit)? = null
) {
    val palette = LocalMeeqatPalette.current
    val strings = LocalMeeqatStrings.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f)
        ) {
            if (onBack != null) {
                GlassSurface(
                    capsule = true,
                    contentPadding = PaddingValues(2.dp),
                    onClick = onBack
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.size(38.dp)) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = strings.backLabel,
                            tint = palette.textPrimary
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (trailingContent != null) {
            Spacer(modifier = Modifier.width(8.dp))
            trailingContent()
        }
    }
}
