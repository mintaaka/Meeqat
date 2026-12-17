package com.ken.meeqat.ui.qibla

import android.Manifest
import android.app.ActivityManager
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.view.Surface
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.SensorsOff
import androidx.compose.material.icons.rounded.SyncProblem
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.compose.currentStateAsState
import com.ken.meeqat.core.haptics.AppHaptics
import com.ken.meeqat.data.qibla.QiblaCalculator
import com.ken.meeqat.ui.components.GlassScreenHeader
import com.ken.meeqat.ui.components.GlassSurface
import com.ken.meeqat.ui.components.LocalTabShown
import com.ken.meeqat.ui.components.TabBarClearance
import com.ken.meeqat.ui.i18n.LocalMeeqatStrings
import com.ken.meeqat.ui.theme.LocalMeeqatPalette
import java.util.Locale
import kotlinx.coroutines.flow.collectLatest
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun QiblaRoute(
    viewModel: QiblaViewModel
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.refreshLocation()
    }

    QiblaScreen(
        state = state,
        // Starting the compass also refreshes the location, so the bearing is current.
        onCompassStart = {
            if (state.permissionGranted) viewModel.refreshLocation()
        },
        onRequestLocation = {
            if (state.permissionGranted) {
                viewModel.refreshLocation()
            } else {
                permissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                )
            }
        }
    )
}

