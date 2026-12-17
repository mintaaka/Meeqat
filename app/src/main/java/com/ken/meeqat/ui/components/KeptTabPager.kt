package com.ken.meeqat.ui.components

import android.os.Build
import android.view.View
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Constraints
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.delay

/**
 * True while this page is the tab on screen and settled, false while it waits, kept alive, behind
 * the others (and while it is still sliding in). A page uses it to drop what only makes sense on
 * screen (a popup, full screen, the volume keys, the compass).
 */
val LocalTabShown = compositionLocalOf { true }

/** ColorOS-style curve: a quick start that settles long and gently. */
private val TabSlideEasing = CubicBezierEasing(0.30f, 0f, 0.10f, 1f)
private const val TAB_SLIDE_MS = 380
private const val HOST_FADE_OUT_MS = 160
private const val HOST_FADE_IN_MS = 220
private const val HOST_FADE_IN_DELAY_MS = 40

/** The other tabs are prepared this long after the first one shows, one at a time. */
private const val WARM_UP_DELAY_MS = 1_500L
private const val WARM_UP_STEP_MS = 400L

/**
 * The bottom tabs, each built once and then kept, so switching tabs never rebuilds a screen.
 *
 * A switch only moves two finished pages: the new one glides in from the side of the tab bar you
 * moved towards while the old one drifts the other way, fading and easing back (OPPO/ColorOS
 * style; mirrored when [reverseDirection], for Urdu). Each frame of the slide does no composition,
 * layout or recording; it only changes layer properties (translation, scale, alpha) that the GPU
 * applies while replaying the pages it already has.
 *
 * The fade multiplies alpha into each drawing ([CompositingStrategy.ModulateAlpha]) instead of
 * rendering the pages into offscreen textures first: no extra render passes and no full-screen
 * texture allocations, which tile-based Mali/Immortalis GPUs (MediaTek) pay for far more than
 * Adreno (Snapdragon). On Android 15+ the slide also asks for the display's high refresh rate,
 * since some phones otherwise run apps at 60 Hz.
 *
 * A page that is not showing is not placed, so it is neither drawn nor touchable, and its
 * lifecycle is held at CREATED: flows collected with lifecycle, back handlers and sensors bound to
 * it stop until it shows again. [LocalTabShown] tells it the same. The arriving page wakes only
 * once the slide has settled, so its data refresh never competes with the animation.
 *
 * [selectedIndex] -1 means a screen from the menu covers the tabs: they fade out and wait.
 */
