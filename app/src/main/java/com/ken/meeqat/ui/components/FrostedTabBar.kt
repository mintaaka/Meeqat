package com.ken.meeqat.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.ken.meeqat.core.haptics.AppHaptics
import com.ken.meeqat.domain.model.VibrationStrength
import com.ken.meeqat.ui.theme.LocalMeeqatPalette
import kotlinx.coroutines.launch
import kotlin.math.abs

/** One tab of [FrostedTabBar]: its outline icon at rest, the filled one when it is the open tab. */
@Immutable
data class FrostedTab(val label: String, val icon: ImageVector, val selectedIcon: ImageVector)

/** Room a tab screen leaves at its bottom (above the system bar) so its content clears the bar. */
val TabBarClearance = 92.dp

private val BarPadding = 6.dp
private val ItemHeight = 56.dp
private val BarMaxWidth = 480.dp
private val BarSideMargin = 16.dp

/** The open tab's pill glides with this spring: quick, landing with a small overshoot. */
private val LensGlide = spring<Float>(dampingRatio = 0.82f, stiffness = 1000f)

/** Strength of the glow under the open tab at even steps out from its heart. */
private val BloomFalloff = floatArrayOf(1f, 0.92f, 0.74f, 0.52f, 0.32f, 0.17f, 0.07f, 0.02f, 0f)

/**
 * One floating frosted-glass tab bar holding every tab and, last, the menu. The design follows
 * HackerTube's (MeeTube's) glass bar, rebuilt here in Compose:
 *
 * - a smooth milky glass capsule with a frost sheen and a specular rim lit from the top,
 *   floating 16 dp from the sides of the screen and capped at 480 dp wide;
 * - the open tab shows its filled icon in the accent colour over a soft pill, with a glow
 *   ("bloom") under its icon; the other tabs show outline icons, dimmed;
 * - switching glides the pill to the new tab on a spring. It swells and stretches with its speed
 *   like a lens, the glow travels with it, and the bar jiggles toward the side you moved to;
 * - a finger dragged along the bar swells the bar, carries the pill under the finger, pops the
 *   tab beneath it with a haptic tick at every tab, and opens that tab on release.
 *
 * Only drawing state changes while it animates, so it adds no recomposition per frame.
 */
