package com.ken.meeqat.ui.onboarding

import android.Manifest
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.ken.meeqat.core.haptics.AppHaptics
import com.ken.meeqat.domain.model.CalculationMethodOption
import com.ken.meeqat.domain.model.KashmirDistrict
import com.ken.meeqat.domain.model.LocationMode
import com.ken.meeqat.ui.components.FrostChip
import com.ken.meeqat.ui.components.GlassSurface
import com.ken.meeqat.ui.i18n.LocalMeeqatStrings
import com.ken.meeqat.ui.theme.LocalMeeqatPalette

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    initialMethod: CalculationMethodOption,
    initialLocationMode: LocationMode,
    initialDistrict: KashmirDistrict,
    hapticsEnabled: Boolean,
    onComplete: (CalculationMethodOption, LocationMode, KashmirDistrict) -> Unit
) {
    val palette = LocalMeeqatPalette.current
    val strings = LocalMeeqatStrings.current
    val context = LocalContext.current
    val view = LocalView.current

    var selectedMethod by remember { mutableStateOf(initialMethod) }
    var selectedMode by remember { mutableStateOf(initialLocationMode) }
    var selectedDistrict by remember { mutableStateOf(initialDistrict) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        selectedMode = LocationMode.AUTO_GPS
    }

    val statusPadding = WindowInsets.statusBars.union(WindowInsets.displayCutout)
        .asPaddingValues()
    val navPadding = WindowInsets.navigationBars.asPaddingValues()

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    top = statusPadding.calculateTopPadding() + 18.dp,
                    bottom = navPadding.calculateBottomPadding() + 24.dp
                ),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Welcome Hero Card
            GlassSurface(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 28.dp,
                contentPadding = PaddingValues(20.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    OnboardingDomeEmblem(
                        accentColor = palette.accent,
                        tintColor = palette.textPrimary
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.onboardingWelcomeTitle,
                            style = MaterialTheme.typography.headlineSmall,
                            color = palette.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = strings.onboardingSubtitle,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.accent.copy(alpha = 0.16f))
                        .border(1.dp, palette.accent.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = strings.onboardingPrivacyNote,
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.textPrimary
                    )
                }
            }

            // Step 1: Calculation Method Chip Grid
            GlassSurface(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 26.dp,
                contentPadding = PaddingValues(18.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Calculate,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = strings.onboardingStepMethod,
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CalculationMethodOption.entries.forEach { method ->
                        OnboardingPillChip(
                            label = strings.methodTitle(method),
                            selected = selectedMethod == method,
                            onClick = {
                                AppHaptics.pulseTab(context, view, hapticsEnabled)
                                selectedMethod = method
                            }
                        )
                    }
                }
            }

            // Step 2: Location Chip Grid (Auto GPS + 10 Kashmir Districts)
            GlassSurface(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 26.dp,
                contentPadding = PaddingValues(18.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = strings.onboardingStepLocation,
                        style = MaterialTheme.typography.titleMedium,
                        color = palette.textPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OnboardingPillChip(
                        label = strings.autoGpsOption,
                        selected = selectedMode == LocationMode.AUTO_GPS,
                        leadingIcon = Icons.Rounded.GpsFixed,
                        onClick = {
                            AppHaptics.pulseTab(context, view, hapticsEnabled)
                            selectedMode = LocationMode.AUTO_GPS
                            permissionLauncher.launch(
                                arrayOf(
                                    Manifest.permission.ACCESS_FINE_LOCATION,
                                    Manifest.permission.ACCESS_COARSE_LOCATION
                                )
                            )
                        }
                    )
                    KashmirDistrict.entries.forEach { district ->
                        val isSelected = selectedMode == LocationMode.DISTRICT &&
                            selectedDistrict == district
                        OnboardingPillChip(
                            label = strings.districtName(district),
                            selected = isSelected,
                            onClick = {
                                AppHaptics.pulseTab(context, view, hapticsEnabled)
                                selectedMode = LocationMode.DISTRICT
                                selectedDistrict = district
                            }
                        )
                    }
                }
            }

            // Primary Continue CTA Button
            val buttonFill = Brush.linearGradient(
                colors = listOf(
                    palette.accent.copy(alpha = 0.92f),
                    palette.accent.copy(alpha = 0.72f)
                )
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(buttonFill)
                    .border(
                        width = 1.dp,
                        color = palette.glassBorderStart,
                        shape = RoundedCornerShape(22.dp)
                    )
                    .clickable {
                        AppHaptics.pulseTab(context, view, hapticsEnabled)
                        onComplete(selectedMethod, selectedMode, selectedDistrict)
                    }
                    .padding(vertical = 15.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = palette.textOnAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = strings.onboardingContinue,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = palette.textOnAccent
                    )
                }
            }
        }
    }
}

@Composable
private fun OnboardingPillChip(
    label: String,
    selected: Boolean,
    leadingIcon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    onClick: () -> Unit
) {
    FrostChip(
        label = label,
        selected = selected,
        onClick = onClick,
        leadingIcon = leadingIcon ?: if (selected) Icons.Rounded.Check else null,
        role = Role.RadioButton
    )
}

@Composable
private fun OnboardingDomeEmblem(
    accentColor: Color,
    tintColor: Color
) {
    Box(
        modifier = Modifier
            .size(54.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(accentColor.copy(alpha = 0.22f))
            .border(1.dp, accentColor.copy(alpha = 0.65f), RoundedCornerShape(16.dp)),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.size(34.dp)) {
            val w = size.width
            val h = size.height
            val dome = Path().apply {
                moveTo(w * 0.18f, h * 0.78f)
                lineTo(w * 0.18f, h * 0.50f)
                cubicTo(w * 0.18f, h * 0.25f, w * 0.50f, h * 0.16f, w * 0.50f, h * 0.12f)
                cubicTo(w * 0.50f, h * 0.16f, w * 0.82f, h * 0.25f, w * 0.82f, h * 0.50f)
                lineTo(w * 0.82f, h * 0.78f)
                close()
            }
            drawPath(
                path = dome,
                color = accentColor.copy(alpha = 0.45f)
            )
            drawPath(
                path = dome,
                color = tintColor.copy(alpha = 0.88f),
                style = Stroke(width = 2.4f)
            )
            drawCircle(
                color = accentColor,
                radius = w * 0.11f,
                center = Offset(w * 0.78f, h * 0.24f)
            )
        }
    }
}
