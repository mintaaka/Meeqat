package com.ken.meeqat.ui.customize

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.semantics.Role
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ken.meeqat.core.haptics.AppHaptics
import com.ken.meeqat.domain.model.AppFontOption
import com.ken.meeqat.domain.model.AppLanguageOption
import com.ken.meeqat.domain.model.AppThemeOption
import com.ken.meeqat.domain.model.PrayerType
import com.ken.meeqat.domain.model.UserPreferences
import com.ken.meeqat.ui.components.GlassScreenHeader
import com.ken.meeqat.ui.components.GlassSurface
import com.ken.meeqat.ui.i18n.LocalMeeqatStrings
import com.ken.meeqat.ui.theme.LocalMeeqatPalette
import com.ken.meeqat.ui.theme.MeeqatPalettes
import kotlin.math.roundToInt

@Composable
fun CustomizeRoute(
    onBack: () -> Unit,
    viewModel: CustomizeViewModel
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val view = LocalView.current
    CustomizeScreen(
        prefs = prefs,
        onBack = onBack,
        onSelectTheme = {
            AppHaptics.pulseTab(context, view, prefs.hapticsEnabled, prefs.vibrationStrength)
            viewModel.setTheme(it)
        },
        onScaleChange = viewModel::setInterfaceScale,
        onToggleBold = viewModel::setBoldText,
        onSelectFont = {
            AppHaptics.pulseTab(context, view, prefs.hapticsEnabled, prefs.vibrationStrength)
            viewModel.setFontOption(it)
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomizeScreen(
    prefs: UserPreferences,
    onBack: () -> Unit,
    onSelectTheme: (AppThemeOption) -> Unit,
    onScaleChange: (Float) -> Unit,
    onToggleBold: (Boolean) -> Unit,
    onSelectFont: (AppFontOption) -> Unit
) {
    val palette = LocalMeeqatPalette.current
    val strings = LocalMeeqatStrings.current
    val systemDark = isSystemInDarkTheme()
    val context = LocalContext.current
    val view = LocalView.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.statusBars.union(WindowInsets.displayCutout))
            .navigationBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "header") {
            GlassScreenHeader(
                title = strings.customizeTitle,
                subtitle = strings.customizeSubtitle,
                onBack = onBack
            )
        }

        // Live Preview Card at the top
        item(key = "live_preview") {
            val scalePct = (prefs.interfaceScale * 100f).roundToInt()
            val sampleTime = if (prefs.use24HourFormat) "15:45" else "3:45 PM"

            GlassSurface(
                cornerRadius = 30.dp,
                contentPadding = PaddingValues(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.livePreviewLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.accent
                    )
                    Text(
                        text = "${strings.themeName(prefs.themeOption)} • $scalePct%",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textSecondary
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.prayerName(PrayerType.ASR),
                            style = MaterialTheme.typography.headlineLarge,
                            color = palette.textPrimary
                        )
                        Text(
                            text = "${strings.districtName(prefs.selectedDistrict)} • $sampleTime",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary
                        )
                    }
                    Text(
                        text = "01:42:18",
                        style = MaterialTheme.typography.headlineMedium,
                        color = palette.accent
                    )
                }
            }
        }

        // Kashmir-inspired multi-tone themes, two per row, each with a live mini preview
        item(key = "theme_colors") {
            GlassSurface(cornerRadius = 26.dp) {
                Text(
                    text = strings.themeColorsLabel,
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.textPrimary
                )
                Spacer(modifier = Modifier.height(12.dp))
                val rows = AppThemeOption.entries.chunked(2)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    rows.forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            pair.forEach { option ->
                                ThemePreviewTile(
                                    option = option,
                                    selected = prefs.themeOption == option,
                                    systemDark = systemDark,
                                    onClick = { onSelectTheme(option) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (pair.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }

        // Interface Scale Slider (80% to 110%)
        item(key = "interface_scale") {
            val scalePct = (prefs.interfaceScale * 100f).roundToInt()
            GlassSurface(cornerRadius = 26.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${strings.interfaceScaleLabel}: $scalePct%",
                        style = MaterialTheme.typography.titleLarge,
                        color = palette.textPrimary
                    )
                    TextButton(onClick = { onScaleChange(1.0f) }) {
                        Icon(
                            imageVector = Icons.Rounded.RestartAlt,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "100%",
                            color = palette.accent,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
                Slider(
                    value = prefs.interfaceScale,
                    onValueChange = { raw ->
                        val snapped = (raw * 20f).roundToInt() / 20f
                        onScaleChange(snapped.coerceIn(0.80f, 1.10f))
                    },
                    valueRange = 0.80f..1.10f,
                    steps = 5,
                    colors = SliderDefaults.colors(
                        thumbColor = palette.accent,
                        activeTrackColor = palette.accent
                    )
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("80%", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                    Text("95%", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                    Text("110%", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                }
            }
        }

        // Bold Text & Typography
        item(key = "typography") {
            GlassSurface(cornerRadius = 26.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .toggleable(
                            value = prefs.boldTextEnabled,
                            role = Role.Switch,
                            onValueChange = onToggleBold
                        )
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
                        Text(
                            text = strings.boldTextLabel,
                            style = MaterialTheme.typography.titleMedium,
                            color = palette.textPrimary
                        )
                        Text(
                            text = strings.boldTextDesc,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary
                        )
                    }
                    Switch(
                        checked = prefs.boldTextEnabled,
                        onCheckedChange = null,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = palette.textOnAccent,
                            checkedTrackColor = palette.accent
                        )
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = strings.fontFamilyLabel,
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary
                )
                if (prefs.language == AppLanguageOption.URDU) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = strings.urduNastaliqNote,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.accent
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppFontOption.entries.forEach { font ->
                        val selected = prefs.fontOption == font
                        GlassSurface(
                            capsule = true,
                            borderColor = if (selected) palette.accent.copy(alpha = 0.6f) else null,
                            fillTint = if (selected) palette.accent.copy(alpha = if (palette.isDark) 0.20f else 0.12f) else null,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            onClick = { onSelectFont(font) }
                        ) {
                            Text(
                                text = strings.fontLabel(font),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) palette.accent else palette.textPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ThemePreviewTile(
    option: AppThemeOption,
    selected: Boolean,
    systemDark: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalMeeqatPalette.current
    val strings = LocalMeeqatStrings.current
    val preview = MeeqatPalettes.resolve(option, systemDark)

    GlassSurface(
        modifier = modifier,
        cornerRadius = 24.dp,
        borderColor = if (selected) palette.accent.copy(alpha = 0.6f) else null,
        fillTint = if (selected) palette.accent.copy(alpha = if (palette.isDark) 0.20f else 0.12f) else null,
        contentPadding = PaddingValues(10.dp),
        onClick = onClick
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(
                    Brush.linearGradient(
                        listOf(
                            preview.backgroundTop,
                            preview.orbPrimary.compositeOver(preview.backgroundMid),
                            preview.orbSecondary.compositeOver(preview.backgroundMid),
                            preview.orbTertiary.compositeOver(preview.backgroundBottom)
                        )
                    )
                )
                .border(
                    1.dp,
                    preview.glassBorderStart.copy(alpha = 0.55f),
                    RoundedCornerShape(14.dp)
                )
                .padding(8.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        Brush.verticalGradient(listOf(preview.glassFillTop, preview.glassFillBottom))
                    )
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = strings.prayerName(PrayerType.FAJR),
                    style = MaterialTheme.typography.labelSmall,
                    color = preview.textPrimary,
                    maxLines = 1
                )
                Text(
                    text = "05:14",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = preview.accent,
                    maxLines = 1
                )
            }
            // The theme's three tones
            Row(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 6.dp, bottom = 6.dp),
                horizontalArrangement = Arrangement.spacedBy((-4).dp)
            ) {
                preview.tones.forEach { tone ->
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(tone)
                            .border(1.5.dp, preview.glassBorderStart, CircleShape)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = strings.themeName(option),
                style = MaterialTheme.typography.labelLarge,
                color = palette.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
        Text(
            text = strings.themeMood(option),
            style = MaterialTheme.typography.labelSmall,
            color = palette.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
