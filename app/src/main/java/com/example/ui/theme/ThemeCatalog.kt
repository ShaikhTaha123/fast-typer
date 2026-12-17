package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.AppCustomization
import com.example.game.AppFont
import com.example.game.BackgroundPreset
import com.example.game.ButtonCornerStyle
import com.example.game.ButtonRole
import com.example.game.ButtonTarget
import com.example.game.CustomizationValidator

val LocalAppCustomization = staticCompositionLocalOf { AppCustomization.DEFAULT }
val LocalPageFontFamily = staticCompositionLocalOf { FredokaFontFamily }

private fun uniformFontFamily(resId: Int): FontFamily = FontFamily(
    Font(resId, FontWeight.Normal),
    Font(resId, FontWeight.Medium),
    Font(resId, FontWeight.SemiBold),
    Font(resId, FontWeight.Bold)
)

private val cachedFontFamilies: Map<String, FontFamily> by lazy {
    mapOf(
        AppFont.FREDOKA.id to FredokaFontFamily,
        AppFont.NUNITO.id to uniformFontFamily(R.font.nunito),
        AppFont.QUICKSAND.id to uniformFontFamily(R.font.quicksand),
        AppFont.VARELA_ROUND.id to uniformFontFamily(R.font.varela_round),
        AppFont.COMFORTAA.id to uniformFontFamily(R.font.comfortaa),
        AppFont.POPPINS.id to uniformFontFamily(R.font.poppins),
        AppFont.INTER.id to uniformFontFamily(R.font.inter),
        AppFont.OUTFIT.id to uniformFontFamily(R.font.outfit),
        AppFont.PLUS_JAKARTA_SANS.id to uniformFontFamily(R.font.plus_jakarta_sans),
        AppFont.MONTSERRAT.id to uniformFontFamily(R.font.montserrat),
        AppFont.SPACE_GROTESK.id to uniformFontFamily(R.font.space_grotesk),
        AppFont.RALEWAY.id to uniformFontFamily(R.font.raleway),
        AppFont.SYNE.id to uniformFontFamily(R.font.syne),
        AppFont.BEBAS_NEUE.id to uniformFontFamily(R.font.bebas_neue),
        AppFont.RIGHTEOUS.id to uniformFontFamily(R.font.righteous),
        AppFont.BUNGEE.id to uniformFontFamily(R.font.bungee),
        AppFont.ORBITRON.id to uniformFontFamily(R.font.orbitron),
        AppFont.PLAYFAIR_DISPLAY.id to uniformFontFamily(R.font.playfair_display),
        AppFont.MERRIWEATHER.id to uniformFontFamily(R.font.merriweather),
        AppFont.LORA.id to uniformFontFamily(R.font.lora),
        AppFont.PACIFICO.id to uniformFontFamily(R.font.pacifico),
        AppFont.CAVEAT.id to uniformFontFamily(R.font.caveat),
        AppFont.JETBRAINS_MONO.id to uniformFontFamily(R.font.jetbrains_mono),
        AppFont.SPACE_MONO.id to uniformFontFamily(R.font.space_mono),
        AppFont.PRESS_START_2P.id to uniformFontFamily(R.font.press_start_2p)
    )
}

fun AppFont.toFontFamily(): FontFamily = cachedFontFamilies[id] ?: FredokaFontFamily

fun fontFamilyForId(id: String): FontFamily = cachedFontFamilies[id] ?: FredokaFontFamily

fun buildTypographyFor(fontFamily: FontFamily): Typography {
    if (fontFamily === FredokaFontFamily) return Typography
    return Typography(
        displayLarge = Typography.displayLarge.copy(fontFamily = fontFamily),
        displayMedium = Typography.displayMedium.copy(fontFamily = fontFamily),
        displaySmall = Typography.displaySmall.copy(fontFamily = fontFamily),
        headlineLarge = Typography.headlineLarge.copy(fontFamily = fontFamily),
        headlineMedium = Typography.headlineMedium.copy(fontFamily = fontFamily),
        headlineSmall = Typography.headlineSmall.copy(fontFamily = fontFamily),
        titleLarge = Typography.titleLarge.copy(fontFamily = fontFamily),
        titleMedium = Typography.titleMedium.copy(fontFamily = fontFamily),
        titleSmall = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            lineHeight = 20.sp
        ),
        bodyLarge = Typography.bodyLarge.copy(fontFamily = fontFamily),
        bodyMedium = Typography.bodyMedium.copy(fontFamily = fontFamily),
        bodySmall = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Normal,
            fontSize = 12.sp,
            lineHeight = 16.sp
        ),
        labelLarge = Typography.labelLarge.copy(fontFamily = fontFamily),
        labelMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp,
            lineHeight = 16.sp
        ),
        labelSmall = Typography.labelSmall.copy(fontFamily = fontFamily)
    )
}

fun String.toComposeColor(fallback: Color): Color {
    val norm = CustomizationValidator.normalizeHex(this) ?: return fallback
    val rgb = norm.substring(1).toLongOrNull(16) ?: return fallback
    return Color(0xFF000000L or rgb)
}

fun Color.autoContrastContentColor(): Color =
    if (luminance() > 0.42f) TextDark else Color.White

fun AppCustomization.resolvedPrimaryColor(): Color =
    primaryButtonHex.toComposeColor(PrimaryYellow)

fun AppCustomization.resolvedSecondaryColor(): Color =
    secondaryButtonHex.toComposeColor(CardWhite)

fun AppCustomization.resolvedButtonColor(
    target: ButtonTarget,
    fallbackRole: ButtonRole = target.defaultRole
): Color {
    val fallback = if (fallbackRole == ButtonRole.PRIMARY) PrimaryYellow else CardWhite
    return buttonHexFor(target, fallbackRole).toComposeColor(fallback)
}

fun AppCustomization.resolvedCornerRadiusDp(): Dp =
    ButtonCornerStyle.fromId(buttonCornerId).radiusDp.dp

fun AppCustomization.resolvedTypingAccent(): Color =
    typingAccentHex.toComposeColor(CorrectGreen)

fun BackgroundPreset.toComposeColors(): List<Color> =
    colorsHex.map { it.toComposeColor(BlueGradientTop) }
