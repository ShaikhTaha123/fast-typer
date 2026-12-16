package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val FastTyperColorScheme = lightColorScheme(
    primary = PrimaryYellow,
    onPrimary = TextDark,
    secondary = CardWhite,
    onSecondary = TextDark,
    background = BlueGradientTop,
    onBackground = TextOnBlue,
    surface = CardWhite,
    onSurface = TextDark,
    error = WrongRed,
    onError = TextOnBlue,
    outline = SecondaryBorder
)

@Composable
fun FastTyperTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = FastTyperColorScheme,
        typography = Typography,
        content = content
    )
}
