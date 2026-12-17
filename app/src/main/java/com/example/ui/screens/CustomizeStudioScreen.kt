package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.AppCustomization
import com.example.game.AppPage
import com.example.game.ButtonRole
import com.example.game.ButtonTarget
import com.example.game.UiStrings
import com.example.ui.components.AnimatedIconButton
import com.example.ui.components.AnimatedTextButton
import com.example.ui.components.BackdropImageState
import com.example.ui.components.CustomBackdropLayer
import com.example.ui.components.GameCard
import com.example.ui.components.interactiveBounceClickable
import com.example.ui.theme.CardWhite
import com.example.ui.theme.CorrectGreen
import com.example.ui.theme.LocalPageFontFamily
import com.example.ui.theme.PendingGrey
import com.example.ui.theme.TextDark
import com.example.ui.theme.TextOnBlue
import com.example.ui.theme.WrongRed
import com.example.ui.theme.autoContrastContentColor
import com.example.ui.theme.fontFamilyForId
import com.example.ui.theme.resolvedButtonColor
import com.example.ui.theme.resolvedCornerRadiusDp
import com.example.ui.theme.resolvedPrimaryColor
import com.example.ui.theme.resolvedTypingAccent
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class StudioTab(val label: String, val icon: ImageVector) {
    WALLPAPER("Wallpaper", Icons.Rounded.Wallpaper),
    BUTTONS("Buttons", Icons.Rounded.Palette),
    FONTS("Fonts", Icons.Rounded.TextFields),
    EXTRAS("Extras", Icons.Rounded.Tune)
}

