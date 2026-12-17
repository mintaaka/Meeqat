package com.ken.meeqat.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.ken.meeqat.domain.model.AppThemeOption

@Immutable
data class MeeqatPalette(
    val option: AppThemeOption,
    val isDark: Boolean,
    val backgroundTop: Color,
    val backgroundMid: Color,
    val backgroundBottom: Color,
    val orbPrimary: Color,
    val orbSecondary: Color,
    val orbTertiary: Color,
    val glassFillTop: Color,
    val glassFillBottom: Color,
    val glassHighlightFillTop: Color,
    val glassHighlightFillBottom: Color,
    val glassBorderStart: Color,
    val glassBorderEnd: Color,
    val glassInnerHighlight: Color,
    val drawerFill: Color,
    /** Main tone: next prayer, selections, primary actions. */
    val accent: Color,
    /** Second tone: Iftar/Sahur, moon, secondary highlights. */
    val accentSecondary: Color,
    /** Third tone: streak, events, decorative highlights. */
    val accentTertiary: Color,
    val ramadanAccent: Color,
    val ramadanBorder: Color,
    val successGlow: Color,
    val warningAccent: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val textOnAccent: Color,
    val widgetBackgroundStart: Color,
    val widgetBackgroundEnd: Color,
    val widgetHighlightFill: Color,
    val widgetBorderColor: Color,
    val materialColorScheme: ColorScheme
) {
    /** The three tones in order — handy for cycling colours across a list of items. */
    val tones: List<Color> = listOf(accent, accentSecondary, accentTertiary)
}

object MeeqatPalettes {

    fun resolve(option: AppThemeOption, systemIsDark: Boolean): MeeqatPalette =
        when (option) {
            AppThemeOption.SHIKARA -> Shikara
            AppThemeOption.DAL_LAKE -> DalLake
            AppThemeOption.CHINAR -> Chinar
            AppThemeOption.GULMARG -> Gulmarg
            AppThemeOption.TULIP_GARDEN -> TulipGarden
            AppThemeOption.SAFFRON -> Saffron
            AppThemeOption.SNOWY -> Snowy
            AppThemeOption.CHERRY -> Cherry
            AppThemeOption.ALMOND -> Almond
            AppThemeOption.JEHLUM -> Jehlum
            AppThemeOption.KAHWA -> Kahwa
            AppThemeOption.PASHMINA -> Pashmina
            AppThemeOption.WALNUT -> Walnut
            AppThemeOption.SHALIMAR_NIGHT -> ShalimarNight
            AppThemeOption.CHILLAI_KALAN -> ChillaiKalan
            AppThemeOption.PLUM -> Plum
            AppThemeOption.DEODAR -> Deodar
            AppThemeOption.KANGRI -> Kangri
            AppThemeOption.FOLLOW_SYSTEM -> if (systemIsDark) ShalimarNight else Shikara
        }

