package com.ken.meeqat.ui.tasbih

import android.os.SystemClock
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ken.meeqat.domain.model.TasbihBeadStyle
import com.ken.meeqat.ui.i18n.LocalMeeqatStrings
import com.ken.meeqat.ui.theme.LocalMeeqatPalette
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/** Beads on the string: one round of a classic 33-bead tasbih. */
internal const val BEADS_PER_ROUND = 33

private val TWO_PI = (PI * 2.0).toFloat()
private val DEG_TO_RAD = (PI / 180.0).toFloat()
private val RAD_TO_DEG = (180.0 / PI).toFloat()

/** How far a sliding bead tilts as it is dragged along, at the middle of its slide. */
private const val SLIDE_TILT_DEGREES = 9f
private const val TASSEL_THREADS = 17

/** Light overlays, one per 5° of bead angle (an oval looks the same turned half a turn). */
private const val LIGHT_STEPS = 36
private const val CORD_SAMPLES = 160
private val RING_PADDING = 2.dp
private val MAX_RING_RADIUS = 240.dp

/**
 * Moves the beads. [position] counts the beads pushed across so far, and is fractional while one
 * is sliding. Each round of 33 runs the opposite way, the way a real tasbih is turned over, so the
 * beads never jump.
 *
 * A count slides the bead across unhurriedly, the way a thumb draws a heavy bead along its cord:
 * it gathers speed, glides, and settles against the counted pile without bouncing, nudging the
 * beads it meets. The free stretch of cord is plucked and swings on a damped spring, the cord
 * lights up softly, the tassel swings, and a glint runs through the stones.
 */
@Stable
internal class BeadRingController(private val scope: CoroutineScope) {
    val position = Animatable(0f)

    /** Tassel swing, in degrees. */
    val tasselSway = Animatable(0f)

    /** How brightly the bead just counted glows: 0 = not at all, 1 = brightest. */
    val glow = Animatable(0f)

    /** Light along the cord after a count: 0 = none, 1 = brightest. */
    val cordGlow = Animatable(0f)

    /** Sideways swing of the free cord, in bead diameters (signed), on an underdamped spring. */
    val cordWave = Animatable(0f)

    /** A ripple of glints through the beads after a count, running from 0 to 1. */
    val sparkle = Animatable(1f)

    /** The counted pile's give when a bead lands against it, in bead diameters. */
    val bump = Animatable(0f)

    /** The bead that glows (0 until [BEADS_PER_ROUND]), or -1 before the first count. */
    var glowingBead by mutableIntStateOf(-1)
        private set

    private var target = 0f
    private var lastStepAtMs = 0L

    var isInitialised = false
        private set

    /** One count: slide the next bead across, light it and the cord, pluck the cord, swing the tassel. */
    fun step() {
        lastStepAtMs = SystemClock.uptimeMillis()
        target = target.roundToInt() + 1f
        val goal = target
        scope.launch { position.animateTo(goal, StepSpec) }
        // When the bead reaches the pile it knocks the beads there: they give a little and settle.
        scope.launch {
            val landed = withTimeoutOrNull(LANDING_TIMEOUT_MS) {
                snapshotFlow { position.value }.first { it >= goal - LANDING_GAP }
            }
            if (landed != null) bump.animateTo(0f, BumpSpec, initialVelocity = BUMP_KICK)
        }

        // The bead sliding in this step glows, brightening quickly and fading as it settles.
        // A new count restarts the glow on the next bead (the running animation is cancelled).
        glowingBead = (goal.roundToInt() - 1).mod(BEADS_PER_ROUND)
        scope.launch {
            glow.animateTo(1f, GlowInSpec)
            glow.animateTo(0f, GlowOutSpec)
        }
        scope.launch {
            cordGlow.animateTo(1f, CordGlowInSpec)
            cordGlow.animateTo(0f, CordGlowOutSpec)
        }
        scope.launch {
            sparkle.snapTo(0f)
            sparkle.animateTo(1f, SparkleSpec)
        }

        val round = floor((goal - 0.5f) / BEADS_PER_ROUND).toInt()
        val direction = if (round % 2 == 0) 1f else -1f
        val kick = (tasselSway.velocity + direction * TASSEL_KICK)
            .coerceIn(-MAX_TASSEL_SPEED, MAX_TASSEL_SPEED)
        scope.launch { tasselSway.animateTo(0f, TasselSpec, initialVelocity = kick) }

        // The bead dragged across plucks the free cord; quick counts build on the swing already there.
        val pluck = (cordWave.velocity + direction * CORD_KICK).coerceIn(-MAX_CORD_SPEED, MAX_CORD_SPEED)
        scope.launch { cordWave.animateTo(0f, CordSpec, initialVelocity = pluck) }
    }

    /** A phase or cycle finished: sweep the rest of the beads across so the next one starts fresh. */
    fun completeRound() {
        val rounded = target.roundToInt()
        val remainder = rounded.mod(BEADS_PER_ROUND)
        if (remainder == 0) return
        target = (rounded + BEADS_PER_ROUND - remainder).toFloat()
        val goal = target
        scope.launch { position.animateTo(goal, SweepSpec) }
    }

