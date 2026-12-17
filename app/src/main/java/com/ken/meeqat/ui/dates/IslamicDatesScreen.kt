package com.ken.meeqat.ui.dates

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ken.meeqat.data.calendar.IslamicEventCountdown
import com.ken.meeqat.domain.model.AppLanguageOption
import com.ken.meeqat.ui.components.GlassScreenHeader
import com.ken.meeqat.ui.components.Frost
import com.ken.meeqat.ui.components.GlassSurface
import com.ken.meeqat.ui.components.TimeFormatters
import com.ken.meeqat.ui.i18n.LocalMeeqatStrings
import com.ken.meeqat.ui.theme.LocalMeeqatPalette

@Composable
fun IslamicDatesRoute(
    viewModel: IslamicDatesViewModel,
    onBack: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    IslamicDatesScreen(
        state = state,
        onSelectAdjustment = viewModel::setHijriAdjustment,
        onBack = onBack
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun IslamicDatesScreen(
    state: IslamicDatesUiState,
    onSelectAdjustment: (Int) -> Unit,
    onBack: () -> Unit
) {
    val palette = LocalMeeqatPalette.current
    val strings = LocalMeeqatStrings.current
    val statusTop = WindowInsets.statusBars.union(WindowInsets.displayCutout)
        .asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    var selectedEvent by remember { mutableStateOf<IslamicEventCountdown?>(null) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = statusTop + 8.dp,
            bottom = navBottom + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "header") {
            GlassScreenHeader(
                title = strings.islamicCalendarTitle,
                subtitle = state.todayHijri?.format(state.language) ?: strings.tapCardForHistoryHint,
                onBack = onBack
            )
        }

        item(key = "adjustment_card") {
            GlassSurface(
                cornerRadius = 24.dp,
                contentPadding = PaddingValues(16.dp)
            ) {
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
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(-1, 0, 1).forEach { offset ->
                        val selected = state.adjustmentDays == offset
                        val label = when (offset) {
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
                            onClick = { onSelectAdjustment(offset) }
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

        item(key = "tap_hint") {
            Text(
                text = strings.tapCardForHistoryHint,
                style = MaterialTheme.typography.labelMedium,
                color = palette.textMuted,
                modifier = Modifier.padding(horizontal = 4.dp)
            )
        }

        itemsIndexed(
            items = state.events,
            key = { _, event -> event.id }
        ) { index, event ->
            IslamicEventGlassCard(
                event = event,
                language = state.language,
                isNearest = index == 0,
                onClick = { selectedEvent = event }
            )
        }
    }

    selectedEvent?.let { event ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { selectedEvent = null },
            sheetState = sheetState,
            containerColor = Frost.panel(palette)
        ) {
            val isUrdu = state.language == AppLanguageOption.URDU
            val title = if (isUrdu) event.urduTitle else event.englishTitle
            val subtitle = if (isUrdu) event.urduSubtitle else event.englishSubtitle
            val history = if (isUrdu) event.urduHistory else event.englishHistory
            val importance = if (isUrdu) event.urduImportance else event.englishImportance
            val daysLabel = when (event.daysLeft) {
                0L -> strings.todayLabel
                1L -> strings.oneDayLeft
                else -> String.format(strings.daysLeftFormat, event.daysLeft)
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GlassSurface(
                    cornerRadius = 28.dp,
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = title,
                                style = MaterialTheme.typography.headlineMedium,
                                color = palette.textPrimary
                            )
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.textSecondary
                            )
                        }
                        GlassSurface(
                            capsule = true,
                            borderColor = palette.accent.copy(alpha = 0.6f),
                            fillTint = palette.accent.copy(alpha = if (palette.isDark) 0.20f else 0.12f),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = daysLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = palette.accent
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = event.hijriInfo.format(state.language),
                            style = MaterialTheme.typography.labelLarge,
                            color = palette.accent
                        )
                        Text(
                            text = TimeFormatters.formatGregorianCompact(event.gregorianDate, state.language),
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary
                        )
                    }
                }

                GlassSurface(
                    cornerRadius = 22.dp,
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Text(
                        text = strings.eventHistoryHeading,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = palette.accent
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = history,
                        style = MaterialTheme.typography.bodyLarge,
                        color = palette.textPrimary
                    )
                }

                GlassSurface(
                    cornerRadius = 22.dp,
                    contentPadding = PaddingValues(16.dp)
                ) {
                    Text(
                        text = strings.eventImportanceHeading,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = palette.ramadanAccent
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = importance,
                        style = MaterialTheme.typography.bodyLarge,
                        color = palette.textPrimary
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))
            }
        }
    }
}

@Composable
private fun IslamicEventGlassCard(
    event: IslamicEventCountdown,
    language: AppLanguageOption,
    isNearest: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalMeeqatPalette.current
    val strings = LocalMeeqatStrings.current

    val title = if (language == AppLanguageOption.URDU) event.urduTitle else event.englishTitle
    val subtitle = if (language == AppLanguageOption.URDU) event.urduSubtitle else event.englishSubtitle
    val daysLabel = when (event.daysLeft) {
        0L -> strings.todayLabel
        1L -> strings.oneDayLeft
        else -> String.format(strings.daysLeftFormat, event.daysLeft)
    }

    GlassSurface(
        cornerRadius = 28.dp,
        borderColor = if (isNearest) palette.accent.copy(alpha = 0.6f) else null,
        contentPadding = PaddingValues(16.dp),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = palette.textPrimary
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.textSecondary
                )
            }

            Spacer(modifier = Modifier.padding(horizontal = 6.dp))

            GlassSurface(
                capsule = true,
                borderColor = if (isNearest) palette.accent.copy(alpha = 0.6f) else null,
                fillTint = if (isNearest) palette.accent.copy(alpha = if (palette.isDark) 0.20f else 0.12f) else null,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)
            ) {
                Text(
                    text = daysLabel,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = if (isNearest) palette.accent else palette.textPrimary
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CalendarMonth,
                    contentDescription = null,
                    tint = palette.accent,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = event.hijriInfo.format(language),
                    style = MaterialTheme.typography.labelLarge,
                    color = palette.accent
                )
            }
            Text(
                text = TimeFormatters.formatGregorianCompact(
                    date = event.gregorianDate,
                    language = language
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = palette.textSecondary
            )
        }
    }
}