@Composable
fun QiblaScreen(
    state: QiblaUiState,
    onCompassStart: () -> Unit,
    onRequestLocation: () -> Unit
) {
    val palette = LocalMeeqatPalette.current
    val strings = LocalMeeqatStrings.current
    val context = LocalContext.current
    val view = LocalView.current
    val statusTop = WindowInsets.statusBars.union(WindowInsets.displayCutout)
        .asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    val isLowRamDevice = remember(context) {
        (context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager)?.isLowRamDevice == true
    }

    val sensorManager = remember(context) {
        context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    }
    val magnetometer = remember(sensorManager) {
        sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
    }
    val rotationVector = remember(sensorManager) {
        sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    }
    val accelerometer = remember(sensorManager) {
        sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    }
    val hasCompassSensor = magnetometer != null

    var smoothedAzimuth by remember { mutableFloatStateOf(0f) }
    var continuousDialAngle by remember { mutableFloatStateOf(0f) }
    var sensorAccuracy by remember { mutableIntStateOf(SensorManager.SENSOR_STATUS_ACCURACY_HIGH) }
    var hasSensorReading by remember { mutableStateOf(false) }

    // The compass rests (no sensors, the dial north-up) until it is tapped, on every visit to the
    // tab. Once started it runs while the tab is on screen and the app is in front: it stops when
    // another tab opens (this one is kept alive behind it) or the app goes to the background.
    val tabShown = LocalTabShown.current
    var compassOn by remember { mutableStateOf(false) }
    LaunchedEffect(tabShown) {
        if (!tabShown) compassOn = false
    }
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val compassActive = hasCompassSensor && compassOn && lifecycleState.isAtLeast(Lifecycle.State.STARTED)
    val latestOnCompassStart by rememberUpdatedState(onCompassStart)
    val startCompass: () -> Unit = {
        if (hasCompassSensor && !compassOn) {
            AppHaptics.pulseTab(context, view, state.hapticsEnabled, state.vibrationStrength)
            compassOn = true
            latestOnCompassStart()
        }
    }

    DisposableEffect(sensorManager, compassActive) {
        if (!compassActive) {
            onDispose { }
        } else {
            val rotationMatrix = FloatArray(9)
            val remappedMatrix = FloatArray(9)
            val orientation = FloatArray(3)
            val gravity = FloatArray(3)
            val geomagnetic = FloatArray(3)
            var hasGravity = false
            var hasGeomagnetic = false

            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    var rawAzimuth: Float? = null
                    when (event.sensor.type) {
                        Sensor.TYPE_ROTATION_VECTOR -> {
                            SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                            rawAzimuth = extractDisplayAdjustedAzimuth(
                                context = context,
                                rotationMatrix = rotationMatrix,
                                remappedMatrix = remappedMatrix,
                                orientation = orientation
                            )
                        }
                        Sensor.TYPE_ACCELEROMETER -> {
                            System.arraycopy(event.values, 0, gravity, 0, 3)
                            hasGravity = true
                        }
                        Sensor.TYPE_MAGNETIC_FIELD -> {
                            System.arraycopy(event.values, 0, geomagnetic, 0, 3)
                            hasGeomagnetic = true
                        }
                    }

                    if (rawAzimuth == null && hasGravity && hasGeomagnetic && rotationVector == null) {
                        if (SensorManager.getRotationMatrix(rotationMatrix, null, gravity, geomagnetic)) {
                            rawAzimuth = extractDisplayAdjustedAzimuth(
                                context = context,
                                rotationMatrix = rotationMatrix,
                                remappedMatrix = remappedMatrix,
                                orientation = orientation
                            )
                        }
                    }

                    if (rawAzimuth != null) {
                        if (!hasSensorReading) {
                            smoothedAzimuth = rawAzimuth
                            // The same heading, taken the short way from where the dial stands.
                            continuousDialAngle += QiblaCalculator.shortestSignedDeltaDegrees(
                                targetDegrees = -rawAzimuth,
                                currentDegrees = continuousDialAngle
                            )
                            hasSensorReading = true
                        } else {
                            // Low-pass filter shortest angular delta cleanly so dial never jitters
                            val delta = QiblaCalculator.shortestSignedDeltaDegrees(rawAzimuth, smoothedAzimuth)
                            smoothedAzimuth = (smoothedAzimuth + 0.12f * delta + 360f) % 360f
                            // Unwrap continuously so crossing 0°/360° never spins backwards
                            val dialDelta = QiblaCalculator.shortestSignedDeltaDegrees(
                                targetDegrees = -smoothedAzimuth,
                                currentDegrees = continuousDialAngle
                            )
                            continuousDialAngle += dialDelta
                        }
                    }
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
                    if (sensor?.type == Sensor.TYPE_MAGNETIC_FIELD ||
                        sensor?.type == Sensor.TYPE_ROTATION_VECTOR
                    ) {
                        sensorAccuracy = accuracy
                    }
                }
            }

            if (rotationVector != null) {
                sensorManager.registerListener(listener, rotationVector, SensorManager.SENSOR_DELAY_GAME)
            } else {
                if (accelerometer != null) {
                    sensorManager.registerListener(listener, accelerometer, SensorManager.SENSOR_DELAY_GAME)
                }
                sensorManager.registerListener(listener, magnetometer, SensorManager.SENSOR_DELAY_GAME)
            }

            onDispose {
                sensorManager.unregisterListener(listener)
                // The next visit starts from a fresh reading, as if the screen were new.
                hasSensorReading = false
            }
        }
    }

    val bearingFloat = state.qiblaBearingDegrees.toFloat()
    // The sensor writes the heading about 50 times a second. The screen reads only what it shows:
    // the whole-degree heading and whether it is aligned, so it recomposes when those change, not
    // on every reading. The dial itself turns as a layer property (see QiblaDialCanvas).
    val latestBearing by rememberUpdatedState(bearingFloat)
    val headingDegrees by remember { derivedStateOf { smoothedAzimuth.roundToInt().mod(360) } }
    val isAligned by remember(hasCompassSensor) {
        derivedStateOf {
            hasCompassSensor && hasSensorReading &&
                QiblaCalculator.isAlignedWithQibla(latestBearing, smoothedAzimuth, toleranceDegrees = 3f)
        }
    }

    var wasAligned by remember { mutableStateOf(false) }
    LaunchedEffect(isAligned, state.hapticsEnabled, state.vibrationStrength) {
        if (isAligned && !wasAligned) {
            AppHaptics.pulsePhaseComplete(context, view, state.hapticsEnabled, state.vibrationStrength)
        }
        wasAligned = isAligned
    }

    val needsCalibration = compassActive && (
        sensorAccuracy == SensorManager.SENSOR_STATUS_UNRELIABLE ||
            sensorAccuracy == SensorManager.SENSOR_STATUS_ACCURACY_LOW
        )

    val glowColor by animateColorAsState(
        targetValue = if (isAligned) palette.successGlow else palette.accent,
        animationSpec = tween(250),
        label = "qiblaGlow"
    )

    // The dial follows the filtered heading on a soft spring, between sensor readings too, so it
    // glides at the display's full refresh rate. Read only by the dial's layer.
    val dialAngle = remember { Animatable(0f) }
    LaunchedEffect(dialAngle, compassActive) {
        if (!compassActive) {
            // At rest the dial stands north-up (the nearest whole turn, so it never spins round).
            val rest = (dialAngle.value / 360f).roundToInt() * 360f
            continuousDialAngle = rest
            if (tabShown) dialAngle.animateTo(rest, DialSpring) else dialAngle.snapTo(rest)
            return@LaunchedEffect
        }
        snapshotFlow { continuousDialAngle }.collectLatest { target ->
            if (!hasSensorReading || abs(target - dialAngle.value) > 180f) {
                dialAngle.snapTo(target)
            } else {
                dialAngle.animateTo(target, DialSpring)
            }
        }
    }

    val bearingString = "${bearingFloat.roundToInt()}° ${QiblaCalculator.cardinalDirection(state.qiblaBearingDegrees)}"
    val locationSubtitle = state.gpsLabel ?: strings.districtName(state.district)

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    top = statusTop + 8.dp,
                    bottom = navBottom + TabBarClearance
                ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            GlassScreenHeader(
                title = strings.qiblaTitle,
                subtitle = "$locationSubtitle • ${
                    String.format(Locale.US, "%.2f°N, %.2f°E", state.latitude, state.longitude)
                }",
                trailingContent = {
                    GlassSurface(
                        capsule = true,
                        borderColor = if (state.usingGps) palette.accent.copy(alpha = 0.6f) else null,
                        fillTint = if (state.usingGps) palette.accent.copy(alpha = if (palette.isDark) 0.20f else 0.12f) else null,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 11.dp),
                        onClick = onRequestLocation
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GpsFixed,
                                contentDescription = null,
                                tint = palette.accent,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = when {
                                    state.isRefreshingLocation -> strings.locating
                                    state.usingGps -> strings.gpsActive
                                    else -> strings.useGps
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.textPrimary
                            )
                        }
                    }
                }
            )

            AnimatedVisibility(visible = !hasCompassSensor) {
                GlassSurface(
                    cornerRadius = 22.dp,
                    borderColor = palette.warningAccent.copy(alpha = 0.7f),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SensorsOff,
                            contentDescription = null,
                            tint = palette.warningAccent,
                            modifier = Modifier.size(22.dp)
                        )
                        Column {
                            Text(
                                text = strings.noMagnetometerTitle,
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.textPrimary
                            )
                            Text(
                                text = String.format(strings.noMagnetometerDesc, bearingString),
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(visible = needsCalibration) {
                GlassSurface(
                    cornerRadius = 22.dp,
                    borderColor = palette.warningAccent.copy(alpha = 0.7f),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SyncProblem,
                            contentDescription = null,
                            tint = palette.warningAccent,
                            modifier = Modifier.size(22.dp)
                        )
                        Column {
                            Text(
                                text = strings.calibrateTitle,
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.textPrimary
                            )
                            Text(
                                text = strings.calibrateDesc,
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                    }
                }
            }

            // Alignment status pill right above the full-screen liquid-glass compass
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .clip(CircleShape)
                    .background(
                        if (isAligned) {
                            palette.successGlow.copy(alpha = 0.22f)
                        } else {
                            palette.glassFillTop
                        }
                    )
                    .border(
                        width = 1.dp,
                        color = if (isAligned) palette.successGlow else palette.glassBorderStart,
                        shape = CircleShape
                    )
                    .clickable(enabled = hasCompassSensor && !compassOn, onClick = startCompass)
                    .padding(horizontal = 18.dp, vertical = 10.dp)
            ) {
                Icon(
                    imageVector = when {
                        isAligned -> Icons.Rounded.CheckCircle
                        hasCompassSensor && !compassOn -> Icons.Rounded.TouchApp
                        else -> Icons.Rounded.Explore
                    },
                    contentDescription = null,
                    tint = glowColor,
                    modifier = Modifier.size(22.dp)
                )
                // Plain-language direction: tell the user which way and how far to turn.
                val turnDelta = QiblaCalculator.shortestSignedDeltaDegrees(
                    targetDegrees = bearingFloat,
                    currentDegrees = headingDegrees.toFloat()
                ).roundToInt()
                Text(
                    text = when {
                        !hasCompassSensor -> strings.calculatedBearingOnly
                        !compassOn -> strings.qiblaTapToStart
                        isAligned -> strings.alignedQibla
                        !hasSensorReading -> strings.rotateToAlign
                        turnDelta > 0 -> String.format(strings.turnRightFormat, turnDelta)
                        else -> String.format(strings.turnLeftFormat, -turnDelta)
                    },
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = glowColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Hero Full-Screen Liquid Glass Compass Dial
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .semantics {
                        contentDescription = "${strings.qiblaBearingLabel} $bearingString"
                    },
                contentAlignment = Alignment.Center
            ) {
                val dialSize = minOf(maxWidth, maxHeight).coerceAtLeast(180.dp)
                val dialTaps = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .size(dialSize)
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = dialTaps,
                            indication = null,
                            enabled = hasCompassSensor && !compassOn,
                            onClickLabel = strings.qiblaTapToStart,
                            role = Role.Button,
                            onClick = startCompass
                        )
                        .background(
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !isLowRamDevice) {
                                palette.glassFillTop
                            } else {
                                palette.glassFillBottom
                            }
                        )
                        .border(
                            width = if (isAligned) 2.dp else 1.2.dp,
                            brush = if (isAligned) {
                                Brush.linearGradient(listOf(palette.successGlow, glowColor))
                            } else {
                                Brush.linearGradient(
                                    listOf(palette.glassBorderStart, palette.glassBorderEnd)
                                )
                            },
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    // Subtle frosted ambient wash: a soft radial glow (the look of a blurred
                    // disc, without a GPU blur layer).
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val accentWashAlpha = if (isAligned) 0.20f else 0.10f
                        val washCenter = Offset(size.width * 0.78f, size.height * 0.22f)
                        val washRadius = size.minDimension * 0.42f + 28.dp.toPx()
                        drawCircle(
                            brush = Brush.radialGradient(
                                0f to glowColor.copy(alpha = accentWashAlpha),
                                0.55f to glowColor.copy(alpha = accentWashAlpha * 0.85f),
                                1f to glowColor.copy(alpha = 0f),
                                center = washCenter,
                                radius = washRadius
                            ),
                            radius = washRadius,
                            center = washCenter
                        )
                    }

                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val innerRingRadius = size.minDimension * 0.34f
                        drawCircle(
                            color = palette.glassBorderEnd.copy(alpha = 0.40f),
                            radius = innerRingRadius,
                            center = Offset(size.width / 2f, size.height / 2f),
                            style = Stroke(width = 1.dp.toPx())
                        )
                    }

                    QiblaDialCanvas(
                        dialRotation = { if (hasCompassSensor) dialAngle.value else 0f },
                        qiblaBearingDegrees = bearingFloat,
                        isAligned = isAligned,
                        ringColor = palette.textMuted.copy(alpha = 0.45f),
                        northColor = Color(0xFFFA2D48),
                        kaabaColor = glowColor,
                        textColor = palette.textPrimary
                    )
                }
            }

            // Bottom Frosted Metrics Strip
            GlassSurface(
                cornerRadius = 24.dp,
                borderColor = if (isAligned) palette.successGlow.copy(alpha = 0.7f) else null,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CompassMetric(
                        label = strings.qiblaBearingLabel,
                        value = bearingString,
                        accentColor = glowColor
                    )
                    CompassMetric(
                        label = strings.headingLabel,
                        value = if (hasCompassSensor && hasSensorReading) {
                            "$headingDegrees°"
                        } else {
                            "—"
                        },
                        accentColor = palette.textPrimary
                    )
                    CompassMetric(
                        label = strings.distanceLabel,
                        value = "${state.distanceToKaabaKm.roundToInt()} km",
                        accentColor = palette.textSecondary
                    )
                }

                if (!state.permissionGranted) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        TextButton(onClick = onRequestLocation) {
                            Text(
                                text = strings.grantGps,
                                color = palette.accent,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CompassMetric(
    label: String,
    value: String,
    accentColor: Color
) {
    val palette = LocalMeeqatPalette.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = palette.textMuted
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
            color = accentColor,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun QiblaDialCanvas(
    /** Read only by the rotating layer, so turning the phone never redraws or recomposes. */
    dialRotation: () -> Float,
    qiblaBearingDegrees: Float,
    isAligned: Boolean,
    ringColor: Color,
    northColor: Color,
    kaabaColor: Color,
    textColor: Color
) {
    val textMeasurer = rememberTextMeasurer()
    val cardinalStyle = remember(textColor) {
        TextStyle(
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
    }

    // Fixed phone forward alignment index pointer at 12 o'clock
    Canvas(modifier = Modifier.fillMaxSize()) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val pointerPath = Path().apply {
            moveTo(center.x, 4.dp.toPx())
            lineTo(center.x - 5.dp.toPx(), 13.dp.toPx())
            lineTo(center.x + 5.dp.toPx(), 13.dp.toPx())
            close()
        }
        drawPath(
            path = pointerPath,
            color = if (isAligned) kaabaColor else textColor.copy(alpha = 0.8f)
        )
    }

    // The face and needle are recorded once and turned as a layer: rotation is a property of the
    // layer, so each frame of turning costs no drawing at all.
    Canvas(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer { rotationZ = dialRotation() }
    ) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val radius = size.minDimension / 2f - 16.dp.toPx()
        run {
            drawCircle(
                color = ringColor,
                radius = radius,
                center = center,
                style = Stroke(width = 1.4.dp.toPx())
            )

            for (deg in 0 until 360 step 5) {
                val isCardinal = deg % 90 == 0
                val isMajor = deg % 15 == 0
                val tickLength = when {
                    isCardinal -> 13.dp.toPx()
                    isMajor -> 8.dp.toPx()
                    else -> 4.dp.toPx()
                }
                val angleRad = Math.toRadians(deg.toDouble() - 90.0)
                val outer = Offset(
                    center.x + radius * cos(angleRad).toFloat(),
                    center.y + radius * sin(angleRad).toFloat()
                )
                val inner = Offset(
                    center.x + (radius - tickLength) * cos(angleRad).toFloat(),
                    center.y + (radius - tickLength) * sin(angleRad).toFloat()
                )
                drawLine(
                    color = when {
                        deg == 0 -> northColor
                        isCardinal -> textColor.copy(alpha = 0.88f)
                        isMajor -> ringColor.copy(alpha = 0.78f)
                        else -> ringColor.copy(alpha = 0.38f)
                    },
                    start = inner,
                    end = outer,
                    strokeWidth = when {
                        isCardinal -> 2.6.dp.toPx()
                        isMajor -> 1.4.dp.toPx()
                        else -> 0.9.dp.toPx()
                    },
                    cap = StrokeCap.Round
                )
            }

            // N / E / S / W cardinal letters
            listOf(
                0 to "N",
                90 to "E",
                180 to "S",
                270 to "W"
            ).forEach { (deg, letter) ->
                val rad = Math.toRadians(deg.toDouble() - 90.0)
                val labelRadius = radius - 25.dp.toPx()
                val posCenter = Offset(
                    center.x + labelRadius * cos(rad).toFloat(),
                    center.y + labelRadius * sin(rad).toFloat()
                )
                val color = if (deg == 0) northColor else textColor.copy(alpha = 0.76f)
                val measured = textMeasurer.measure(
                    text = letter,
                    style = cardinalStyle.copy(color = color)
                )
                drawText(
                    textLayoutResult = measured,
                    topLeft = Offset(
                        posCenter.x - measured.size.width / 2f,
                        posCenter.y - measured.size.height / 2f
                    )
                )
            }

            // Rotating Qibla Needle + Clear Kaaba Marker
            rotate(degrees = qiblaBearingDegrees, pivot = center) {
                val needleTipY = center.y - radius + 14.dp.toPx()

                // Soft Qibla beam halo behind needle
                drawLine(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            kaabaColor.copy(alpha = if (isAligned) 0.55f else 0.30f),
                            Color.Transparent
                        ),
                        startY = needleTipY,
                        endY = center.y
                    ),
                    start = Offset(center.x, needleTipY),
                    end = center,
                    strokeWidth = 10.dp.toPx(),
                    cap = StrokeCap.Round
                )

                // Pearly glossy needle: the long Qibla blade, then a short counter blade.
                drawPearlBlade(
                    center = center,
                    tipY = needleTipY,
                    halfWidth = 9.dp.toPx(),
                    accent = kaabaColor,
                    accentStrength = if (isAligned) 0.42f else 0.30f
                )

                // Clear Kaaba icon marker near tip of needle
                val boxSize = 20.dp.toPx()
                val boxTop = needleTipY + 22.dp.toPx()
                val boxLeft = center.x - boxSize / 2f

                // Outer golden/glow ring around Kaaba marker
                drawRoundRect(
                    color = kaabaColor.copy(alpha = 0.65f),
                    topLeft = Offset(boxLeft - 2.dp.toPx(), boxTop - 2.dp.toPx()),
                    size = Size(boxSize + 4.dp.toPx(), boxSize + 4.dp.toPx()),
                    cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx()),
                    style = Stroke(width = 1.6.dp.toPx())
                )
                drawRoundRect(
                    color = Color(0xFF0F172A),
                    topLeft = Offset(boxLeft, boxTop),
                    size = Size(boxSize, boxSize),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                )
                // Gold Kiswah band + doorway accent
                drawRect(
                    color = Color(0xFFFBBF24),
                    topLeft = Offset(boxLeft, boxTop + boxSize * 0.24f),
                    size = Size(boxSize, 2.8.dp.toPx())
                )
                drawRect(
                    color = Color(0xFFFDE68A),
                    topLeft = Offset(center.x - 1.8.dp.toPx(), boxTop + boxSize * 0.52f),
                    size = Size(3.6.dp.toPx(), boxSize * 0.32f)
                )

                // Counterbalance tail: the same pearl, plainer and shorter
                drawPearlBlade(
                    center = center,
                    tipY = center.y + radius * 0.42f,
                    halfWidth = 6.5.dp.toPx(),
                    accent = textColor,
                    accentStrength = 0.10f
                )
            }
        }

    }

    // Centre pivot: a pearl set in a thin accent ring (fixed, so its light stays top left)
    Canvas(modifier = Modifier.fillMaxSize()) {
        val center = Offset(size.width / 2f, size.height / 2f)
        drawPearlPivot(center = center, radius = 7.5.dp.toPx(), accent = kaabaColor)
    }
}