@Composable
fun KeptTabPager(
    selectedIndex: Int,
    pageCount: Int,
    reverseDirection: Boolean,
    modifier: Modifier = Modifier,
    warmUp: Boolean = true,
    page: @Composable (index: Int) -> Unit
) {
    // The pages built so far, one bit each. A page is built on its first visit, or by the warm-up.
    var keptMask by remember { mutableIntStateOf(0) }
    val mask = if (selectedIndex >= 0) keptMask or (1 shl selectedIndex) else keptMask
    SideEffect { if (keptMask != mask) keptMask = mask }

    val switch = remember { TabSwitch(initialIndex = selectedIndex) }
    val latestReverse by rememberUpdatedState(reverseDirection)
    val view = LocalView.current

    LaunchedEffect(switch, selectedIndex) {
        if (selectedIndex < 0) {
            // A screen from the menu opens over the tabs.
            switch.settledIndex = -1
            switch.finishSlide()
            view.animatingFast {
                switch.hostAlpha.animateTo(0f, tween(HOST_FADE_OUT_MS))
            }
            return@LaunchedEffect
        }
        if (switch.hostAlpha.targetValue < 1f || switch.hostAlpha.value < 1f) {
            // Back from a menu screen: the tab fades in as that screen fades out.
            switch.settledIndex = -1
            switch.finishSlide()
            switch.shownIndex = selectedIndex
            view.animatingFast {
                switch.hostAlpha.animateTo(1f, tween(HOST_FADE_IN_MS, delayMillis = HOST_FADE_IN_DELAY_MS))
            }
            switch.settledIndex = selectedIndex
            return@LaunchedEffect
        }
        if (selectedIndex == switch.shownIndex) {
            switch.settledIndex = selectedIndex
            return@LaunchedEffect
        }
        val towardEnd = selectedIndex > switch.shownIndex
        switch.sign = if (towardEnd != latestReverse) 1f else -1f
        // The page leaving stops at once; the arriving one wakes when it has landed.
        switch.settledIndex = -1
        switch.leavingIndex = switch.shownIndex
        switch.shownIndex = selectedIndex
        switch.progress.snapTo(0f)
        view.animatingFast {
            switch.progress.animateTo(1f, tween(TAB_SLIDE_MS, easing = LinearEasing))
        }
        switch.leavingIndex = -1
        switch.settledIndex = selectedIndex
    }

    // Once the app has settled, build the tabs not visited yet, hidden and one at a time, so the
    // first switch to each is as smooth as every later one.
    if (warmUp) {
        LaunchedEffect(switch, pageCount) {
            delay(WARM_UP_DELAY_MS)
            for (index in 0 until pageCount) {
                if (keptMask and (1 shl index) == 0) {
                    keptMask = keptMask or (1 shl index)
                    delay(WARM_UP_STEP_MS)
                }
            }
        }
    }

    val hostShown by remember(switch) {
        derivedStateOf { switch.hostAlpha.value > 0f || switch.hostAlpha.targetValue > 0f }
    }
    val arrivingLayer: GraphicsLayerScope.() -> Unit = remember(switch) { { switch.arriving(this) } }
    val leavingLayer: GraphicsLayerScope.() -> Unit = remember(switch) { { switch.leaving(this) } }
    val settled = switch.settledIndex

    Layout(
        modifier = modifier.graphicsLayer {
            alpha = switch.hostAlpha.value
            compositingStrategy = CompositingStrategy.ModulateAlpha
        },
        content = {
            for (index in 0 until pageCount) {
                if (mask and (1 shl index) != 0) {
                    key(index) {
                        KeptPage(index = index, active = index == settled) { page(index) }
                    }
                }
            }
        }
    ) { measurables, constraints ->
        val width = if (constraints.hasBoundedWidth) constraints.maxWidth else constraints.minWidth
        val height = if (constraints.hasBoundedHeight) constraints.maxHeight else constraints.minHeight
        val pageConstraints = Constraints.fixed(width, height)
        // Every kept page is measured, so a lazy list builds its rows before the page first shows.
        val placeables = measurables.map { it.layoutId as Int to it.measure(pageConstraints) }
        layout(width, height) {
            if (!hostShown) return@layout
            val shown = switch.shownIndex
            val leaving = switch.leavingIndex
            for ((index, placeable) in placeables) {
                when (index) {
                    shown -> placeable.placeWithLayer(0, 0, zIndex = 1f, layerBlock = arrivingLayer)
                    leaving -> placeable.placeWithLayer(0, 0, zIndex = 0f, layerBlock = leavingLayer)
                    // Kept, but not placed: not drawn and not touchable.
                    else -> Unit
                }
            }
        }
    }
}

/**
 * Runs [block] (an animation) asking the display for its high refresh rate, on Android 15+ where a
 * view can vote for it; other phones simply ignore it.
 */
private suspend fun View.animatingFast(block: suspend () -> Unit) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) {
        block()
        return
    }
    val before = requestedFrameRate
    requestedFrameRate = View.REQUESTED_FRAME_RATE_CATEGORY_HIGH
    try {
        block()
    } finally {
        requestedFrameRate = before
    }
}

