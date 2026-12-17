package com.ken.meeqat.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.ken.meeqat.R
import com.ken.meeqat.domain.model.AppFontOption
import com.ken.meeqat.domain.model.AppLanguageOption

@OptIn(ExperimentalTextApi::class)
private fun variableFamily(resId: Int): FontFamily = FontFamily(
    Font(
        resId = resId,
        weight = FontWeight.Normal,
        variationSettings = FontVariation.Settings(FontVariation.weight(400))
    ),
    Font(
        resId = resId,
        weight = FontWeight.Medium,
        variationSettings = FontVariation.Settings(FontVariation.weight(500))
    ),
    Font(
        resId = resId,
        weight = FontWeight.SemiBold,
        variationSettings = FontVariation.Settings(FontVariation.weight(600))
    ),
    Font(
        resId = resId,
        weight = FontWeight.Bold,
        variationSettings = FontVariation.Settings(FontVariation.weight(700))
    ),
    Font(
        resId = resId,
        weight = FontWeight.ExtraBold,
        variationSettings = FontVariation.Settings(FontVariation.weight(800))
    )
)

object MeeqatFonts {
    val GoogleSansFlex: FontFamily by lazy { variableFamily(R.font.google_sans_flex) }
    val Vazirmatn: FontFamily by lazy { variableFamily(R.font.vazirmatn) }
    val NotoNastaliqUrdu: FontFamily by lazy { variableFamily(R.font.noto_nastaliq_urdu) }
    val SystemDefault: FontFamily = FontFamily.SansSerif
}

fun buildMeeqatTypography(
    fontOption: AppFontOption,
    language: AppLanguageOption,
    boldText: Boolean
): Typography {
    val isUrdu = language == AppLanguageOption.URDU
    val useNastaliqDefault = isUrdu && fontOption == AppFontOption.SYSTEM_DEFAULT

    val resolvedFamily = when {
        useNastaliqDefault -> MeeqatFonts.NotoNastaliqUrdu
        fontOption == AppFontOption.GOOGLE_SANS -> MeeqatFonts.GoogleSansFlex
        fontOption == AppFontOption.VAZIRMATN -> MeeqatFonts.Vazirmatn
        else -> MeeqatFonts.SystemDefault
    }

    // Noticeably larger & bolder Urdu typography with generous Nastaliq line height across menus,
    // dates, and descriptions while keeping RTL alignment balanced.
    val lineMultiplier = when {
        useNastaliqDefault -> 1.72f
        isUrdu -> 1.42f
        else -> 1.0f
    }

    fun adjustedWeight(base: FontWeight): FontWeight {
        val boosted = if (isUrdu) {
            when (base) {
                FontWeight.Normal -> FontWeight.SemiBold
                FontWeight.Medium -> FontWeight.Bold
                FontWeight.SemiBold -> FontWeight.Bold
                else -> FontWeight.ExtraBold
            }
        } else {
            base
        }
        return if (!boldText) {
            boosted
        } else {
            when (boosted) {
                FontWeight.Normal -> FontWeight.Bold
                FontWeight.Medium -> FontWeight.Bold
                FontWeight.SemiBold -> FontWeight.ExtraBold
                else -> FontWeight.ExtraBold
            }
        }
    }

    val sizeDelta = if (isUrdu) 3.0f else 0f

    fun sized(base: Float): TextUnit = (base + sizeDelta).sp
    fun scaledLine(base: Float): TextUnit = ((base + sizeDelta) * lineMultiplier).sp

    return Typography(
        displayMedium = TextStyle(
            fontFamily = resolvedFamily,
            fontWeight = adjustedWeight(FontWeight.SemiBold),
            fontSize = sized(38f),
            lineHeight = scaledLine(44f),
            letterSpacing = if (isUrdu) 0.sp else (-0.4).sp,
            fontFeatureSettings = "tnum"
        ),
        headlineLarge = TextStyle(
            fontFamily = resolvedFamily,
            fontWeight = adjustedWeight(FontWeight.SemiBold),
            fontSize = sized(27f),
            lineHeight = scaledLine(34f),
            letterSpacing = if (isUrdu) 0.sp else (-0.2).sp,
            fontFeatureSettings = "tnum"
        ),
        headlineMedium = TextStyle(
            fontFamily = resolvedFamily,
            fontWeight = adjustedWeight(FontWeight.SemiBold),
            fontSize = sized(21f),
            lineHeight = scaledLine(28f),
            fontFeatureSettings = "tnum"
        ),
        titleLarge = TextStyle(
            fontFamily = resolvedFamily,
            fontWeight = adjustedWeight(FontWeight.SemiBold),
            fontSize = sized(18.5f),
            lineHeight = scaledLine(25f)
        ),
        titleMedium = TextStyle(
            fontFamily = resolvedFamily,
            fontWeight = adjustedWeight(FontWeight.Medium),
            fontSize = sized(15.5f),
            lineHeight = scaledLine(22f)
        ),
        bodyLarge = TextStyle(
            fontFamily = resolvedFamily,
            fontWeight = adjustedWeight(FontWeight.Normal),
            fontSize = sized(15.5f),
            lineHeight = scaledLine(23f)
        ),
        bodyMedium = TextStyle(
            fontFamily = resolvedFamily,
            fontWeight = adjustedWeight(FontWeight.Normal),
            fontSize = sized(13.5f),
            lineHeight = scaledLine(20f)
        ),
        labelLarge = TextStyle(
            fontFamily = resolvedFamily,
            fontWeight = adjustedWeight(FontWeight.SemiBold),
            fontSize = sized(13f),
            lineHeight = scaledLine(18f),
            letterSpacing = if (isUrdu) 0.sp else 0.15.sp
        ),
        labelMedium = TextStyle(
            fontFamily = resolvedFamily,
            fontWeight = adjustedWeight(FontWeight.Medium),
            fontSize = sized(12f),
            lineHeight = scaledLine(16f),
            letterSpacing = if (isUrdu) 0.sp else 0.2.sp
        ),
        labelSmall = TextStyle(
            fontFamily = resolvedFamily,
            fontWeight = adjustedWeight(FontWeight.Medium),
            fontSize = sized(10.5f),
            lineHeight = scaledLine(14f),
            letterSpacing = if (isUrdu) 0.sp else 0.3.sp
        )
    )
}
