package com.ken.meeqat.ui.tasbih

import android.content.Context
import androidx.compose.animation.AnimatedContent
import android.app.Activity
import android.content.ContextWrapper
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ken.meeqat.core.haptics.AppHaptics
import com.ken.meeqat.data.tasbih.TasbihCounterEngine
import com.ken.meeqat.data.tasbih.TasbihPhase
import com.ken.meeqat.data.tasbih.TasbihPreset
import com.ken.meeqat.domain.model.TasbihBeadStyle
import com.ken.meeqat.domain.model.UserPreferences
import com.ken.meeqat.domain.model.VibrationStrength
import com.ken.meeqat.ui.components.Frost
import com.ken.meeqat.ui.components.FrostChip
import com.ken.meeqat.ui.components.FrostPopup
import com.ken.meeqat.ui.components.LocalTabShown
import com.ken.meeqat.ui.components.FrostPopupItem
import com.ken.meeqat.ui.components.FrostPopupSwitch
import com.ken.meeqat.ui.components.FrostPopupTitle
import com.ken.meeqat.ui.components.GlassSurface
import com.ken.meeqat.ui.components.TabBarClearance
import com.ken.meeqat.ui.i18n.LocalMeeqatStrings
import com.ken.meeqat.ui.theme.LocalMeeqatPalette
import com.ken.meeqat.ui.theme.MeeqatFonts
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun TasbihRoute(
    viewModel: TasbihViewModel,
    onShowMessage: (String) -> Unit,
    onFullScreenChange: (Boolean) -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val view = LocalView.current
    val strings = LocalMeeqatStrings.current
    val prefs = state.preferences
    // The bead pulse follows the tasbih's own vibration switch (and the app's vibration setting).
    val latestBeadVibration by rememberUpdatedState(prefs.tasbihVibrationEnabled && prefs.hapticsEnabled)
    val latestStrength by rememberUpdatedState(prefs.vibrationStrength)
    var showCelebration by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val beadRing = remember(scope) { BeadRingController(scope) }

    // Full screen: only the tasbih, with the tab bar and the system bars out of the way.
    var fullScreen by rememberSaveable { mutableStateOf(false) }
    val latestOnFullScreenChange by rememberUpdatedState(onFullScreenChange)
    val latestHideStatusBar by rememberUpdatedState(prefs.hideStatusBar)
    BackHandler(enabled = fullScreen) { fullScreen = false }
    DisposableEffect(fullScreen) {
        // The value this effect was started with: onDispose must undo exactly this one.
        val isFull = fullScreen
        latestOnFullScreenChange(isFull)
        val window = context.findActivity()?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        if (isFull && controller != null) {
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        }
        onDispose {
            if (isFull) {
                controller?.show(WindowInsetsCompat.Type.navigationBars())
                // The status bar stays hidden only if the user chose that in Settings.
                if (!latestHideStatusBar) controller?.show(WindowInsetsCompat.Type.statusBars())
                latestOnFullScreenChange(false)
            }
        }
    }

    // The tab is kept alive while other tabs show: leaving it ends full screen, as before.
    val tabShown = LocalTabShown.current
    LaunchedEffect(tabShown) {
        if (!tabShown) fullScreen = false
    }

    // Volume keys count only while this screen is showing.
    DisposableEffect(viewModel, tabShown) {
        if (tabShown) {
            viewModel.setTasbihTabVisible(true)
            onDispose { viewModel.setTasbihTabVisible(false) }
        } else {
            onDispose { }
        }
    }

    // Keep the screen awake while counting.
    DisposableEffect(view, tabShown) {
        if (tabShown) {
            val previous = view.keepScreenOn
            view.keepScreenOn = true
            onDispose { view.keepScreenOn = previous }
        } else {
            onDispose { }
        }
    }

    // Every count (tap, swipe or volume key) slides one bead.
    LaunchedEffect(viewModel) {
        viewModel.beadForwardAnimations.collect {
            beadRing.step()
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.feedbackEvents.collect { event ->
            when (event) {
                TasbihFeedbackEvent.BeadTick ->
                    AppHaptics.pulseTasbihBead(context, view, latestBeadVibration, latestStrength)
                // The last bead of the tasbih: a longer pulse, and the beads gather.
                TasbihFeedbackEvent.RoundCompleted -> {
                    AppHaptics.pulseTasbihLastBead(context, view, latestBeadVibration, latestStrength)
                }
                TasbihFeedbackEvent.PhaseAdvanced -> {
                    AppHaptics.pulseTasbihLastBead(context, view, latestBeadVibration, latestStrength)
                    beadRing.completeRound()
                }
                TasbihFeedbackEvent.CycleCompleted -> {
                    AppHaptics.pulseTasbihLastBead(context, view, latestBeadVibration, latestStrength)
                    beadRing.completeRound()
                    showCelebration = true
                }
            }
        }
    }

    // Keep the beads in step with the saved count after a reset, a phase change or a tasbih switch.
    val active = state.activeTasbih
    val activeId = active?.id
    val phaseIndex = active?.currentPhaseIndex ?: 0
    val countInPhase = active?.currentPhaseCount ?: 0
    LaunchedEffect(activeId) {
        if (activeId != null) beadRing.syncTo(countInPhase, animate = beadRing.isInitialised)
    }
    LaunchedEffect(activeId, phaseIndex, countInPhase) {
        if (activeId == null) return@LaunchedEffect
        delay(450L)
        beadRing.syncTo(countInPhase, animate = true)
    }

    LaunchedEffect(showCelebration) {
        if (showCelebration) {
            delay(2_200L)
            showCelebration = false
        }
    }

    TasbihScreen(
        state = state,
        showCelebration = showCelebration,
        beadRing = beadRing,
        fullScreen = fullScreen,
        onToggleFullScreen = {
            AppHaptics.pulseTab(context, view, prefs.hapticsEnabled, prefs.vibrationStrength)
            fullScreen = !fullScreen
        },
        onSelectTasbih = viewModel::selectTasbih,
        onSelectPhase = viewModel::selectPhaseIndex,
        onCount = viewModel::countByTap,
        onResetCycle = viewModel::resetCycle,
        onToggleVolumeCounting = viewModel::setVolumeButtonCounting,
        onToggleVibration = viewModel::setTasbihVibrationEnabled,
        onSelectVibrationStrength = viewModel::setVibrationStrength,
        onSelectBeadStyle = viewModel::setTasbihBeadStyle,
        onCreateTasbih = viewModel::createTasbih,
        onUpdateTasbih = viewModel::updateTasbih,
        onDeleteTasbih = viewModel::deleteTasbih
    )
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
private fun TasbihScreen(
    state: TasbihUiState,
    showCelebration: Boolean,
    beadRing: BeadRingController,
    fullScreen: Boolean,
    onToggleFullScreen: () -> Unit,
    onSelectTasbih: (Long) -> Unit,
    onSelectPhase: (Int) -> Unit,
    onCount: () -> Unit,
    onResetCycle: () -> Unit,
    onToggleVolumeCounting: (Boolean) -> Unit,
    onToggleVibration: (Boolean) -> Unit,
    onSelectVibrationStrength: (VibrationStrength) -> Unit,
    onSelectBeadStyle: (TasbihBeadStyle) -> Unit,
    onCreateTasbih: (String, List<TasbihPhase>) -> Unit,
    onUpdateTasbih: (Long, String, List<TasbihPhase>) -> Unit,
    onDeleteTasbih: (Long) -> Unit
) {
    val palette = LocalMeeqatPalette.current
    val strings = LocalMeeqatStrings.current
    val context = LocalContext.current
    val view = LocalView.current
    val prefs = state.preferences
    val hapticsEnabled = prefs.hapticsEnabled
    val strength = prefs.vibrationStrength
    val statusTop = WindowInsets.statusBars.union(WindowInsets.displayCutout)
        .asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    val active = state.activeTasbih
    val phases = active?.phases.orEmpty()
    val phaseIndex = active?.currentPhaseIndex?.coerceIn(0, (phases.size - 1).coerceAtLeast(0)) ?: 0
    val currentPhase = phases.getOrNull(phaseIndex)

    var showCreateDialog by remember { mutableStateOf(false) }
    var editingTasbih by remember { mutableStateOf<TasbihPreset?>(null) }
    var showResetConfirm by remember { mutableStateOf(false) }

    val tapFeedback: () -> Unit = { AppHaptics.pulseTab(context, view, hapticsEnabled, strength) }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .padding(
                    start = if (fullScreen) 10.dp else 12.dp,
                    end = if (fullScreen) 10.dp else 12.dp,
                    top = statusTop + 8.dp,
                    // Full screen has no tab bar to clear.
                    bottom = navBottom + if (fullScreen) 12.dp else TabBarClearance
                ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // One row of three buttons (tasbih, bead colour, vibration), each opening
            // its options, so the beads get the rest of the screen. It folds away in full screen.
            AnimatedVisibility(
                visible = !fullScreen,
                enter = expandVertically(tween(260)) + fadeIn(tween(260)),
                exit = shrinkVertically(tween(260)) + fadeOut(tween(160))
            ) {
                TasbihToolbar(
                    tasbihs = state.tasbihs,
                    active = active,
                    prefs = prefs,
                    onSelectTasbih = { id ->
                        tapFeedback()
                        onSelectTasbih(id)
                    },
                    onCreateTasbih = { showCreateDialog = true },
                    onSelectBeadStyle = { style ->
                        tapFeedback()
                        onSelectBeadStyle(style)
                    },
                    onToggleVibration = { enabled ->
                        onToggleVibration(enabled)
                        // Felt at once, so the change is clear.
                        if (enabled) AppHaptics.pulseTasbihBead(context, view, true, strength)
                    },
                    onSelectVibrationStrength = { chosen ->
                        onSelectVibrationStrength(chosen)
                        AppHaptics.pulseTasbihBead(context, view, true, chosen)
                    },
                    onToggleVolumeCounting = { enabled ->
                        tapFeedback()
                        onToggleVolumeCounting(enabled)
                    }
                )
            }

            if (active != null && currentPhase != null) {
                GlassSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    cornerRadius = 30.dp,
                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp)
                ) {
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        // The dhikr text gets at most a fifth of the card, so the beads get the rest.
                        val textMaxHeight = (maxHeight * 0.20f).coerceIn(64.dp, 160.dp)
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            // The toolbar shows the tasbih's name; in full screen it shows here.
                            if (fullScreen) {
                                Text(
                                    text = active.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.accent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 48.dp, vertical = 6.dp)
                                )
                            }
                            if (phases.size > 1) {
                                Box(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        phases.forEachIndexed { idx, p ->
                                            val shortTarget = p.targetCount?.let { " · $it" }.orEmpty()
                                            TasbihControlChip(
                                                label = String.format(strings.partLabelFormat, idx + 1) + shortTarget,
                                                selected = idx == phaseIndex,
                                                compact = true,
                                                onClick = {
                                                    tapFeedback()
                                                    onSelectPhase(idx)
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            AnimatedContent(
                                targetState = currentPhase,
                                transitionSpec = {
                                    fadeIn(tween(240)) togetherWith fadeOut(tween(180))
                                },
                                label = "dhikr_phase_transition",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp)
                                    .heightIn(max = textMaxHeight)
                            ) { phase ->
                                DhikrText(phase = phase, onTap = onCount)
                            }

                            val cycleText = if (phases.size > 1) {
                                val cycleCompleted = TasbihCounterEngine.completedInCycle(active)
                                val cycleTarget = TasbihCounterEngine.totalCycleTarget(active)
                                if (cycleTarget != null) {
                                    "${strings.cycleTotalLabel} $cycleCompleted / $cycleTarget"
                                } else {
                                    "${strings.cycleTotalLabel} $cycleCompleted"
                                }
                            } else {
                                null
                            }
                            TasbihBeadRing(
                                controller = beadRing,
                                style = prefs.tasbihBeadStyle,
                                count = active.currentPhaseCount,
                                targetCount = currentPhase.targetCount,
                                cycleText = cycleText,
                                lifetimeText = "${strings.lifetimeTotalLabel} ${active.lifetimeCount}",
                                onCount = onCount,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f)
                            )
                        }

                        // Edit, reset and full screen sit in the card's bottom corners, beside the
                        // tassel, where the oval leaves room; they lie over the beads' touch area,
                        // so tapping them never counts a bead.
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            RoundGlassButton(
                                icon = Icons.Rounded.Edit,
                                description = strings.editTasbih,
                                onClick = { editingTasbih = active }
                            )
                            RoundGlassButton(
                                icon = Icons.Rounded.Refresh,
                                description = strings.resetCycle,
                                onClick = { showResetConfirm = true }
                            )
                        }
                        RoundGlassButton(
                            icon = if (fullScreen) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                            description = if (fullScreen) strings.exitFullScreenDesc else strings.fullScreenDesc,
                            onClick = onToggleFullScreen,
                            tint = if (fullScreen) palette.accent else palette.textSecondary,
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(4.dp)
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = showCelebration,
            enter = scaleIn(initialScale = 0.8f) + fadeIn(),
            exit = scaleOut(targetScale = 0.9f) + fadeOut(),
            modifier = Modifier
                .align(Alignment.Center)
                .padding(24.dp)
        ) {
            CelebrationOverlayCard(message = strings.cycleCompletedMessage)
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            containerColor = Frost.panel(palette),
            title = {
                Text(
                    text = strings.resetCycleConfirm,
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onResetCycle()
                    showResetConfirm = false
                }) {
                    Text(strings.resetCycle, color = palette.accent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text(strings.cancelLabel, color = palette.textSecondary)
                }
            }
        )
    }

    if (showCreateDialog) {
        TasbihEditorDialog(
            initialName = "",
            initialPhases = listOf(TasbihPhase("سُبْحَانَ اللّٰهِ", "SubhanAllah", 33)),
            canDelete = false,
            onDismiss = { showCreateDialog = false },
            onSave = { name, draftPhases ->
                onCreateTasbih(name, draftPhases)
                showCreateDialog = false
            },
            onDelete = {}
        )
    }

    editingTasbih?.let { target ->
        TasbihEditorDialog(
            initialName = target.name,
            initialPhases = target.phases,
            canDelete = state.tasbihs.size > 1,
            onDismiss = { editingTasbih = null },
            onSave = { name, draftPhases ->
                onUpdateTasbih(target.id, name, draftPhases)
                editingTasbih = null
            },
            onDelete = {
                onDeleteTasbih(target.id)
                editingTasbih = null
            }
        )
    }
}

/** Arabic, transliteration and meanings of the current phase. A tap here counts too. */
@Composable
private fun DhikrText(phase: TasbihPhase, onTap: () -> Unit) {
    val palette = LocalMeeqatPalette.current
    val isLongArabic = phase.arabicText.length > 42
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onTap
            )
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (phase.arabicText.isNotBlank()) {
            Text(
                text = phase.arabicText,
                style = if (isLongArabic) {
                    MaterialTheme.typography.headlineSmall.copy(
                        fontSize = 20.sp,
                        lineHeight = 34.sp,
                        fontWeight = FontWeight.Bold
                    )
                } else {
                    MaterialTheme.typography.headlineMedium
                },
                color = palette.textPrimary,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(4.dp))
        }
        if (phase.transliteration.isNotBlank()) {
            Text(
                text = phase.transliteration,
                style = if (isLongArabic) {
                    MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                } else {
                    MaterialTheme.typography.titleSmall
                },
                color = palette.textSecondary,
                textAlign = TextAlign.Center
            )
        }
        if (phase.englishMeaning.isNotBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = phase.englishMeaning,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textPrimary.copy(alpha = 0.9f),
                textAlign = TextAlign.Center
            )
        }
        if (phase.urduTranslation.isNotBlank()) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = phase.urduTranslation,
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontFamily = MeeqatFonts.NotoNastaliqUrdu,
                    fontSize = 16.sp,
                    lineHeight = 30.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = palette.textPrimary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun TasbihControlChip(
    label: String,
    selected: Boolean,
    icon: ImageVector? = null,
    compact: Boolean = false,
    onClick: () -> Unit
) {
    FrostChip(
        label = label,
        selected = selected,
        leadingIcon = icon,
        compact = compact,
        onClick = onClick
    )
}

/**
 * The tasbih's one row of controls: which tasbih (with "New tasbih"), the bead colour, and
 * vibration. Each button opens a small frosted panel of its options.
 */
@Composable
private fun TasbihToolbar(
    tasbihs: List<TasbihPreset>,
    active: TasbihPreset?,
    prefs: UserPreferences,
    onSelectTasbih: (Long) -> Unit,
    onCreateTasbih: () -> Unit,
    onSelectBeadStyle: (TasbihBeadStyle) -> Unit,
    onToggleVibration: (Boolean) -> Unit,
    onSelectVibrationStrength: (VibrationStrength) -> Unit,
    onToggleVolumeCounting: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(modifier = Modifier.weight(1f)) {
            TasbihPickerButton(
                tasbihs = tasbihs,
                active = active,
                onSelectTasbih = onSelectTasbih,
                onCreateTasbih = onCreateTasbih
            )
        }
        BeadColourButton(selected = prefs.tasbihBeadStyle, onSelect = onSelectBeadStyle)
        VibrationButton(
            prefs = prefs,
            onToggleVibration = onToggleVibration,
            onSelectVibrationStrength = onSelectVibrationStrength,
            onToggleVolumeCounting = onToggleVolumeCounting
        )
    }
}

