package com.ken.meeqat.ui.home

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.view.Surface
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ken.meeqat.data.prayer.SunMoonCalculator
import com.ken.meeqat.data.prayer.SunMoonInfo
import com.ken.meeqat.data.qibla.QiblaCalculator
import com.ken.meeqat.domain.model.AppLanguageOption
import com.ken.meeqat.domain.model.DailyPrayerSchedule
import com.ken.meeqat.ui.components.GlassSurface
import com.ken.meeqat.ui.components.TimeFormatters
import com.ken.meeqat.ui.i18n.LocalMeeqatStrings
import com.ken.meeqat.ui.theme.LocalMeeqatPalette
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Locale
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun MoonDetailsFullScreenSheet(
    sunMoonInfo: SunMoonInfo,
    use24Hour: Boolean,
    language: AppLanguageOption,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)

    val palette = LocalMeeqatPalette.current
    val strings = LocalMeeqatStrings.current
    val context = LocalContext.current
    val statusTop = WindowInsets.statusBars.union(WindowInsets.displayCutout)
        .asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    // Lightweight live compass heading for Moon finder arrow (falls back cleanly to North-up if absent)
    val sensorManager = remember(context) {
        context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    }
    val rotationVector = remember(sensorManager) {
        sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    }
    var deviceHeading by remember { mutableFloatStateOf(0f) }
    var hasHeading by remember { mutableStateOf(false) }

    // Only while the sheet is on screen and the app is in front.
    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val sensing = lifecycleState.isAtLeast(Lifecycle.State.STARTED)
    DisposableEffect(sensorManager, rotationVector, sensing) {
        if (rotationVector == null || !sensing) {
            onDispose { }
        } else {
            val matrix = FloatArray(9)
            val remapped = FloatArray(9)
            val orientation = FloatArray(3)
            val listener = object : SensorEventListener {
                @Suppress("DEPRECATION")
                override fun onSensorChanged(event: SensorEvent) {
                    if (event.sensor.type == Sensor.TYPE_ROTATION_VECTOR) {
                        SensorManager.getRotationMatrixFromVector(matrix, event.values)
                        val rotation = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                            runCatching { context.display.rotation }.getOrDefault(Surface.ROTATION_0)
                        } else {
                            (context.getSystemService(Context.WINDOW_SERVICE) as WindowManager)
                                .defaultDisplay.rotation
                        }
                        val (axisX, axisY) = when (rotation) {
                            Surface.ROTATION_90 -> SensorManager.AXIS_Y to SensorManager.AXIS_MINUS_X
                            Surface.ROTATION_180 -> SensorManager.AXIS_MINUS_X to SensorManager.AXIS_MINUS_Y
                            Surface.ROTATION_270 -> SensorManager.AXIS_MINUS_Y to SensorManager.AXIS_X
                            else -> SensorManager.AXIS_X to SensorManager.AXIS_Y
                        }
                        SensorManager.remapCoordinateSystem(matrix, axisX, axisY, remapped)
                        SensorManager.getOrientation(remapped, orientation)
                        val rawDeg = ((Math.toDegrees(orientation[0].toDouble()).toFloat()) + 360f) % 360f
                        if (!hasHeading) {
                            deviceHeading = rawDeg
                            hasHeading = true
                        } else {
                            val delta = QiblaCalculator.shortestSignedDeltaDegrees(rawDeg, deviceHeading)
                            deviceHeading = (deviceHeading + 0.18f * delta + 360f) % 360f
                        }
                    }
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }
            sensorManager.registerListener(listener, rotationVector, SensorManager.SENSOR_DELAY_UI)
            onDispose { sensorManager.unregisterListener(listener) }
        }
    }

    fun fmt(dt: ZonedDateTime?): String =
        dt?.let { TimeFormatters.formatTime(it, use24Hour, language) } ?: "--:--"

    val phaseName = if (language == AppLanguageOption.URDU) sunMoonInfo.phaseNameUr else sunMoonInfo.phaseNameEn
    val illuminationPct = (sunMoonInfo.illuminationFraction * 100.0).roundToInt()
    val ageText = String.format(Locale.US, strings.moonAgeDaysFormat, sunMoonInfo.moonAgeDays)

    val visibilityText = if (sunMoonInfo.isMoonVisibleTonight) {
        val window = String.format(
            strings.moonVisibleFormat,
            fmt(sunMoonInfo.moonVisibleStart),
            fmt(sunMoonInfo.moonVisibleEnd)
        )
        val peak = sunMoonInfo.moonPeakVisibleTime?.let { " • ${strings.moonPeakLabel} ${fmt(it)}" } ?: ""
        "$window$peak"
    } else {
        strings.moonNotVisibleTonight
    }

    val azCardinal = QiblaCalculator.cardinalDirection(sunMoonInfo.moonLookAzimuthDeg)
    val azimuthText = "${sunMoonInfo.moonLookAzimuthDeg.roundToInt()}° $azCardinal"
    val altText = "${sunMoonInfo.moonLookAltitudeDeg.roundToInt()}°"

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        palette.drawerFill.copy(alpha = 0.94f),
                        palette.backgroundMid.copy(alpha = 0.92f),
                        palette.backgroundBottom.copy(alpha = 0.96f)
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    top = statusTop + 14.dp,
                    bottom = navBottom + 28.dp
                ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NightsStay,
                        contentDescription = null,
                        tint = palette.ramadanAccent,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = strings.moonSheetTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = palette.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }

                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(palette.glassFillTop)
                        .border(1.dp, palette.glassBorderStart, CircleShape)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = strings.closeMenuDesc,
                        tint = palette.textPrimary
                    )
                }
            }

            // Hero Moon Card
            GlassSurface(
                cornerRadius = 28.dp,
                borderColor = palette.ramadanAccent.copy(alpha = 0.65f),
                contentPadding = PaddingValues(20.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    MoonPhaseCanvas(
                        fraction = sunMoonInfo.illuminationFraction,
                        isWaxing = sunMoonInfo.isWaxing,
                        litColor = palette.ramadanAccent,
                        shadowColor = if (palette.isDark) Color.White.copy(alpha = 0.16f) else palette.textMuted.copy(alpha = 0.25f),
                        borderColor = palette.glassBorderStart,
                        modifier = Modifier.size(84.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = phaseName,
                        style = MaterialTheme.typography.headlineMedium,
                        color = palette.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        CelestialStatPill(strings.moonAgeLabel, ageText)
                        CelestialStatPill(strings.moonIlluminationLabel, "$illuminationPct%")
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        CelestialStatPill(strings.moonriseLabel, fmt(sunMoonInfo.moonrise))
                        CelestialStatPill(strings.moonsetLabel, fmt(sunMoonInfo.moonset))
                    }
                }
            }

            // Visibility + Moon Finder Compass Arrow
            GlassSurface(
                cornerRadius = 26.dp,
                contentPadding = PaddingValues(18.dp)
            ) {
                Text(
                    text = strings.moonBestTimeLabel,
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.accent,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = visibilityText,
                    style = MaterialTheme.typography.bodyLarge,
                    color = palette.textPrimary
                )

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(96.dp)
                            .clip(CircleShape)
                            .background(palette.glassFillTop)
                            .border(1.2.dp, palette.accent.copy(alpha = 0.65f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        val dialAngle = if (hasHeading) -deviceHeading else 0f
                        Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
                            val center = Offset(size.width / 2f, size.height / 2f)
                            val radius = size.minDimension / 2f

                            drawCircle(
                                color = palette.textMuted.copy(alpha = 0.35f),
                                radius = radius,
                                center = center,
                                style = Stroke(width = 1.4.dp.toPx())
                            )

                            rotate(degrees = dialAngle, pivot = center) {
                                // North dot
                                drawCircle(
                                    color = Color(0xFFFB7185),
                                    radius = 3.dp.toPx(),
                                    center = Offset(center.x, center.y - radius + 4.dp.toPx())
                                )
                                // Moon direction arrow
                                rotate(degrees = sunMoonInfo.moonLookAzimuthDeg.toFloat(), pivot = center) {
                                    val arrowPath = Path().apply {
                                        moveTo(center.x, center.y - radius + 8.dp.toPx())
                                        lineTo(center.x - 7.dp.toPx(), center.y + 6.dp.toPx())
                                        lineTo(center.x, center.y + 1.dp.toPx())
                                        lineTo(center.x + 7.dp.toPx(), center.y + 6.dp.toPx())
                                        close()
                                    }
                                    drawPath(path = arrowPath, color = palette.ramadanAccent)
                                }
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = strings.moonDirectionLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.textSecondary
                            )
                            Text(
                                text = azimuthText,
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.ramadanAccent,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = strings.moonHeightLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.textSecondary
                            )
                            Text(
                                text = altText,
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            // Moon Sighting Committee Disclaimer Card
            GlassSurface(
                cornerRadius = 22.dp,
                borderColor = palette.glassBorderStart,
                contentPadding = PaddingValues(14.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = strings.moonSightingCommitteeNote,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary
                    )
                }
            }
        }
    }
}

@Composable
fun SunDetailsFullScreenSheet(
    sunMoonInfo: SunMoonInfo,
    schedule: DailyPrayerSchedule?,
    latitude: Double,
    longitude: Double,
    zoneId: ZoneId,
    nowInstant: Instant,
    use24Hour: Boolean,
    language: AppLanguageOption,
    onDismiss: () -> Unit
) {
    BackHandler(onBack = onDismiss)

    val palette = LocalMeeqatPalette.current
    val strings = LocalMeeqatStrings.current
    val statusTop = WindowInsets.statusBars.union(WindowInsets.displayCutout)
        .asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    val sunrise = sunMoonInfo.sunrise ?: schedule?.sunrise
    val sunset = sunMoonInfo.sunset ?: schedule?.sunset
    val solarNoon = sunMoonInfo.solarNoon ?: schedule?.nisfUnNahar
    val dayLength = sunMoonInfo.dayLength ?: if (sunrise != null && sunset != null) {
        Duration.between(sunrise, sunset).coerceAtLeast(Duration.ZERO)
    } else {
        Duration.ofHours(12)
    }

    val initialProgress = remember(sunrise, sunset, nowInstant) {
        if (sunrise != null && sunset != null) {
            val total = Duration.between(sunrise.toInstant(), sunset.toInstant()).toMillis().coerceAtLeast(1L)
            val elapsed = Duration.between(sunrise.toInstant(), nowInstant).toMillis()
            (elapsed.toFloat() / total.toFloat()).coerceIn(0f, 1f)
        } else {
            0.5f
        }
    }
    var dragFraction by remember { mutableFloatStateOf(initialProgress) }

    val selectedInstant = remember(sunrise, sunset, dragFraction, nowInstant) {
        if (sunrise != null && sunset != null) {
            val total = Duration.between(sunrise.toInstant(), sunset.toInstant()).toMillis().coerceAtLeast(1L)
            sunrise.toInstant().plusMillis((total * dragFraction).toLong())
        } else {
            nowInstant
        }
    }
    val selectedZoned = remember(selectedInstant, zoneId) { selectedInstant.atZone(zoneId) }
    val sunPos = remember(selectedInstant, latitude, longitude) {
        SunMoonCalculator.sunPositionAt(selectedInstant, latitude, longitude)
    }

    fun fmt(dt: ZonedDateTime?): String =
        dt?.let { TimeFormatters.formatTime(it, use24Hour, language) } ?: "--:--"

    val dayLengthHours = dayLength.toHours()
    val dayLengthMins = (dayLength.toMinutes() % 60L)
    val dayLengthFormatted = "${dayLengthHours}h ${dayLengthMins}m"

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        palette.drawerFill.copy(alpha = 0.94f),
                        palette.backgroundMid.copy(alpha = 0.92f),
                        palette.backgroundBottom.copy(alpha = 0.96f)
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    top = statusTop + 14.dp,
                    bottom = navBottom + 28.dp
                ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WbSunny,
                        contentDescription = null,
                        tint = palette.warningAccent,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = strings.sunSheetTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = palette.textPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }

                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(palette.glassFillTop)
                        .border(1.dp, palette.glassBorderStart, CircleShape)
                        .clickable(onClick = onDismiss),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = strings.closeMenuDesc,
                        tint = palette.textPrimary
                    )
                }
            }

            // Metrics Card
            GlassSurface(
                cornerRadius = 26.dp,
                borderColor = palette.warningAccent.copy(alpha = 0.55f),
                contentPadding = PaddingValues(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    CelestialStatPill(strings.sunriseLabel, fmt(sunrise))
                    CelestialStatPill(strings.sunsetLabel, fmt(sunset))
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    CelestialStatPill(strings.solarNoonLabel, fmt(solarNoon))
                    CelestialStatPill(strings.dayLengthLabel, dayLengthFormatted)
                }
            }

            if (sunrise != null && sunset != null) {
                CompactDaylightArcCard(
                    nowInstant = nowInstant,
                    sunrise = sunrise,
                    sunset = sunset,
                    use24Hour = use24Hour,
                    language = language
                )
            }

            // Interactive Draggable Solar Arc
            GlassSurface(
                cornerRadius = 28.dp,
                contentPadding = PaddingValues(18.dp)
            ) {
                Text(
                    text = strings.dragSunHint,
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.textSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(14.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(145.dp)
                        .pointerInput(Unit) {
                            detectTapGestures { offset ->
                                val pad = 20.dp.toPx()
                                val usable = (size.width - pad * 2f).coerceAtLeast(1f)
                                dragFraction = ((offset.x - pad) / usable).coerceIn(0f, 1f)
                            }
                        }
                        .pointerInput(Unit) {
                            detectDragGestures { change, _ ->
                                change.consume()
                                val pad = 20.dp.toPx()
                                val usable = (size.width - pad * 2f).coerceAtLeast(1f)
                                dragFraction = ((change.position.x - pad) / usable).coerceIn(0f, 1f)
                            }
                        }
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val hPad = 20.dp.toPx()
                        val arcW = size.width - hPad * 2f
                        val arcH = (size.height - 22.dp.toPx()) * 2f
                        val topLeft = Offset(hPad, 14.dp.toPx())
                        val arcRect = Size(arcW, arcH)
                        val baseY = topLeft.y + arcH / 2f

                        drawLine(
                            color = palette.glassBorderStart.copy(alpha = 0.35f),
                            start = Offset(hPad * 0.5f, baseY),
                            end = Offset(size.width - hPad * 0.5f, baseY),
                            strokeWidth = 1.4.dp.toPx(),
                            cap = StrokeCap.Round
                        )

                        drawArc(
                            color = palette.textMuted.copy(alpha = 0.35f),
                            startAngle = 180f,
                            sweepAngle = 180f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcRect,
                            style = Stroke(
                                width = 2.4.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f),
                                cap = StrokeCap.Round
                            )
                        )

                        drawArc(
                            brush = Brush.horizontalGradient(
                                colors = listOf(palette.warningAccent, palette.accent)
                            ),
                            startAngle = 180f,
                            sweepAngle = 180f * dragFraction,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcRect,
                            style = Stroke(width = 3.5.dp.toPx(), cap = StrokeCap.Round)
                        )

                        val angleRad = Math.toRadians(180.0 + 180.0 * dragFraction)
                        val sx = topLeft.x + arcW / 2f + (arcW / 2f) * cos(angleRad).toFloat()
                        val sy = topLeft.y + arcH / 2f + (arcH / 2f) * sin(angleRad).toFloat()

                        drawCircle(
                            color = palette.warningAccent.copy(alpha = 0.28f),
                            radius = 18.dp.toPx(),
                            center = Offset(sx, sy)
                        )
                        drawCircle(
                            color = palette.warningAccent,
                            radius = 9.dp.toPx(),
                            center = Offset(sx, sy)
                        )
                    }
                }

                // Accessible scrub bar mirrors the arc drag cleanly for TalkBack/keyboard users
                Slider(
                    value = dragFraction,
                    onValueChange = { dragFraction = it.coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics { contentDescription = strings.dragSunHint },
                    colors = SliderDefaults.colors(
                        thumbColor = palette.warningAccent,
                        activeTrackColor = palette.warningAccent
                    )
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    CelestialStatPill(
                        label = fmt(selectedZoned),
                        value = "${(dragFraction * 100).roundToInt()}%"
                    )
                    CelestialStatPill(
                        label = strings.sunElevationLabel,
                        value = "${sunPos.altitudeDeg.roundToInt()}°"
                    )
                    CelestialStatPill(
                        label = strings.sunAzimuthLabel,
                        value = "${sunPos.azimuthDeg.roundToInt()}° ${QiblaCalculator.cardinalDirection(sunPos.azimuthDeg)}"
                    )
                }
            }
        }
    }
}

