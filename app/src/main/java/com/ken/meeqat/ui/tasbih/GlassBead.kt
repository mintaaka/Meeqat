package com.ken.meeqat.ui.tasbih

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import com.ken.meeqat.domain.model.TasbihBeadStyle
import com.ken.meeqat.ui.theme.LocalMeeqatPalette
import com.ken.meeqat.ui.theme.MeeqatPalette
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

/**
 * The colours of one gem bead: [core] is the body colour, [deep] the shadowed colour at the
 * rim, and [glow] the colour of the light that passes through the stone and gathers opposite
 * the highlight.
 */
@Immutable
internal data class GlassTint(val core: Color, val deep: Color, val glow: Color)

/** Everything needed to draw a tasbih in one bead style. */
@Immutable
internal data class GlassBeadSet(
    /** The beads' colour (the imam bead shares it). */
    val tint: GlassTint,
    val cord: Color,
    val tassel: Color,
    val tasselShade: Color,
    val metal: Color,
    val shadowAlpha: Float
)

/**
 * Beads are ovals drilled along their length: their width across the cord, relative to their
 * length along it.
 */
internal const val BEAD_ASPECT = 0.80f

/** The imam bead is a fuller oval. */
internal const val IMAM_ASPECT = 0.86f

/** Light falls from the top left, a little more from above. */
private const val LIGHT_X = -0.55f
private const val LIGHT_Y = -0.835f
private val TWO_PI_F = (2.0 * PI).toFloat()
private val DEG_TO_RAD_F = (PI / 180.0).toFloat()

/** The bead colours: the reference glass tones, toned down to read as polished gemstone. */
internal object GlassTints {
    val Amber = GlassTint(core = Color(0xFFE9940A), deep = Color(0xFF9A4A08), glow = Color(0xFFFFCC4A)).muted()
    val Magenta = GlassTint(core = Color(0xFFB5179E), deep = Color(0xFF660A5E), glow = Color(0xFFF25BD8)).muted()
    val Emerald = GlassTint(core = Color(0xFF2F9A13), deep = Color(0xFF155C0B), glow = Color(0xFF66E02E)).muted()
    val Sapphire = GlassTint(core = Color(0xFF2468CC), deep = Color(0xFF103578), glow = Color(0xFF62ACF6)).muted()
    val Ruby = GlassTint(core = Color(0xFFC8150F), deep = Color(0xFF700705), glow = Color(0xFFFF4430)).muted()
    val Marigold = GlassTint(core = Color(0xFFF7AE12), deep = Color(0xFFC2700A), glow = Color(0xFFFFE34A)).muted()
    val Aqua = GlassTint(core = Color(0xFF17A2E2), deep = Color(0xFF0A5A94), glow = Color(0xFF52E2F8)).muted()
    val Lime = GlassTint(core = Color(0xFF9DB30F), deep = Color(0xFF566606), glow = Color(0xFFEEE82C)).muted()
    val Tangerine = GlassTint(core = Color(0xFFF0820C), deep = Color(0xFFA84606), glow = Color(0xFFFFB43C)).muted()

    fun of(style: TasbihBeadStyle, palette: MeeqatPalette): GlassTint = when (style) {
        TasbihBeadStyle.AMBER -> Amber
        TasbihBeadStyle.MAGENTA -> Magenta
        TasbihBeadStyle.EMERALD -> Emerald
        TasbihBeadStyle.SAPPHIRE -> Sapphire
        TasbihBeadStyle.RUBY -> Ruby
        TasbihBeadStyle.MARIGOLD -> Marigold
        TasbihBeadStyle.AQUA -> Aqua
        TasbihBeadStyle.LIME -> Lime
        TasbihBeadStyle.TANGERINE -> Tangerine
        // Clear crystal, faintly tinted by the theme.
        TasbihBeadStyle.CRYSTAL -> GlassTint(
            core = lerp(Color.White, palette.accent, 0.20f).copy(alpha = 0.62f),
            deep = lerp(palette.accentSecondary, Color.Gray, 0.35f).copy(alpha = 0.66f),
            glow = Color.White.copy(alpha = 0.85f)
        )
    }
}