private val DialSpring = spring<Float>(
    dampingRatio = Spring.DampingRatioNoBouncy,
    stiffness = Spring.StiffnessMediumLow
)

/** Mother-of-pearl tones, from the blade's tip to its base. */
private val PearlTones = listOf(
    Color(0xFFFFFDF7),
    Color(0xFFF7E6EE),
    Color(0xFFE9E6F8),
    Color(0xFFDFF2EE),
    Color(0xFFF6ECD8)
)

/**
 * One blade of the compass needle, pointing from [center] to [tipY] (above or below), drawn as
 * polished mother-of-pearl: two facets split along the ridge (the left lit, the right in soft
 * shade), a wash of [accent] towards the tip, a gloss streak, a bright rim and a soft shadow edge.
 */
private fun DrawScope.drawPearlBlade(
    center: Offset,
    tipY: Float,
    halfWidth: Float,
    accent: Color,
    accentStrength: Float
) {
    val pointsUp = tipY < center.y
    val dir = if (pointsUp) -1f else 1f
    // The blade is widest at the pivot; its base tucks just behind it, under the pearl.
    val baseY = center.y - dir * halfWidth * 0.9f
    val tip = Offset(center.x, tipY)
    val left = Offset(center.x - halfWidth, center.y)
    val right = Offset(center.x + halfWidth, center.y)
    val base = Offset(center.x, baseY)

    val outline = Path().apply {
        moveTo(tip.x, tip.y)
        lineTo(left.x, left.y)
        lineTo(base.x, base.y)
        lineTo(right.x, right.y)
        close()
    }
    val leftFacet = Path().apply {
        moveTo(tip.x, tip.y)
        lineTo(left.x, left.y)
        lineTo(base.x, base.y)
        close()
    }
    val rightFacet = Path().apply {
        moveTo(tip.x, tip.y)
        lineTo(right.x, right.y)
        lineTo(base.x, base.y)
        close()
    }

    // Soft shadow edge, symmetric so it reads the same at any bearing.
    drawPath(outline, Color.Black.copy(alpha = 0.10f), style = Stroke(width = 3.2.dp.toPx()))

    // Nacre body: iridescent bands along the blade.
    drawPath(outline, Brush.linearGradient(PearlTones, start = tip, end = base))

    // The accent glows through the pearl near the tip, fading towards the pivot.
    drawPath(
        outline,
        Brush.linearGradient(
            colors = listOf(accent.copy(alpha = accentStrength), Color.Transparent),
            start = tip,
            end = Offset(center.x, center.y + dir * halfWidth)
        )
    )

    // Facet shading: the left face catches the light, the right one turns away from it.
    drawPath(
        leftFacet,
        Brush.horizontalGradient(
            colors = listOf(Color.White.copy(alpha = 0.55f), Color.White.copy(alpha = 0.10f)),
            startX = left.x,
            endX = center.x
        )
    )
    drawPath(
        rightFacet,
        Brush.horizontalGradient(
            colors = listOf(PearlShade.copy(alpha = 0.10f), PearlShade.copy(alpha = 0.26f)),
            startX = center.x,
            endX = right.x
        )
    )

    // Gloss streak along the lit face, brightest near the tip.
    val streakStart = Offset(center.x - halfWidth * 0.16f, tip.y - dir * 6.dp.toPx())
    val streakEnd = Offset(center.x - halfWidth * 0.55f, center.y + dir * halfWidth * 0.6f)
    drawLine(
        brush = Brush.linearGradient(
            colors = listOf(Color.White.copy(alpha = 0.95f), Color.White.copy(alpha = 0f)),
            start = streakStart,
            end = streakEnd
        ),
        start = streakStart,
        end = streakEnd,
        strokeWidth = 1.6.dp.toPx(),
        cap = StrokeCap.Round
    )

    // Ridge: a fine bright line from tip to pivot.
    drawLine(
        brush = Brush.linearGradient(
            colors = listOf(Color.White.copy(alpha = 0.9f), Color.White.copy(alpha = 0.25f)),
            start = tip,
            end = center
        ),
        start = tip,
        end = center,
        strokeWidth = 0.8.dp.toPx(),
        cap = StrokeCap.Round
    )

    // Polished rim.
    drawPath(outline, Color.White.copy(alpha = 0.75f), style = Stroke(width = 0.9.dp.toPx()))
}

