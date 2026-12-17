package com.ken.meeqat.ui.settings

import android.Manifest
import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ken.meeqat.core.haptics.AppHaptics
import com.ken.meeqat.domain.model.AlertSoundOption
import com.ken.meeqat.domain.model.PrayerType
import com.ken.meeqat.domain.model.VibrationStrength
import com.ken.meeqat.ui.components.GlassScreenHeader
import com.ken.meeqat.ui.components.Frost
import com.ken.meeqat.ui.components.GlassSurface
import com.ken.meeqat.ui.i18n.LocalMeeqatStrings
import com.ken.meeqat.ui.theme.LocalMeeqatPalette

@Composable
fun SettingsRoute(
    viewModel: SettingsViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshDiagnostics()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshDiagnostics()
    }

    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            viewModel.setAlertSound(AlertSoundOption.CUSTOM_URI, uri.toString())
        }
    }

    SettingsScreen(
        state = state,
        onBack = onBack,
        onToggle24Hour = viewModel::setUse24HourFormat,
        onToggleHaptics = viewModel::setHapticsEnabled,
        onSelectVibrationStrength = { strength ->
            viewModel.setVibrationStrength(strength)
            AppHaptics.pulseTab(context, view, strength != VibrationStrength.OFF, strength)
        },
        onToggleHideStatusBar = viewModel::setHideStatusBar,
        onToggleAutoHideTabBar = viewModel::setAutoHideTabBar,
        onToggleIshaEndsAtMidnight = viewModel::setIshaEndsAtMidnight,
        onSelectPreReminderMinutes = viewModel::setPreReminderMinutes,
        onSelectHijriAdjustment = viewModel::setHijriAdjustment,
        onToggleNotifications = { enabled ->
            viewModel.setNotificationsEnabled(enabled)
            if (enabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                !state.reliability.notificationsGranted
            ) {
                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        },
        onSelectAlertSound = { option ->
            if (option == AlertSoundOption.CUSTOM_URI) {
                audioPickerLauncher.launch(arrayOf("audio/*"))
            } else {
                viewModel.setAlertSound(option)
            }
        },
        onTestAlert = viewModel::triggerTestBanner,
        onAdjustOffset = viewModel::adjustPrayerOffset,
        onResetOffsets = viewModel::resetOffsets,
        onRequestNotificationPermission = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        },
        onOpenExactAlarmSettings = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                runCatching {
                    context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM))
                }
            }
        },
        onOpenBatteryOptimization = {
            @SuppressLint("BatteryLife")
            val directIntent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                data = "package:${context.packageName}".toUri()
            }
            val started = runCatching { context.startActivity(directIntent) }.isSuccess
            if (!started) {
                runCatching {
                    context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                }
            }
        }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    state: SettingsUiState,
    onBack: () -> Unit,
    onToggle24Hour: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onSelectVibrationStrength: (VibrationStrength) -> Unit,
    onToggleHideStatusBar: (Boolean) -> Unit,
    onToggleAutoHideTabBar: (Boolean) -> Unit,
    onToggleIshaEndsAtMidnight: (Boolean) -> Unit,
    onSelectPreReminderMinutes: (Int) -> Unit,
    onSelectHijriAdjustment: (Int) -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onSelectAlertSound: (AlertSoundOption) -> Unit,
    onTestAlert: () -> Unit,
    onAdjustOffset: (PrayerType, Int) -> Unit,
    onResetOffsets: () -> Unit,
    onRequestNotificationPermission: () -> Unit,
    onOpenExactAlarmSettings: () -> Unit,
    onOpenBatteryOptimization: () -> Unit
) {
    val palette = LocalMeeqatPalette.current
    val strings = LocalMeeqatStrings.current
    val prefs = state.preferences
    val statusTop = WindowInsets.statusBars.union(WindowInsets.displayCutout)
        .asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    var showResetOffsetsConfirm by remember { mutableStateOf(false) }

    if (showResetOffsetsConfirm) {
        AlertDialog(
            onDismissRequest = { showResetOffsetsConfirm = false },
            containerColor = Frost.panel(palette),
            title = {
                Text(
                    text = strings.resetOffsetsConfirm,
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onResetOffsets()
                    showResetOffsetsConfirm = false
                }) {
                    Text(strings.resetOffsets, color = palette.accent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetOffsetsConfirm = false }) {
                    Text(strings.cancelLabel, color = palette.textSecondary)
                }
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = statusTop + 8.dp,
            bottom = navBottom + 28.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "header") {
            GlassScreenHeader(
                title = strings.settingsTitle,
                subtitle = strings.settingsSubtitle,
                onBack = onBack
            )
        }

        item(key = "notifications_sound") {
            GlassSurface(cornerRadius = 26.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SectionTitle(strings.notificationsSoundSection)
                    TextButton(onClick = onTestAlert) {
                        Text(
                            text = strings.testAlert,
                            color = palette.accent,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }

                SettingSwitchRow(
                    title = strings.prayerRemindersTitle,
                    subtitle = strings.prayerRemindersDesc,
                    checked = prefs.notificationsEnabled,
                    onCheckedChange = onToggleNotifications
                )

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = strings.preReminderSectionTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(5, 10, 15, 20).forEach { mins ->
                        val selected = prefs.preReminderMinutes == mins
                        GlassSurface(
                            modifier = Modifier.weight(1f),
                            capsule = true,
                            borderColor = if (selected) palette.accent.copy(alpha = 0.6f) else null,
                            fillTint = if (selected) palette.accent.copy(alpha = if (palette.isDark) 0.20f else 0.12f) else null,
                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
                            onClick = { onSelectPreReminderMinutes(mins) }
                        ) {
                            Text(
                                text = String.format(strings.preReminderLeadLabel, mins),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) palette.accent else palette.textPrimary,
                                modifier = Modifier.align(Alignment.CenterHorizontally)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = strings.alertSoundLabel,
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary
                )
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AlertSoundOption.entries.forEach { option ->
                        val selected = prefs.alertSoundOption == option
                        GlassSurface(
                            capsule = true,
                            borderColor = if (selected) palette.accent.copy(alpha = 0.6f) else null,
                            fillTint = if (selected) palette.accent.copy(alpha = if (palette.isDark) 0.20f else 0.12f) else null,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp),
                            onClick = { onSelectAlertSound(option) }
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (option == AlertSoundOption.CUSTOM_URI) {
                                    Icon(
                                        imageVector = Icons.Rounded.AudioFile,
                                        contentDescription = null,
                                        tint = palette.accent,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                                Text(
                                    text = strings.alertSoundLabel(option),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) palette.accent else palette.textPrimary
                                )
                            }
                        }
                    }
                }
            }
        }

        item(key = "reliability") {
            GlassSurface(cornerRadius = 26.dp) {
                SectionTitle(strings.reliabilitySection)
                Spacer(modifier = Modifier.height(8.dp))

                ReliabilityRow(
                    title = strings.notifPermTitle,
                    ok = state.reliability.notificationsGranted,
                    okText = strings.grantedText,
                    actionLabel = strings.grantAction,
                    onAction = onRequestNotificationPermission
                )

                Spacer(modifier = Modifier.height(8.dp))

                ReliabilityRow(
                    title = strings.exactAlarmTitle,
                    ok = state.reliability.exactAlarmsAllowed,
                    okText = strings.allowedText,
                    actionLabel = strings.enableAction,
                    onAction = onOpenExactAlarmSettings
                )

                Spacer(modifier = Modifier.height(8.dp))

                ReliabilityRow(
                    title = strings.batteryUnrestrictedTitle,
                    ok = state.reliability.ignoringBatteryOptimizations,
                    okText = strings.unrestrictedText,
                    actionLabel = strings.disableBatteryRestrictions,
                    onAction = onOpenBatteryOptimization
                )

                if (!state.reliability.ignoringBatteryOptimizations) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = strings.batteryTip,
                        style = MaterialTheme.typography.labelMedium,
                        color = palette.textMuted
                    )
                }
            }
        }

        item(key = "display_calendar") {
            GlassSurface(cornerRadius = 26.dp) {
                SectionTitle(strings.displayCalendarSection)
                Spacer(modifier = Modifier.height(10.dp))

                SettingSwitchRow(
                    title = strings.format24HourTitle,
                    subtitle = strings.format24HourDesc,
                    checked = prefs.use24HourFormat,
                    onCheckedChange = onToggle24Hour
                )

                Spacer(modifier = Modifier.height(10.dp))

                SettingSwitchRow(
                    title = strings.hapticsTitle,
                    subtitle = strings.hapticsDesc,
                    checked = prefs.hapticsEnabled,
                    onCheckedChange = onToggleHaptics
                )

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = strings.vibrationStrengthTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary
                )
                Text(
                    text = strings.vibrationStrengthDesc,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VibrationStrength.entries.forEach { strength ->
                        val selected = prefs.vibrationStrength == strength
                        GlassSurface(
                            modifier = Modifier.weight(1f),
                            capsule = true,
                            borderColor = if (selected) palette.accent.copy(alpha = 0.6f) else null,
                            fillTint = if (selected) palette.accent.copy(alpha = if (palette.isDark) 0.20f else 0.12f) else null,
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                            onClick = { onSelectVibrationStrength(strength) }
                        ) {
                            Text(
                                text = strings.vibrationStrengthLabel(strength),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (selected) palette.accent else palette.textPrimary,
                                modifier = Modifier.align(Alignment.CenterHorizontally)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                SettingSwitchRow(
                    title = strings.ishaEndsAtMidnightTitle,
                    subtitle = strings.ishaEndsAtMidnightDesc,
                    checked = prefs.ishaEndsAtMidnight,
                    onCheckedChange = onToggleIshaEndsAtMidnight
                )

                Spacer(modifier = Modifier.height(10.dp))

                SettingSwitchRow(
                    title = strings.hideStatusBarTitle,
                    subtitle = strings.hideStatusBarDesc,
                    checked = prefs.hideStatusBar,
                    onCheckedChange = onToggleHideStatusBar
                )

                Spacer(modifier = Modifier.height(10.dp))

                SettingSwitchRow(
                    title = strings.autoHideTabBarTitle,
                    subtitle = strings.autoHideTabBarDesc,
                    checked = prefs.autoHideTabBar,
                    onCheckedChange = onToggleAutoHideTabBar
                )

                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = strings.moonSightingTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary
                )
                Text(
                    text = strings.moonSightingDesc,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(-1, 0, 1).forEach { days ->
                        val selected = prefs.hijriAdjustmentDays == days
                        val label = when (days) {
                            -1 -> strings.dayOffsetNegOne
                            1 -> strings.dayOffsetPosOne
                            else -> strings.dayOffsetZero
                        }
                        GlassSurface(
                            modifier = Modifier.weight(1f),
                            capsule = true,
                            borderColor = if (selected) palette.accent.copy(alpha = 0.6f) else null,
                            fillTint = if (selected) palette.accent.copy(alpha = if (palette.isDark) 0.20f else 0.12f) else null,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 9.dp),
                            onClick = { onSelectHijriAdjustment(days) }
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) palette.accent else palette.textPrimary,
                                modifier = Modifier.align(Alignment.CenterHorizontally)
                            )
                        }
                    }
                }
            }
        }

        item(key = "prayer_offsets") {
            GlassSurface(cornerRadius = 26.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SectionTitle(strings.offsetsSection)
                    TextButton(onClick = { showResetOffsetsConfirm = true }) {
                        Icon(
                            imageVector = Icons.Rounded.RestartAlt,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = strings.resetOffsets,
                            color = palette.accent,
                            style = MaterialTheme.typography.labelLarge
                        )
                    }
                }
                Text(
                    text = strings.offsetsDesc,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary
                )
                Spacer(modifier = Modifier.height(4.dp))
                val assetName = state.timetableAssetName
                val timetableStatus = if (state.timetableEntriesCount > 0 && assetName != null) {
                    String.format(strings.timetableLoadedFormat, state.timetableEntriesCount, assetName)
                } else {
                    strings.timetableEmptyFormat
                }
                Text(
                    text = timetableStatus,
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.accent
                )

                Spacer(modifier = Modifier.height(10.dp))

                OffsetRow(
                    label = strings.prayerName(PrayerType.FAJR),
                    minutes = prefs.prayerOffsets.fajrMinutes,
                    onAdjust = { onAdjustOffset(PrayerType.FAJR, it) }
                )
                OffsetRow(
                    label = strings.prayerName(PrayerType.SUNRISE),
                    minutes = prefs.prayerOffsets.sunriseMinutes,
                    onAdjust = { onAdjustOffset(PrayerType.SUNRISE, it) }
                )
                OffsetRow(
                    label = strings.prayerName(PrayerType.ZUHR),
                    minutes = prefs.prayerOffsets.zuhrMinutes,
                    onAdjust = { onAdjustOffset(PrayerType.ZUHR, it) }
                )
                OffsetRow(
                    label = strings.prayerName(PrayerType.ASR),
                    minutes = prefs.prayerOffsets.asrMinutes,
                    onAdjust = { onAdjustOffset(PrayerType.ASR, it) }
                )
                OffsetRow(
                    label = "${strings.prayerName(PrayerType.IFTAR)} / ${strings.prayerName(PrayerType.MAGHRIB)}",
                    minutes = prefs.prayerOffsets.maghribMinutes,
                    onAdjust = { onAdjustOffset(PrayerType.MAGHRIB, it) }
                )
                OffsetRow(
                    label = strings.prayerName(PrayerType.ISHA),
                    minutes = prefs.prayerOffsets.ishaMinutes,
                    onAdjust = { onAdjustOffset(PrayerType.ISHA, it) }
                )
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    val palette = LocalMeeqatPalette.current
    Text(
        text = text,
        style = MaterialTheme.typography.titleLarge,
        color = palette.textPrimary
    )
}