/** Moves a colour part of the way to grey of the same lightness. */
private fun Color.desaturate(amount: Float): Color {
    val grey = 0.299f * red + 0.587f * green + 0.114f * blue
    return Color(
        red = red + (grey - red) * amount,
        green = green + (grey - green) * amount,
        blue = blue + (grey - blue) * amount,
        alpha = alpha
    )
}

/** Less vibrant: a little greyer and deeper, the glow closer to the body colour. */
private fun GlassTint.muted(): GlassTint = GlassTint(
    core = lerp(core.desaturate(0.30f), Color.Black, 0.10f),
    deep = lerp(deep.desaturate(0.22f), Color.Black, 0.12f),
    glow = lerp(glow, core, 0.30f).desaturate(0.30f)
)

internal fun glassBeadSet(style: TasbihBeadStyle, palette: MeeqatPalette): GlassBeadSet {
    val dark = palette.isDark
    val tint = GlassTints.of(style, palette)
    val crystal = style == TasbihBeadStyle.CRYSTAL
    return GlassBeadSet(
        tint = tint,
        cord = if (dark) Color(0xFFCBD5E1).copy(alpha = 0.55f) else Color(0xFF475569).copy(alpha = 0.65f),
        tassel = if (crystal) palette.accent else tint.core,
        tasselShade = if (crystal) palette.accentSecondary else tint.deep,
        metal = if (crystal) Color(0xFFD6D3D1) else Color(0xFFC9A23A),
        shadowAlpha = if (dark) 0.42f else 0.24f
    )
}

/** Side of the square sprite that holds a bead [length] long at any angle. */
internal fun beadSpritePx(length: Float): Int = ceil(length).toInt().coerceAtLeast(4) + 2

private inline fun renderSprite(density: Density, px: Int, block: DrawScope.(Offset) -> Unit): ImageBitmap {
    val image = ImageBitmap(px, px)
    CanvasDrawScope().draw(density, LayoutDirection.Ltr, Canvas(image), Size(px.toFloat(), px.toFloat())) {
        block(Offset(px / 2f, px / 2f))
    }
    return image
}

/**
 * The stone of one bead, lying along the x axis, without any lighting: its colour, deepest at
 * the rim, and the natural pattern inside it, like a piece of ruby. Every [seed] grows a
 * different stone: cut facets, silk needles with a faint star, healed fissures, colour zoning or
 * flow lines, always with a scatter of tiny inclusions. The ring turns it to follow the cord and
 * lays [renderBeadLight] over it, so the stone turns while the light stays put.
 */
internal fun renderBeadBody(
    density: Density,
    length: Float,
    tint: GlassTint,
    seed: Int,
    aspect: Float = BEAD_ASPECT
): ImageBitmap = renderSprite(density, beadSpritePx(length)) { c ->
    val a = length / 2f
    val b = a * aspect
    clipPath(ovalPath(c, a, b)) { drawStone(c, a, b, tint, seed) }
}

/**
 * The light on a bead whose long axis lies at [angleDegrees] (clockwise from the x axis), lit
 * from the top left: shading, light passing through the stone to gather on the far side, a deep
 * rim, a broad glossy reflection, a crisp specular spot and a bright rim where light leaves.
 */
internal fun renderBeadLight(
    density: Density,
    length: Float,
    tint: GlassTint,
    angleDegrees: Float,
    aspect: Float = BEAD_ASPECT
): ImageBitmap = renderSprite(density, beadSpritePx(length)) { c ->
    val a = length / 2f
    val b = a * aspect
    rotate(angleDegrees, pivot = c) { drawLighting(c, a, b, tint, angleDegrees) }
}

/**
 * One whole bead (stone and light) with its long axis at [angleDegrees]: for the style
 * picker, the imam bead and the widget.
 */