    /** Light frosted multi-tone palette: three-hue background, milky translucent glass. */
    private fun lightMultiTone(
        option: AppThemeOption,
        bgTop: Color,
        bgMid: Color,
        bgBottom: Color,
        orb1: Color,
        orb2: Color,
        orb3: Color,
        accent: Color,
        accent2: Color,
        accent3: Color,
        warm: Color
    ) = MeeqatPalette(
        option = option,
        isDark = false,
        backgroundTop = bgTop,
        backgroundMid = bgMid,
        backgroundBottom = bgBottom,
        orbPrimary = orb1.copy(alpha = 0.34f),
        orbSecondary = orb2.copy(alpha = 0.30f),
        orbTertiary = orb3.copy(alpha = 0.26f),
        // Frost: milky-white, translucent enough for the tinted background to glow through
        glassFillTop = Color(0x94FFFFFF),
        glassFillBottom = Color(0xC4FFFFFF),
        glassHighlightFillTop = accent.copy(alpha = 0.12f),
        glassHighlightFillBottom = Color(0xD9FFFFFF),
        glassBorderStart = Color(0xF2FFFFFF),
        glassBorderEnd = accent2.copy(alpha = 0.28f),
        glassInnerHighlight = Color(0xB8FFFFFF),
        drawerFill = bgMid.copy(alpha = 0.97f),
        accent = accent,
        accentSecondary = accent2,
        accentTertiary = accent3,
        ramadanAccent = warm,
        ramadanBorder = warm.copy(alpha = 0.55f),
        successGlow = Color(0xFF16A34A),
        warningAccent = warm,
        textPrimary = Color(0xFF0F172A),
        textSecondary = Color(0xFF3F4A5E),
        textMuted = Color(0xFF64748B),
        textOnAccent = Color(0xFFFFFFFF),
        widgetBackgroundStart = Color(0xEBFFFFFF),
        widgetBackgroundEnd = bgBottom.copy(alpha = 0.94f),
        widgetHighlightFill = accent.copy(alpha = 0.14f),
        widgetBorderColor = Color(0xF2FFFFFF),
        materialColorScheme = lightColorScheme(
            primary = accent,
            onPrimary = Color(0xFFFFFFFF),
            secondary = accent2,
            onSecondary = Color(0xFFFFFFFF),
            tertiary = accent3,
            onTertiary = Color(0xFFFFFFFF),
            background = bgMid,
            surface = Color(0xFFFAFBFD),
            onBackground = Color(0xFF0F172A),
            onSurface = Color(0xFF0F172A)
        )
    )

    /** Dark frosted multi-tone palette: deep three-hue night sky, smoky translucent glass. */
    private fun darkMultiTone(
        option: AppThemeOption,
        bgTop: Color,
        bgMid: Color,
        bgBottom: Color,
        orb1: Color,
        orb2: Color,
        orb3: Color,
        orbStrength: Float,
        accent: Color,
        accent2: Color,
        accent3: Color,
        warm: Color
    ) = MeeqatPalette(
        option = option,
        isDark = true,
        backgroundTop = bgTop,
        backgroundMid = bgMid,
        backgroundBottom = bgBottom,
        orbPrimary = orb1.copy(alpha = 0.40f * orbStrength),
        orbSecondary = orb2.copy(alpha = 0.32f * orbStrength),
        orbTertiary = orb3.copy(alpha = 0.28f * orbStrength),
        glassFillTop = Color(0x30FFFFFF),
        glassFillBottom = Color(0x1AFFFFFF),
        glassHighlightFillTop = Color(0x42FFFFFF),
        glassHighlightFillBottom = Color(0x26FFFFFF),
        glassBorderStart = Color(0x80FFFFFF),
        glassBorderEnd = accent2.copy(alpha = 0.22f),
        glassInnerHighlight = Color(0x38FFFFFF),
        drawerFill = bgMid.copy(alpha = 0.97f),
        accent = accent,
        accentSecondary = accent2,
        accentTertiary = accent3,
        ramadanAccent = warm,
        ramadanBorder = warm.copy(alpha = 0.6f),
        successGlow = Color(0xFF34D399),
        warningAccent = warm,
        textPrimary = Color(0xFFFFFFFF),
        textSecondary = Color(0xFFE2E8F0),
        textMuted = Color(0xFF9AA6BC),
        textOnAccent = Color(0xFF0F172A),
        widgetBackgroundStart = bgTop.copy(alpha = 0.94f),
        widgetBackgroundEnd = bgBottom.copy(alpha = 0.97f),
        widgetHighlightFill = Color(0x26FFFFFF),
        widgetBorderColor = Color(0x59FFFFFF),
        materialColorScheme = darkColorScheme(
            primary = accent,
            onPrimary = Color(0xFF0F172A),
            secondary = accent2,
            onSecondary = Color(0xFF0F172A),
            tertiary = accent3,
            onTertiary = Color(0xFF0F172A),
            background = bgMid,
            surface = bgTop,
            onBackground = Color(0xFFFFFFFF),
            onSurface = Color(0xFFFFFFFF)
        )
    )

    // ---- Light Kashmir themes ----