    /**
     * Line the beads up with the saved count, after the screen opens, a reset, a phase change or a
     * switch to another tasbih. The beads only ever move forward.
     */
    fun syncTo(countInPhase: Int, animate: Boolean) {
        val desired = countInPhase.mod(BEADS_PER_ROUND)
        if (!isInitialised || !animate) {
            isInitialised = true
            target = desired.toFloat()
            val goal = target
            scope.launch { position.snapTo(goal) }
            return
        }
        // A count made a moment ago may not be saved yet: let it land before comparing.
        if (SystemClock.uptimeMillis() - lastStepAtMs < STEP_SETTLE_MS) return
        val rounded = target.roundToInt()
        val delta = (desired - rounded.mod(BEADS_PER_ROUND)).mod(BEADS_PER_ROUND)
        if (delta == 0) return
        target = (rounded + delta).toFloat()
        val goal = target
        scope.launch { position.animateTo(goal, SweepSpec) }
    }

    private companion object {
        // A heavier tassel: a gentler kick, a slower swing.
        const val TASSEL_KICK = 70f
        const val MAX_TASSEL_SPEED = 220f
        // About a tenth of a bead of swing at the first peak, ringing at about 2 Hz.
        const val CORD_KICK = 1.6f
        const val MAX_CORD_SPEED = 3.0f
        const val STEP_SETTLE_MS = 750L
        // The landing knock: the pile gives about a twentieth of a bead.
        const val BUMP_KICK = 1.5f
        const val LANDING_GAP = 0.12f
        const val LANDING_TIMEOUT_MS = 1_200L
        // Critically damped and soft: the bead glides over in about half a second and settles
        // without bouncing; quick counts carry their speed into the next bead.
        val StepSpec = spring<Float>(dampingRatio = 1f, stiffness = 105f)
        val SweepSpec = tween<Float>(durationMillis = 1_300, easing = FastOutSlowInEasing)
        val BumpSpec = spring<Float>(dampingRatio = 0.45f, stiffness = 650f)
        val TasselSpec = spring<Float>(dampingRatio = 0.18f, stiffness = 38f)
        val CordSpec = spring<Float>(dampingRatio = 0.20f, stiffness = 170f)
        val GlowInSpec = tween<Float>(durationMillis = 220, easing = LinearOutSlowInEasing)
        val GlowOutSpec = tween<Float>(durationMillis = 1_000, easing = FastOutSlowInEasing)
        val CordGlowInSpec = tween<Float>(durationMillis = 240, easing = LinearOutSlowInEasing)
        val CordGlowOutSpec = tween<Float>(durationMillis = 1_300, easing = FastOutSlowInEasing)
        val SparkleSpec = tween<Float>(durationMillis = 1_700, easing = LinearEasing)
    }
}

/**
 * A realistic tasbih: 33 oval gemstone beads on a cord, each with its own pattern inside, the
 * imam bead at the bottom with its tassel. The beads turn to follow the cord while the light on
 * them stays put, falling from the top left. The loop stretches into an oval when there is height to spare, the way a tasbih lies
 * when it is set down, so the beads can be as large as the space allows.
 * Tap the ring, or swipe across it, to count one bead; the count sits in the middle.
 */
