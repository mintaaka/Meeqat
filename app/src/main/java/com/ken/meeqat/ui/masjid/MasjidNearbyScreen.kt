package com.ken.meeqat.ui.masjid

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Directions
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Mosque
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material.icons.rounded.Radar
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ken.meeqat.core.haptics.AppHaptics
import com.ken.meeqat.data.masjid.MasjidSource
import com.ken.meeqat.data.masjid.NearbyMasjid
import com.ken.meeqat.domain.model.MasjidRange
import com.ken.meeqat.domain.model.VibrationStrength
import com.ken.meeqat.ui.components.FrostChip
import com.ken.meeqat.ui.components.FrostPopup
import com.ken.meeqat.ui.components.FrostPopupItem
import com.ken.meeqat.ui.components.FrostPopupTitle
import com.ken.meeqat.ui.components.GlassScreenHeader
import com.ken.meeqat.ui.components.GlassSurface
import com.ken.meeqat.ui.i18n.LocalMeeqatStrings
import com.ken.meeqat.ui.i18n.MeeqatStrings
import com.ken.meeqat.ui.theme.LocalMeeqatPalette
import java.util.Locale
import kotlin.math.roundToInt

private const val GOOGLE_MAPS_PACKAGE = "com.google.android.apps.maps"

@Composable
fun MasjidNearbyRoute(
    viewModel: MasjidNearbyViewModel,
    hapticsEnabled: Boolean,
    vibrationStrength: VibrationStrength,
    onBack: () -> Unit
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val view = LocalView.current

    LaunchedEffect(viewModel) {
        viewModel.onScreenShown()
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        viewModel.refresh()
    }

    fun pulse() = AppHaptics.pulseTab(context, view, hapticsEnabled, vibrationStrength)

    MasjidNearbyScreen(
        state = state,
        onBack = onBack,
        onRefresh = {
            pulse()
            viewModel.refresh()
        },
        onRequestLocation = {
            pulse()
            locationPermissionLauncher.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            )
        },
        onOpenMasjid = { masjid ->
            pulse()
            openInGoogleMaps(context, placeUrl(masjid))
        },
        onDirections = { masjid ->
            pulse()
            openInGoogleMaps(context, directionsUrl(masjid))
        },
        onSearchInMaps = {
            pulse()
            openInGoogleMaps(context, "https://www.google.com/maps/search/?api=1&query=${Uri.encode("masjid")}")
        },
        onSelectRange = { range ->
            pulse()
            viewModel.setRange(range)
        }
    )
}

