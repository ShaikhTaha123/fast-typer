package com.example.ui.screens

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentPaste
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.AppCustomization
import com.example.game.BackgroundPreset
import com.example.game.ButtonRole
import com.example.game.ButtonTarget
import com.example.game.CustomizationCatalog
import com.example.game.CustomizationValidator
import com.example.game.UrlValidationResult
import com.example.ui.components.AnimatedIconButton
import com.example.ui.components.AnimatedTextButton
import com.example.ui.components.BackdropImageState
import com.example.ui.components.PrimaryGameButton
import com.example.ui.components.SecondaryGameButton
import com.example.ui.components.interactiveBounceClickable
import com.example.ui.theme.CardWhite
import com.example.ui.theme.CorrectGreen
import com.example.ui.theme.PendingGrey
import com.example.ui.theme.PrimaryYellow
import com.example.ui.theme.SecondaryBorder
import com.example.ui.theme.TextDark
import com.example.ui.theme.WrongRed
import com.example.ui.theme.autoContrastContentColor
import com.example.ui.theme.resolvedButtonColor
import com.example.ui.theme.resolvedPrimaryColor
import com.example.ui.theme.toComposeColor
import com.example.ui.theme.toComposeColors
import java.util.Locale
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
internal fun StudioSectionHeader(
    title: String,
    trailing: String? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = TextDark
        )
        if (trailing != null) {
            Text(
                text = trailing,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = PendingGrey
            )
        }
    }
}