@Composable
internal fun TasbihBeadRing(
    controller: BeadRingController,
    style: TasbihBeadStyle,
    count: Int,
    targetCount: Int?,
    cycleText: String?,
    lifetimeText: String,
    onCount: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalMeeqatPalette.current
    val strings = LocalMeeqatStrings.current
    val density = LocalDensity.current
    val beads = remember(style, palette) { glassBeadSet(style, palette) }
    // A counted bead glows in its glass colour's light; clear Crystal glows in the theme's accent.
    val glowColor = if (style == TasbihBeadStyle.CRYSTAL) palette.accent else beads.tint.glow
    val latestOnCount by rememberUpdatedState(onCount)
    val countText = if (targetCount != null && targetCount > 0) "$count / $targetCount" else "$count"
    val description = String.format(strings.tasbihRingDescriptionFormat, countText)
    val clickLabel = strings.widgetTapToCount

    BoxWithConstraints(
        modifier = modifier
            .pointerInput(Unit) { detectTasbihCounts { latestOnCount() } }
            .clearAndSetSemantics {
                role = Role.Button
                contentDescription = description
                onClick(label = clickLabel) {
                    latestOnCount()
                    true
                }
            }
    ) {
        val widthPx = constraints.maxWidth.toFloat()
        val heightPx = if (constraints.hasBoundedHeight) constraints.maxHeight.toFloat() else widthPx
        val geometry = remember(widthPx, heightPx, density) {
            with(density) { RingGeometry.fit(widthPx, heightPx, RING_PADDING.toPx(), MAX_RING_RADIUS.toPx()) }
        }
        // The bead pictures are painted once, off the main thread, and kept for the next visit,
        // so opening the tab never stalls a frame. Until they are ready only the cord shows.
        val spriteKey = BeadSpriteKey(beads.tint, beads.shadowAlpha, glowColor, geometry.bead, density.density)
        val sprites by produceState(BeadSpriteCache.get(spriteKey), spriteKey) {
            if (value?.key != spriteKey) {
                value = BeadSpriteCache.get(spriteKey)
                    ?: withContext(Dispatchers.Default) { renderBeadSprites(density, spriteKey) }
                        .also(BeadSpriteCache::put)
            }
        }

        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val geo = RingGeometry.fit(size.width, size.height, RING_PADDING.toPx(), MAX_RING_RADIUS.toPx())
                    val loop = OvalLoop(geo.radiusX, geo.radiusY)
                    val d = geo.bead
                    val ready = sprites
                    // Every bead is its own stone; the light is shared, one overlay per angle.
                    val bodySprites = ready?.bodies
                    val lightSprites = ready?.lights
                    val imamSprite = ready?.imam
                    val shadowSprite = ready?.shadow
                    val imamShadow = ready?.imamShadow
                    val haloSprite = ready?.halo
                    val innerLight = ready?.innerLight
                    val starSprite = ready?.star
                    if (bodySprites == null || lightSprites == null || imamSprite == null || shadowSprite == null ||
                        imamShadow == null || haloSprite == null || innerLight == null || starSprite == null
                    ) {
                        val cx = size.width / 2f
                        val cordColour = beads.cord
                        val cordWidth = max(d * 0.075f, 1.2.dp.toPx())
                        return@drawWithCache onDrawBehind {
                            drawOval(
                                cordColour,
                                Offset(cx - geo.radiusX, geo.centerY - geo.radiusY),
                                Size(geo.radiusX * 2f, geo.radiusY * 2f),
                                style = Stroke(width = cordWidth)
                            )
                        }
                    }
                    val beadHalf = bodySprites[0].width / 2f
                    val lightHalf = lightSprites[0].width / 2f
                    val haloHalf = haloSprite.width / 2f
                    val innerLightHalf = innerLight.width / 2f
                    val starHalf = starSprite.width / 2f
                    val imamHalf = imamSprite.width / 2f
                    val shadowHalf = shadowSprite.width / 2f
                    val imamShadowHalf = imamShadow.width / 2f

                    val cx = geo.centerX
                    val cy = geo.centerY
                    val ovalTopLeft = Offset(cx - geo.radiusX, cy - geo.radiusY)
                    val ovalSize = Size(geo.radiusX * 2f, geo.radiusY * 2f)
                    val cordWidth = max(d * 0.075f, 1.2.dp.toPx())
                    val sheenInset = cordWidth * 0.18f
                    val imamRadius = d * RingGeometry.IMAM / 2f
                    val imamCenter = Offset(cx, cy + geo.radiusY)
                    val stemWidth = d * 0.42f
                    val stemTop = imamCenter.y + imamRadius * 0.55f
                    val stemHeight = d * 0.62f
                    val knot = Offset(cx, stemTop + stemHeight)
                    // A shorter tassel leaves more of the height for the beads themselves.
                    val tasselLength = d * 1.7f
                    val threadWidth = max(d * 0.07f, 1.dp.toPx())
                    val bandWidth = stemWidth * 1.18f
                    val metalLight = lerp(beads.metal, Color.White, 0.55f)
                    val metalDark = lerp(beads.metal, Color.Black, 0.38f)
                    val metalStops = listOf(metalDark, metalLight, beads.metal, metalDark)
                    val stemBrush = Brush.horizontalGradient(
                        metalStops,
                        startX = cx - stemWidth / 2f,
                        endX = cx + stemWidth / 2f
                    )
                    val bandBrush = Brush.horizontalGradient(
                        metalStops,
                        startX = cx - bandWidth / 2f,
                        endX = cx + bandWidth / 2f
                    )
                    val tasselBrush = Brush.verticalGradient(
                        listOf(beads.tassel, beads.tasselShade),
                        startY = knot.y,
                        endY = knot.y + tasselLength
                    )
                    val sheen = Color.White.copy(alpha = 0.22f)
                    val glowSolid = glowColor.copy(alpha = 1f)
                    val cordLit = lerp(glowSolid, Color.White, 0.35f)
                    val cordStroke = Stroke(width = cordWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    val sheenStroke = Stroke(width = cordWidth * 0.3f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    val glowWide = Stroke(width = cordWidth * 6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    val glowMid = Stroke(width = cordWidth * 3f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    val threadPath = Path()
                    val cordPath = Path()
                    val point = FloatArray(4)
                    val xs = FloatArray(BEADS_PER_ROUND)
                    val ys = FloatArray(BEADS_PER_ROUND)
                    val lifts = FloatArray(BEADS_PER_ROUND)
                    val angles = FloatArray(BEADS_PER_ROUND)
                    val glowStops = Array(13) { (it / 12f) to Color.Transparent }

                    onDrawBehind {
                        // Where each bead sits for the current (possibly fractional) position.
                        val v = controller.position.value.coerceAtLeast(0f)
                        val round = floor(v / BEADS_PER_ROUND).toInt()
                        val leftFirst = round % 2 == 1
                        val moved = v - round * BEADS_PER_ROUND
                        var movingIndex = -1
                        var movingS = 0f
                        var movingLift = 0f
                        // The free cord runs between the two piles: from the last bead still
                        // waiting to the nearest one already counted (or the imam bead).
                        var freeStart = RingGeometry.IMAM / 2f
                        var freeEnd = RingGeometry.LOOP - RingGeometry.IMAM / 2f
                        val knock = controller.bump.value
                        for (i in 0 until BEADS_PER_ROUND) {
                            val progress = (moved - i).coerceIn(0f, 1f)
                            val start = RingGeometry.PILE_OFFSET + (BEADS_PER_ROUND - 1 - i)
                            val end = RingGeometry.LOOP - RingGeometry.PILE_OFFSET - i
                            var s = start + (end - start) * progress
                            // The landing knock runs into the pile, fading bead by bead.
                            if (knock != 0f && progress > 0f) {
                                s += knock * exp(-0.6f * (moved - 1f - i).coerceAtLeast(0f))
                            }
                            val lift = if (progress > 0f && progress < 1f) sin(PI.toFloat() * progress) else 0f
                            when {
                                lift > 0f -> {
                                    movingIndex = i
                                    movingS = s
                                    movingLift = lift
                                }
                                progress <= 0f -> freeStart = max(freeStart, s + 0.5f)
                                else -> freeEnd = min(freeEnd, s - 0.5f)
                            }
                            loop.place(s * d, leftFirst, cx, cy, point)
                            // A sliding bead lifts a little off the loop, outwards, and tilts as
                            // the thumb drags it.
                            val rise = lift * d * 0.10f
                            xs[i] = point[0] + point[2] * rise
                            ys[i] = point[1] + point[3] * rise
                            lifts[i] = lift
                            // The long axis follows the cord (the tangent, a quarter turn from the normal).
                            angles[i] = atan2(point[3], point[2]) * RAD_TO_DEG + 90f +
                                lift * SLIDE_TILT_DEGREES * (if (leftFirst) -1f else 1f)
                        }

                        // The cord: the sliding bead pulls the free stretch out with it, and once
                        // plucked that stretch swings on a damped spring until it settles.
                        val wave = controller.cordWave.value * d
                        val pull = movingLift * d * 0.10f
                        val cordMoving = abs(wave) > 0.2f || pull > 0.2f
                        val span = freeEnd - freeStart
                        if (cordMoving && span > 0.1f) {
                            cordPath.reset()
                            for (k in 0..CORD_SAMPLES) {
                                val s = RingGeometry.LOOP * k / CORD_SAMPLES
                                loop.place(s * d, leftFirst, cx, cy, point)
                                var offset = 0f
                                if (s > freeStart && s < freeEnd) {
                                    offset += wave * sin(PI.toFloat() * (s - freeStart) / span)
                                    if (movingIndex >= 0) {
                                        // A string pulled at one point: straight to each fixed end.
                                        offset += pull * if (s <= movingS) {
                                            ((s - freeStart) / (movingS - freeStart).coerceAtLeast(0.01f)).coerceIn(0f, 1f)
                                        } else {
                                            ((freeEnd - s) / (freeEnd - movingS).coerceAtLeast(0.01f)).coerceIn(0f, 1f)
                                        }
                                    }
                                }
                                val x = point[0] + point[2] * offset
                                val y = point[1] + point[3] * offset
                                if (k == 0) cordPath.moveTo(x, y) else cordPath.lineTo(x, y)
                            }
                            cordPath.close()
                        }

                        // Light running along the cord after a count, brightest at the counted bead.
                        val lit = controller.cordGlow.value
                        val glowBead = controller.glowingBead
                        val cordBrush: Brush? = if (lit > 0.01f) {
                            val focus = if (glowBead in 0 until BEADS_PER_ROUND) {
                                atan2(ys[glowBead] - cy, xs[glowBead] - cx)
                            } else {
                                (PI / 2.0).toFloat()
                            }
                            for (k in glowStops.indices) {
                                val angle = TWO_PI * k / (glowStops.size - 1)
                                val near = (1f + cos(angle - focus)) / 2f
                                glowStops[k] = (k / (glowStops.size - 1f)) to
                                    glowSolid.copy(alpha = 0.30f + 0.70f * near * near)
                            }
                            Brush.sweepGradient(*glowStops, center = Offset(cx, cy))
                        } else {
                            null
                        }

                        if (cordBrush != null) {
                            if (cordMoving) {
                                drawPath(cordPath, cordBrush, alpha = 0.16f * lit, style = glowWide)
                                drawPath(cordPath, cordBrush, alpha = 0.34f * lit, style = glowMid)
                            } else {
                                drawOval(cordBrush, ovalTopLeft, ovalSize, alpha = 0.16f * lit, style = glowWide)
                                drawOval(cordBrush, ovalTopLeft, ovalSize, alpha = 0.34f * lit, style = glowMid)
                            }
                        }
                        val cordColour = if (lit > 0.01f) lerp(beads.cord, cordLit, 0.75f * lit) else beads.cord
                        if (cordMoving) {
                            drawPath(cordPath, cordColour, style = cordStroke)
                            drawPath(cordPath, sheen, style = sheenStroke)
                        } else {
                            drawOval(cordColour, ovalTopLeft, ovalSize, style = cordStroke)
                            // A faint silky sheen along the cord
                            drawOval(
                                sheen,
                                Offset(ovalTopLeft.x + sheenInset, ovalTopLeft.y + sheenInset),
                                Size(ovalSize.width - 2f * sheenInset, ovalSize.height - 2f * sheenInset),
                                style = sheenStroke
                            )
                        }

                        // Tassel, swinging from the knot; the threads trail behind the swing.
                        val sway = controller.tasselSway.value
                        rotate(degrees = sway, pivot = knot) {
                            val bend = -sway * DEG_TO_RAD * 0.55f
                            for (t in 0 until TASSEL_THREADS) {
                                val f = t / (TASSEL_THREADS - 1f) - 0.5f
                                val spread = f * 0.5f
                                val length = tasselLength * (1f - 0.08f * abs(sin(t * 1.7f)))
                                val sx = knot.x + f * stemWidth * 0.7f
                                val sy = knot.y + d * 0.1f
                                val controlAngle = spread * 0.45f + bend * 0.35f
                                val endAngle = spread + bend
                                threadPath.reset()
                                threadPath.moveTo(sx, sy)
                                threadPath.quadraticTo(
                                    sx + sin(controlAngle) * length * 0.55f,
                                    sy + cos(controlAngle) * length * 0.55f,
                                    sx + sin(endAngle) * length,
                                    sy + cos(endAngle) * length
                                )
                                drawPath(
                                    threadPath,
                                    brush = tasselBrush,
                                    style = Stroke(width = threadWidth, cap = StrokeCap.Round)
                                )
                                if (t % 3 == 1) {
                                    drawPath(
                                        threadPath,
                                        color = sheen,
                                        style = Stroke(width = threadWidth * 0.45f, cap = StrokeCap.Round)
                                    )
                                }
                                // The tassel's threads catch some of the cord's light too.
                                if (lit > 0.01f && t % 2 == 0) {
                                    drawPath(
                                        threadPath,
                                        color = cordLit,
                                        alpha = 0.40f * lit,
                                        style = Stroke(width = threadWidth * 0.6f, cap = StrokeCap.Round)
                                    )
                                }
                            }
                            drawRoundRect(
                                brush = bandBrush,
                                topLeft = Offset(knot.x - bandWidth / 2f, knot.y - d * 0.04f),
                                size = Size(bandWidth, d * 0.34f),
                                cornerRadius = CornerRadius(d * 0.1f)
                            )
                        }

                        // Soft shadows under everything that rests on the surface
                        val imamShadowAt = Offset(imamCenter.x + d * 0.10f, imamCenter.y + d * 0.16f)
                        rotate(90f, pivot = imamShadowAt) {
                            drawImage(
                                imamShadow,
                                topLeft = Offset(imamShadowAt.x - imamShadowHalf, imamShadowAt.y - imamShadowHalf)
                            )
                        }
                        for (i in 0 until BEADS_PER_ROUND) {
                            val lift = lifts[i]
                            val reach = 1f + lift * 1.6f
                            val at = Offset(xs[i] + d * 0.10f * reach, ys[i] + d * 0.16f * reach)
                            rotate(angles[i], pivot = at) {
                                drawImage(
                                    shadowSprite,
                                    topLeft = Offset(at.x - shadowHalf, at.y - shadowHalf),
                                    alpha = 1f - 0.4f * lift
                                )
                            }
                        }

                        // Metal cap under the imam bead, then the imam bead itself
                        drawRoundRect(
                            brush = stemBrush,
                            topLeft = Offset(cx - stemWidth / 2f, stemTop),
                            size = Size(stemWidth, stemHeight),
                            cornerRadius = CornerRadius(stemWidth * 0.3f)
                        )
                        drawImage(imamSprite, topLeft = Offset(imamCenter.x - imamHalf, imamCenter.y - imamHalf))

                        // Resting beads first, then the sliding one so it passes over its neighbours.
                        // The counted bead's halo sits behind the beads, so it glows out around them.
                        val glowLevel = controller.glow.value
                        val glowing = glowBead in 0 until BEADS_PER_ROUND && glowLevel > 0.01f
                        if (glowing) {
                            val pivot = Offset(xs[glowBead], ys[glowBead])
                            scale(0.80f + 0.30f * glowLevel, pivot = pivot) {
                                drawImage(
                                    haloSprite,
                                    topLeft = Offset(pivot.x - haloHalf, pivot.y - haloHalf),
                                    alpha = glowLevel
                                )
                            }
                        }

                        // Each bead: its own stone turned along the cord, then the light for that angle.
                        fun drawBead(i: Int) {
                            val pivot = Offset(xs[i], ys[i])
                            val angle = angles[i]
                            rotate(angle, pivot = pivot) {
                                drawImage(bodySprites[i], topLeft = Offset(pivot.x - beadHalf, pivot.y - beadHalf))
                            }
                            val step = ((angle.mod(180f)) / (180f / LIGHT_STEPS)).roundToInt() % LIGHT_STEPS
                            drawImage(lightSprites[step], topLeft = Offset(pivot.x - lightHalf, pivot.y - lightHalf))
                        }
                        for (i in 0 until BEADS_PER_ROUND) {
                            if (i != movingIndex) drawBead(i)
                        }
                        if (movingIndex >= 0) {
                            val pivot = Offset(xs[movingIndex], ys[movingIndex])
                            scale(1f + 0.05f * lifts[movingIndex], pivot = pivot) { drawBead(movingIndex) }
                        }

                        // A soft luminous rim and inner light on the glowing bead itself.
                        if (glowing) {
                            val pivot = Offset(xs[glowBead], ys[glowBead])
                            val lift = 1f + 0.05f * lifts[glowBead]
                            rotate(angles[glowBead], pivot = pivot) {
                                scale(lift, pivot = pivot) {
                                    drawOval(
                                        color = glowSolid,
                                        topLeft = Offset(pivot.x - d * 0.53f, pivot.y - d * 0.53f * BEAD_ASPECT),
                                        size = Size(d * 1.06f, d * 1.06f * BEAD_ASPECT),
                                        alpha = 0.60f * glowLevel,
                                        style = Stroke(width = max(d * 0.06f, 1.2.dp.toPx()))
                                    )
                                    drawImage(
                                        innerLight,
                                        topLeft = Offset(pivot.x - innerLightHalf, pivot.y - innerLightHalf),
                                        alpha = glowLevel
                                    )
                                }
                            }
                        }

                        // Stones catching the light: after a count a soft ripple of glints runs
                        // through the beads, each bead flashing once; the sliding bead glints as it
                        // crosses.
                        val ripple = controller.sparkle.value
                        for (i in 0 until BEADS_PER_ROUND) {
                            val flash = if (i == movingIndex) {
                                lifts[i]
                            } else if (ripple < 1f) {
                                val phase = (i * 0.618034f + 0.17f) % 1f
                                val local = (ripple * 1.3f - phase) / 0.22f
                                if (local > 0f && local < 1f) sin(PI.toFloat() * local) else 0f
                            } else {
                                0f
                            }
                            if (flash < 0.03f) continue
                            // Glints sit on the lit, upper-left side of the stone.
                            val angle = i * 2.399963f
                            val pivot = Offset(
                                xs[i] - d * 0.12f + cos(angle) * d * 0.10f,
                                ys[i] - d * 0.10f + sin(angle) * d * 0.06f
                            )
                            scale(0.40f + 0.45f * flash, pivot = pivot) {
                                drawImage(
                                    starSprite,
                                    topLeft = Offset(pivot.x - starHalf, pivot.y - starHalf),
                                    alpha = 0.65f * flash
                                )
                            }
                        }
                    }
                }
        )

        // The count, inside the loop.
        val innerX = (geometry.radiusX - geometry.bead * 0.75f).coerceAtLeast(1f)
        val innerY = (geometry.radiusY - geometry.bead * 0.75f).coerceAtLeast(1f)
        val innerWidthDp = with(density) { (innerX * 2f).toDp() }
        val innerHeightDp = with(density) { (innerY * 2f).toDp() }
        Box(
            modifier = Modifier
                .offset {
                    IntOffset(
                        (geometry.centerX - innerX).roundToInt(),
                        (geometry.centerY - innerY).roundToInt()
                    )
                }
                .size(innerWidthDp, innerHeightDp),
            contentAlignment = Alignment.Center
        ) {
            RingCenter(
                count = count,
                targetCount = targetCount,
                cycleText = cycleText,
                lifetimeText = lifetimeText,
                innerRadius = with(density) { min(innerX, innerY).toDp() }
            )
        }
    }
}

@Composable
private fun RingCenter(
    count: Int,
    targetCount: Int?,
    cycleText: String?,
    lifetimeText: String,
    innerRadius: Dp
) {
    val palette = LocalMeeqatPalette.current
    val countSize = (innerRadius.value * 0.5f).coerceIn(26f, 68f).sp
    val showDetails = innerRadius >= 58.dp
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        AnimatedContent(
            targetState = count,
            transitionSpec = {
                val transform = if (targetState > initialState) {
                    (slideInVertically(tween(220)) { it / 2 } + fadeIn(tween(220))) togetherWith
                        (slideOutVertically(tween(180)) { -it / 2 } + fadeOut(tween(160)))
                } else {
                    fadeIn(tween(220)) togetherWith fadeOut(tween(160))
                }
                transform using SizeTransform(clip = false)
            },
            label = "tasbih_count"
        ) { value ->
            Text(
                text = value.toString(),
                style = MaterialTheme.typography.displayMedium.copy(
                    fontSize = countSize,
                    lineHeight = countSize * 1.1f
                ),
                fontWeight = FontWeight.SemiBold,
                color = palette.accent,
                maxLines = 1
            )
        }
        Text(
            text = if (targetCount != null && targetCount > 0) "/ $targetCount" else "/ ∞",
            style = MaterialTheme.typography.titleSmall,
            color = palette.textSecondary
        )
        if (showDetails) {
            Spacer(modifier = Modifier.height(6.dp))
            if (cycleText != null) {
                Text(
                    text = cycleText,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textMuted,
                    textAlign = TextAlign.Center,
                    maxLines = 1
                )
            }
            Text(
                text = lifetimeText,
                style = MaterialTheme.typography.labelSmall,
                color = palette.textMuted,
                textAlign = TextAlign.Center,
                maxLines = 1
            )
        }
    }
}

/** One count per touch: a tap, or a swipe of a short distance in any direction. */
private suspend fun PointerInputScope.detectTasbihCounts(onCount: () -> Unit) {
    val swipeDistance = 22.dp.toPx()
    val tapSlop = viewConfiguration.touchSlop
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false)
        down.consume()
        val pointerId = down.id
        var travelled = 0f
        var counted = false
        while (true) {
            val event = awaitPointerEvent()
            val change = event.changes.firstOrNull { it.id == pointerId } ?: break
            if (!change.pressed) {
                if (!counted && travelled <= tapSlop) onCount()
                change.consume()
                break
            }
            travelled += (change.position - change.previousPosition).getDistance()
            change.consume()
            if (!counted && travelled >= swipeDistance) {
                counted = true
                onCount()
            }
        }
    }
}