@Composable
fun MasjidNearbyScreen(
    state: MasjidNearbyUiState,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onRequestLocation: () -> Unit,
    onOpenMasjid: (NearbyMasjid) -> Unit,
    onDirections: (NearbyMasjid) -> Unit,
    onSearchInMaps: () -> Unit,
    onSelectRange: (MasjidRange) -> Unit
) {
    val palette = LocalMeeqatPalette.current
    val strings = LocalMeeqatStrings.current

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .windowInsetsPadding(WindowInsets.statusBars.union(WindowInsets.displayCutout))
                .navigationBarsPadding(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "header") {
                GlassScreenHeader(
                    title = strings.masjidNearbyTitle,
                    subtitle = strings.masjidNearbySubtitle,
                    onBack = onBack,
                    trailingContent = {
                        GlassSurface(
                            capsule = true,
                            contentPadding = PaddingValues(2.dp),
                            onClick = onRefresh
                        ) {
                            IconButton(onClick = onRefresh, modifier = Modifier.size(38.dp)) {
                                if (state.isLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = palette.accent
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = strings.masjidRefreshDesc,
                                        tint = palette.textPrimary
                                    )
                                }
                            }
                        }
                    }
                )
            }

            val origin = state.origin
            item(key = "origin") {
                OriginRow(
                    originLabel = when {
                        origin == null -> null
                        origin.placeName == null -> strings.masjidNearCurrentLocation
                        else -> String.format(strings.masjidNearPlaceFormat, origin.placeName)
                    },
                    fromGps = origin != null && origin.placeName == null,
                    showUseMyLocation = !state.hasLocationPermission,
                    onRequestLocation = onRequestLocation,
                    range = state.range,
                    onSelectRange = onSelectRange
                )
            }

            if (state.isLoading && state.masjids.isEmpty()) {
                item(key = "loading") {
                    GlassSurface(cornerRadius = 20.dp, contentPadding = PaddingValues(16.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.5.dp,
                                color = palette.accent
                            )
                            Text(
                                text = strings.masjidFindingLabel,
                                style = MaterialTheme.typography.bodyLarge,
                                color = palette.textSecondary
                            )
                        }
                    }
                }
            }

            val problem = state.problem
            if (problem != null && !state.isLoading) {
                item(key = "problem") {
                    ProblemCard(
                        problem = problem,
                        detail = state.problemDetail,
                        range = state.range,
                        onRetry = onRefresh,
                        onSearchInMaps = onSearchInMaps,
                        onShowNearest = { onSelectRange(MasjidRange.NEAREST) }
                    )
                }
            }

            itemsIndexed(state.masjids, key = { _, masjid -> masjid.id }) { index, masjid ->
                MasjidRow(
                    masjid = masjid,
                    isNearest = index == 0,
                    tint = palette.tones[index % palette.tones.size],
                    onOpen = { onOpenMasjid(masjid) },
                    onDirections = { onDirections(masjid) }
                )
            }

            if (state.masjids.isNotEmpty()) {
                item(key = "search_in_maps") {
                    GlassSurface(
                        modifier = Modifier.fillMaxWidth(),
                        capsule = true,
                        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 4.dp),
                        onClick = onSearchInMaps
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 52.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Map,
                                contentDescription = null,
                                tint = palette.accentSecondary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = strings.masjidSearchInMaps,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                contentDescription = null,
                                tint = palette.textMuted
                            )
                        }
                    }
                }
            }

            item(key = "footnote") {
                Column(modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)) {
                    val source = state.source
                    if (source != null && state.masjids.isNotEmpty()) {
                        Text(
                            text = String.format(
                                strings.masjidSourceFormat,
                                when (source) {
                                    MasjidSource.OVERPASS -> strings.masjidSourceOverpass
                                    MasjidSource.PHOTON -> strings.masjidSourcePhoton
                                }
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.textSecondary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                    Text(
                        text = strings.masjidFootnote,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textMuted
                    )
                }
            }
        }
    }
}

/**
 * Where the list is measured from, the one button that sets how far to look, and a button to
 * allow location when it isn't allowed.
 */
@Composable
private fun OriginRow(
    originLabel: String?,
    fromGps: Boolean,
    showUseMyLocation: Boolean,
    onRequestLocation: () -> Unit,
    range: MasjidRange,
    onSelectRange: (MasjidRange) -> Unit
) {
    val palette = LocalMeeqatPalette.current
    val strings = LocalMeeqatStrings.current
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (originLabel != null) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (fromGps) Icons.Rounded.MyLocation else Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = palette.accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = originLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = palette.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }
            MasjidRangeButton(range = range, onSelect = onSelectRange)
        }
        if (showUseMyLocation) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                FrostChip(
                    label = strings.masjidUseMyLocation,
                    selected = false,
                    leadingIcon = Icons.Rounded.GpsFixed,
                    contentColor = palette.accent,
                    onClick = onRequestLocation
                )
            }
        }
    }
}

/** One button for the search range: within 100 m, 200 m, 500 m, 1 km or 2 km, or the nearest 7. */
@Composable
private fun MasjidRangeButton(range: MasjidRange, onSelect: (MasjidRange) -> Unit) {
    val palette = LocalMeeqatPalette.current
    val strings = LocalMeeqatStrings.current
    var open by remember { mutableStateOf(false) }
    Box {
        FrostChip(
            label = rangeLabel(range, strings),
            selected = false,
            leadingIcon = if (range.meters == null) Icons.Rounded.NearMe else Icons.Rounded.Radar,
            trailingIcon = Icons.Rounded.ExpandMore,
            contentColor = palette.accent,
            modifier = Modifier
                .widthIn(max = 220.dp)
                .semantics {
                    contentDescription = String.format(strings.masjidRangeButtonFormat, rangeLabel(range, strings))
                },
            onClick = { open = true }
        )
        FrostPopup(
            expanded = open,
            onDismissRequest = { open = false },
            alignEnd = true,
            width = 260.dp
        ) {
            FrostPopupTitle(strings.masjidRangeTitle)
            MasjidRange.entries.forEachIndexed { index, option ->
                FrostPopupItem(
                    label = rangeLabel(option, strings),
                    supporting = if (option.meters == null) strings.masjidRangeNearestDesc else null,
                    selected = option == range,
                    leading = { RangeRings(step = index, nearest = option.meters == null) },
                    onClick = {
                        open = false
                        if (option != range) onSelect(option)
                    }
                )
            }
        }
    }
}