/** The current tasbih's name; opens the list of tasbihs and "New tasbih". */
@Composable
private fun TasbihPickerButton(
    tasbihs: List<TasbihPreset>,
    active: TasbihPreset?,
    onSelectTasbih: (Long) -> Unit,
    onCreateTasbih: () -> Unit
) {
    val palette = LocalMeeqatPalette.current
    val strings = LocalMeeqatStrings.current
    var open by remember { mutableStateOf(false) }
    val name = active?.name ?: strings.dhikrTitle
    Box {
        FrostChip(
            label = name,
            selected = false,
            leading = { MiniTasbihIcon(color = palette.accent) },
            trailingIcon = Icons.Rounded.ExpandMore,
            contentColor = palette.textPrimary,
            modifier = Modifier
                .heightIn(min = 44.dp)
                .semantics { contentDescription = "${strings.tasbihChooseTitle}: $name" },
            onClick = { open = true }
        )
        FrostPopup(
            expanded = open,
            onDismissRequest = { open = false },
            width = 300.dp
        ) {
            FrostPopupTitle(strings.tasbihChooseTitle)
            tasbihs.forEach { item ->
                FrostPopupItem(
                    label = item.name,
                    supporting = "${strings.lifetimeTotalLabel} ${item.lifetimeCount}",
                    selected = item.id == active?.id,
                    leading = { MiniTasbihIcon(color = palette.accent.copy(alpha = 0.8f)) },
                    onClick = {
                        open = false
                        onSelectTasbih(item.id)
                    }
                )
            }
            FrostPopupItem(
                label = strings.tasbihNewLabel,
                selected = false,
                role = Role.Button,
                leading = {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(20.dp)
                    )
                },
                onClick = {
                    open = false
                    onCreateTasbih()
                }
            )
        }
    }
}