    /** Shikara: teal lake water · violet canopy · painted-pink flowers */
    val Shikara = lightMultiTone(
        option = AppThemeOption.SHIKARA,
        bgTop = Color(0xFFE3F6F2),
        bgMid = Color(0xFFEEEAFB),
        bgBottom = Color(0xFFFBE8F2),
        orb1 = Color(0xFF2DD4BF),
        orb2 = Color(0xFFA78BFA),
        orb3 = Color(0xFFF472B6),
        accent = Color(0xFF0F766E),
        accent2 = Color(0xFF7C3AED),
        accent3 = Color(0xFFDB2777),
        warm = Color(0xFFD97706)
    )

    /** Dal Lake: sky blue water · indigo Zabarwan shadows · lotus-leaf green */
    val DalLake = lightMultiTone(
        option = AppThemeOption.DAL_LAKE,
        bgTop = Color(0xFFE0F2FB),
        bgMid = Color(0xFFE6ECFC),
        bgBottom = Color(0xFFE2F7EE),
        orb1 = Color(0xFF38BDF8),
        orb2 = Color(0xFF6366F1),
        orb3 = Color(0xFF34D399),
        accent = Color(0xFF0369A1),
        accent2 = Color(0xFF4338CA),
        accent3 = Color(0xFF047857),
        warm = Color(0xFFD97706)
    )

    /** Chinar: autumn crimson · burnt orange · gold */
    val Chinar = lightMultiTone(
        option = AppThemeOption.CHINAR,
        bgTop = Color(0xFFFFE8E0),
        bgMid = Color(0xFFFFF1DA),
        bgBottom = Color(0xFFF3EFDA),
        orb1 = Color(0xFFEF4444),
        orb2 = Color(0xFFF97316),
        orb3 = Color(0xFFEAB308),
        accent = Color(0xFFB91C1C),
        accent2 = Color(0xFFC2410C),
        accent3 = Color(0xFFA16207),
        warm = Color(0xFFB45309)
    )

    /** Gulmarg: meadow green · wildflower yellow · glacier aqua */
    val Gulmarg = lightMultiTone(
        option = AppThemeOption.GULMARG,
        bgTop = Color(0xFFEAF6E0),
        bgMid = Color(0xFFFBF5DA),
        bgBottom = Color(0xFFE0F3F6),
        orb1 = Color(0xFF84CC16),
        orb2 = Color(0xFFFACC15),
        orb3 = Color(0xFF22D3EE),
        accent = Color(0xFF15803D),
        accent2 = Color(0xFFA16207),
        accent3 = Color(0xFF0E7490),
        warm = Color(0xFFC2410C)
    )

    /** Tulip Garden: magenta · coral · periwinkle rows of tulips */
    val TulipGarden = lightMultiTone(
        option = AppThemeOption.TULIP_GARDEN,
        bgTop = Color(0xFFF5E5FB),
        bgMid = Color(0xFFFCE5EF),
        bgBottom = Color(0xFFE5EAFC),
        orb1 = Color(0xFFD946EF),
        orb2 = Color(0xFFFB7185),
        orb3 = Color(0xFF818CF8),
        accent = Color(0xFFA21CAF),
        accent2 = Color(0xFFBE185D),
        accent3 = Color(0xFF4F46E5),
        warm = Color(0xFFD97706)
    )

    /** Pampore Saffron: crocus violet · saffron orange · leaf green */
    val Saffron = lightMultiTone(
        option = AppThemeOption.SAFFRON,
        bgTop = Color(0xFFF2E8FC),
        bgMid = Color(0xFFFDEDE0),
        bgBottom = Color(0xFFE7F4E1),
        orb1 = Color(0xFFA78BFA),
        orb2 = Color(0xFFFB923C),
        orb3 = Color(0xFF84CC16),
        accent = Color(0xFF6D28D9),
        accent2 = Color(0xFFC2410C),
        accent3 = Color(0xFF4D7C0F),
        warm = Color(0xFFB45309)
    )