@Composable
internal fun WallpaperTabContent(
    customization: AppCustomization,
    backdropState: BackdropImageState,
    onUpdate: (AppCustomization, Boolean) -> Unit,
    onButtonTap: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    val focusManager = LocalFocusManager.current
    val accent = customization.resolvedPrimaryColor()

    var urlDraft by remember { mutableStateOf(customization.backgroundImageUrl) }
    var urlError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(customization.backgroundImageUrl) {
        if (customization.backgroundImageUrl != urlDraft) {
            urlDraft = customization.backgroundImageUrl
            urlError = null
        }
    }

    fun applyUrl() {
        onButtonTap()
        when (val result = CustomizationValidator.validateBackgroundImageUrl(urlDraft)) {
            is UrlValidationResult.Empty -> {
                urlError = null
                focusManager.clearFocus()
                onUpdate(customization.copy(backgroundImageUrl = ""), true)
            }
            is UrlValidationResult.Valid -> {
                urlError = null
                focusManager.clearFocus()
                onUpdate(customization.copy(backgroundImageUrl = result.normalizedUrl), true)
            }
            is UrlValidationResult.Invalid -> {
                urlError = result.reason
            }
        }
    }

    Text(
        text = "Paste any https:// image link to set it as your wallpaper across every screen until you change it.",
        style = MaterialTheme.typography.bodySmall,
        color = PendingGrey
    )

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        StudioSectionHeader(title = "Image URL")
        OutlinedTextField(
            value = urlDraft,
            onValueChange = { next ->
                if (next.length <= CustomizationValidator.MAX_URL_LENGTH + 40) {
                    urlDraft = next
                    if (urlError != null) urlError = null
                }
            },
            singleLine = true,
            isError = urlError != null,
            placeholder = {
                Text(
                    text = "https://example.com/wallpaper.jpg",
                    fontSize = 13.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            trailingIcon = {
                AnimatedIconButton(
                    onClick = {
                        onButtonTap()
                        val pasted = runCatching { clipboard.getText()?.text?.trim().orEmpty() }.getOrDefault("")
                        if (pasted.isNotEmpty()) {
                            urlDraft = pasted
                            urlError = null
                        }
                    },
                    hoverHaloColor = TextDark.copy(alpha = 0.08f),
                    pressHaloColor = TextDark.copy(alpha = 0.14f),
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ContentPaste,
                        contentDescription = "Paste image link",
                        tint = TextDark,
                        modifier = Modifier.size(20.dp)
                    )
                }
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Uri,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(onDone = { applyUrl() }),
            textStyle = MaterialTheme.typography.bodyMedium.copy(color = TextDark),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("bg_url_input")
        )

        if (urlError != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ErrorOutline,
                    contentDescription = null,
                    tint = WrongRed,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = urlError.orEmpty(),
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = WrongRed
                )
            }
        } else if (customization.backgroundImageUrl.isNotBlank()) {
            val (statusColor, statusText, isLoading) = when (backdropState) {
                BackdropImageState.LOADING -> Triple(PendingGrey, "Loading your wallpaper...", true)
                BackdropImageState.SUCCESS -> Triple(CorrectGreen, "Active on all pages", false)
                BackdropImageState.ERROR -> Triple(WrongRed, "Could not load image. Try a direct image URL.", false)
                BackdropImageState.IDLE -> Triple(PendingGrey, "", false)
            }
            if (statusText.isNotEmpty()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(14.dp),
                            color = accent,
                            strokeWidth = 2.dp
                        )
                    } else {
                        Icon(
                            imageVector = if (backdropState == BackdropImageState.SUCCESS) {
                                Icons.Rounded.CheckCircle
                            } else {
                                Icons.Rounded.ErrorOutline
                            },
                            contentDescription = null,
                            tint = statusColor,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = statusColor
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PrimaryGameButton(
                onClick = ::applyUrl,
                minHeight = 48.dp,
                modifier = Modifier
                    .weight(1.2f)
                    .testTag("bg_url_apply_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Apply wallpaper",
                    tint = LocalContentColor.current,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Apply",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = LocalContentColor.current
                )
            }
            SecondaryGameButton(
                onClick = {
                    onButtonTap()
                    urlDraft = ""
                    urlError = null
                    focusManager.clearFocus()
                    onUpdate(customization.copy(backgroundImageUrl = ""), true)
                },
                enabled = customization.backgroundImageUrl.isNotBlank() || urlDraft.isNotBlank(),
                minHeight = 48.dp,
                modifier = Modifier
                    .weight(0.9f)
                    .testTag("bg_url_clear_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.DeleteOutline,
                    contentDescription = "Remove wallpaper",
                    tint = LocalContentColor.current,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "Remove",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = LocalContentColor.current
                )
            }
        }
    }

    HorizontalDivider(color = SecondaryBorder)

    // Dim & Blur sliders
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        StudioSectionHeader(
            title = "Backdrop Dim",
            trailing = "${customization.backgroundDim}%"
        )
        Slider(
            value = customization.backgroundDim.toFloat(),
            onValueChange = { onUpdate(customization.copy(backgroundDim = it.roundToInt()), false) },
            valueRange = 0f..CustomizationValidator.MAX_DIM.toFloat(),
            colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent),
            modifier = Modifier
                .fillMaxWidth()
                .pointerHoverIcon(PointerIcon.Hand)
                .testTag("bg_dim_slider")
        )
        StudioSectionHeader(
            title = "Soft Blur",
            trailing = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                "${customization.backgroundBlur}% (soft veil)"
            } else {
                "${customization.backgroundBlur}%"
            }
        )
        Slider(
            value = customization.backgroundBlur.toFloat(),
            onValueChange = { onUpdate(customization.copy(backgroundBlur = it.roundToInt()), false) },
            valueRange = 0f..CustomizationValidator.MAX_BLUR.toFloat(),
            colors = SliderDefaults.colors(thumbColor = accent, activeTrackColor = accent),
            modifier = Modifier
                .fillMaxWidth()
                .pointerHoverIcon(PointerIcon.Hand)
                .testTag("bg_blur_slider")
        )
    }

    HorizontalDivider(color = SecondaryBorder)

    // 9 gradient presets (3x3 grid)
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        StudioSectionHeader(title = "Ambient Gradients", trailing = "Tap to switch")
        val rows = remember { BackgroundPreset.entries.chunked(3) }
        rows.forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                rowItems.forEach { preset ->
                    val isSelected = customization.backgroundImageUrl.isBlank() &&
                        customization.backgroundPresetId == preset.id
                    val colors = remember(preset) { preset.toComposeColors() }
                    val shape = RoundedCornerShape(14.dp)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(62.dp)
                            .clip(shape)
                            .background(Brush.linearGradient(colors))
                            .border(
                                width = if (isSelected) 2.5.dp else 1.dp,
                                color = if (isSelected) TextDark else Color.Black.copy(alpha = 0.14f),
                                shape = shape
                            )
                            .interactiveBounceClickable(hoverScale = 1.03f, pressScale = 0.94f) {
                                onButtonTap()
                                urlDraft = ""
                                urlError = null
                                onUpdate(
                                    customization.copy(
                                        backgroundImageUrl = "",
                                        backgroundPresetId = preset.id
                                    ),
                                    true
                                )
                            }
                            .padding(7.dp)
                            .testTag("bg_preset_${preset.id}")
                    ) {
                        if (preset == BackgroundPreset.ANIMATED) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .size(14.dp)
                            )
                        }
                        if (isSelected) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(18.dp)
                                    .clip(CircleShape)
                                    .background(Color.White),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected",
                                    tint = TextDark,
                                    modifier = Modifier.size(13.dp)
                                )
                            }
                        }
                        Text(
                            text = preset.label,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.align(Alignment.BottomStart)
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun ButtonsTabContent(
    customization: AppCustomization,
    selectedTarget: ButtonTarget,
    onSelectTarget: (ButtonTarget) -> Unit,
    onUpdate: (AppCustomization, Boolean) -> Unit,
    onButtonTap: () -> Unit
) {
    val accent = customization.resolvedPrimaryColor()
    val effectiveHex = customization.buttonHexFor(selectedTarget)
    val effectiveColor = customization.resolvedButtonColor(selectedTarget)
    val isOverridden = when (selectedTarget) {
        ButtonTarget.PRIMARY_ALL -> customization.primaryButtonHex != CustomizationValidator.DEFAULT_PRIMARY_HEX
        ButtonTarget.SECONDARY_ALL -> customization.secondaryButtonHex != CustomizationValidator.DEFAULT_SECONDARY_HEX
        else -> customization.buttonColorOverrides.containsKey(selectedTarget.id)
    }

    var hexDraft by remember { mutableStateOf(effectiveHex) }
    var hexError by remember { mutableStateOf(false) }
    var hue by remember { mutableFloatStateOf(45f) }
    var lightness by remember { mutableFloatStateOf(0.51f) }
    var lastSyncedHex by remember { mutableStateOf("") }

    LaunchedEffect(selectedTarget, effectiveHex) {
        if (effectiveHex != lastSyncedHex) {
            lastSyncedHex = effectiveHex
            hexDraft = effectiveHex
            hexError = false
            val (h, _, l) = colorToHsl(effectiveColor)
            hue = h
            lightness = l.coerceIn(0.12f, 0.96f)
        }
    }

    fun applyColor(hex: String, immediate: Boolean) {
        val norm = CustomizationValidator.normalizeHex(hex) ?: return
        lastSyncedHex = norm
        hexDraft = norm
        hexError = false
        val updated = when (selectedTarget) {
            ButtonTarget.PRIMARY_ALL -> customization.copy(primaryButtonHex = norm)
            ButtonTarget.SECONDARY_ALL -> customization.copy(secondaryButtonHex = norm)
            else -> customization.copy(buttonColorOverrides = customization.buttonColorOverrides + (selectedTarget.id to norm))
        }
        onUpdate(updated, immediate)
    }

    Text(
        text = "Change all buttons at once or pick any single button to give it its own color.",
        style = MaterialTheme.typography.bodySmall,
        color = PendingGrey
    )

    // 2 global buttons
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        listOf(ButtonTarget.PRIMARY_ALL, ButtonTarget.SECONDARY_ALL).forEach { target ->
            val selected = selectedTarget == target
            val color = customization.resolvedButtonColor(target, target.defaultRole)
            val shape = RoundedCornerShape(14.dp)
            Row(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 52.dp)
                    .clip(shape)
                    .background(if (selected) Color(0xFFF1F5F9) else CardWhite)
                    .border(
                        width = if (selected) 2.dp else 1.dp,
                        color = if (selected) TextDark else SecondaryBorder,
                        shape = shape
                    )
                    .interactiveBounceClickable(hoverScale = 1.02f, pressScale = 0.96f) {
                        onSelectTarget(target)
                    }
                    .padding(horizontal = 10.dp, vertical = 8.dp)
                    .testTag("button_target_${target.id}"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(color)
                        .border(1.2.dp, Color.Black.copy(alpha = 0.18f), CircleShape)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = target.label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (target == ButtonTarget.PRIMARY_ALL) "Main actions" else "Menu & tabs",
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        color = PendingGrey,
                        maxLines = 1
                    )
                }
            }
        }
    }

    // Individual button chips
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        StudioSectionHeader(title = "Or Pick One Button", trailing = "${ButtonTarget.individualTargets.size} buttons")
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            contentPadding = PaddingValues(vertical = 2.dp)
        ) {
            items(ButtonTarget.individualTargets, key = { it.id }) { target ->
                val selected = selectedTarget == target
                val hasCustom = customization.buttonColorOverrides.containsKey(target.id)
                val dotColor = customization.resolvedButtonColor(target, target.defaultRole)
                val shape = RoundedCornerShape(999.dp)
                Row(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(shape)
                        .background(if (selected) TextDark else Color(0xFFF3F4F6))
                        .border(
                            width = 1.dp,
                            color = if (selected) TextDark else if (hasCustom) accent else SecondaryBorder,
                            shape = shape
                        )
                        .interactiveBounceClickable(hoverScale = 1.03f, pressScale = 0.94f) {
                            onSelectTarget(target)
                        }
                        .padding(horizontal = 11.dp, vertical = 7.dp)
                        .testTag("button_target_${target.id}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(13.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                            .border(1.dp, Color.White.copy(alpha = 0.8f), CircleShape)
                    )
                    Text(
                        text = target.label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) Color.White else TextDark,
                        maxLines = 1
                    )
                    if (hasCustom) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(if (selected) PrimaryYellow else accent)
                        )
                    }
                }
            }
        }
    }

    // Active target banner + reset
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFFF7F9FC))
            .border(1.dp, SecondaryBorder, RoundedCornerShape(12.dp))
            .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(effectiveColor)
                    .border(1.dp, Color.Black.copy(alpha = 0.2f), CircleShape)
            )
            Text(
                text = "${selectedTarget.label} · $effectiveHex",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = TextDark
            )
        }
        AnimatedTextButton(
            onClick = {
                onButtonTap()
                val updated = when (selectedTarget) {
                    ButtonTarget.PRIMARY_ALL -> customization.copy(primaryButtonHex = CustomizationValidator.DEFAULT_PRIMARY_HEX)
                    ButtonTarget.SECONDARY_ALL -> customization.copy(secondaryButtonHex = CustomizationValidator.DEFAULT_SECONDARY_HEX)
                    else -> customization.copy(buttonColorOverrides = customization.buttonColorOverrides - selectedTarget.id)
                }
                onUpdate(updated, true)
            },
            enabled = isOverridden,
            modifier = Modifier.testTag("button_color_reset")
        ) {
            Icon(
                imageVector = Icons.Rounded.RestartAlt,
                contentDescription = "Reset button color",
                tint = if (isOverridden) WrongRed else PendingGrey,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(3.dp))
            Text(
                text = "Reset",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = if (isOverridden) WrongRed else PendingGrey
            )
        }
    }

    // 24 curated swatches (4x6 grid)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        val swatchRows = remember { CustomizationCatalog.buttonSwatches.chunked(6) }
        swatchRows.forEach { rowHexes ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                rowHexes.forEach { hex ->
                    val swatchColor = remember(hex) { hex.toComposeColor(PrimaryYellow) }
                    val isSelected = effectiveHex.equals(hex, ignoreCase = true)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp)
                            .interactiveBounceClickable(hoverScale = 1.12f, pressScale = 0.88f) {
                                onButtonTap()
                                val (h, _, l) = colorToHsl(swatchColor)
                                hue = h
                                lightness = l.coerceIn(0.12f, 0.96f)
                                applyColor(hex, immediate = true)
                            }
                            .testTag("color_swatch_${hex.removePrefix("#")}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(swatchColor)
                                .border(
                                    width = if (isSelected) 2.5.dp else 1.2.dp,
                                    color = if (isSelected) TextDark else Color.Black.copy(alpha = 0.18f),
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Selected color $hex",
                                    tint = swatchColor.autoContrastContentColor(),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    HorizontalDivider(color = SecondaryBorder)

    // Custom mixer: Hue + Lightness + Hex
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        StudioSectionHeader(title = "Mix Custom Color", trailing = effectiveHex)
        val hueColor = hslToComposeColor(hue, 0.86f, 0.50f)
        Slider(
            value = hue,
            onValueChange = { nextHue ->
                hue = nextHue
                applyColor(hslToHex(nextHue, 0.86f, lightness), immediate = false)
            },
            valueRange = 0f..360f,
            colors = SliderDefaults.colors(thumbColor = hueColor, activeTrackColor = hueColor),
            modifier = Modifier
                .fillMaxWidth()
                .pointerHoverIcon(PointerIcon.Hand)
        )
        Text(
            text = "Brightness ${(lightness * 100f).roundToInt()}%",
            style = MaterialTheme.typography.labelSmall,
            color = PendingGrey
        )
        Slider(
            value = lightness,
            onValueChange = { nextL ->
                lightness = nextL
                applyColor(hslToHex(hue, 0.86f, nextL), immediate = false)
            },
            valueRange = 0.12f..0.96f,
            colors = SliderDefaults.colors(thumbColor = effectiveColor, activeTrackColor = accent),
            modifier = Modifier
                .fillMaxWidth()
                .pointerHoverIcon(PointerIcon.Hand)
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val previewDot = CustomizationValidator.normalizeHex(hexDraft)?.toComposeColor(effectiveColor) ?: effectiveColor
            OutlinedTextField(
                value = hexDraft,
                onValueChange = { raw ->
                    if (raw.length <= 7) {
                        hexDraft = raw.uppercase(Locale.US)
                        hexError = false
                    }
                },
                singleLine = true,
                isError = hexError,
                label = { Text("Hex") },
                leadingIcon = {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(previewDot)
                            .border(1.dp, Color.Black.copy(alpha = 0.2f), CircleShape)
                    )
                },
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Characters,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        val norm = CustomizationValidator.normalizeHex(hexDraft)
                        if (norm != null) applyColor(norm, immediate = true) else hexError = true
                    }
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("button_hex_input")
            )
            PrimaryGameButton(
                onClick = {
                    onButtonTap()
                    val norm = CustomizationValidator.normalizeHex(hexDraft)
                    if (norm != null) {
                        val (h, _, l) = colorToHsl(norm.toComposeColor(PrimaryYellow))
                        hue = h
                        lightness = l.coerceIn(0.12f, 0.96f)
                        applyColor(norm, immediate = true)
                    } else {
                        hexError = true
                    }
                },
                minHeight = 52.dp,
                modifier = Modifier
                    .width(96.dp)
                    .testTag("button_hex_apply")
            ) {
                Text(
                    text = "Set",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = LocalContentColor.current
                )
            }
        }
    }
}