@Stable
private class TabSwitch(initialIndex: Int) {
    /** The page on screen, or arriving. */
    var shownIndex by mutableIntStateOf(initialIndex.coerceAtLeast(0))
    /** The page sliding away, or -1. */
    var leavingIndex by mutableIntStateOf(-1)
    /** The page that is on screen and has landed (awake), or -1 while sliding or covered. */
    var settledIndex by mutableIntStateOf(initialIndex)
    /** +1: the arriving page comes in from the right edge; -1: from the left. */
    var sign = 1f
    val progress = Animatable(1f)
    val hostAlpha = Animatable(if (initialIndex >= 0) 1f else 0f)

    suspend fun finishSlide() {
        leavingIndex = -1
        progress.snapTo(1f)
    }

    fun arriving(scope: GraphicsLayerScope) = with(scope) {
        val p = progress.value
        if (leavingIndex >= 0 && p < 1f) {
            val eased = TabSlideEasing.transform(p)
            translationX = sign * size.width * 0.35f * (1f - eased)
            alpha = LinearOutSlowInEasing.transform((p * 1.5f).coerceAtMost(1f))
            val scale = 0.97f + 0.03f * eased
            scaleX = scale
            scaleY = scale
        } else {
            translationX = 0f
            alpha = 1f
            scaleX = 1f
            scaleY = 1f
        }
        compositingStrategy = CompositingStrategy.ModulateAlpha
    }

    fun leaving(scope: GraphicsLayerScope) = with(scope) {
        val p = progress.value
        val eased = TabSlideEasing.transform(p)
        translationX = -sign * size.width * 0.22f * eased
        alpha = 1f - FastOutLinearInEasing.transform((p * 2f).coerceAtMost(1f))
        val scale = 1f - 0.05f * eased
        scaleX = scale
        scaleY = scale
        compositingStrategy = CompositingStrategy.ModulateAlpha
    }
}

/** One kept page, with its own lifecycle: the app's while it is active, held at CREATED otherwise. */
@Composable
private fun KeptPage(index: Int, active: Boolean, content: @Composable () -> Unit) {
    val parent = LocalLifecycleOwner.current
    val owner = remember(parent) { PageLifecycleOwner(parent.lifecycle) }
    DisposableEffect(owner) {
        owner.attach()
        onDispose { owner.detach() }
    }
    SideEffect { owner.setShown(active) }
    Box(modifier = Modifier.layoutId(index), propagateMinConstraints = true) {
        CompositionLocalProvider(
            LocalLifecycleOwner provides owner,
            LocalTabShown provides active
        ) {
            content()
        }
    }
}

private class PageLifecycleOwner(private val parent: Lifecycle) : LifecycleOwner {
    private val registry = LifecycleRegistry(this)
    override val lifecycle: Lifecycle get() = registry

    private var shown = false
    private var attached = false
    private val parentObserver = LifecycleEventObserver { _, _ -> sync() }

    fun attach() {
        attached = true
        parent.addObserver(parentObserver)
        sync()
    }

    fun setShown(value: Boolean) {
        if (shown == value) return
        shown = value
        sync()
    }

    fun detach() {
        attached = false
        parent.removeObserver(parentObserver)
        if (registry.currentState.isAtLeast(Lifecycle.State.CREATED)) {
            registry.currentState = Lifecycle.State.DESTROYED
        }
    }

    private fun sync() {
        if (!attached || registry.currentState == Lifecycle.State.DESTROYED) return
        val parentState = parent.currentState
        if (parentState == Lifecycle.State.DESTROYED) {
            if (registry.currentState.isAtLeast(Lifecycle.State.CREATED)) {
                registry.currentState = Lifecycle.State.DESTROYED
            }
            return
        }
        val target = if (shown) parentState else minOf(parentState, Lifecycle.State.CREATED)
        // A lifecycle cannot step back to INITIALIZED; the parent never does either.
        if (target == Lifecycle.State.INITIALIZED) return
        registry.currentState = target
    }
}