/** Rings that widen with the range, so the choices read at a glance. */
@Composable
private fun RangeRings(step: Int, nearest: Boolean) {
    val palette = LocalMeeqatPalette.current
    if (nearest) {
        Icon(
            imageVector = Icons.Rounded.NearMe,
            contentDescription = null,
            tint = palette.accent,
            modifier = Modifier.size(22.dp)
        )
        return
    }
    Canvas(modifier = Modifier.size(22.dp)) {
        val maxRadius = size.minDimension / 2f - 1.dp.toPx()
        val stroke = Stroke(width = 1.4.dp.toPx())
        val rings = step + 1
        for (k in 1..rings) {
            drawCircle(
                color = palette.accent.copy(alpha = 0.35f + 0.65f * k / rings),
                radius = maxRadius * (0.28f + 0.72f * k / 5f),
                style = stroke
            )
        }
        drawCircle(color = palette.accent, radius = 2.dp.toPx())
    }
}

/** "Within 500 m", "Within 1 km", or "Nearest 7". */
private fun rangeLabel(range: MasjidRange, strings: MeeqatStrings): String {
    val meters = range.meters ?: return String.format(strings.masjidRangeNearestFormat, MasjidRange.NEAREST_COUNT)
    return String.format(strings.masjidRangeWithinFormat, rangeDistance(meters, strings))
}

private fun rangeDistance(meters: Int, strings: MeeqatStrings): String =
    if (meters < 1_000) {
        String.format(Locale.US, strings.masjidRangeMetersFormat, meters)
    } else {
        String.format(Locale.US, strings.masjidRangeKmFormat, meters / 1_000)
    }

