package com.ken.meeqat.ui.menu

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Savings
import androidx.compose.material.icons.rounded.VolunteerActivism
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ken.meeqat.core.haptics.AppHaptics
import com.ken.meeqat.domain.model.AppFontOption
import com.ken.meeqat.domain.model.AppLanguageOption
import com.ken.meeqat.domain.model.CalculationMethodOption
import com.ken.meeqat.domain.model.KashmirDistrict
import com.ken.meeqat.domain.model.LocationMode
import com.ken.meeqat.domain.model.UserPreferences
import com.ken.meeqat.ui.components.AnimatedLiquidBackground
import com.ken.meeqat.ui.components.FrostChip
import com.ken.meeqat.ui.components.GlassSurface
import com.ken.meeqat.ui.components.TimeFormatters
import com.ken.meeqat.ui.i18n.LocalMeeqatStrings
import com.ken.meeqat.ui.theme.LocalMeeqatPalette
import java.time.Instant
import java.time.ZoneId

/**
 * Full-screen menu, streamlined into brackets:
 *  1. Features — the app's own tools (Islamic calendar, duas, monthly timetable).
 *  2. Settings & more — settings, customize, privacy.
 *  3. Quick settings — 24-hour clock and Hijri refresh; the whole row is the tap target.
 *  4. Location & method and Language & font — collapsed to a one-line summary until opened.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FullScreenGlassMenu(
    preferences: UserPreferences,
    isRefreshingHijri: Boolean,
    zoneId: ZoneId,
    onClose: () -> Unit,
    onNavigateMasjidNearby: () -> Unit,
    onNavigateSadqaFitr: () -> Unit,
    onNavigateZakat: () -> Unit,
    onNavigateIslamicCalendar: () -> Unit,
    onNavigateDuas: () -> Unit,
    onNavigatePrayerCalendar: () -> Unit,
    onNavigateCustomize: () -> Unit,
    onNavigateSettings: () -> Unit,
    onNavigatePrivacy: () -> Unit,
    onSelectAutoGps: () -> Unit,
    onSelectDistrict: (KashmirDistrict) -> Unit,
    onOpenLocationSearch: () -> Unit,
    onSelectMethod: (CalculationMethodOption) -> Unit,
    onSelectFont: (AppFontOption) -> Unit,
    onSelectLanguage: (AppLanguageOption) -> Unit,
    onToggle24Hour: (Boolean) -> Unit,
    onRefreshHijri: () -> Unit
) {
    BackHandler(onBack = onClose)

    val palette = LocalMeeqatPalette.current
    val strings = LocalMeeqatStrings.current
    val context = LocalContext.current
    val view = LocalView.current
    val hapticsEnabled = preferences.hapticsEnabled
    val strength = preferences.vibrationStrength

    var locationExpanded by rememberSaveable { mutableStateOf(false) }
    var languageExpanded by rememberSaveable { mutableStateOf(false) }

    val statusPadding = WindowInsets.statusBars.union(WindowInsets.displayCutout)
        .asPaddingValues()
    val navPadding = WindowInsets.navigationBars.asPaddingValues()

    val lastUpdatedLabel = preferences.cachedOnlineHijri?.fetchedAtMillis
        ?.takeIf { it > 0L }
        ?.let { millis ->
            val formattedTime = TimeFormatters.formatTime(
                dateTime = Instant.ofEpochMilli(millis).atZone(zoneId),
                use24Hour = preferences.use24HourFormat,
                language = preferences.language
            )
            String.format(strings.drawerHijriLastUpdatedPrefix, formattedTime)
        }
        ?: strings.drawerHijriNeverUpdated

    val searchedPlace = preferences.searchedPlace
        ?.takeIf { preferences.locationMode == LocationMode.SEARCHED }
    val searchedPlaceName = searchedPlace?.let {
        if (preferences.language == AppLanguageOption.URDU) it.nameUrdu ?: it.name else it.name
    }
    val locationSummary = buildString {
        append(
            when {
                searchedPlaceName != null -> searchedPlaceName
                preferences.locationMode == LocationMode.AUTO_GPS -> strings.autoGpsOption
                else -> strings.districtName(preferences.selectedDistrict)
            }
        )
        append(" · ")
        append(strings.methodTitle(preferences.calculationMethod))
    }
    val languageSummary = "${preferences.language.nativeLabel} · ${strings.fontLabel(preferences.fontOption)}"

    fun pulse() {
        AppHaptics.pulseTab(context, view, hapticsEnabled, strength)
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        // The app's colour backdrop, so the menu's cards frost over colour like every screen.
        AnimatedLiquidBackground()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .verticalScroll(rememberScrollState())
                .padding(
                    start = 16.dp,
                    end = 16.dp,
                    top = statusPadding.calculateTopPadding() + 12.dp,
                    bottom = navPadding.calculateBottomPadding() + 24.dp
                ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header: title + one obvious close button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.menuTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    color = palette.textPrimary,
                    fontWeight = FontWeight.Bold
                )
                FrostCloseButton(
                    description = strings.closeMenuDesc,
                    onClick = {
                        pulse()
                        onClose()
                    }
                )
            }

            // 1. Features
            MenuSectionTitle(strings.menuSectionFeatures)
            MenuCard {
                MenuNavRow(
                    label = strings.masjidNearbyTitle,
                    subtitle = strings.menuMasjidNearbyDesc,
                    icon = Icons.Rounded.Mosque,
                    tint = palette.accent
                ) {
                    pulse(); onNavigateMasjidNearby()
                }
                MenuDivider()
                MenuNavRow(
                    label = strings.islamicCalendarTitle,
                    subtitle = strings.menuIslamicCalendarDesc,
                    icon = Icons.Rounded.CalendarMonth,
                    tint = palette.accentSecondary
                ) {
                    pulse(); onNavigateIslamicCalendar()
                }
                MenuDivider()
                MenuNavRow(
                    label = strings.duasTitle,
                    subtitle = strings.menuDuasDesc,
                    icon = Icons.AutoMirrored.Rounded.MenuBook,
                    tint = palette.accentTertiary
                ) {
                    pulse(); onNavigateDuas()
                }
                MenuDivider()
                MenuNavRow(
                    label = strings.drawerPrayerCalendar,
                    subtitle = strings.menuPrayerCalendarDesc,
                    icon = Icons.Rounded.DateRange,
                    tint = palette.accent
                ) {
                    pulse(); onNavigatePrayerCalendar()
                }
                MenuDivider()
                MenuNavRow(
                    label = strings.sadqaFitrTitle,
                    subtitle = strings.menuSadqaFitrDesc,
                    icon = Icons.Rounded.VolunteerActivism,
                    tint = palette.accentSecondary
                ) {
                    pulse(); onNavigateSadqaFitr()
                }
                MenuDivider()
                MenuNavRow(
                    label = strings.zakatTitle,
                    subtitle = strings.menuZakatDesc,
                    icon = Icons.Rounded.Savings,
                    tint = palette.accentTertiary
                ) {
                    pulse(); onNavigateZakat()
                }
            }

            // 2. Settings & more
            MenuSectionTitle(strings.menuSectionSettingsMore)
            MenuCard {
                MenuNavRow(
                    label = strings.drawerSettings,
                    subtitle = strings.menuSettingsDesc,
                    icon = Icons.Rounded.Settings,
                    tint = palette.accent
                ) {
                    pulse(); onNavigateSettings()
                }
                MenuDivider()
                MenuNavRow(
                    label = strings.drawerCustomize,
                    subtitle = strings.menuCustomizeDesc,
                    icon = Icons.Rounded.Palette,
                    tint = palette.accentSecondary
                ) {
                    pulse(); onNavigateCustomize()
                }
                MenuDivider()
                MenuNavRow(
                    label = strings.drawerPrivacyPolicy,
                    subtitle = strings.menuPrivacyDesc,
                    icon = Icons.Rounded.Shield,
                    tint = palette.accentTertiary
                ) {
                    pulse(); onNavigatePrivacy()
                }
            }

            // 3. Quick settings
            MenuSectionTitle(strings.menuSectionDateTime)
            MenuCard {
                MenuRow(
                    icon = Icons.Rounded.Schedule,
                    tint = palette.accent,
                    title = strings.drawer24HourToggle,
                    onClick = {
                        pulse()
                        onToggle24Hour(!preferences.use24HourFormat)
                    },
                    role = Role.Switch
                ) {
                    Switch(
                        checked = preferences.use24HourFormat,
                        onCheckedChange = null,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = palette.textOnAccent,
                            checkedTrackColor = palette.accent,
                            uncheckedThumbColor = palette.textSecondary,
                            uncheckedTrackColor = palette.glassFillTop
                        )
                    )
                }
                MenuDivider()
                MenuRow(
                    icon = Icons.Rounded.Refresh,
                    tint = palette.accentSecondary,
                    title = strings.drawerRefreshHijri,
                    subtitle = lastUpdatedLabel,
                    enabled = !isRefreshingHijri,
                    onClick = {
                        pulse()
                        onRefreshHijri()
                    }
                ) {
                    if (isRefreshingHijri) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = palette.accent
                        )
                    }
                }
            }

            // 4. Location & calculation method (collapsed to a summary)
            MenuExpandableCard(
                icon = Icons.Rounded.LocationOn,
                iconTint = palette.accent,
                title = strings.menuSectionLocationMethod,
                summary = locationSummary,
                expanded = locationExpanded,
                onToggle = {
                    pulse()
                    locationExpanded = !locationExpanded
                }
            ) {
                MenuSubSectionLabel(strings.drawerDistrict)
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Search any city, town or village; shows the chosen place once one is picked.
                    MenuSelectableChip(
                        label = searchedPlaceName ?: strings.searchLocationLabel,
                        selected = searchedPlaceName != null,
                        leadingIcon = Icons.Rounded.Search,
                        onClick = {
                            pulse()
                            onOpenLocationSearch()
                        }
                    )
                    MenuSelectableChip(
                        label = strings.autoGpsOption,
                        selected = preferences.locationMode == LocationMode.AUTO_GPS,
                        leadingIcon = Icons.Rounded.GpsFixed,
                        onClick = {
                            pulse()
                            onSelectAutoGps()
                        }
                    )
                    KashmirDistrict.entries.forEach { district ->
                        MenuSelectableChip(
                            label = strings.districtName(district),
                            selected = preferences.locationMode == LocationMode.DISTRICT &&
                                preferences.selectedDistrict == district,
                            onClick = {
                                pulse()
                                onSelectDistrict(district)
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                MenuSubSectionLabel(strings.drawerCalculationMethod)
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CalculationMethodOption.entries.forEach { method ->
                        MenuSelectableChip(
                            label = strings.methodTitle(method),
                            selected = preferences.calculationMethod == method,
                            onClick = {
                                pulse()
                                onSelectMethod(method)
                            }
                        )
                    }
                }
            }

            // 5. Language & font (collapsed to a summary)
            MenuExpandableCard(
                icon = Icons.Rounded.Translate,
                iconTint = palette.accentSecondary,
                title = strings.menuSectionLanguageAppearance,
                summary = languageSummary,
                expanded = languageExpanded,
                onToggle = {
                    pulse()
                    languageExpanded = !languageExpanded
                }
            ) {
                MenuSubSectionLabel(strings.drawerLanguage)
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppLanguageOption.entries.forEach { lang ->
                        MenuSelectableChip(
                            label = lang.nativeLabel,
                            selected = preferences.language == lang,
                            onClick = {
                                pulse()
                                onSelectLanguage(lang)
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                MenuSubSectionLabel(strings.fontsLabel)
                Spacer(modifier = Modifier.height(8.dp))
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppFontOption.entries.forEach { fontOption ->
                        MenuSelectableChip(
                            label = strings.fontLabel(fontOption),
                            selected = preferences.fontOption == fontOption,
                            onClick = {
                                pulse()
                                onSelectFont(fontOption)
                            }
                        )
                    }
                }
            }

            Text(
                text = strings.drawerFooter,
                style = MaterialTheme.typography.bodySmall,
                color = palette.textMuted,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
            )
        }
    }
}

/** A card whose header row (icon, title, one-line summary, chevron) expands to show [content]. */
@Composable
private fun MenuExpandableCard(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    summary: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable () -> Unit
) {
    val palette = LocalMeeqatPalette.current
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "menuChevron"
    )
    MenuCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 60.dp)
                .clickable(role = Role.Button, onClick = onToggle)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            MenuIconBadge(icon, iconTint)
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    color = palette.textPrimary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Rounded.ExpandMore,
                contentDescription = null,
                tint = palette.textMuted,
                modifier = Modifier.graphicsLayer { rotationZ = chevronRotation }
            )
        }
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column(modifier = Modifier.padding(start = 14.dp, end = 14.dp, top = 4.dp, bottom = 14.dp)) {
                content()
            }
        }
    }
}