/** A glass bead of the current colour; opens the ten colours. */
@Composable
private fun BeadColourButton(selected: TasbihBeadStyle, onSelect: (TasbihBeadStyle) -> Unit) {
    val strings = LocalMeeqatStrings.current
    var open by remember { mutableStateOf(false) }
    Box {
        GlassSurface(
            modifier = Modifier
                .size(44.dp)
                .semantics {
                    role = Role.Button
                    contentDescription = "${strings.tasbihColourTitle}: ${strings.beadStyleLabel(selected)}"
                },
            capsule = true,
            contentPadding = PaddingValues(0.dp),
            onClick = { open = true }
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                GlassBeadSwatch(style = selected, size = 30.dp)
            }
        }
        FrostPopup(
            expanded = open,
            onDismissRequest = { open = false },
            alignEnd = true,
            width = 320.dp
        ) {
            FrostPopupTitle(strings.tasbihColourTitle)
            // Stays open, so colours can be compared on the beads behind it.
            TasbihBeadStyle.entries.chunked(5).forEach { rowStyles ->
                Row(modifier = Modifier.fillMaxWidth()) {
                    rowStyles.forEach { style ->
                        BeadColourOption(
                            style = style,
                            label = strings.beadStyleLabel(style),
                            selected = style == selected,
                            onClick = { onSelect(style) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    repeat(5 - rowStyles.size) { Spacer(modifier = Modifier.weight(1f)) }
                }
            }
        }
    }
}

@Composable
private fun BeadColourOption(
    style: TasbihBeadStyle,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalMeeqatPalette.current
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .padding(2.dp)
            .clip(shape)
            .then(
                if (selected) {
                    Modifier
                        .background(palette.accent.copy(alpha = if (palette.isDark) 0.20f else 0.12f))
                        .border(1.dp, Frost.rim(palette, palette.accent.copy(alpha = 0.6f)), shape)
                } else {
                    Modifier
                }
            )
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        GlassBeadSwatch(style = style, size = 34.dp)
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) palette.accent else palette.textSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/** One button for vibration (and its strength) and volume-key counting. */
@Composable
private fun VibrationButton(
    prefs: UserPreferences,
    onToggleVibration: (Boolean) -> Unit,
    onSelectVibrationStrength: (VibrationStrength) -> Unit,
    onToggleVolumeCounting: (Boolean) -> Unit
) {
    val palette = LocalMeeqatPalette.current
    val strings = LocalMeeqatStrings.current
    var open by remember { mutableStateOf(false) }
    val vibrationOn = prefs.tasbihVibrationEnabled && prefs.hapticsEnabled
    Box {
        GlassSurface(
            modifier = Modifier
                .size(44.dp)
                .semantics {
                    role = Role.Button
                    contentDescription = strings.tasbihVibrationTitle
                },
            capsule = true,
            contentPadding = PaddingValues(0.dp),
            onClick = { open = true }
        ) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Vibration,
                    contentDescription = null,
                    tint = if (vibrationOn) palette.accent else palette.textSecondary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
        FrostPopup(
            expanded = open,
            onDismissRequest = { open = false },
            alignEnd = true,
            width = 310.dp
        ) {
            FrostPopupTitle(strings.tasbihVibrationTitle)
            FrostPopupSwitch(
                icon = Icons.Rounded.Vibration,
                title = strings.tasbihVibrationToggle,
                supporting = strings.tasbihVibrationDesc,
                checked = vibrationOn,
                onCheckedChange = onToggleVibration
            )
            AnimatedVisibility(visible = vibrationOn) {
                Row(
                    modifier = Modifier.padding(start = 44.dp, end = 8.dp, bottom = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(VibrationStrength.LIGHT, VibrationStrength.MEDIUM, VibrationStrength.STRONG).forEach { level ->
                        FrostChip(
                            label = strings.vibrationStrengthLabel(level),
                            selected = prefs.vibrationStrength == level,
                            compact = true,
                            role = Role.RadioButton,
                            onClick = { onSelectVibrationStrength(level) }
                        )
                    }
                }
            }
            FrostPopupSwitch(
                icon = Icons.Rounded.Smartphone,
                title = strings.volumeButtonsToggle,
                supporting = strings.volumeButtonsDesc,
                checked = prefs.volumeButtonCounting,
                onCheckedChange = onToggleVolumeCounting
            )
        }
    }
}

/** A round glass button with one icon, for the counter card's corners. */
@Composable
private fun RoundGlassButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    tint: Color = LocalMeeqatPalette.current.textSecondary
) {
    GlassSurface(
        modifier = modifier
            .size(40.dp)
            .semantics {
                role = Role.Button
                contentDescription = description
            },
        capsule = true,
        contentPadding = PaddingValues(0.dp),
        onClick = onClick
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
        }
    }
}

/** A tiny tasbih: a loop of beads with the imam bead and tassel at the bottom. */
@Composable
private fun MiniTasbihIcon(color: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(20.dp)) {
        val ringRadius = size.minDimension * 0.33f
        val center = Offset(size.width / 2f, size.height * 0.40f)
        val dot = size.minDimension * 0.08f
        val gap = (2.0 * PI / 11.0).toFloat()
        for (k in 1..10) {
            val angle = (PI / 2.0).toFloat() + k * gap
            drawCircle(color, dot, Offset(center.x + ringRadius * cos(angle), center.y + ringRadius * sin(angle)))
        }
        val imam = Offset(center.x, center.y + ringRadius)
        drawCircle(color, dot * 1.4f, imam)
        drawLine(
            color = color,
            start = Offset(imam.x, imam.y + dot),
            end = Offset(imam.x, size.height * 0.98f),
            strokeWidth = dot * 0.9f,
            cap = StrokeCap.Round
        )
    }
}

