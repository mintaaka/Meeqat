package com.ken.meeqat.ui.tasbih

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ken.meeqat.core.haptics.AppHaptics
import com.ken.meeqat.data.dhikr.DailyDuasCatalog
import com.ken.meeqat.data.dhikr.DuaCategory
import com.ken.meeqat.data.dhikr.DuaItem
import com.ken.meeqat.domain.model.AppLanguageOption
import com.ken.meeqat.domain.model.VibrationStrength
import com.ken.meeqat.ui.components.GlassScreenHeader
import com.ken.meeqat.ui.components.GlassSurface
import com.ken.meeqat.ui.i18n.LocalMeeqatStrings
import com.ken.meeqat.ui.theme.LocalMeeqatPalette
import com.ken.meeqat.ui.theme.MeeqatFonts

/** Full-screen Duas library, opened from the menu. */
@Composable
fun DuasScreen(
    language: AppLanguageOption,
    hapticsEnabled: Boolean,
    vibrationStrength: VibrationStrength,
    onShowMessage: (String) -> Unit,
    onBack: () -> Unit
) {
    val strings = LocalMeeqatStrings.current
    val statusTop = WindowInsets.statusBars.union(WindowInsets.displayCutout)
        .asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .padding(start = 16.dp, end = 16.dp, top = statusTop + 8.dp, bottom = navBottom + 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            GlassScreenHeader(
                title = strings.duasTitle,
                subtitle = strings.duasSubtitle,
                onBack = onBack
            )
            DuasCatalogSection(
                language = language,
                hapticsEnabled = hapticsEnabled,
                vibrationStrength = vibrationStrength,
                onShowMessage = onShowMessage,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
fun DuasCatalogSection(
    language: AppLanguageOption,
    hapticsEnabled: Boolean,
    vibrationStrength: VibrationStrength,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalMeeqatPalette.current
    val strings = LocalMeeqatStrings.current
    val context = LocalContext.current
    val view = LocalView.current

    var selectedCategory by remember { mutableStateOf<DuaCategory?>(null) }
    var searchQuery by remember { mutableStateOf("") }

    val filteredDuas = remember(selectedCategory, searchQuery) {
        val q = searchQuery.trim().lowercase()
        DailyDuasCatalog.items.filter { item ->
            val catMatch = selectedCategory == null || item.category == selectedCategory
            val textMatch = q.isEmpty() ||
                item.englishTitle.lowercase().contains(q) ||
                item.urduTitle.contains(q) ||
                item.transliteration.lowercase().contains(q) ||
                item.englishTranslation.lowercase().contains(q) ||
                item.arabicText.contains(q) ||
                item.sourceReference.lowercase().contains(q)
            catMatch && textMatch
        }
    }

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            singleLine = true,
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = palette.accent
                )
            },
            placeholder = {
                Text(
                    text = strings.duasSearchHint,
                    color = palette.textMuted
                )
            },
            shape = RoundedCornerShape(20.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = palette.textPrimary,
                unfocusedTextColor = palette.textPrimary,
                focusedBorderColor = palette.accent,
                unfocusedBorderColor = palette.glassBorderStart,
                focusedContainerColor = palette.glassFillTop,
                unfocusedContainerColor = palette.glassFillTop
            ),
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CategoryFilterPill(
                label = if (language == AppLanguageOption.URDU) "تمام" else "All",
                selected = selectedCategory == null,
                onClick = {
                    AppHaptics.pulseTab(context, view, hapticsEnabled, vibrationStrength)
                    selectedCategory = null
                }
            )
            DuaCategory.entries.forEach { cat ->
                CategoryFilterPill(
                    label = if (language == AppLanguageOption.URDU) cat.urduTitle else cat.englishTitle,
                    selected = selectedCategory == cat,
                    onClick = {
                        AppHaptics.pulseTab(context, view, hapticsEnabled, vibrationStrength)
                        selectedCategory = cat
                    }
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            contentPadding = PaddingValues(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(
                items = filteredDuas,
                key = { it.id }
            ) { dua ->
                DuaGlassCard(
                    dua = dua,
                    language = language,
                    onCopy = {
                        AppHaptics.pulseTab(context, view, hapticsEnabled, vibrationStrength)
                        copyDua(context, dua)
                        onShowMessage(strings.duasCopiedMessage)
                    },
                    onShare = {
                        AppHaptics.pulseTab(context, view, hapticsEnabled, vibrationStrength)
                        shareDua(context, dua)
                    }
                )
            }
        }
    }
}

@Composable
private fun CategoryFilterPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalMeeqatPalette.current
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) palette.accent else palette.glassFillTop)
            .border(
                width = 1.dp,
                color = if (selected) palette.accent else palette.glassBorderStart,
                shape = RoundedCornerShape(50)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) palette.textOnAccent else palette.textPrimary,
            maxLines = 1
        )
    }
}