/** A menu section: the app's frosted glass, full width. */
@Composable
internal fun MenuCard(
    padding: PaddingValues = PaddingValues(vertical = 4.dp),
    content: @Composable () -> Unit
) {
    GlassSurface(
        modifier = Modifier.fillMaxWidth(),
        cornerRadius = 26.dp,
        contentPadding = padding
    ) {
        content()
    }
}

/** A round frosted close button for full-screen panels (the menu, the location picker). */
@Composable
internal fun FrostCloseButton(description: String, onClick: () -> Unit) {
    val palette = LocalMeeqatPalette.current
    GlassSurface(
        modifier = Modifier
            .size(48.dp)
            .semantics { role = Role.Button },
        capsule = true,
        contentPadding = PaddingValues(0.dp),
        onClick = onClick
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Rounded.Close,
                contentDescription = description,
                tint = palette.textPrimary
            )
        }
    }
}

@Composable
internal fun MenuSectionTitle(title: String) {
    val palette = LocalMeeqatPalette.current
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = palette.textSecondary,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(start = 6.dp, top = 6.dp)
    )
}

@Composable
private fun MenuSubSectionLabel(title: String) {
    val palette = LocalMeeqatPalette.current
    Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = palette.textSecondary,
        fontWeight = FontWeight.SemiBold
    )
}