@Composable
fun FrostedTabBar(
    tabs: List<FrostedTab>,
    selectedIndex: Int,
    menuLabel: String,
    menuIcon: ImageVector,
    hapticsEnabled: Boolean,
    vibrationStrength: VibrationStrength,
    onSelect: (Int) -> Unit,
    onMenu: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalMeeqatPalette.current
    val context = LocalContext.current
    val view = LocalView.current
    val density = LocalDensity.current
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val scope = rememberCoroutineScope()

    val count = tabs.size + 1 // the tabs, then the menu
    val menuIndex = tabs.size

    val latestSelected by rememberUpdatedState(selectedIndex)
    val latestOnSelect by rememberUpdatedState(onSelect)
    val latestOnMenu by rememberUpdatedState(onMenu)
    val latestHaptics by rememberUpdatedState(hapticsEnabled)
    val latestStrength by rememberUpdatedState(vibrationStrength)

    var barSize by remember { mutableStateOf(IntSize.Zero) }
    val padPx = with(density) { BarPadding.toPx() }
    val jigglePx = with(density) { 6.dp.toPx() }

    // Where the open tab's pill is (its centre, in the bar's pixels).
    val lensX = remember { Animatable(0f) }
    var lensReady by remember { mutableStateOf(false) }
    var dragging by remember { mutableStateOf(false) }
    var hovered by remember { mutableIntStateOf(-1) }
    // Sideways jiggle of the whole bar after a switch.
    val barShift = remember { Animatable(0f) }

    fun slotWidth(): Float = (barSize.width - 2 * padPx) / count

    /** Centre of slot [index], mirrored when the bar runs right to left (Urdu). */
    fun centreOf(index: Int): Float {
        val ltr = padPx + slotWidth() * (index + 0.5f)
        return if (isRtl) barSize.width - ltr else ltr
    }

    fun indexAt(x: Float): Int {
        val ltrX = if (isRtl) barSize.width - x else x
        return ((ltrX - padPx) / slotWidth()).toInt().coerceIn(0, count - 1)
    }

    fun tick() = AppHaptics.pulseTab(context, view, latestHaptics, latestStrength)

    /** A tap (or TalkBack's click) on slot [index]. */
    fun activate(index: Int) {
        tick()
        if (index == menuIndex) {
            latestOnMenu()
            return
        }
        val current = latestSelected
        if (index == current) return
        if (current in tabs.indices && barSize.width > 0) {
            val direction = if (centreOf(index) > centreOf(current)) 1f else -1f
            scope.launch {
                barShift.animateTo(direction * jigglePx, tween(90, easing = FastOutSlowInEasing))
                barShift.animateTo(0f, spring(dampingRatio = 0.3f, stiffness = 380f))
            }
        }
        latestOnSelect(index)
    }

    // The pill follows the open tab: placed at once the first time, gliding after that.
    LaunchedEffect(selectedIndex, barSize, isRtl) {
        if (barSize.width == 0 || selectedIndex !in tabs.indices) return@LaunchedEffect
        val target = centreOf(selectedIndex)
        if (!lensReady) {
            lensX.snapTo(target)
            lensReady = true
        } else if (!dragging) {
            lensX.animateTo(target, LensGlide)
        }
    }

    // 1 while the pill is lifted into a lens (gliding or carried by a finger), 0 at rest.
    val lift by animateFloatAsState(
        targetValue = if (dragging || lensX.isRunning) 1f else 0f,
        animationSpec = tween(if (dragging || lensX.isRunning) 110 else 200),
        label = "tabLensLift"
    )
    val barScale by animateFloatAsState(
        targetValue = if (dragging) 1.06f else 1f,
        animationSpec = spring(dampingRatio = 0.38f, stiffness = 420f),
        label = "tabBarPop"
    )

    val dark = palette.isDark
    // The app's shared frost (the same as every glass section).
    val fill = remember(palette) { Frost.fill(palette) }
    val sheen = remember(palette) { Frost.sheen(palette) }
    val rim = remember(palette) { Frost.rim(palette) }
    val hairline = Frost.hairline(palette)
    val restPill = if (dark) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.08f)
    val lensFill = if (dark) Color.White.copy(alpha = 0.22f) else Color.White.copy(alpha = 0.62f)
    val bloomColor = palette.accent
    val activeTint = palette.accent
    val inactiveTint = palette.textPrimary.copy(alpha = if (dark) 0.68f else 0.62f)
    val shadowColor = Frost.shadowColor(palette)
    val capsule = RoundedCornerShape(50)

    Box(
        modifier = modifier
            .padding(horizontal = BarSideMargin)
            .widthIn(max = BarMaxWidth)
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = barScale
                scaleY = barScale
                translationX = barShift.value
            }
            .shadow(elevation = Frost.BarElevation, shape = capsule, clip = false, ambientColor = shadowColor, spotColor = shadowColor)
            .onSizeChanged { barSize = it }
            .drawWithCache {
                val corner = CornerRadius(size.height / 2f)
                val rimWidth = 1.dp.toPx()
                val bloomRadius = 30.dp.toPx()
                val bloomStops = Array(BloomFalloff.size) { i ->
                    (i / (BloomFalloff.size - 1f)) to bloomColor.copy(alpha = 0.55f * BloomFalloff[i])
                }
                val bloomBrush = Brush.radialGradient(*bloomStops, center = Offset.Zero, radius = bloomRadius)
                val iconCentreY = padPx + 20.dp.toPx()
                val slotW = (size.width - 2 * padPx) / count
                val pillInset = 2.dp.toPx()
                val pillH = size.height - 2 * padPx
                val growW = 12.dp.toPx()
                val growH = 6.dp.toPx()
                val lensRim = 1.dp.toPx()

                onDrawBehind {
                    // Frosted capsule: smooth milky fill and a sheen from the top
                    drawRoundRect(fill, cornerRadius = corner)
                    drawRoundRect(sheen, cornerRadius = corner)

                    if (lensReady && (latestSelected in tabs.indices || dragging)) {
                        val x = lensX.value
                        val l = lift
                        // Faster glide, longer and flatter lens.
                        val speed = (abs(lensX.velocity) / (slotW * 10f)).coerceIn(0f, 1f)

                        // Glow under the open tab's icon, a flattened circle; dimmer mid-glide.
                        translate(x, iconCentreY) {
                            scale(1f, 0.8f, pivot = Offset.Zero) {
                                drawCircle(
                                    bloomBrush,
                                    radius = bloomRadius * (1f - 0.2f * l),
                                    center = Offset.Zero,
                                    alpha = 1f - 0.4f * l
                                )
                            }
                        }

                        // The pill, swelling into a clear lens while it moves.
                        val w = slotW - 2 * pillInset + growW * l + slotW * 0.26f * speed
                        val h = pillH + growH * l - pillH * 0.09f * speed
                        val topLeft = Offset(x - w / 2f, (size.height - h) / 2f)
                        val pillCorner = CornerRadius(h / 2f)
                        drawRoundRect(lerp(restPill, lensFill, l), topLeft, Size(w, h), pillCorner)
                        if (l > 0.01f) {
                            drawRoundRect(
                                Color.White,
                                topLeft,
                                Size(w, h),
                                pillCorner,
                                style = Stroke(width = lensRim),
                                alpha = 0.65f * l
                            )
                        }
                    }

                    drawRoundRect(
                        rim,
                        topLeft = Offset(rimWidth / 2f, rimWidth / 2f),
                        size = Size(size.width - rimWidth, size.height - rimWidth),
                        cornerRadius = CornerRadius(corner.x - rimWidth / 2f),
                        style = Stroke(width = rimWidth)
                    )
                    if (hairline != null) {
                        drawRoundRect(hairline, cornerRadius = corner, style = Stroke(width = 0.5.dp.toPx()))
                    }
                }
            }
            .pointerInput(count, isRtl) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    down.consume()
                    val startX = down.position.x
                    var dragged = false
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                change.consume()
                                if (!dragged) {
                                    activate(indexAt(startX))
                                } else {
                                    // Released after a drag: open the tab under the finger.
                                    val target = indexAt(change.position.x)
                                    dragging = false
                                    hovered = -1
                                    tick()
                                    when {
                                        target == menuIndex -> {
                                            latestOnMenu()
                                            if (latestSelected in tabs.indices) {
                                                scope.launch { lensX.animateTo(centreOf(latestSelected), LensGlide) }
                                            }
                                        }
                                        target != latestSelected -> latestOnSelect(target)
                                        else -> scope.launch { lensX.animateTo(centreOf(target), LensGlide) }
                                    }
                                }
                                break
                            }
                            if (!dragged && abs(change.position.x - startX) > viewConfiguration.touchSlop) {
                                dragged = true
                                dragging = true
                                hovered = indexAt(change.position.x)
                                tick()
                            }
                            if (dragged) {
                                change.consume()
                                val first = centreOf(0)
                                val last = centreOf(count - 1)
                                val x = change.position.x.coerceIn(minOf(first, last), maxOf(first, last))
                                scope.launch { lensX.snapTo(x) }
                                val over = indexAt(change.position.x)
                                if (over != hovered) {
                                    hovered = over
                                    tick()
                                }
                            }
                        }
                    } finally {
                        if (dragged) {
                            dragging = false
                            hovered = -1
                        }
                    }
                }
            }
            .padding(BarPadding)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(ItemHeight),
            verticalAlignment = Alignment.CenterVertically
        ) {
            for (i in 0 until count) {
                val isMenu = i == menuIndex
                val tab = tabs.getOrNull(i)
                val label = tab?.label ?: menuLabel
                val isOpen = !isMenu && i == selectedIndex
                val pop by animateFloatAsState(
                    targetValue = if (dragging && hovered == i) 1.3f else 1f,
                    animationSpec = spring(dampingRatio = 0.42f, stiffness = Spring.StiffnessMediumLow),
                    label = "tabPop"
                )
                val tint by animateColorAsState(
                    targetValue = if (isOpen) activeTint else inactiveTint,
                    animationSpec = tween(220),
                    label = "tabTint"
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .graphicsLayer {
                            scaleX = pop
                            scaleY = pop
                        }
                        .semantics(mergeDescendants = true) {
                            role = if (isMenu) Role.Button else Role.Tab
                            selected = isOpen
                            contentDescription = label
                            onClick(label = label) {
                                activate(i)
                                true
                            }
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = when {
                            tab == null -> menuIcon
                            isOpen -> tab.selectedIcon
                            else -> tab.icon
                        },
                        contentDescription = null,
                        tint = tint,
                        modifier = Modifier.size(24.dp)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    val labelStyle = MaterialTheme.typography.labelSmall
                    Text(
                        text = label,
                        style = labelStyle.copy(
                            lineHeight = labelStyle.fontSize * 1.2f,
                            platformStyle = PlatformTextStyle(includeFontPadding = false)
                        ),
                        fontWeight = if (isOpen) FontWeight.SemiBold else FontWeight.Medium,
                        color = tint,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