    /** Snowy: fresh snow · ice blue · silver birch */
    val Snowy = lightMultiTone(
        option = AppThemeOption.SNOWY,
        bgTop = Color(0xFFF3F8FD),
        bgMid = Color(0xFFEBF1F8),
        bgBottom = Color(0xFFF2F1F8),
        orb1 = Color(0xFF93C5FD),
        orb2 = Color(0xFFCBD5E1),
        orb3 = Color(0xFFA5F3FC),
        accent = Color(0xFF1E5AA8),
        accent2 = Color(0xFF475569),
        accent3 = Color(0xFF0E7490),
        warm = Color(0xFFD97706)
    )

    /** Cherry: ripe cherry red · blossom pink · stem green */
    val Cherry = lightMultiTone(
        option = AppThemeOption.CHERRY,
        bgTop = Color(0xFFFDE7EB),
        bgMid = Color(0xFFFDF0F3),
        bgBottom = Color(0xFFF1F3E6),
        orb1 = Color(0xFFF43F5E),
        orb2 = Color(0xFFFDA4AF),
        orb3 = Color(0xFF84CC16),
        accent = Color(0xFFBE123C),
        accent2 = Color(0xFF9D174D),
        accent3 = Color(0xFF4D7C0F),
        warm = Color(0xFFC2410C)
    )

    /** Almond Blossom: pale blossom pink · almond shell · first leaves */
    val Almond = lightMultiTone(
        option = AppThemeOption.ALMOND,
        bgTop = Color(0xFFFBEFEF),
        bgMid = Color(0xFFFCF5EC),
        bgBottom = Color(0xFFEFF3E6),
        orb1 = Color(0xFFF9A8D4),
        orb2 = Color(0xFFD6B48C),
        orb3 = Color(0xFF86EFAC),
        accent = Color(0xFF9F4B66),
        accent2 = Color(0xFF8A5A2B),
        accent3 = Color(0xFF3F7D4E),
        warm = Color(0xFFB45309)
    )

    /** Jehlum: river blue-green · deep current · poplar green */
    val Jehlum = lightMultiTone(
        option = AppThemeOption.JEHLUM,
        bgTop = Color(0xFFE0F1F4),
        bgMid = Color(0xFFE6EFF7),
        bgBottom = Color(0xFFE5F2E9),
        orb1 = Color(0xFF2BB3C0),
        orb2 = Color(0xFF4D9DE0),
        orb3 = Color(0xFF86C9A4),
        accent = Color(0xFF0E6E85),
        accent2 = Color(0xFF1E5A9E),
        accent3 = Color(0xFF2F7D52),
        warm = Color(0xFFD97706)
    )

    /** Kahwa: saffron amber · cinnamon · cardamom green */
    val Kahwa = lightMultiTone(
        option = AppThemeOption.KAHWA,
        bgTop = Color(0xFFFCF0DA),
        bgMid = Color(0xFFFAF2E3),
        bgBottom = Color(0xFFEDF1DE),
        orb1 = Color(0xFFF59E0B),
        orb2 = Color(0xFFC2703D),
        orb3 = Color(0xFF9BBF6A),
        accent = Color(0xFF9A5B07),
        accent2 = Color(0xFF9A3412),
        accent3 = Color(0xFF4D7C0F),
        warm = Color(0xFFB45309)
    )

    /** Pashmina: dusty rose · fawn · soft mauve */
    val Pashmina = lightMultiTone(
        option = AppThemeOption.PASHMINA,
        bgTop = Color(0xFFF7EBEA),
        bgMid = Color(0xFFF5EFE9),
        bgBottom = Color(0xFFEEEAF3),
        orb1 = Color(0xFFE8A0A0),
        orb2 = Color(0xFFC9A88A),
        orb3 = Color(0xFFB8A6D9),
        accent = Color(0xFFA14A5A),
        accent2 = Color(0xFF7A5C45),
        accent3 = Color(0xFF6B5B9A),
        warm = Color(0xFFB45309)
    )