/**
 * The tasbih's layout: the loop's centre, its half-width and half-height (equal for a round
 * loop), and the bead size.
 */
@Immutable
private data class RingGeometry(
    val centerX: Float,
    val centerY: Float,
    val radiusX: Float,
    val radiusY: Float,
    val bead: Float
) {
    companion object {
        /** Imam bead centre to the nearest bead of either pile, in bead diameters. */
        const val PILE_OFFSET = 1.45f

        /** Free cord between the two piles, centre to centre, in bead diameters. */
        const val FREE_STRING = 4.6f

        /** The whole loop, in bead diameters. */
        const val LOOP = (BEADS_PER_ROUND - 2) + 2 * PILE_OFFSET + FREE_STRING

        /** Imam bead size relative to a bead. */
        const val IMAM = 1.45f

        /** Room needed outside the cord line above and to the sides (a lifted bead), in bead diameters. */
        const val ABOVE = 0.8f

        /**
         * Imam bead centre down to the tip of the tassel, in bead diameters: the knot sits about
         * 1.02 below, the threads start 0.1 lower and hang 1.7, so the tip is near 2.86.
         */
        const val BELOW = 2.95f

        /** How far the loop may stretch into a tall oval: height over width. */
        private const val MAX_STRETCH = 1.32f

        /**
         * The largest beads that fit: a round loop, or, when the space is taller than a round
         * loop needs, an oval stretched (up to [MAX_STRETCH]) to fill the height.
         */
        fun fit(width: Float, height: Float, padding: Float, maxRadius: Float): RingGeometry {
            val w = width - 2f * padding
            val h = height - 2f * padding
            var bestBead = 0f
            var bestRadiusX = 8f
            var bestStretch = 1f
            var stretch = 1f
            while (stretch <= MAX_STRETCH + 1e-4f) {
                // Bead diameter per unit of half-width, for this oval.
                val k = ovalPerimeter(1f, stretch) / LOOP
                val byWidth = w / (2f + 2f * ABOVE * k)
                val byHeight = h / (2f * stretch + (ABOVE + BELOW) * k)
                val radiusX = min(min(byWidth, byHeight), maxRadius).coerceAtLeast(8f)
                val bead = k * radiusX
                // Stretch only for a real gain: rounder is the more natural shape.
                if (bead > bestBead * 1.004f) {
                    bestBead = bead
                    bestRadiusX = radiusX
                    bestStretch = stretch
                }
                stretch += 0.02f
            }
            val radiusY = bestRadiusX * bestStretch
            val assembly = 2f * radiusY + (ABOVE + BELOW) * bestBead
            val top = ((height - assembly) / 2f).coerceAtLeast(padding)
            return RingGeometry(
                centerX = width / 2f,
                centerY = top + ABOVE * bestBead + radiusY,
                radiusX = bestRadiusX,
                radiusY = radiusY,
                bead = bestBead
            )
        }

        /** Ramanujan's close approximation of an ellipse's perimeter. */
        private fun ovalPerimeter(a: Float, b: Float): Float =
            (PI * (3f * (a + b) - sqrt((3f * a + b) * (a + 3f * b)))).toFloat()
    }
}