@Composable
internal fun MenuDivider() {
    val palette = LocalMeeqatPalette.current
    HorizontalDivider(
        modifier = Modifier.padding(start = 62.dp, end = 14.dp),
        thickness = 1.dp,
        color = palette.glassBorderStart.copy(alpha = 0.5f)
    )
}

@Composable
internal fun MenuIconBadge(icon: ImageVector, tint: Color) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(tint.copy(alpha = 0.16f)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(18.dp)
        )
    }
}

/** A full-width, 56dp-tall row: the whole row is the tap target. */
@Composable
internal fun MenuRow(
    icon: ImageVector,
    tint: Color,
    title: String,
    subtitle: String? = null,
    enabled: Boolean = true,
    role: Role = Role.Button,
    onClick: () -> Unit,
    trailing: @Composable () -> Unit = {}
) {
    val palette = LocalMeeqatPalette.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clickable(enabled = enabled, role = role, onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        MenuIconBadge(icon, tint)
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = palette.textPrimary,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        trailing()
    }
}

@Composable
private fun MenuNavRow(
    label: String,
    icon: ImageVector,
    tint: Color,
    subtitle: String? = null,
    onClick: () -> Unit
) {
    val palette = LocalMeeqatPalette.current
    MenuRow(icon = icon, tint = tint, title = label, subtitle = subtitle, onClick = onClick) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = palette.textMuted
        )
    }
}

@Composable
internal fun MenuSelectableChip(
    label: String,
    selected: Boolean,
    leadingIcon: ImageVector? = null,
    onClick: () -> Unit
) {
    // The tab bar's chip: a frosted capsule, lit in the accent colour when chosen.
    FrostChip(
        label = label,
        selected = selected,
        onClick = onClick,
        leadingIcon = leadingIcon ?: if (selected) Icons.Rounded.Check else null,
        role = Role.RadioButton
    )
}
