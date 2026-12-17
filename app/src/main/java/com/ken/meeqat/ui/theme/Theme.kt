package com.ken.meeqat.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.view.WindowCompat
import com.ken.meeqat.domain.model.AppFontOption
import com.ken.meeqat.domain.model.AppLanguageOption
import com.ken.meeqat.domain.model.AppThemeOption
import com.ken.meeqat.ui.i18n.LocalMeeqatStrings
import com.ken.meeqat.ui.i18n.MeeqatStrings

@Composable
fun MeeqatTheme(
    themeOption: AppThemeOption = AppThemeOption.SHIKARA,
    interfaceScale: Float = 1.0f,
    boldTextEnabled: Boolean = false,
    fontOption: AppFontOption = AppFontOption.SYSTEM_DEFAULT,
    language: AppLanguageOption = AppLanguageOption.ENGLISH,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val palette = remember(themeOption, systemDark) {
        MeeqatPalettes.resolve(themeOption, systemDark)
    }
    // Remembered so unrelated preference changes don't hand every text a new Typography.
    val typography = remember(fontOption, language, boldTextEnabled) {
        buildMeeqatTypography(
            fontOption = fontOption,
            language = language,
            boldText = boldTextEnabled
        )
    }
    val strings = MeeqatStrings.forLanguage(language)
    val layoutDirection = if (language == AppLanguageOption.URDU) {
        LayoutDirection.Rtl
    } else {
        LayoutDirection.Ltr
    }

    val baseDensity = LocalDensity.current
    val clampedScale = interfaceScale.coerceIn(0.80f, 1.10f)
    // A new Density object would make everything that reads LocalDensity recompose.
    val scaledDensity = remember(baseDensity.density, baseDensity.fontScale, clampedScale) {
        Density(
            density = baseDensity.density * clampedScale,
            fontScale = baseDensity.fontScale
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = !palette.isDark
            controller.isAppearanceLightNavigationBars = !palette.isDark
        }
    }

    CompositionLocalProvider(
        LocalMeeqatPalette provides palette,
        LocalMeeqatStrings provides strings,
        LocalLayoutDirection provides layoutDirection,
        LocalDensity provides scaledDensity
    ) {
        MaterialTheme(
            colorScheme = palette.materialColorScheme,
            typography = typography,
            content = content
        )
    }
}