/**
 * Places points along an oval loop by distance travelled from its bottom, so beads keep an even
 * spacing however round or stretched the loop is.
 */
private class OvalLoop(private val radiusX: Float, private val radiusY: Float) {
    private val cumulative = FloatArray(SAMPLES + 1)
    private val perimeter: Float

    init {
        // Angle t runs from the bottom, heading left first: (-rx sin t, ry cos t).
        var previousX = 0f
        var previousY = radiusY
        var total = 0f
        for (k in 1..SAMPLES) {
            val t = TWO_PI * k / SAMPLES
            val x = -radiusX * sin(t)
            val y = radiusY * cos(t)
            total += hypot(x - previousX, y - previousY)
            cumulative[k] = total
            previousX = x
            previousY = y
        }
        perimeter = total
    }

    /**
     * The point [distance] pixels round the loop from the bottom, heading left first when
     * [leftFirst] (else right first): writes x, y and the outward unit normal (nx, ny) to [out].
     */
    fun place(distance: Float, leftFirst: Boolean, centerX: Float, centerY: Float, out: FloatArray) {
        var u = distance % perimeter
        if (u < 0f) u += perimeter
        var lo = 0
        var hi = SAMPLES
        while (hi - lo > 1) {
            val mid = (lo + hi) ushr 1
            if (cumulative[mid] <= u) lo = mid else hi = mid
        }
        val segment = cumulative[hi] - cumulative[lo]
        val fraction = if (segment > 0f) (u - cumulative[lo]) / segment else 0f
        val t = TWO_PI * (lo + fraction) / SAMPLES
        val sinT = sin(t)
        val cosT = cos(t)
        val side = if (leftFirst) 1f else -1f
        out[0] = centerX - side * radiusX * sinT
        out[1] = centerY + radiusY * cosT
        // Outward normal of the oval at that point.
        val nx = -side * sinT / radiusX
        val ny = cosT / radiusY
        val length = sqrt(nx * nx + ny * ny).coerceAtLeast(1e-6f)
        out[2] = nx / length
        out[3] = ny / length
    }