private fun colorToHsl(color: Color): Triple<Float, Float, Float> {
    val r = color.red
    val g = color.green
    val b = color.blue
    val cMax = max(r, max(g, b))
    val cMin = min(r, min(g, b))
    val delta = cMax - cMin
    val l = (cMax + cMin) / 2f
    val s = if (delta < 0.0001f) 0f else delta / (1f - abs(2f * l - 1f)).coerceAtLeast(0.0001f)
    val h = when {
        delta < 0.0001f -> 0f
        cMax == r -> 60f * (((g - b) / delta) % 6f)
        cMax == g -> 60f * (((b - r) / delta) + 2f)
        else -> 60f * (((r - g) / delta) + 4f)
    }.let { if (it < 0f) it + 360f else it }
    return Triple(h, s, l)
}

private fun hslToComposeColor(h: Float, s: Float, l: Float): Color {
    val hex = hslToHex(h, s, l)
    return hex.toComposeColor(PrimaryYellow)
}

private fun hslToHex(h: Float, s: Float, l: Float): String {
    val hue = ((h % 360f) + 360f) % 360f
    val sat = s.coerceIn(0f, 1f)
    val light = l.coerceIn(0f, 1f)
    val c = (1f - abs(2f * light - 1f)) * sat
    val x = c * (1f - abs((hue / 60f) % 2f - 1f))
    val m = light - c / 2f
    val (r1, g1, b1) = when {
        hue < 60f -> Triple(c, x, 0f)
        hue < 120f -> Triple(x, c, 0f)
        hue < 180f -> Triple(0f, c, x)
        hue < 240f -> Triple(0f, x, c)
        hue < 300f -> Triple(x, 0f, c)
        else -> Triple(c, 0f, x)
    }
    val ri = ((r1 + m) * 255f).roundToInt().coerceIn(0, 255)
    val gi = ((g1 + m) * 255f).roundToInt().coerceIn(0, 255)
    val bi = ((b1 + m) * 255f).roundToInt().coerceIn(0, 255)
    return String.format(Locale.US, "#%02X%02X%02X", ri, gi, bi)
}