private val PearlShade = Color(0xFF6E6A86)

/** The needle's pivot: a glossy pearl in a thin [accent] ring, lit from the top left. */
private fun DrawScope.drawPearlPivot(
    center: Offset,
    radius: Float,
    accent: Color
) {
    drawCircle(Color.Black.copy(alpha = 0.12f), radius = radius + 1.6.dp.toPx(), center = center)
    drawCircle(accent, radius = radius + 0.8.dp.toPx(), center = center)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.White, Color(0xFFF7EEF2), Color(0xFFE4E2F2), Color(0xFFC9C6DA)),
            center = Offset(center.x - radius * 0.35f, center.y - radius * 0.4f),
            radius = radius * 1.35f
        ),
        radius = radius,
        center = center
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.95f),
        radius = radius * 0.24f,
        center = Offset(center.x - radius * 0.34f, center.y - radius * 0.38f)
    )
}

@Suppress("DEPRECATION")
private fun extractDisplayAdjustedAzimuth(
    context: Context,
    rotationMatrix: FloatArray,
    remappedMatrix: FloatArray,
    orientation: FloatArray
): Float {
    val rotation = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        runCatching { context.display.rotation }.getOrDefault(Surface.ROTATION_0)
    } else {
        (context.getSystemService(Context.WINDOW_SERVICE) as WindowManager).defaultDisplay.rotation
    }

    val (axisX, axisY) = when (rotation) {
        Surface.ROTATION_90 -> SensorManager.AXIS_Y to SensorManager.AXIS_MINUS_X
        Surface.ROTATION_180 -> SensorManager.AXIS_MINUS_X to SensorManager.AXIS_MINUS_Y
        Surface.ROTATION_270 -> SensorManager.AXIS_MINUS_Y to SensorManager.AXIS_X
        else -> SensorManager.AXIS_X to SensorManager.AXIS_Y
    }

    SensorManager.remapCoordinateSystem(rotationMatrix, axisX, axisY, remappedMatrix)
    SensorManager.getOrientation(remappedMatrix, orientation)
    val azimuthDeg = Math.toDegrees(orientation[0].toDouble()).toFloat()
    return (azimuthDeg + 360f) % 360f
}