    private companion object {
        const val SAMPLES = 720
    }
}

/** What the bead pictures depend on. */
internal data class BeadSpriteKey(
    val tint: GlassTint,
    val shadowAlpha: Float,
    val glowColor: Color,
    val bead: Float,
    val density: Float
)

/** Every picture the ring draws, painted for one [key]. */
internal class BeadSprites(
    val key: BeadSpriteKey,
    val bodies: Array<ImageBitmap>,
    val lights: Array<ImageBitmap>,
    val imam: ImageBitmap,
    val shadow: ImageBitmap,
    val imamShadow: ImageBitmap,
    val halo: ImageBitmap,
    val innerLight: ImageBitmap,
    val star: ImageBitmap
)

/** The last set painted (about 1.5 MB), so returning to the tasbih shows the beads at once. */
private object BeadSpriteCache {
    @Volatile
    private var last: BeadSprites? = null

    fun get(key: BeadSpriteKey): BeadSprites? = last?.takeIf { it.key == key }

    fun put(sprites: BeadSprites) {
        last = sprites
    }
}

/** Paints the beads: safe off the main thread (software canvases on fresh bitmaps). */
private fun renderBeadSprites(density: Density, key: BeadSpriteKey): BeadSprites {
    val d = key.bead.coerceAtLeast(4f)
    val tint = key.tint
    return BeadSprites(
        key = key,
        bodies = Array(BEADS_PER_ROUND) { i -> renderBeadBody(density, d, tint, seed = i + 1) },
        lights = Array(LIGHT_STEPS) { step ->
            renderBeadLight(density, d, tint, angleDegrees = step * 180f / LIGHT_STEPS)
        },
        // The imam bead hangs upright.
        imam = renderGlassBead(density, d * RingGeometry.IMAM, tint, seed = 101, angleDegrees = 90f, aspect = IMAM_ASPECT),
        shadow = renderBeadShadow(density, d, key.shadowAlpha),
        imamShadow = renderBeadShadow(density, d * RingGeometry.IMAM, key.shadowAlpha, IMAM_ASPECT),
        halo = renderHaloSprite(density, d, key.glowColor),
        innerLight = renderInnerLightSprite(density, d),
        star = renderStarSprite(density, d, key.glowColor)
    )
}

