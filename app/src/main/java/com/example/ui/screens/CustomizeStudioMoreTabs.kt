package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.AppCustomization
import com.example.game.AppFont
import com.example.game.AppPage
import com.example.game.ButtonCornerStyle
import com.example.game.CustomizationCatalog
import com.example.game.CustomizationValidator
import com.example.game.FontCategory
import com.example.ui.components.AnimatedTextButton
import com.example.ui.components.interactiveBounceClickable
import com.example.ui.theme.CardWhite
import com.example.ui.theme.CorrectGreen
import com.example.ui.theme.PendingGrey
import com.example.ui.theme.PrimaryYellow
import com.example.ui.theme.SecondaryBorder
import com.example.ui.theme.TextDark
import com.example.ui.theme.WrongRed
import com.example.ui.theme.autoContrastContentColor
import com.example.ui.theme.resolvedPrimaryColor
import com.example.ui.theme.resolvedTypingAccent
import com.example.ui.theme.toComposeColor
import com.example.ui.theme.toFontFamily
import kotlin.math.roundToInt

@Composable
internal fun FontsTabContent(
    customization: AppCustomization,
    selectedPage: AppPage,
    onSelectPage: (AppPage) -> Unit,
    onUpdate: (AppCustomization, Boolean) -> Unit,
    onButtonTap: () -> Unit
) {
    val accent = customization.resolvedPrimaryColor()
    val accentContent = accent.autoContrastContentColor()
    var selectedCategory by remember { mutableStateOf(FontCategory.ALL) }
    val filteredFonts = remember(selectedCategory) {
        if (selectedCategory == FontCategory.ALL) {
            AppFont.entries
        } else {
            AppFont.entries.filter { it.category == selectedCategory }
        }
    }
    val activeFontId = customization.fontIdForPage(selectedPage)
    val hasPageOverride = selectedPage != AppPage.ALL &&
        customization.pageFontOverrides.containsKey(selectedPage.id)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item(key = "fonts_header") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Set one font for the whole app or customize each page separately from ${AppFont.entries.size} built-in fonts.",
                    style = MaterialTheme.typography.bodySmall,
                    color = PendingGrey
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Page: ${selectedPage.label}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = TextDark
                    )
                    if (hasPageOverride) {
                        AnimatedTextButton(
                            onClick = {
                                onButtonTap()
                                onUpdate(
                                    customization.copy(
                                        pageFontOverrides = customization.pageFontOverrides - selectedPage.id
                                    ),
                                    true
                                )
                            },
                            modifier = Modifier.testTag("font_page_reset_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RestartAlt,
                                contentDescription = "Use All Pages font",
                                tint = WrongRed,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = " Use All Pages",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = WrongRed
                            )
                        }
                    } else {
                        Text(
                            text = if (selectedPage == AppPage.ALL) "Default for app" else "Using All Pages",
                            style = MaterialTheme.typography.labelSmall,
                            color = PendingGrey
                        )
                    }
                }

                // Page selector row
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(AppPage.entries, key = { it.id }) { page ->
                        val isSelected = selectedPage == page
                        val isCustom = page != AppPage.ALL && customization.pageFontOverrides.containsKey(page.id)
                        val shape = RoundedCornerShape(999.dp)
                        Row(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(shape)
                                .background(if (isSelected) TextDark else Color(0xFFF3F4F6))
                                .border(
                                    width = 1.dp,
                                    color = if (isSelected) TextDark else if (isCustom) accent else SecondaryBorder,
                                    shape = shape
                                )
                                .interactiveBounceClickable(hoverScale = 1.03f, pressScale = 0.94f) {
                                    onSelectPage(page)
                                }
                                .padding(horizontal = 12.dp, vertical = 7.dp)
                                .testTag("font_page_${page.id}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(
                                text = page.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) Color.White else TextDark,
                                maxLines = 1
                            )
                            if (isCustom) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(if (isSelected) PrimaryYellow else accent)
                                )
                            }
                        }
                    }
                }

                // Category filter row
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(FontCategory.entries, key = { it.name }) { category ->
                        val isSelected = selectedCategory == category
                        val shape = RoundedCornerShape(10.dp)
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(shape)
                                .background(if (isSelected) accent else Color(0xFFF3F4F6))
                                .interactiveBounceClickable(hoverScale = 1.03f, pressScale = 0.94f) {
                                    onButtonTap()
                                    selectedCategory = category
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .testTag("font_cat_${category.name.lowercase()}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = category.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = if (isSelected) accentContent else PendingGrey,
                                maxLines = 1
                            )
                        }
                    }
                }

                StudioSectionHeader(
                    title = "Choose Font",
                    trailing = "${filteredFonts.size} / ${AppFont.entries.size} fonts"
                )
            }
        }

        items(filteredFonts, key = { it.id }) { font ->
            val isSelected = activeFontId == font.id
            val fontFamily = remember(font) { font.toFontFamily() }
            val shape = RoundedCornerShape(14.dp)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 58.dp)
                    .clip(shape)
                    .background(if (isSelected) accent.copy(alpha = 0.16f) else Color(0xFFF8FAFC))
                    .border(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = if (isSelected) accent else SecondaryBorder,
                        shape = shape
                    )
                    .interactiveBounceClickable(hoverScale = 1.015f, pressScale = 0.97f) {
                        onButtonTap()
                        val updated = if (selectedPage == AppPage.ALL) {
                            customization.copy(globalFontId = font.id)
                        } else {
                            customization.copy(
                                pageFontOverrides = customization.pageFontOverrides + (selectedPage.id to font.id)
                            )
                        }
                        onUpdate(updated, true)
                    }
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .testTag("font_option_${font.id}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = font.displayName,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = TextDark
                        )
                        Text(
                            text = font.category.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontSize = 10.sp,
                            color = PendingGrey
                        )
                    }
                    Text(
                        text = "Fast Typer · 120 WPM",
                        fontFamily = fontFamily,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = if (font == AppFont.PRESS_START_2P) 11.sp else 17.sp,
                        color = TextDark.copy(alpha = 0.88f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (isSelected) {
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(accent),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Selected font ${font.displayName}",
                            tint = accentContent,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun ExtrasTabContent(
    customization: AppCustomization,
    onUpdate: (AppCustomization, Boolean) -> Unit,
    onButtonTap: () -> Unit
) {
    val accent = customization.resolvedPrimaryColor()
    val typingAccent = customization.resolvedTypingAccent()

    Text(
        text = "Polish button corners, card transparency, and typed-letter highlights — or pick a starter vibe.",
        style = MaterialTheme.typography.bodySmall,
        color = PendingGrey
    )

    // 1. Button Shape
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        StudioSectionHeader(title = "Button Shape")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ButtonCornerStyle.entries.forEach { style ->
                val isSelected = customization.buttonCornerId == style.id
                val outerShape = RoundedCornerShape(14.dp)
                val previewRadius = style.radiusDp.coerceAtMost(14).dp
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 58.dp)
                        .clip(outerShape)
                        .background(if (isSelected) accent.copy(alpha = 0.16f) else Color(0xFFF8FAFC))
                        .border(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) accent else SecondaryBorder,
                            shape = outerShape
                        )
                        .interactiveBounceClickable(hoverScale = 1.03f, pressScale = 0.94f) {
                            onButtonTap()
                            onUpdate(customization.copy(buttonCornerId = style.id), true)
                        }
                        .padding(vertical = 8.dp, horizontal = 4.dp)
                        .testTag("corner_style_${style.id}"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(width = 34.dp, height = 16.dp)
                            .clip(RoundedCornerShape(previewRadius))
                            .background(if (isSelected) accent else TextDark.copy(alpha = 0.22f))
                    )
                    Text(
                        text = style.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = TextDark,
                        maxLines = 1
                    )
                }
            }
        }
    }

    HorizontalDivider(color = SecondaryBorder)

    // 2. Card Glass Opacity
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        StudioSectionHeader(
            title = "Card Glass Opacity",
            trailing = "${customization.cardOpacity}%"
        )
        Text(
            text = "Lower opacity lets your wallpaper peek softly through cards.",
            style = MaterialTheme.typography.labelSmall,
            color = PendingGrey
        )
        Slider(
            value = customization.cardOpacity.toFloat(),
            onValueChange = { onUpdate(customization.copy(cardOpacity = it.roundToInt()), false) },
            valueRange = CustomizationValidator.MIN_CARD_OPACITY.toFloat()..CustomizationValidator.MAX_CARD_OPACITY.toFloat(),
            colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent),
            modifier = Modifier
                .fillMaxWidth()
                .pointerHoverIcon(PointerIcon.Hand)
                .testTag("card_opacity_slider")
        )
    }

    HorizontalDivider(color = SecondaryBorder)

    // 3. Typing Highlight Color
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        StudioSectionHeader(title = "Typing Highlight Color")
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFFF8FAFC))
                .border(1.dp, SecondaryBorder, RoundedCornerShape(12.dp))
                .padding(vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(color = typingAccent)) { append("keyb") }
                    withStyle(SpanStyle(color = TextDark, textDecoration = TextDecoration.Underline)) { append("o") }
                    withStyle(SpanStyle(color = PendingGrey)) { append("ard") }
                },
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
        }
        val accentRows = remember { CustomizationCatalog.typingAccents.chunked(4) }
        accentRows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                row.forEach { (name, hex) ->
                    val swatch = remember(hex) { hex.toComposeColor(CorrectGreen) }
                    val isSelected = customization.typingAccentHex.equals(hex, ignoreCase = true)
                    val shape = RoundedCornerShape(12.dp)
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .clip(shape)
                            .background(if (isSelected) swatch.copy(alpha = 0.14f) else CardWhite)
                            .border(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) swatch else SecondaryBorder,
                                shape = shape
                            )
                            .interactiveBounceClickable(hoverScale = 1.03f, pressScale = 0.94f) {
                                onButtonTap()
                                onUpdate(customization.copy(typingAccentHex = hex), true)
                            }
                            .padding(horizontal = 6.dp)
                            .testTag("typing_accent_${name.lowercase()}"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(CircleShape)
                                .background(swatch)
                        )
                        Text(
                            text = name,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = TextDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }

    HorizontalDivider(color = SecondaryBorder)

    // 4. One-Tap Starter Vibes
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        StudioSectionHeader(title = "One-Tap Starter Vibes", trailing = "Keeps photo")
        val vibeRows = remember { CustomizationCatalog.starterVibes.chunked(2) }
        vibeRows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                row.forEach { vibe ->
                    val gradientColors = remember(vibe) {
                        vibe.previewColors.map { it.toComposeColor(PrimaryYellow) }
                    }
                    val primaryDot = remember(vibe) { vibe.primaryHex.toComposeColor(PrimaryYellow) }
                    val secondaryDot = remember(vibe) { vibe.secondaryHex.toComposeColor(CardWhite) }
                    val vibeFont = remember(vibe) { vibe.font.toFontFamily() }
                    val shape = RoundedCornerShape(14.dp)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(68.dp)
                            .clip(shape)
                            .background(Brush.linearGradient(gradientColors))
                            .border(1.dp, Color.Black.copy(alpha = 0.14f), shape)
                            .interactiveBounceClickable(hoverScale = 1.03f, pressScale = 0.95f) {
                                onButtonTap()
                                onUpdate(
                                    customization.copy(
                                        backgroundPresetId = vibe.preset.id,
                                        backgroundDim = vibe.dim,
                                        primaryButtonHex = vibe.primaryHex,
                                        secondaryButtonHex = vibe.secondaryHex,
                                        buttonColorOverrides = emptyMap(),
                                        globalFontId = vibe.font.id,
                                        pageFontOverrides = emptyMap(),
                                        buttonCornerId = vibe.corner.id,
                                        cardOpacity = vibe.cardOpacity,
                                        typingAccentHex = vibe.typingAccentHex
                                    ),
                                    true
                                )
                            }
                            .padding(10.dp)
                            .testTag("starter_vibe_${vibe.id}")
                    ) {
                        Row(
                            modifier = Modifier.align(Alignment.TopEnd),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(primaryDot)
                                    .border(1.dp, Color.White, CircleShape)
                            )
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(secondaryDot)
                                    .border(1.dp, Color.White, CircleShape)
                            )
                        }
                        Column(modifier = Modifier.align(Alignment.BottomStart)) {
                            Text(
                                text = vibe.name,
                                fontFamily = vibeFont,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(1.dp))
                            Text(
                                text = "${vibe.font.displayName} · ${vibe.corner.label}",
                                style = MaterialTheme.typography.labelSmall,
                                fontSize = 10.sp,
                                color = Color.White.copy(alpha = 0.85f),
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}