internal fun renderGlassBead(
    density: Density,
    diameter: Float,
    tint: GlassTint,
    seed: Int = 0,
    angleDegrees: Float = 0f,
    aspect: Float = BEAD_ASPECT
): ImageBitmap = renderSprite(density, beadSpritePx(diameter)) { c ->
    val a = diameter / 2f
    val b = a * aspect
    rotate(angleDegrees, pivot = c) {
        clipPath(ovalPath(c, a, b)) { drawStone(c, a, b, tint, seed) }
        drawLighting(c, a, b, tint, angleDegrees)
    }
}

/** A soft oval shadow for a bead lying along the x axis. */
internal fun renderBeadShadow(
    density: Density,
    length: Float,
    alpha: Float,
    aspect: Float = BEAD_ASPECT
): ImageBitmap = renderSprite(density, beadSpritePx(length * 1.24f)) { c ->
    val r = length * 0.62f
    scale(1f, aspect, pivot = c) {
        drawCircle(
            brush = Brush.radialGradient(
                0f to Color.Black.copy(alpha = alpha),
                0.55f to Color.Black.copy(alpha = alpha * 0.55f),
                1f to Color.Transparent,
                center = c,
                radius = r
            ),
            radius = r,
            center = c
        )
    }
}

private fun ovalPath(c: Offset, a: Float, b: Float): Path =
    Path().apply { addOval(Rect(c.x - a, c.y - b, c.x + a, c.y + b)) }

/** The stone's colour and inner pattern, in the bead's own frame (long axis along x). */
private fun DrawScope.drawStone(c: Offset, a: Float, b: Float, tint: GlassTint, seed: Int) {
    val deepest = lerp(tint.deep, Color.Black, 0.30f)
    // Body: lit from within at the middle, darkening towards the rim (an oval gradient).
    scale(1f, b / a, pivot = c) {
        drawCircle(
            brush = Brush.radialGradient(
                0f to lerp(tint.core, tint.glow, 0.22f),
                0.55f to tint.core,
                0.86f to tint.deep,
                1f to deepest,
                center = c,
                radius = a
            ),
            radius = a,
            center = c
        )
    }
    if (a < 3f) return
    val rnd = Random(seed * 7_919 + 131)
    when (seed.mod(5)) {
        0 -> drawFacets(c, a, b, tint, rnd)
        1 -> drawSilk(c, a, b, rnd)
        2 -> drawFissures(c, a, b, deepest, rnd)
        3 -> drawZoning(c, a, b, tint, rnd)
        else -> drawFlow(c, a, b, tint, rnd)
    }
    drawPinpoints(c, a, b, deepest, rnd)
    // The inner edge of the stone, seen through its polished skin.
    scale(1f, b / a, pivot = c) {
        drawCircle(
            color = tint.deep.copy(alpha = 0.30f * tint.deep.alpha),
            radius = a * 0.84f,
            center = c,
            style = Stroke(width = a * 0.05f)
        )
    }
}

private fun Random.signed(): Float = nextFloat() * 2f - 1f

private fun ovalPoint(c: Offset, a: Float, b: Float, angle: Float, reach: Float) =
    Offset(c.x + cos(angle) * a * reach, c.y + sin(angle) * b * reach)