/** The soft halo around a glowing bead, in the bead's own light: about 2.6 beads across. */
private fun renderHaloSprite(density: Density, diameter: Float, color: Color): ImageBitmap {
    val r = diameter * 1.3f
    val px = ceil(r * 2f).toInt().coerceAtLeast(4) + 2
    val image = ImageBitmap(px, px)
    CanvasDrawScope().draw(density, LayoutDirection.Ltr, Canvas(image), Size(px.toFloat(), px.toFloat())) {
        val c = Offset(px / 2f, px / 2f)
        val solid = color.copy(alpha = 1f)
        drawCircle(
            brush = Brush.radialGradient(
                0f to solid.copy(alpha = 0.55f),
                0.38f to solid.copy(alpha = 0.34f),
                0.70f to solid.copy(alpha = 0.11f),
                1f to solid.copy(alpha = 0f),
                center = c,
                radius = r
            ),
            radius = r,
            center = c
        )
    }
    return image
}

/** White light filling a glowing bead from the inside: an oval lying along the x axis. */
private fun renderInnerLightSprite(density: Density, diameter: Float): ImageBitmap {
    val r = diameter * 0.5f
    val px = ceil(r * 2f).toInt().coerceAtLeast(4) + 2
    val image = ImageBitmap(px, px)
    CanvasDrawScope().draw(density, LayoutDirection.Ltr, Canvas(image), Size(px.toFloat(), px.toFloat())) {
        val c = Offset(px / 2f, px / 2f)
        scale(1f, BEAD_ASPECT, pivot = c) {
            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Color.White.copy(alpha = 0.40f), Color.White.copy(alpha = 0f)),
                    center = c,
                    radius = r
                ),
                radius = r,
                center = c
            )
        }
    }
    return image
}