@Composable
private fun SettingSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val palette = LocalMeeqatPalette.current
    // The whole row is the switch's tap target, not just the small thumb.
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = onCheckedChange
            )
            .heightIn(min = 56.dp)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = palette.textPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedThumbColor = palette.textOnAccent,
                checkedTrackColor = palette.accent
            )
        )
    }
}

@Composable
private fun OffsetRow(
    label: String,
    minutes: Int,
    onAdjust: (Int) -> Unit
) {
    val palette = LocalMeeqatPalette.current
    val formatted = when {
        minutes > 0 -> "+$minutes min"
        minutes < 0 -> "$minutes min"
        else -> "0 min"
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = palette.textPrimary,
            modifier = Modifier.weight(1f)
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = { onAdjust(-1) }) {
                Icon(
                    imageVector = Icons.Rounded.Remove,
                    contentDescription = "$label −1 min",
                    tint = palette.textSecondary
                )
            }
            Text(
                text = formatted,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = if (minutes == 0) palette.textMuted else palette.accent
            )
            IconButton(onClick = { onAdjust(+1) }) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "$label +1 min",
                    tint = palette.accent
                )
            }
        }
    }
}

@Composable
private fun ReliabilityRow(
    title: String,
    ok: Boolean,
    okText: String,
    actionLabel: String,
    onAction: () -> Unit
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
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            Icon(
                imageVector = if (ok) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                contentDescription = null,
                tint = if (ok) palette.successGlow else palette.warningAccent,
                modifier = Modifier.size(20.dp)
            )
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = palette.textPrimary
                )
                Text(
                    text = if (ok) okText else strings.actionRecommended,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (ok) palette.successGlow else palette.warningAccent
                )
            }
        }
        if (!ok) {
            TextButton(onClick = onAction) {
                Text(
                    text = actionLabel,
                    color = palette.accent,
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}