/** One masjid: tap the card to open it in Google Maps; the arrow button gives walking directions. */
@Composable
private fun MasjidRow(
    masjid: NearbyMasjid,
    isNearest: Boolean,
    tint: androidx.compose.ui.graphics.Color,
    onOpen: () -> Unit,
    onDirections: () -> Unit
) {
    val palette = LocalMeeqatPalette.current
    val strings = LocalMeeqatStrings.current
    val distance = formatDistance(masjid.distanceMeters, strings)
    // Many masjids on OpenStreetMap carry no name tag; still list them, as "Masjid".
    val name = masjid.name ?: strings.masjidUnnamed

    GlassSurface(
        modifier = Modifier
            .fillMaxWidth()
            .semantics {
                contentDescription = "$name, $distance. ${strings.masjidOpenInMapsDesc}"
            },
        cornerRadius = 24.dp,
        // The nearest one catches the accent on its rim, like the open tab on the tab bar.
        borderColor = if (isNearest) palette.accent.copy(alpha = 0.6f) else null,
        contentPadding = PaddingValues(start = 12.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
        onClick = onOpen
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = if (palette.isDark) 0.22f else 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Mosque,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                if (isNearest) {
                    Text(
                        text = strings.masjidNearestBadge,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = palette.accent
                    )
                }
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = if (masjid.name != null) palette.textPrimary else palette.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = distance,
                        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                        fontWeight = FontWeight.Bold,
                        color = palette.accent,
                        maxLines = 1,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(palette.accent.copy(alpha = if (palette.isDark) 0.22f else 0.12f))
                            .padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                    val address = masjid.address
                    if (!address.isNullOrBlank()) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = address,
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            IconButton(onClick = onDirections, modifier = Modifier.size(48.dp)) {
                Icon(
                    imageVector = Icons.Rounded.Directions,
                    contentDescription = "${strings.masjidDirectionsDesc}: $name",
                    tint = palette.accentSecondary,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
    }
}

@Composable
private fun ProblemCard(
    problem: MasjidProblem,
    detail: String?,
    range: MasjidRange,
    onRetry: () -> Unit,
    onSearchInMaps: () -> Unit,
    onShowNearest: () -> Unit
) {
    val palette = LocalMeeqatPalette.current
    val strings = LocalMeeqatStrings.current
    val noneInRange = problem == MasjidProblem.NONE_FOUND && range.meters != null
    val (icon: ImageVector, title: String, description: String) = when (problem) {
        MasjidProblem.OFFLINE -> Triple(Icons.Rounded.WifiOff, strings.masjidOfflineTitle, strings.masjidOfflineDesc)
        MasjidProblem.FAILED -> Triple(Icons.Rounded.ErrorOutline, strings.masjidFailedTitle, strings.masjidFailedDesc)
        MasjidProblem.NONE_FOUND -> Triple(
            Icons.Rounded.SearchOff,
            strings.masjidNoneFoundTitle,
            range.meters?.let { String.format(strings.masjidNoneInRangeFormat, rangeDistance(it, strings)) }
                ?: strings.masjidNoneFoundDesc
        )
    }

    GlassSurface(
        cornerRadius = 22.dp,
        borderColor = palette.warningAccent.copy(alpha = 0.6f),
        contentPadding = PaddingValues(16.dp)
    ) {
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.warningAccent,
                modifier = Modifier.size(22.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = palette.textPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary
                )
                if (problem == MasjidProblem.FAILED && !detail.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textMuted,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (noneInRange) {
                // Nothing this close: offer the nearest few, however far.
                ActionPill(
                    text = rangeLabel(MasjidRange.NEAREST, strings),
                    icon = Icons.Rounded.NearMe,
                    onClick = onShowNearest
                )
            } else {
                ActionPill(text = strings.masjidRetry, icon = Icons.Rounded.Refresh, onClick = onRetry)
            }
            ActionPill(text = strings.masjidSearchInMaps, icon = Icons.Rounded.Map, onClick = onSearchInMaps)
        }
    }
}

@Composable
private fun ActionPill(text: String, icon: ImageVector, onClick: () -> Unit) {
    FrostChip(
        label = text,
        selected = false,
        leadingIcon = icon,
        contentColor = LocalMeeqatPalette.current.accent,
        onClick = onClick
    )
}

/** "≈ 350 m" under a kilometre, then "≈ 1.2 km", and whole kilometres from 10 km. */
private fun formatDistance(meters: Double, strings: MeeqatStrings): String {
    val roundedMeters = ((meters / 10.0).roundToInt() * 10).coerceAtLeast(10)
    return when {
        roundedMeters < 1_000 -> String.format(Locale.US, strings.masjidDistanceMetersFormat, roundedMeters)
        meters < 10_000 -> String.format(Locale.US, strings.masjidDistanceKmFormat, String.format(Locale.US, "%.1f", meters / 1_000.0))
        else -> String.format(Locale.US, strings.masjidDistanceKmFormat, (meters / 1_000.0).roundToInt().toString())
    }
}

private fun coordinates(masjid: NearbyMasjid): String =
    String.format(Locale.US, "%.6f,%.6f", masjid.latitude, masjid.longitude)

/** The masjid's spot in Google Maps (by coordinates from OpenStreetMap; no API key needed). */
private fun placeUrl(masjid: NearbyMasjid): String =
    "https://www.google.com/maps/search/?api=1&query=${coordinates(masjid)}"

/** Walking directions from where the phone is to the masjid. */
private fun directionsUrl(masjid: NearbyMasjid): String =
    "https://www.google.com/maps/dir/?api=1&destination=${coordinates(masjid)}&travelmode=walking"

/** Opens the link in the Google Maps app, or in the browser when Maps isn't installed. */
private fun openInGoogleMaps(context: Context, url: String) {
    val uri = Uri.parse(url)
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, uri).setPackage(GOOGLE_MAPS_PACKAGE))
    } catch (@Suppress("UNUSED_PARAMETER") e: ActivityNotFoundException) {
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, uri)) }
    }
}