    /** Walnut: carved walnut · caramel · moss */
    val Walnut = lightMultiTone(
        option = AppThemeOption.WALNUT,
        bgTop = Color(0xFFF3E9DD),
        bgMid = Color(0xFFF7F0E5),
        bgBottom = Color(0xFFEBE7D9),
        orb1 = Color(0xFFA0714F),
        orb2 = Color(0xFFD4A373),
        orb3 = Color(0xFF8FA37A),
        accent = Color(0xFF6B4226),
        accent2 = Color(0xFF94622A),
        accent3 = Color(0xFF55693A),
        warm = Color(0xFFB45309)
    )

    // ---- Dark Kashmir themes ----

    /** Shalimar Night: indigo sky · rose-lit fountains · cyan water */
    val ShalimarNight = darkMultiTone(
        option = AppThemeOption.SHALIMAR_NIGHT,
        bgTop = Color(0xFF141331),
        bgMid = Color(0xFF1C1947),
        bgBottom = Color(0xFF2A1442),
        orb1 = Color(0xFF6366F1),
        orb2 = Color(0xFFEC4899),
        orb3 = Color(0xFF22D3EE),
        orbStrength = 1f,
        accent = Color(0xFFA5B4FC),
        accent2 = Color(0xFFF9A8D4),
        accent3 = Color(0xFF67E8F9),
        warm = Color(0xFFFCD34D)
    )

    /** Chillai Kalan: near-black winter night · icy teal · frost blue · violet (AMOLED-friendly) */
    val ChillaiKalan = darkMultiTone(
        option = AppThemeOption.CHILLAI_KALAN,
        bgTop = Color(0xFF03050A),
        bgMid = Color(0xFF070B15),
        bgBottom = Color(0xFF05070E),
        orb1 = Color(0xFF14B8A6),
        orb2 = Color(0xFF3B82F6),
        orb3 = Color(0xFF8B5CF6),
        orbStrength = 0.6f,
        accent = Color(0xFF5EEAD4),
        accent2 = Color(0xFF93C5FD),
        accent3 = Color(0xFFC4B5FD),
        warm = Color(0xFFFBBF24)
    )

    /** Plum: deep plum night · violet · wine rose */
    val Plum = darkMultiTone(
        option = AppThemeOption.PLUM,
        bgTop = Color(0xFF1D0F23),
        bgMid = Color(0xFF29142F),
        bgBottom = Color(0xFF1A0E21),
        orb1 = Color(0xFFA21CAF),
        orb2 = Color(0xFF7C3AED),
        orb3 = Color(0xFFBE185D),
        orbStrength = 0.85f,
        accent = Color(0xFFE9A8F2),
        accent2 = Color(0xFFC4B5FD),
        accent3 = Color(0xFFF9A8C8),
        warm = Color(0xFFFCD34D)
    )

    /** Deodar: pine forest at night · mossy teal · lantern gold */
    val Deodar = darkMultiTone(
        option = AppThemeOption.DEODAR,
        bgTop = Color(0xFF0A1611),
        bgMid = Color(0xFF0F1F18),
        bgBottom = Color(0xFF0A1410),
        orb1 = Color(0xFF15803D),
        orb2 = Color(0xFF0D9488),
        orb3 = Color(0xFFCA8A04),
        orbStrength = 0.75f,
        accent = Color(0xFF86EFAC),
        accent2 = Color(0xFF5EEAD4),
        accent3 = Color(0xFFFDE68A),
        warm = Color(0xFFFBBF24)
    )

    /** Kangri: glowing embers · red coal · warm gold on a dark night */
    val Kangri = darkMultiTone(
        option = AppThemeOption.KANGRI,
        bgTop = Color(0xFF19100C),
        bgMid = Color(0xFF23140E),
        bgBottom = Color(0xFF150D0A),
        orb1 = Color(0xFFEA580C),
        orb2 = Color(0xFFDC2626),
        orb3 = Color(0xFFF59E0B),
        orbStrength = 0.8f,
        accent = Color(0xFFFDBA74),
        accent2 = Color(0xFFFCA5A5),
        accent3 = Color(0xFFFDE68A),
        warm = Color(0xFFFCD34D)
    )
}

val LocalMeeqatPalette = staticCompositionLocalOf { MeeqatPalettes.Shikara }