@Composable
private fun CelebrationOverlayCard(message: String) {
    val palette = LocalMeeqatPalette.current
    val burstAnim = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        burstAnim.animateTo(1f, tween(durationMillis = 1_400, easing = FastOutSlowInEasing))
    }

    GlassSurface(
        cornerRadius = 30.dp,
        borderColor = palette.successGlow,
        fillTint = palette.successGlow.copy(alpha = 0.12f),
        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 20.dp)
    ) {
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(120.dp)) {
                val p = burstAnim.value
                val r = (size.minDimension / 2f) * p
                for (k in 0 until 12) {
                    val angle = Math.toRadians(k * 30.0)
                    drawCircle(
                        color = palette.ramadanAccent.copy(alpha = (1f - p).coerceIn(0f, 1f)),
                        radius = 4.dp.toPx() * (1f - p * 0.5f),
                        center = Offset(
                            center.x + r * cos(angle).toFloat(),
                            center.y + r * sin(angle).toFloat()
                        )
                    )
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = Icons.Rounded.Celebration,
                    contentDescription = null,
                    tint = palette.ramadanAccent,
                    modifier = Modifier.size(38.dp)
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = message,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun TasbihEditorDialog(
    initialName: String,
    initialPhases: List<TasbihPhase>,
    canDelete: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, List<TasbihPhase>) -> Unit,
    onDelete: () -> Unit
) {
    val strings = LocalMeeqatStrings.current
    var name by remember { mutableStateOf(initialName) }
    val phases = remember {
        mutableStateListOf<EditablePhase>().apply {
            initialPhases.forEach {
                add(
                    EditablePhase(
                        arabic = it.arabicText,
                        transliteration = it.transliteration,
                        englishMeaning = it.englishMeaning,
                        urduTranslation = it.urduTranslation,
                        target = it.targetCount?.toString().orEmpty()
                    )
                )
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Frost.panel(LocalMeeqatPalette.current),
        title = {
            Text(if (initialName.isEmpty()) strings.createTasbih else strings.editTasbih)
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .imePadding()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(strings.tasbihNameLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.phasesHeader,
                        style = MaterialTheme.typography.titleMedium
                    )
                    TextButton(
                        onClick = {
                            phases.add(EditablePhase("", "", "", "", "33"))
                        }
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text(strings.addPhase)
                    }
                }

                phases.forEachIndexed { index, item ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "#${index + 1}",
                                style = MaterialTheme.typography.labelLarge
                            )
                            if (phases.size > 1) {
                                IconButton(
                                    onClick = { phases.removeAt(index) },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.DeleteOutline,
                                        contentDescription = strings.deleteTasbih,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                        OutlinedTextField(
                            value = item.arabic,
                            onValueChange = { phases[index] = item.copy(arabic = it) },
                            label = { Text(strings.arabicTextLabel) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = item.transliteration,
                            onValueChange = { phases[index] = item.copy(transliteration = it) },
                            label = { Text(strings.transliterationLabel) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = item.englishMeaning,
                            onValueChange = { phases[index] = item.copy(englishMeaning = it) },
                            label = { Text(strings.englishMeaningLabel) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = item.urduTranslation,
                            onValueChange = { phases[index] = item.copy(urduTranslation = it) },
                            label = { Text(strings.urduMeaningLabel) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = item.target,
                            onValueChange = { input ->
                                phases[index] = item.copy(target = input.filter { it.isDigit() })
                            },
                            label = { Text(strings.targetCountLabel) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val drafts = phases.map {
                        TasbihPhase(
                            arabicText = it.arabic,
                            transliteration = it.transliteration.ifBlank { it.arabic.ifBlank { "Dhikr" } },
                            targetCount = it.target.toIntOrNull()?.takeIf { n -> n > 0 },
                            englishMeaning = it.englishMeaning.trim(),
                            urduTranslation = it.urduTranslation.trim()
                        )
                    }
                    onSave(name, drafts)
                }
            ) {
                Text(strings.saveLabel)
            }
        },
        dismissButton = {
            Row {
                if (canDelete) {
                    TextButton(onClick = onDelete) {
                        Text(strings.deleteTasbih, color = MaterialTheme.colorScheme.error)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text(strings.cancelLabel)
                }
            }
        }
    )
}

private data class EditablePhase(
    val arabic: String,
    val transliteration: String,
    val englishMeaning: String,
    val urduTranslation: String,
    val target: String
)