@Composable
fun CustomizeStudioScreen(
    customization: AppCustomization,
    strings: UiStrings,
    onButtonTap: () -> Unit,
    onUpdateCustomization: (next: AppCustomization, immediate: Boolean) -> Unit,
    onResetCustomization: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    var activeTab by remember { mutableStateOf(StudioTab.WALLPAPER) }
    var selectedButtonTarget by remember { mutableStateOf(ButtonTarget.PRIMARY_ALL) }
    var selectedFontPage by remember { mutableStateOf(AppPage.ALL) }
    var backdropState by remember { mutableStateOf(BackdropImageState.IDLE) }
    var showResetDialog by remember { mutableStateOf(false) }
    var saveTick by remember { mutableIntStateOf(0) }
    var showSavedPill by remember { mutableStateOf(false) }

    LaunchedEffect(saveTick) {
        if (saveTick > 0) {
            showSavedPill = true
            delay(1800L)
            showSavedPill = false
        }
    }

    val handleUpdate: (AppCustomization, Boolean) -> Unit = { next, immediate ->
        if (!next.sameVisualsAs(customization)) {
            saveTick++
        }
        onUpdateCustomization(next, immediate)
    }

    // Spring reveal originating near the prism icon button beside 'Dev'
    val spreadScale = remember { Animatable(0.86f) }
    val spreadAlpha = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        launch {
            spreadScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
        launch {
            spreadAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
            )
        }
    }

    val scrollState = rememberScrollState()
    LaunchedEffect(activeTab) {
        scrollState.scrollTo(0)
    }

    val previewFontId = if (activeTab == StudioTab.FONTS) {
        customization.fontIdForPage(selectedFontPage)
    } else {
        customization.globalFontId
    }
    val previewFontFamily = remember(previewFontId) { fontFamilyForId(previewFontId) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                scaleX = spreadScale.value
                scaleY = spreadScale.value
                alpha = spreadAlpha.value
                transformOrigin = TransformOrigin(0.76f, 0.06f)
            }
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .testTag("customize_studio_screen")
    ) {
        // Header bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            AnimatedIconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("studio_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = strings.backDesc,
                    tint = TextOnBlue,
                    modifier = Modifier.size(26.dp)
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f).padding(horizontal = 4.dp),
                content = {
                    Spacer(modifier = Modifier.weight(1f))
                    Text(
                        text = strings.customizeStudioTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontFamily = LocalPageFontFamily.current,
                        fontWeight = FontWeight.Bold,
                        color = TextOnBlue,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    AnimatedVisibility(
                        visible = showSavedPill,
                        enter = fadeIn(tween(150)),
                        exit = fadeOut(tween(300))
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(CorrectGreen.copy(alpha = 0.90f))
                                .padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = "Saved",
                                tint = Color.White,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "Saved",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                fontSize = 10.sp,
                                color = Color.White
                            )
                        }
                    }
                    Spacer(modifier = Modifier.weight(1f))
                }
            )

            AnimatedIconButton(
                onClick = {
                    onButtonTap()
                    showResetDialog = true
                },
                modifier = Modifier
                    .size(48.dp)
                    .testTag("studio_reset_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.RestartAlt,
                    contentDescription = strings.resetToDefault,
                    tint = TextOnBlue,
                    modifier = Modifier.size(25.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Live interactive mini-preview
        LiveStudioPreviewCard(
            customization = customization,
            activeTab = activeTab,
            selectedButtonTarget = selectedButtonTarget,
            selectedFontPage = selectedFontPage,
            previewFontFamily = previewFontFamily,
            backdropState = backdropState,
            onBackdropStateChanged = { backdropState = it },
            modifier = Modifier
                .fillMaxWidth()
                .height(142.dp)
        )

        Spacer(modifier = Modifier.height(10.dp))

        // 4-tab switcher
        val activeAccent = customization.resolvedPrimaryColor()
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(Color.Black.copy(alpha = 0.24f))
                .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(16.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            StudioTab.entries.forEach { tab ->
                StudioTabChip(
                    tab = tab,
                    selected = activeTab == tab,
                    accentColor = activeAccent,
                    onClick = {
                        onButtonTap()
                        activeTab = tab
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("studio_tab_${tab.name.lowercase()}")
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Controls card
        GameCard(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = 16.dp
        ) {
            if (activeTab == StudioTab.FONTS) {
                FontsTabContent(
                    customization = customization,
                    selectedPage = selectedFontPage,
                    onSelectPage = {
                        onButtonTap()
                        selectedFontPage = it
                    },
                    onUpdate = handleUpdate,
                    onButtonTap = onButtonTap
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(scrollState),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    when (activeTab) {
                        StudioTab.WALLPAPER -> WallpaperTabContent(
                            customization = customization,
                            backdropState = backdropState,
                            onUpdate = handleUpdate,
                            onButtonTap = onButtonTap
                        )
                        StudioTab.BUTTONS -> ButtonsTabContent(
                            customization = customization,
                            selectedTarget = selectedButtonTarget,
                            onSelectTarget = {
                                onButtonTap()
                                selectedButtonTarget = it
                            },
                            onUpdate = handleUpdate,
                            onButtonTap = onButtonTap
                        )
                        StudioTab.EXTRAS -> ExtrasTabContent(
                            customization = customization,
                            onUpdate = handleUpdate,
                            onButtonTap = onButtonTap
                        )
                        StudioTab.FONTS -> Unit
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = {
                Text(
                    text = "Reset Theme Studio?",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )
            },
            text = {
                Text(
                    text = "This restores the default animated background, button colors, fonts, and extras.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = PendingGrey
                )
            },
            confirmButton = {
                AnimatedTextButton(
                    onClick = {
                        showResetDialog = false
                        saveTick++
                        onResetCustomization()
                    },
                    modifier = Modifier.testTag("studio_confirm_reset_button")
                ) {
                    Text(strings.confirm, fontWeight = FontWeight.Bold, color = WrongRed)
                }
            },
            dismissButton = {
                AnimatedTextButton(
                    onClick = {
                        onButtonTap()
                        showResetDialog = false
                    }
                ) {
                    Text(strings.cancel, color = TextDark)
                }
            }
        )
    }
}

@Composable
private fun StudioTabChip(
    tab: StudioTab,
    selected: Boolean,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) accentColor else Color.Transparent,
        animationSpec = tween(170),
        label = "studio_tab_bg"
    )
    val fgColor by animateColorAsState(
        targetValue = if (selected) accentColor.autoContrastContentColor() else TextOnBlue.copy(alpha = 0.88f),
        animationSpec = tween(170),
        label = "studio_tab_fg"
    )
    Column(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .interactiveBounceClickable(hoverScale = 1.03f, pressScale = 0.94f, onClick = onClick)
            .background(bgColor)
            .padding(horizontal = 4.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = tab.icon,
            contentDescription = tab.label,
            tint = fgColor,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = tab.label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            fontSize = 10.sp,
            color = fgColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun LiveStudioPreviewCard(
    customization: AppCustomization,
    activeTab: StudioTab,
    selectedButtonTarget: ButtonTarget,
    selectedFontPage: AppPage,
    previewFontFamily: FontFamily,
    backdropState: BackdropImageState,
    onBackdropStateChanged: (BackdropImageState) -> Unit,
    modifier: Modifier = Modifier
) {
    val cardShape = RoundedCornerShape(22.dp)
    val miniBtnRadius = customization.resolvedCornerRadiusDp().coerceAtMost(20.dp)
    val miniBtnShape = RoundedCornerShape(miniBtnRadius)
    val cardAlpha = (customization.cardOpacity / 100f).coerceIn(0.55f, 1f)
    val typingAccent = customization.resolvedTypingAccent()

    val leftTarget = if (activeTab == StudioTab.BUTTONS && selectedButtonTarget.defaultRole == ButtonRole.PRIMARY) {
        selectedButtonTarget
    } else {
        ButtonTarget.PLAY
    }
    val rightTarget = if (activeTab == StudioTab.BUTTONS && selectedButtonTarget.defaultRole == ButtonRole.SECONDARY) {
        selectedButtonTarget
    } else {
        ButtonTarget.SETTINGS
    }
    val leftLabel = if (leftTarget == ButtonTarget.PRIMARY_ALL) "PLAY" else leftTarget.label.uppercase()
    val rightLabel = if (rightTarget == ButtonTarget.SECONDARY_ALL) "SETTINGS" else rightTarget.label.uppercase()
    val leftColor = customization.resolvedButtonColor(leftTarget, ButtonRole.PRIMARY)
    val rightColor = customization.resolvedButtonColor(rightTarget, ButtonRole.SECONDARY)

    val contextBadge = when {
        activeTab == StudioTab.FONTS -> "${selectedFontPage.label} font"
        activeTab == StudioTab.BUTTONS -> selectedButtonTarget.label
        customization.backgroundImageUrl.isNotBlank() -> "Live photo"
        else -> "Live preview"
    }

    Box(
        modifier = modifier
            .clip(cardShape)
            .border(1.5.dp, Color.White.copy(alpha = 0.45f), cardShape)
            .testTag("studio_live_preview")
    ) {
        CustomBackdropLayer(
            customization = customization,
            onImageLoadState = onBackdropStateChanged,
            modifier = Modifier.fillMaxSize()
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color.Black.copy(alpha = 0.36f))
                        .padding(horizontal = 9.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = contextBadge,
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1
                    )
                }

                if (customization.backgroundImageUrl.isNotBlank()) {
                    PreviewPhotoStatusPill(backdropState = backdropState)
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "FAST\nTYPER",
                    fontFamily = previewFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    lineHeight = 16.sp,
                    color = Color.White,
                    modifier = Modifier.padding(start = 2.dp)
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(CardWhite.copy(alpha = cardAlpha))
                        .border(1.dp, Color.White.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(color = typingAccent)) { append("typ") }
                            withStyle(SpanStyle(color = TextDark, textDecoration = TextDecoration.Underline)) { append("i") }
                            withStyle(SpanStyle(color = PendingGrey)) { append("ng") }
                        },
                        fontFamily = previewFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        maxLines = 1
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MiniPreviewButton(
                    label = leftLabel,
                    bgColor = leftColor,
                    shape = miniBtnShape,
                    fontFamily = previewFontFamily,
                    highlighted = activeTab == StudioTab.BUTTONS && selectedButtonTarget == leftTarget,
                    modifier = Modifier.weight(1f)
                )
                MiniPreviewButton(
                    label = rightLabel,
                    bgColor = rightColor,
                    shape = miniBtnShape,
                    fontFamily = previewFontFamily,
                    highlighted = activeTab == StudioTab.BUTTONS && selectedButtonTarget == rightTarget,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun PreviewPhotoStatusPill(backdropState: BackdropImageState) {
    val (dotColor, label, loading) = when (backdropState) {
        BackdropImageState.LOADING -> Triple(Color.White, "Loading", true)
        BackdropImageState.SUCCESS -> Triple(CorrectGreen, "Photo on", false)
        BackdropImageState.ERROR -> Triple(WrongRed, "URL error", false)
        BackdropImageState.IDLE -> return
    }
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(Color.Black.copy(alpha = 0.42f))
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(10.dp),
                color = Color.White,
                strokeWidth = 1.5.dp
            )
        } else {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color.White
        )
    }
}

@Composable
private fun MiniPreviewButton(
    label: String,
    bgColor: Color,
    shape: RoundedCornerShape,
    fontFamily: FontFamily,
    highlighted: Boolean,
    modifier: Modifier = Modifier
) {
    val fgColor = bgColor.autoContrastContentColor()
    Box(
        modifier = modifier
            .height(30.dp)
            .clip(shape)
            .background(bgColor)
            .border(
                width = if (highlighted) 2.dp else 1.dp,
                color = if (highlighted) Color.White else fgColor.copy(alpha = 0.22f),
                shape = shape
            )
            .padding(horizontal = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontFamily = fontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 10.sp,
            color = fgColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