@Composable
private fun CelestialStatPill(label: String, value: String) {
    val palette = LocalMeeqatPalette.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(16.dp))
            .background(palette.glassFillTop)
            .border(1.dp, palette.glassBorderStart.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = palette.textMuted,
            maxLines = 1
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
            color = palette.textPrimary,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
    }
}

/**
 * Compact 40%-smaller live daylight arc card shown inside SunDetailsFullScreenSheet.
 */
@Composable
private fun CompactDaylightArcCard(
    nowInstant: Instant,
    sunrise: ZonedDateTime,
    sunset: ZonedDateTime,
    use24Hour: Boolean,
    language: AppLanguageOption
) {
    val palette = LocalMeeqatPalette.current
    val strings = LocalMeeqatStrings.current

    val sunriseInst = sunrise.toInstant()
    val sunsetInst = sunset.toInstant()
    val totalDayMillis = Duration.between(sunriseInst, sunsetInst).toMillis().coerceAtLeast(1L)
    val elapsedMillis = Duration.between(sunriseInst, nowInstant).toMillis()
    val isDaylight = !nowInstant.isBefore(sunriseInst) && nowInstant.isBefore(sunsetInst)
    val progress = (elapsedMillis.toFloat() / totalDayMillis.toFloat()).coerceIn(0f, 1f)

    val sunriseStr = TimeFormatters.formatTime(sunrise, use24Hour, language)
    val sunsetStr = TimeFormatters.formatTime(sunset, use24Hour, language)

    GlassSurface(
        cornerRadius = 20.dp,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = strings.sunPathLabel,
                style = MaterialTheme.typography.labelSmall,
                color = palette.textMuted
            )
            Text(
                text = if (isDaylight) "${(progress * 100).toInt()}%" else strings.dayProgressNight,
                style = MaterialTheme.typography.labelSmall,
                color = if (isDaylight) palette.warningAccent else palette.textSecondary
            )
        }

        Spacer(modifier = Modifier.height(3.dp))

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(28.dp)
        ) {
            val horizontalPad = 12.dp.toPx()
            val arcWidth = size.width - horizontalPad * 2f
            val arcHeight = (size.height - 6.dp.toPx()) * 2f
            val topLeft = Offset(horizontalPad, 4.dp.toPx())
            val arcRect = Size(arcWidth, arcHeight)
            val baseY = topLeft.y + arcHeight / 2f

            drawLine(
                color = palette.glassBorderStart.copy(alpha = 0.28f),
                start = Offset(horizontalPad * 0.5f, baseY),
                end = Offset(size.width - horizontalPad * 0.5f, baseY),
                strokeWidth = 0.9.dp.toPx(),
                cap = StrokeCap.Round
            )

            drawArc(
                color = palette.textMuted.copy(alpha = 0.35f),
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = false,
                topLeft = topLeft,
                size = arcRect,
                style = Stroke(
                    width = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f), 0f),
                    cap = StrokeCap.Round
                )
            )

            if (isDaylight) {
                drawArc(
                    brush = Brush.horizontalGradient(
                        colors = listOf(palette.warningAccent, palette.accent)
                    ),
                    startAngle = 180f,
                    sweepAngle = 180f * progress,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcRect,
                    style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
                )

                val angleRad = Math.toRadians(180.0 + 180.0 * progress)
                val cx = topLeft.x + arcWidth / 2f + (arcWidth / 2f) * cos(angleRad).toFloat()
                val cy = topLeft.y + arcHeight / 2f + (arcHeight / 2f) * sin(angleRad).toFloat()

                drawCircle(
                    color = palette.warningAccent.copy(alpha = 0.30f),
                    radius = 7.dp.toPx(),
                    center = Offset(cx, cy)
                )
                drawCircle(
                    color = palette.warningAccent,
                    radius = 3.8.dp.toPx(),
                    center = Offset(cx, cy)
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "${strings.sunriseLabel} • $sunriseStr",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontFeatureSettings = "tnum"),
                color = palette.textSecondary
            )
            Text(
                text = "${strings.sunsetLabel} • $sunsetStr",
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp, fontFeatureSettings = "tnum"),
                color = palette.textSecondary
            )
        }
    }
}