/** A step-cut stone: a table in the middle, facets running out to the rim, each catching light differently. */
private fun DrawScope.drawFacets(c: Offset, a: Float, b: Float, tint: GlassTint, rnd: Random) {
    val n = 6 + rnd.nextInt(3)
    val turn = rnd.nextFloat() * TWO_PI_F
    val angles = FloatArray(n) { k -> turn + TWO_PI_F * k / n + rnd.signed() * 0.17f }
    val table = Array(n) { k -> ovalPoint(c, a, b, angles[k], 0.34f + rnd.nextFloat() * 0.16f) }
    val path = Path()
    val edge = Stroke(width = a * 0.014f, join = StrokeJoin.Round)
    fun facet(p0: Offset, p1: Offset, p2: Offset) {
        path.reset()
        path.moveTo(p0.x, p0.y)
        path.lineTo(p1.x, p1.y)
        path.lineTo(p2.x, p2.y)
        path.close()
        val tone = rnd.signed()
        if (tone > 0f) {
            drawPath(path, Color.White.copy(alpha = 0.11f * tone))
        } else {
            drawPath(path, Color.Black.copy(alpha = 0.17f * -tone))
        }
        drawPath(path, Color.White.copy(alpha = 0.09f), style = edge)
    }
    for (k in 0 until n) {
        val a0 = angles[k]
        var a1 = angles[(k + 1) % n]
        if (a1 < a0) a1 += TWO_PI_F
        val rim0 = ovalPoint(c, a, b, a0, 1.08f)
        val rimMid = ovalPoint(c, a, b, (a0 + a1) / 2f, 1.08f)
        val rim1 = ovalPoint(c, a, b, a1, 1.08f)
        facet(table[k], rim0, rimMid)
        facet(table[k], rimMid, table[(k + 1) % n])
        facet(table[(k + 1) % n], rimMid, rim1)
    }
    path.reset()
    table.forEachIndexed { k, p -> if (k == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y) }
    path.close()
    drawPath(path, tint.glow.copy(alpha = 0.10f))
    drawPath(path, Color.White.copy(alpha = 0.16f), style = Stroke(width = a * 0.018f, join = StrokeJoin.Round))
    drawSilkNeedles(c, a, b, rnd, sets = 1, perSet = 3)
}

/** Fine needles of silk crossing at 60°, as in natural ruby, over a faint six-rayed star. */
private fun DrawScope.drawSilk(c: Offset, a: Float, b: Float, rnd: Random) {
    val base = rnd.nextFloat() * PI.toFloat()
    val star = c + Offset(rnd.signed() * a * 0.18f, rnd.signed() * b * 0.18f)
    for (k in 0 until 3) {
        val angle = base + k * PI.toFloat() / 3f
        val dir = Offset(cos(angle), sin(angle))
        drawLine(
            brush = Brush.linearGradient(
                listOf(Color.Transparent, Color.White.copy(alpha = 0.15f), Color.Transparent),
                start = star - dir * (a * 0.95f),
                end = star + dir * (a * 0.95f)
            ),
            start = star - dir * (a * 0.95f),
            end = star + dir * (a * 0.95f),
            strokeWidth = a * 0.05f,
            cap = StrokeCap.Round
        )
    }
    drawSilkNeedles(c, a, b, rnd, sets = 3, perSet = 4 + rnd.nextInt(4), base = base)
}

private fun DrawScope.drawSilkNeedles(
    c: Offset,
    a: Float,
    b: Float,
    rnd: Random,
    sets: Int,
    perSet: Int,
    base: Float = rnd.nextFloat() * PI.toFloat()
) {
    for (set in 0 until sets) {
        val angle = base + set * PI.toFloat() / 3f
        val dir = Offset(cos(angle), sin(angle))
        repeat(perSet) {
            val at = c + Offset(rnd.signed() * a * 0.68f, rnd.signed() * b * 0.68f)
            val half = a * (0.06f + rnd.nextFloat() * 0.16f)
            drawLine(
                color = Color.White.copy(alpha = 0.10f + rnd.nextFloat() * 0.16f),
                start = at - dir * half,
                end = at + dir * half,
                strokeWidth = a * (0.010f + rnd.nextFloat() * 0.010f),
                cap = StrokeCap.Round
            )
        }
    }
}