/**
 * A glint of glitter catching the light: a four-pointed white star with a soft glow in the
 * bead's light, about half a bead across.
 */
private fun renderStarSprite(density: Density, diameter: Float, color: Color): ImageBitmap {
    val r = diameter * 0.30f
    val px = ceil(r * 2f).toInt().coerceAtLeast(4) + 2
    val image = ImageBitmap(px, px)
    CanvasDrawScope().draw(density, LayoutDirection.Ltr, Canvas(image), Size(px.toFloat(), px.toFloat())) {
        val c = Offset(px / 2f, px / 2f)
        drawCircle(
            brush = Brush.radialGradient(
                listOf(color.copy(alpha = 0.55f), color.copy(alpha = 0f)),
                center = c,
                radius = r * 0.55f
            ),
            radius = r * 0.55f,
            center = c
        )
        val waist = r * 0.13f
        val star = Path().apply {
            moveTo(c.x, c.y - r)
            lineTo(c.x + waist, c.y - waist)
            lineTo(c.x + r, c.y)
            lineTo(c.x + waist, c.y + waist)
            lineTo(c.x, c.y + r)
            lineTo(c.x - waist, c.y + waist)
            lineTo(c.x - r, c.y)
            lineTo(c.x - waist, c.y - waist)
            close()
        }
        drawPath(star, color = Color.White)
        drawCircle(color = Color.White, radius = r * 0.16f, center = c)
    }
    return image
}