@Composable
private fun DuaGlassCard(
    dua: DuaItem,
    language: AppLanguageOption,
    onCopy: () -> Unit,
    onShare: () -> Unit
) {
    val palette = LocalMeeqatPalette.current
    val strings = LocalMeeqatStrings.current

    GlassSurface(
        cornerRadius = 24.dp,
        contentPadding = PaddingValues(16.dp)
    ) {
        Text(
            text = if (language == AppLanguageOption.URDU) dua.urduTitle else dua.englishTitle,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = palette.accent
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = dua.arabicText,
            style = MaterialTheme.typography.headlineMedium.copy(
                fontSize = 23.sp,
                lineHeight = 38.sp,
                fontWeight = FontWeight.Bold
            ),
            color = palette.textPrimary,
            textAlign = TextAlign.End,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = dua.transliteration,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
            color = palette.textSecondary
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = dua.englishTranslation,
            style = MaterialTheme.typography.bodyMedium,
            color = palette.textPrimary
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Large Nastaliq Urdu translation per requirement 15 & 16
        Text(
            text = dua.urduTranslation,
            style = MaterialTheme.typography.bodyLarge.copy(
                fontFamily = MeeqatFonts.NotoNastaliqUrdu,
                fontSize = 18.sp,
                lineHeight = 34.sp,
                fontWeight = FontWeight.SemiBold
            ),
            color = palette.textPrimary,
            textAlign = TextAlign.End,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = "${strings.duasSourcePrefix}: ${dua.sourceReference}",
            style = MaterialTheme.typography.labelMedium,
            color = palette.accentSecondary
        )

        if (dua.needsScholarCheck) {
            Spacer(modifier = Modifier.height(6.dp))
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.warningAccent.copy(alpha = 0.16f))
                    .border(0.8.dp, palette.warningAccent.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.VerifiedUser,
                    contentDescription = null,
                    tint = palette.warningAccent,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = strings.duasScholarVerifyBadge,
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.warningAccent
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(palette.glassFillTop)
                    .border(1.dp, palette.glassBorderStart, RoundedCornerShape(50))
                    .clickable(onClick = onCopy)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = strings.duasCopyLabel,
                    tint = palette.accent,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = strings.duasCopyLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.textPrimary
                )
            }

            Spacer(modifier = Modifier.size(8.dp))

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(palette.accent.copy(alpha = 0.22f))
                    .border(1.dp, palette.accent.copy(alpha = 0.65f), RoundedCornerShape(50))
                    .clickable(onClick = onShare)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Share,
                    contentDescription = strings.duasShareLabel,
                    tint = palette.accent,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = strings.duasShareLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = palette.accent
                )
            }
        }
    }
}

private fun formatDuaPlainText(dua: DuaItem): String = buildString {
    appendLine(dua.englishTitle)
    appendLine()
    appendLine(dua.arabicText)
    appendLine()
    appendLine(dua.transliteration)
    appendLine()
    appendLine(dua.englishTranslation)
    appendLine()
    appendLine(dua.urduTranslation)
    appendLine()
    append("Source: ${dua.sourceReference}")
}

private fun copyDua(context: Context, dua: DuaItem) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    val clip = ClipData.newPlainText(dua.englishTitle, formatDuaPlainText(dua))
    cm.setPrimaryClip(clip)
}

private fun shareDua(context: Context, dua: DuaItem) {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, dua.englishTitle)
        putExtra(Intent.EXTRA_TEXT, formatDuaPlainText(dua))
    }
    runCatching {
        context.startActivity(Intent.createChooser(sendIntent, dua.englishTitle))
    }
}
