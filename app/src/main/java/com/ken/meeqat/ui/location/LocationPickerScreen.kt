package com.ken.meeqat.ui.location

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ken.meeqat.core.haptics.AppHaptics
import com.ken.meeqat.data.location.PlaceResult
import com.ken.meeqat.data.location.PlaceSearch
import com.ken.meeqat.domain.model.AppLanguageOption
import com.ken.meeqat.domain.model.KashmirDistrict
import com.ken.meeqat.domain.model.LocationMode
import com.ken.meeqat.domain.model.SavedPlace
import com.ken.meeqat.domain.model.UserPreferences
import com.ken.meeqat.ui.components.GlassSurface
import com.ken.meeqat.ui.i18n.LocalMeeqatStrings
import com.ken.meeqat.ui.components.AnimatedLiquidBackground
import com.ken.meeqat.ui.menu.FrostCloseButton
import com.ken.meeqat.ui.menu.MenuCard
import com.ken.meeqat.ui.menu.MenuDivider
import com.ken.meeqat.ui.menu.MenuRow
import com.ken.meeqat.ui.menu.MenuSectionTitle
import com.ken.meeqat.ui.menu.MenuSelectableChip
import com.ken.meeqat.ui.theme.LocalMeeqatPalette
import kotlinx.coroutines.delay
import kotlin.math.abs