/** Healed fissures: wandering hairline cracks with a lit edge, a branch, and a fingerprint of tiny droplets. */
private fun DrawScope.drawFissures(c: Offset, a: Float, b: Float, deepest: Color, rnd: Random) {
    val path = Path()
    val dark = Stroke(width = a * 0.024f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val light = Stroke(width = a * 0.012f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    val shift = Offset(a * 0.014f, -a * 0.014f)
    repeat(2 + rnd.nextInt(2)) {
        var p = c + Offset(rnd.signed() * a * 0.75f, rnd.signed() * b * 0.75f)
        var heading = rnd.nextFloat() * TWO_PI_F
        val points = ArrayList<Offset>(8)
        points += p
        repeat(5 + rnd.nextInt(3)) {
            heading += rnd.signed() * 0.7f
            p += Offset(cos(heading), sin(heading)) * (a * (0.12f + rnd.nextFloat() * 0.12f))
            points += p
        }
        path.reset()
        path.moveTo(points[0].x, points[0].y)
        for (k in 1 until points.size) {
            val mid = (points[k - 1] + points[k]) / 2f
            path.quadraticTo(points[k - 1].x, points[k - 1].y, mid.x, mid.y)
        }
        drawPath(path, deepest.copy(alpha = 0.38f * deepest.alpha), style = dark)
        path.translate(shift)
        drawPath(path, Color.White.copy(alpha = 0.17f), style = light)
        // A short branch from part-way along.
        val from = points[points.size / 2]
        val branchHeading = heading + (if (rnd.nextBoolean()) 1f else -1f) * (0.6f + rnd.nextFloat() * 0.5f)
        val to = from + Offset(cos(branchHeading), sin(branchHeading)) * (a * (0.15f + rnd.nextFloat() * 0.15f))
        drawLine(deepest.copy(alpha = 0.30f * deepest.alpha), from, to, strokeWidth = a * 0.016f, cap = StrokeCap.Round)
    }
    // Fingerprint: a curved veil of droplets.
    val centre = c + Offset(rnd.signed() * a * 0.35f, rnd.signed() * b * 0.35f)
    val radius = a * (0.22f + rnd.nextFloat() * 0.18f)
    val start = rnd.nextFloat() * TWO_PI_F
    for (row in 0 until 3) {
        val rr = radius * (1f + row * 0.14f)
        for (k in 0 until 9) {
            val angle = start + k * 0.16f
            drawCircle(
                color = Color.White.copy(alpha = 0.10f + rnd.nextFloat() * 0.14f),
                radius = a * (0.008f + rnd.nextFloat() * 0.008f),
                center = centre + Offset(cos(angle) * rr, sin(angle) * rr * 0.8f)
            )
        }
    }
}

/** Colour zoning: wavy growth bands, lighter and darker, with a few tiny hexagonal crystals. */
private fun DrawScope.drawZoning(c: Offset, a: Float, b: Float, tint: GlassTint, rnd: Random) {
    val angle = rnd.nextFloat() * PI.toFloat()
    val along = Offset(cos(angle), sin(angle))
    val across = Offset(-along.y, along.x)
    val path = Path()
    val wobble = rnd.nextFloat() * TWO_PI_F
    for (k in -4..4) {
        val offset = k * a * 0.22f + rnd.signed() * a * 0.04f
        path.reset()
        for (step in 0..10) {
            val t = (step / 10f) * 2f - 1f
            val wave = sin(t * 3.2f + wobble + k) * a * 0.05f
            val p = c + along * (t * a * 1.1f) + across * (offset + wave)
            if (step == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
        }
        val colour = if (k % 2 == 0) {
            tint.deep.copy(alpha = 0.20f * tint.deep.alpha)
        } else {
            tint.glow.copy(alpha = 0.10f)
        }
        drawPath(path, colour, style = Stroke(width = a * (0.06f + rnd.nextFloat() * 0.07f), cap = StrokeCap.Round))
    }
    repeat(2 + rnd.nextInt(2)) {
        val centre = c + Offset(rnd.signed() * a * 0.55f, rnd.signed() * b * 0.55f)
        val size = a * (0.05f + rnd.nextFloat() * 0.05f)
        val turn = rnd.nextFloat()
        path.reset()
        for (k in 0..5) {
            val t = turn + k * TWO_PI_F / 6f
            val p = centre + Offset(cos(t), sin(t)) * size
            if (k == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
        }
        path.close()
        drawPath(path, Color.White.copy(alpha = 0.10f))
        drawPath(path, Color.White.copy(alpha = 0.24f), style = Stroke(width = a * 0.010f))
    }
}

/** Flow lines swirling through the stone, with a few small trapped bubbles. */
private fun DrawScope.drawFlow(c: Offset, a: Float, b: Float, tint: GlassTint, rnd: Random) {
    val path = Path()
    repeat(2 + rnd.nextInt(2)) { line ->
        val centre = c + Offset(rnd.signed() * a * 0.3f, rnd.signed() * b * 0.3f)
        val turn = rnd.nextFloat() * TWO_PI_F
        val spin = if (rnd.nextBoolean()) 1f else -1f
        path.reset()
        for (k in 0..24) {
            val t = k / 24f
            val angle = turn + spin * t * 4.2f
            val r = a * (0.08f + t * (0.55f + rnd.nextFloat() * 0.04f))
            val p = centre + Offset(cos(angle) * r, sin(angle) * r * (b / a))
            if (k == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
        }
        val colour = if (line % 2 == 0) Color.White.copy(alpha = 0.14f) else tint.glow.copy(alpha = 0.16f)
        drawPath(path, colour, style = Stroke(width = a * (0.02f + rnd.nextFloat() * 0.02f), cap = StrokeCap.Round))
    }
    repeat(4 + rnd.nextInt(4)) {
        val p = c + Offset(rnd.signed() * a * 0.7f, rnd.signed() * b * 0.7f)
        val r = a * (0.015f + rnd.nextFloat() * 0.025f)
        drawCircle(Color.White.copy(alpha = 0.28f), radius = r, center = p, style = Stroke(width = a * 0.008f))
        drawCircle(Color.White.copy(alpha = 0.45f), radius = r * 0.3f, center = p - Offset(r * 0.35f, r * 0.35f))
    }
}

/** Tiny pinpoint inclusions: a few bright, a few dark. */
private fun DrawScope.drawPinpoints(c: Offset, a: Float, b: Float, deepest: Color, rnd: Random) {
    repeat(6 + rnd.nextInt(5)) { k ->
        val angle = rnd.nextFloat() * TWO_PI_F
        val reach = sqrt(rnd.nextFloat()) * 0.78f
        val p = ovalPoint(c, a, b, angle, reach)
        val colour = if (k % 3 == 0) {
            deepest.copy(alpha = 0.40f * deepest.alpha)
        } else {
            Color.White.copy(alpha = 0.22f + rnd.nextFloat() * 0.28f)
        }
        drawCircle(colour, radius = a * (0.008f + rnd.nextFloat() * 0.010f), center = p)
    }
}

/**
 * The light on a bead, drawn in the bead's own frame (long axis along x) for a bead turned
 * [angleDegrees]: the world's light direction is turned back into that frame, so the highlight
 * always sits towards the top left of the screen.
 */
private fun DrawScope.drawLighting(c: Offset, a: Float, b: Float, tint: GlassTint, angleDegrees: Float) {
    val theta = angleDegrees * DEG_TO_RAD_F
    val lx = LIGHT_X * cos(theta) + LIGHT_Y * sin(theta)
    val ly = -LIGHT_X * sin(theta) + LIGHT_Y * cos(theta)
    // The point on the bead's outline facing the light, and the unit direction to it.
    val lit = Offset(lx * a, ly * b)
    val litLength = lit.getDistance().coerceAtLeast(1e-3f)
    val litDir = lit / litLength
    val deepest = lerp(tint.deep, Color.Black, 0.30f)
    val oval = ovalPath(c, a, b)

    clipPath(oval) {
        // Shading, away from the light.
        drawRect(
            brush = Brush.linearGradient(
                0f to Color.Transparent,
                0.45f to Color.Transparent,
                1f to Color.Black.copy(alpha = 0.32f),
                start = c + lit * 0.9f,
                end = c - lit
            ),
            topLeft = Offset(c.x - a, c.y - a),
            size = Size(2f * a, 2f * a)
        )
        // Light passing through the stone, gathering on the far side.
        val pool = c - lit * 0.48f
        drawCircle(
            brush = Brush.radialGradient(
                listOf(tint.glow.copy(alpha = 0.40f), tint.glow.copy(alpha = 0f)),
                center = pool,
                radius = a * 0.62f
            ),
            radius = a * 0.62f,
            center = pool
        )
        // Depth towards the rim.
        scale(1f, b / a, pivot = c) {
            drawCircle(
                brush = Brush.radialGradient(
                    0.72f to Color.Transparent,
                    1f to deepest.copy(alpha = 0.42f * deepest.alpha),
                    center = c,
                    radius = a
                ),
                radius = a,
                center = c
            )
        }
        // A bright rim where light leaves the stone, opposite the highlight.
        drawOval(
            brush = Brush.linearGradient(
                0f to Color.Transparent,
                0.55f to Color.Transparent,
                1f to lerp(tint.glow, Color.White, 0.25f).copy(alpha = 0.55f),
                start = c + lit,
                end = c - lit
            ),
            topLeft = Offset(c.x - a * 0.93f, c.y - b * 0.93f),
            size = Size(a * 1.86f, b * 1.86f),
            style = Stroke(width = a * 0.05f)
        )
        // Broad glossy reflection: a crisp-edged window lying along the bead on the lit side.
        val reflection = c + lit * 0.40f
        val halfA = a * 0.74f
        val halfB = b * 0.40f
        val reach = sqrt((litDir.x * halfA) * (litDir.x * halfA) + (litDir.y * halfB) * (litDir.y * halfB))
        drawOval(
            brush = Brush.linearGradient(
                listOf(Color.White.copy(alpha = 0.82f), Color.White.copy(alpha = 0.05f)),
                start = reflection + litDir * reach,
                end = reflection - litDir * reach
            ),
            topLeft = Offset(reflection.x - halfA, reflection.y - halfB),
            size = Size(halfA * 2f, halfB * 2f)
        )
        // A thin lit edge right at the rim on the light's side.
        drawOval(
            brush = Brush.linearGradient(
                listOf(Color.White.copy(alpha = 0.45f), Color.Transparent),
                start = c + lit,
                end = c
            ),
            topLeft = Offset(c.x - a * 0.975f, c.y - b * 0.975f),
            size = Size(a * 1.95f, b * 1.95f),
            style = Stroke(width = a * 0.035f)
        )
        // Crisp specular spot, and a faint second glint reflected from the far wall.
        val spot = c + lit * 0.62f
        drawOval(
            color = Color.White.copy(alpha = 0.95f),
            topLeft = Offset(spot.x - a * 0.16f, spot.y - b * 0.085f),
            size = Size(a * 0.32f, b * 0.17f)
        )
        drawCircle(Color.White.copy(alpha = 0.40f), radius = a * 0.035f, center = c - lit * 0.58f)
    }
    // A fine darker edge, so the bead reads on light glass backgrounds too.
    drawOval(
        color = deepest.copy(alpha = 0.34f * deepest.alpha),
        topLeft = Offset(c.x - a * 0.985f, c.y - b * 0.985f),
        size = Size(a * 1.97f, b * 1.97f),
        style = Stroke(width = a * 0.03f)
    )
}

/** A small bead showing a bead style, for the style picker: lying at a slight angle. */
@Composable
internal fun GlassBeadSwatch(style: TasbihBeadStyle, size: Dp, modifier: Modifier = Modifier) {
    val palette = LocalMeeqatPalette.current
    val density = LocalDensity.current
    val bitmap = remember(style, palette, size, density) {
        val px = with(density) { size.toPx() }
        renderGlassBead(density, px, GlassTints.of(style, palette), seed = 0, angleDegrees = -35f)
    }
    Image(bitmap = bitmap, contentDescription = null, modifier = modifier.size(size))
}
