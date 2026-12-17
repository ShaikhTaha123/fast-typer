package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import com.example.game.AppCustomization
import com.example.game.AppPage

@Composable
fun FastTyperTheme(
    customization: AppCustomization = AppCustomization.DEFAULT,
    activePage: AppPage = AppPage.ALL,
    content: @Composable () -> Unit
) {
    val primary = remember(customization.primaryButtonHex) { customization.resolvedPrimaryColor() }
    val secondary = remember(customization.secondaryButtonHex) { customization.resolvedSecondaryColor() }
    val colorScheme = remember(primary, secondary) {
        lightColorScheme(
            primary = primary,
            onPrimary = primary.autoContrastContentColor(),
            secondary = secondary,
            onSecondary = secondary.autoContrastContentColor(),
            background = BlueGradientTop,
            onBackground = TextOnBlue,
            surface = CardWhite,
            onSurface = TextDark,
            error = WrongRed,
            onError = TextOnBlue,
            outline = SecondaryBorder
        )
    }
    val pageFontId = customization.fontIdForPage(activePage)
    val pageFont = remember(pageFontId) { fontFamilyForId(pageFontId) }
    val typography = remember(pageFont) { buildTypographyFor(pageFont) }

    CompositionLocalProvider(
        LocalAppCustomization provides customization,
        LocalPageFontFamily provides pageFont
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            content = content
        )
    }
}