/**
 * Full-screen location chooser, opened from the location pill on Home or from the menu:
 * GPS, the Kashmir districts, and a search box for any other city, town or village.
 * Every choice calls back and the host closes the picker.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LocationPickerScreen(
    preferences: UserPreferences,
    placeSearch: PlaceSearch,
    focusSearchOnOpen: Boolean,
    onClose: () -> Unit,
    onSelectGps: () -> Unit,
    onSelectDistrict: (KashmirDistrict) -> Unit,
    onSelectPlace: (SavedPlace) -> Unit
) {
    BackHandler(onBack = onClose)

    val palette = LocalMeeqatPalette.current
    val strings = LocalMeeqatStrings.current
    val context = LocalContext.current
    val view = LocalView.current
    val keyboard = LocalSoftwareKeyboardController.current
    val isUrdu = preferences.language == AppLanguageOption.URDU

    fun pulse() {
        AppHaptics.pulseTab(context, view, preferences.hapticsEnabled, preferences.vibrationStrength)
    }

    var query by rememberSaveable { mutableStateOf("") }
    val trimmed = query.trim()

    val offlineResults = remember(trimmed) { placeSearch.searchOffline(trimmed) }
    var onlineResults by remember { mutableStateOf<List<PlaceResult>>(emptyList()) }
    var searchingOnline by remember { mutableStateOf(false) }

    // Debounced online search: starts 450 ms after the last keystroke, cancelled by the next one.
    LaunchedEffect(trimmed) {
        onlineResults = emptyList()
        if (trimmed.length < 2 || !placeSearch.isOnlineSearchAvailable) {
            searchingOnline = false
            return@LaunchedEffect
        }
        searchingOnline = true
        delay(450L)
        onlineResults = placeSearch.searchOnline(trimmed)
        searchingOnline = false
    }

    val results = remember(offlineResults, onlineResults) {
        offlineResults + onlineResults.filterNot { online ->
            offlineResults.any { local ->
                local.name.equals(online.name, ignoreCase = true) &&
                    abs(local.latitude - online.latitude) < 0.08 &&
                    abs(local.longitude - online.longitude) < 0.08
            }
        }
    }

    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(focusSearchOnOpen) {
        if (focusSearchOnOpen) {
            delay(260L) // let the open animation settle first
            runCatching { focusRequester.requestFocus() }
        }
    }

    val statusTop = WindowInsets.statusBars.union(WindowInsets.displayCutout)
        .asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val searched = preferences.searchedPlace?.takeIf { preferences.locationMode == LocationMode.SEARCHED }

    fun isSelected(result: PlaceResult): Boolean = when {
        result.district != null ->
            preferences.locationMode == LocationMode.DISTRICT && preferences.selectedDistrict == result.district
        searched != null ->
            abs(searched.latitude - result.latitude) < 0.0005 && abs(searched.longitude - result.longitude) < 0.0005
        else -> false
    }

    fun choose(result: PlaceResult) {
        pulse()
        keyboard?.hide()
        val district = result.district
        if (district != null) onSelectDistrict(district) else onSelectPlace(result.toSavedPlace())
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        // The app's colour backdrop, so the frosted cards here look like every other screen's.
        AnimatedLiquidBackground()
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .imePadding(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = statusTop + 12.dp,
                bottom = navBottom + 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.locationPickerTitle,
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
            }

            item(key = "search_field") {
                GlassSurface(
                    cornerRadius = 26.dp,
                    borderColor = if (query.isNotEmpty()) palette.accent.copy(alpha = 0.7f) else null,
                    contentPadding = PaddingValues(start = 14.dp, end = 6.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            tint = palette.accent,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (query.isEmpty()) {
                                Text(
                                    text = strings.locationSearchHint,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = palette.textMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = query,
                                onValueChange = { query = it.take(80) },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyLarge.copy(color = palette.textPrimary),
                                cursorBrush = SolidColor(palette.accent),
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Words,
                                    imeAction = ImeAction.Search
                                ),
                                keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(focusRequester)
                            )
                        }
                        if (query.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .clickable(role = Role.Button) { query = "" },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = strings.clearSearchDesc,
                                    tint = palette.textSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                    }
                }
            }

            if (trimmed.isEmpty()) {
                item(key = "quick_choices") {
                    MenuCard {
                        if (searched != null) {
                            MenuRow(
                                icon = Icons.Rounded.LocationOn,
                                tint = palette.accentTertiary,
                                title = if (isUrdu) searched.nameUrdu ?: searched.name else searched.name,
                                subtitle = strings.selectedLabel,
                                onClick = onClose
                            ) {
                                SelectedMark()
                            }
                            MenuDivider()
                        }
                        MenuRow(
                            icon = Icons.Rounded.GpsFixed,
                            tint = palette.accent,
                            title = strings.useCurrentLocationLabel,
                            subtitle = strings.autoGpsDesc,
                            onClick = {
                                pulse()
                                keyboard?.hide()
                                onSelectGps()
                            }
                        ) {
                            if (preferences.locationMode == LocationMode.AUTO_GPS) SelectedMark()
                        }
                    }
                }

                item(key = "districts_title") {
                    MenuSectionTitle(strings.districtsSectionLabel)
                }
                item(key = "districts") {
                    MenuCard(padding = PaddingValues(14.dp)) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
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
                    }
                }
            } else {
                item(key = "results_title") {
                    MenuSectionTitle(strings.searchResultsLabel)
                }
                item(key = "results") {
                    MenuCard {
                        results.forEachIndexed { index, result ->
                            if (index > 0) MenuDivider()
                            // Built-in Kashmir places carry an Urdu name; online hits don't.
                            val isBuiltIn = result.nameUrdu != null
                            MenuRow(
                                icon = if (isBuiltIn) Icons.Rounded.LocationOn else Icons.Rounded.Public,
                                tint = if (result.district != null) palette.accent else palette.accentSecondary,
                                title = if (isUrdu) result.nameUrdu ?: result.name else result.name,
                                subtitle = if (isUrdu) result.detailUrdu ?: result.detail else result.detail,
                                onClick = { choose(result) }
                            ) {
                                if (isSelected(result)) SelectedMark()
                            }
                        }
                        if (searchingOnline) {
                            if (results.isNotEmpty()) MenuDivider()
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 56.dp)
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Box(modifier = Modifier.size(34.dp), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.dp,
                                        color = palette.accent
                                    )
                                }
                                Text(
                                    text = strings.searchingOnlineLabel,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.textSecondary
                                )
                            }
                        } else if (results.isEmpty()) {
                            Text(
                                text = strings.noPlacesFound,
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp)
                            )
                        }
                    }
                }
            }

            item(key = "note") {
                Text(
                    text = if (placeSearch.isOnlineSearchAvailable) {
                        strings.onlineSearchNote
                    } else {
                        strings.onlineSearchUnavailable
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textMuted,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun SelectedMark() {
    val palette = LocalMeeqatPalette.current
    val strings = LocalMeeqatStrings.current
    Icon(
        imageVector = Icons.Rounded.CheckCircle,
        contentDescription = strings.selectedLabel,
        tint = palette.accent,
        modifier = Modifier
            .size(22.dp)
            .clip(RoundedCornerShape(50))
    )
}
