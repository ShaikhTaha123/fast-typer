package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.CardShadow
import com.example.ui.theme.CardWhite
import com.example.ui.theme.LockedDarkGrey
import com.example.ui.theme.LockedGrey
import com.example.ui.theme.OverlayScrim
import com.example.ui.theme.PrimaryYellow
import com.example.ui.theme.SecondaryBorder
import com.example.ui.theme.TextDark
import com.example.ui.theme.WrongRed
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.min
import kotlin.math.sin

private val AnimatedBackgroundPalettes: List<List<Color>> = listOf(
    listOf(Color(0xFFF64F59), Color(0xFFC471ED), Color(0xFF12C2E9)),
    listOf(Color(0xFFEF8E38), Color(0xFF108DC7)),
    listOf(Color(0xFFA43931), Color(0xFFA2AB58), Color(0xFF333333)),
    listOf(Color(0xFFACBB78), Color(0xFF799F0C)),
    listOf(Color(0xFFEF9393), Color(0xFFE17DC2), Color(0xFF998EE0), Color(0xFF43ADD0), Color(0xFF8BDEDA)),
    listOf(Color(0xFFCBB4D4), Color(0xFF20002C)),
    listOf(Color(0xFF49A09D), Color(0xFF5F2C82)),
    listOf(Color(0xFFF8F8FF), Color(0xFFFFA500), Color(0xFF8A2BE2)),
    listOf(Color(0xFFC99846), Color(0xFF554023)),
    listOf(Color(0xFF19547B), Color(0xFFFFD89B)),
    listOf(Color(0xFFCBCAA5), Color(0xFF334D50)),
    listOf(Color(0xFF5CDB95), Color(0xFF05386B)),
    listOf(Color(0xFFA5CC82), Color(0xFF00467F)),
    listOf(Color(0xFF0A2A88), Color(0xFF59CDE9)),
    listOf(Color(0xFF4286F4), Color(0xFF373B44)),
    listOf(Color(0xFF24243E), Color(0xFF302B63), Color(0xFF0F0C29)),
    listOf(Color(0xFF667DB6), Color(0xFF0082C8), Color(0xFF0082C8), Color(0xFF667DB6)),
    listOf(Color(0xFF191654), Color(0xFF43C6AC)),
    listOf(Color(0xFF2C3E50), Color(0xFFBDC3C7)),
    listOf(Color(0xFFFFFFFF), Color(0xFF6DD5FA), Color(0xFF2980B9)),
    listOf(Color(0xFFFFFFFF), Color(0xFFABBAAB)),
    listOf(Color(0xFFFFEDBC), Color(0xFFED4264)),
    listOf(Color(0xFFFFAFBD), Color(0xFFC9FFBF)),
    listOf(Color(0xFFDECBA4), Color(0xFF3E5151)),
    listOf(Color(0xFFFF6B6B), Color(0xFF556270)),
    listOf(Color(0xFF292E49), Color(0xFF536976), Color(0xFFBBD2C5))
).map { resamplePalette(it, stopCount = 9) }

private fun resamplePalette(colors: List<Color>, stopCount: Int): List<Color> {
    if (colors.size == 1) return List(stopCount) { colors.first() }
    val lastIdx = colors.size - 1
    return List(stopCount) { step ->
        val t = step.toFloat() / (stopCount - 1).toFloat()
        val scaled = t * lastIdx
        val i0 = floor(scaled).toInt().coerceIn(0, lastIdx)
        val i1 = min(i0 + 1, lastIdx)
        val frac = scaled - i0
        lerp(colors[i0], colors[i1], frac)
    }
}

@Composable
fun GameBackground(
    modifier: Modifier = Modifier,
    applySafeDrawing: Boolean = true,
    content: @Composable BoxScope.() -> Unit
) {
    val paletteCount = AnimatedBackgroundPalettes.size
    val infiniteTransition = rememberInfiniteTransition(label = "bg_dissolve_transition")
    val progress by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = paletteCount.toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = paletteCount * 3000,
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "bg_dissolve_progress"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .drawBehind {
                val safeProgress = progress.coerceIn(0f, paletteCount.toFloat())
                val indexA = floor(safeProgress).toInt() % paletteCount
                val indexB = (indexA + 1) % paletteCount
                val rawFrac = (safeProgress - floor(safeProgress)).coerceIn(0f, 1f)
                // Smooth sine S-curve keeps transitions imperceptible around every 3s mark
                val smoothFrac = (0.5 - 0.5 * cos(rawFrac.toDouble() * PI)).toFloat()

                val palA = AnimatedBackgroundPalettes[indexA]
                val palB = AnimatedBackgroundPalettes[indexB]
                val morphedColors = List(palA.size) { i ->
                    lerp(palA[i], palB[i], smoothFrac)
                }

                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = morphedColors,
                        startX = 0f,
                        endX = size.width
                    )
                )
                // Subtle soft veil preserves foreground white text legibility across bright palettes
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.Black.copy(alpha = 0.24f),
                            Color.Black.copy(alpha = 0.16f),
                            Color.Black.copy(alpha = 0.24f)
                        )
                    )
                )
            }
            .then(if (applySafeDrawing) Modifier.safeDrawingPadding() else Modifier),
        contentAlignment = Alignment.TopCenter
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 448.dp)
                .fillMaxSize(),
            content = content
        )
    }
}

@Composable
fun GameCard(
    modifier: Modifier = Modifier,
    ringError: Boolean = false,
    contentPadding: Dp = 20.dp,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier = modifier
            .drawBehind {
                val radiusPx = 20.dp.toPx()
                val offsetPx = 6.dp.toPx()
                drawRoundRect(
                    color = CardShadow,
                    topLeft = Offset(0f, offsetPx),
                    size = Size(size.width, size.height),
                    cornerRadius = CornerRadius(radiusPx, radiusPx)
                )
            }
            .clip(shape)
            .background(CardWhite)
            .then(
                if (ringError) {
                    Modifier.border(width = 4.dp, color = WrongRed, shape = shape)
                } else {
                    Modifier
                }
            )
            .padding(contentPadding),
        content = content
    )
}

@Composable
fun PrimaryGameButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    minHeight: Dp = 56.dp,
    containerColor: Color = PrimaryYellow,
    contentColor: Color = TextDark,
    content: @Composable RowScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()
    val scope = rememberCoroutineScope()
    val clickPop = remember { Animatable(1f) }
    val sheenProgress = remember { Animatable(-0.5f) }

    LaunchedEffect(isHovered) {
        if (isHovered && enabled) {
            sheenProgress.snapTo(-0.4f)
            sheenProgress.animateTo(1.4f, tween(durationMillis = 420, easing = FastOutSlowInEasing))
        }
    }

    val stateScale by animateFloatAsState(
        targetValue = when {
            !enabled -> 1f
            isPressed -> 0.94f
            isHovered -> 1.028f
            else -> 1f
        },
        animationSpec = if (isPressed) {
            tween(durationMillis = 70)
        } else {
            spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        },
        label = "primary_btn_scale"
    )
    val translationYDp by animateFloatAsState(
        targetValue = when {
            !enabled -> 0f
            isPressed -> 3.5f
            isHovered -> -2f
            else -> 0f
        },
        animationSpec = if (isPressed) {
            tween(durationMillis = 70)
        } else {
            spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium
            )
        },
        label = "primary_btn_lift"
    )
    val shadowOffsetDp by animateFloatAsState(
        targetValue = when {
            !enabled -> 3f
            isPressed -> 1f
            isHovered -> 7f
            else -> 5f
        },
        animationSpec = tween(durationMillis = 120),
        label = "primary_btn_shadow"
    )
    val animatedColor by animateColorAsState(
        targetValue = when {
            !enabled -> containerColor
            isPressed -> lerp(containerColor, Color.Black, 0.06f)
            isHovered -> lerp(containerColor, Color.White, 0.16f)
            else -> containerColor
        },
        animationSpec = tween(durationMillis = 150),
        label = "primary_btn_color"
    )
    val borderAlpha by animateFloatAsState(
        targetValue = if (enabled && isHovered && !isPressed) 0.7f else 0f,
        animationSpec = tween(durationMillis = 160),
        label = "primary_btn_hover_border"
    )

    val combinedScale = stateScale * clickPop.value
    val shape = RoundedCornerShape(16.dp)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
            .hoverable(interactionSource = interactionSource, enabled = enabled)
            .graphicsLayer {
                scaleX = combinedScale
                scaleY = combinedScale
                translationY = translationYDp.dp.toPx()
            }
            .drawBehind {
                val radiusPx = 16.dp.toPx()
                drawRoundRect(
                    color = CardShadow,
                    topLeft = Offset(0f, shadowOffsetDp.dp.toPx()),
                    size = Size(size.width, size.height),
                    cornerRadius = CornerRadius(radiusPx, radiusPx)
                )
            },
        onClick = {
            if (enabled) {
                scope.launch {
                    clickPop.snapTo(0.95f)
                    clickPop.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        )
                    )
                }
                scope.launch {
                    sheenProgress.snapTo(-0.4f)
                    sheenProgress.animateTo(1.4f, tween(durationMillis = 360, easing = FastOutSlowInEasing))
                }
                onClick()
            }
        },
        enabled = enabled,
        interactionSource = interactionSource,
        shape = shape,
        color = animatedColor,
        contentColor = contentColor,
        border = if (borderAlpha > 0.01f) {
            BorderStroke(2.dp, Color.White.copy(alpha = borderAlpha))
        } else {
            null
        }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .drawWithContent {
                    drawContent()
                    val p = sheenProgress.value
                    if (p in -0.39f..1.39f) {
                        val bandWidth = size.width * 0.32f
                        val centerX = p * size.width
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = 0.28f),
                                    Color.Transparent
                                ),
                                start = Offset(centerX - bandWidth, 0f),
                                end = Offset(centerX + bandWidth, size.height)
                            )
                        )
                    }
                }
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )
    }
}

@Composable
fun SecondaryGameButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    minHeight: Dp = 56.dp,
    content: @Composable RowScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()
    val scope = rememberCoroutineScope()
    val clickPop = remember { Animatable(1f) }
    val sheenProgress = remember { Animatable(-0.5f) }

    LaunchedEffect(isHovered) {
        if (isHovered && enabled) {
            sheenProgress.snapTo(-0.4f)
            sheenProgress.animateTo(1.4f, tween(durationMillis = 420, easing = FastOutSlowInEasing))
        }
    }

    val stateScale by animateFloatAsState(
        targetValue = when {
            !enabled -> 1f
            isPressed -> 0.94f
            isHovered -> 1.025f
            else -> 1f
        },
        animationSpec = if (isPressed) {
            tween(durationMillis = 70)
        } else {
            spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        },
        label = "secondary_btn_scale"
    )
    val translationYDp by animateFloatAsState(
        targetValue = when {
            !enabled -> 0f
            isPressed -> 3.0f
            isHovered -> -2f
            else -> 0f
        },
        animationSpec = if (isPressed) {
            tween(durationMillis = 70)
        } else {
            spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMedium
            )
        },
        label = "secondary_btn_lift"
    )
    val shadowOffsetDp by animateFloatAsState(
        targetValue = when {
            !enabled -> 2f
            isPressed -> 1f
            isHovered -> 6.5f
            else -> 4f
        },
        animationSpec = tween(durationMillis = 120),
        label = "secondary_btn_shadow"
    )
    val animatedColor by animateColorAsState(
        targetValue = when {
            !enabled -> CardWhite
            isPressed -> Color(0xFFFFF8E1)
            isHovered -> Color(0xFFF3F8FF)
            else -> CardWhite
        },
        animationSpec = tween(durationMillis = 150),
        label = "secondary_btn_color"
    )
    val animatedBorderColor by animateColorAsState(
        targetValue = when {
            !enabled -> SecondaryBorder
            isPressed -> PrimaryYellow
            isHovered -> lerp(SecondaryBorder, PrimaryYellow, 0.75f)
            else -> SecondaryBorder
        },
        animationSpec = tween(durationMillis = 150),
        label = "secondary_btn_border"
    )

    val combinedScale = stateScale * clickPop.value
    val shape = RoundedCornerShape(16.dp)
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = minHeight)
            .hoverable(interactionSource = interactionSource, enabled = enabled)
            .graphicsLayer {
                scaleX = combinedScale
                scaleY = combinedScale
                translationY = translationYDp.dp.toPx()
            }
            .drawBehind {
                val radiusPx = 16.dp.toPx()
                drawRoundRect(
                    color = CardShadow,
                    topLeft = Offset(0f, shadowOffsetDp.dp.toPx()),
                    size = Size(size.width, size.height),
                    cornerRadius = CornerRadius(radiusPx, radiusPx)
                )
            },
        onClick = {
            if (enabled) {
                scope.launch {
                    clickPop.snapTo(0.95f)
                    clickPop.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        )
                    )
                }
                scope.launch {
                    sheenProgress.snapTo(-0.4f)
                    sheenProgress.animateTo(1.4f, tween(durationMillis = 360, easing = FastOutSlowInEasing))
                }
                onClick()
            }
        },
        enabled = enabled,
        interactionSource = interactionSource,
        shape = shape,
        color = animatedColor,
        contentColor = TextDark,
        border = BorderStroke(2.dp, animatedBorderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .drawWithContent {
                    drawContent()
                    val p = sheenProgress.value
                    if (p in -0.39f..1.39f) {
                        val bandWidth = size.width * 0.30f
                        val centerX = p * size.width
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    PrimaryYellow.copy(alpha = 0.20f),
                                    Color.Transparent
                                ),
                                start = Offset(centerX - bandWidth, 0f),
                                end = Offset(centerX + bandWidth, size.height)
                            )
                        )
                    }
                }
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )
    }
}

@Composable
fun AnimatedIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    hoverHaloColor: Color = Color.White.copy(alpha = 0.22f),
    pressHaloColor: Color = Color.White.copy(alpha = 0.34f),
    content: @Composable () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()
    val scope = rememberCoroutineScope()
    val clickPop = remember { Animatable(1f) }

    val stateScale by animateFloatAsState(
        targetValue = when {
            !enabled -> 1f
            isPressed -> 0.86f
            isHovered -> 1.12f
            else -> 1f
        },
        animationSpec = if (isPressed) {
            tween(durationMillis = 70)
        } else {
            spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        },
        label = "icon_btn_scale"
    )
    val haloColor by animateColorAsState(
        targetValue = when {
            !enabled -> Color.Transparent
            isPressed -> pressHaloColor
            isHovered -> hoverHaloColor
            else -> Color.Transparent
        },
        animationSpec = tween(durationMillis = 140),
        label = "icon_btn_halo"
    )

    val combinedScale = stateScale * clickPop.value
    IconButton(
        onClick = {
            if (enabled) {
                scope.launch {
                    clickPop.snapTo(0.88f)
                    clickPop.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        )
                    )
                }
                onClick()
            }
        },
        enabled = enabled,
        interactionSource = interactionSource,
        modifier = modifier
            .hoverable(interactionSource = interactionSource, enabled = enabled)
            .graphicsLayer {
                scaleX = combinedScale
                scaleY = combinedScale
            }
            .background(color = haloColor, shape = CircleShape)
    ) {
        content()
    }
}

@Composable
fun AnimatedTextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentPadding: PaddingValues = ButtonDefaults.TextButtonContentPadding,
    content: @Composable RowScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()
    val scope = rememberCoroutineScope()
    val clickPop = remember { Animatable(1f) }

    val stateScale by animateFloatAsState(
        targetValue = when {
            !enabled -> 1f
            isPressed -> 0.93f
            isHovered -> 1.05f
            else -> 1f
        },
        animationSpec = if (isPressed) {
            tween(durationMillis = 70)
        } else {
            spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        },
        label = "text_btn_scale"
    )
    val bgTint by animateColorAsState(
        targetValue = when {
            !enabled -> Color.Transparent
            isPressed -> PrimaryYellow.copy(alpha = 0.22f)
            isHovered -> PrimaryYellow.copy(alpha = 0.14f)
            else -> Color.Transparent
        },
        animationSpec = tween(durationMillis = 140),
        label = "text_btn_bg"
    )

    val combinedScale = stateScale * clickPop.value
    TextButton(
        onClick = {
            if (enabled) {
                scope.launch {
                    clickPop.snapTo(0.94f)
                    clickPop.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        )
                    )
                }
                onClick()
            }
        },
        enabled = enabled,
        interactionSource = interactionSource,
        contentPadding = contentPadding,
        modifier = modifier
            .hoverable(interactionSource = interactionSource, enabled = enabled)
            .graphicsLayer {
                scaleX = combinedScale
                scaleY = combinedScale
            }
            .background(color = bgTint, shape = RoundedCornerShape(10.dp)),
        content = content
    )
}

fun Modifier.interactiveBounceClickable(
    enabled: Boolean = true,
    hoverScale: Float = 1.03f,
    pressScale: Float = 0.94f,
    hoverLiftDp: Float = -1.5f,
    onClick: () -> Unit
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val isHovered by interactionSource.collectIsHoveredAsState()
    val scope = rememberCoroutineScope()
    val clickPop = remember { Animatable(1f) }

    val stateScale by animateFloatAsState(
        targetValue = when {
            !enabled -> 1f
            isPressed -> pressScale
            isHovered -> hoverScale
            else -> 1f
        },
        animationSpec = if (isPressed) {
            tween(durationMillis = 70)
        } else {
            spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        },
        label = "interactive_bounce_scale"
    )
    val liftDp by animateFloatAsState(
        targetValue = when {
            !enabled -> 0f
            isPressed -> 1.5f
            isHovered -> hoverLiftDp
            else -> 0f
        },
        animationSpec = tween(durationMillis = 110),
        label = "interactive_bounce_lift"
    )
    val combinedScale = stateScale * clickPop.value

    this
        .hoverable(interactionSource = interactionSource, enabled = enabled)
        .graphicsLayer {
            scaleX = combinedScale
            scaleY = combinedScale
            translationY = liftDp.dp.toPx()
        }
        .clickable(
            interactionSource = interactionSource,
            indication = androidx.compose.foundation.LocalIndication.current,
            enabled = enabled,
            onClick = {
                scope.launch {
                    clickPop.snapTo(pressScale)
                    clickPop.animateTo(
                        targetValue = 1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        )
                    )
                }
                onClick()
            }
        )
}

@Composable
fun VeryFastBadge(
    unlocked: Boolean,
    label: String,
    size: Dp = 64.dp,
    showLabel: Boolean = true,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(size)
                .clip(CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val r = this.size.minDimension / 2f
                val center = Offset(this.size.width / 2f, this.size.height / 2f)
                val fillColor = if (unlocked) PrimaryYellow else LockedGrey
                val strokeColor = if (unlocked) Color(0xFFFFE082) else Color(0xFF9E9E9E)

                drawCircle(color = fillColor, radius = r - 2.dp.toPx(), center = center)
                drawCircle(
                    color = strokeColor,
                    radius = r - 3.dp.toPx(),
                    center = center,
                    style = Stroke(width = 3.dp.toPx())
                )

                if (unlocked) {
                    val starPath = Path()
                    val outerR = r * 0.56f
                    val innerR = r * 0.25f
                    for (i in 0 until 10) {
                        val angle = -PI / 2.0 + i * (PI / 5.0)
                        val rad = if (i % 2 == 0) outerR else innerR
                        val px = center.x + (rad * cos(angle)).toFloat()
                        val py = center.y + (rad * sin(angle)).toFloat()
                        if (i == 0) starPath.moveTo(px, py) else starPath.lineTo(px, py)
                    }
                    starPath.close()
                    drawPath(path = starPath, color = Color.White)
                }
            }
            if (!unlocked) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = label,
                    tint = LockedDarkGrey,
                    modifier = Modifier.size(size * 0.44f)
                )
            }
        }
        if (showLabel) {
            Spacer(modifier = Modifier.size(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = if (unlocked) PrimaryYellow else Color.White.copy(alpha = 0.78f),
                fontSize = 12.sp
            )
        }
    }
}

@Composable
fun ModalScrimOverlay(
    onDismiss: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(OverlayScrim)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { onDismiss?.invoke() }
            )
            .padding(horizontal = 20.dp, vertical = 24.dp),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 408.dp)
                .fillMaxWidth()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                ),
            content = content
        )
    }
}

@Composable
fun rememberBounceOffsetY(): Float {
    val infinite = rememberInfiniteTransition(label = "menu_bounce")
    val value by infinite.animateFloat(
        initialValue = 0f,
        targetValue = -10f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bounce_y"
    )
    return value
}

@Composable
fun rememberPulseScale(active: Boolean): Float {
    if (!active) return 1f
    val infinite = rememberInfiniteTransition(label = "timer_pulse")
    val scale by infinite.animateFloat(
        initialValue = 1f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 300, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )
    return scale
}

@Composable
fun ElegantSignInBanner(
    visible: Boolean,
    displayName: String,
    email: String?,
    title: String,
    subtitle: String,
    closeDesc: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val safeName = displayName.ifBlank { "Player" }
    val formattedTitle = remember(title, safeName) {
        runCatching { String.format(title, safeName) }.getOrDefault("Welcome, $safeName!")
    }
    val initialChar = remember(safeName) {
        safeName.firstOrNull()?.uppercaseChar()?.toString() ?: "P"
    }

    val shimmerTransition = rememberInfiniteTransition(label = "welcome_banner_shimmer")
    val shimmerX by shimmerTransition.animateFloat(
        initialValue = -0.35f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "welcome_shimmer_x"
    )

    androidx.compose.animation.AnimatedVisibility(
        visible = visible,
        enter = androidx.compose.animation.slideInVertically(
            initialOffsetY = { -it - 40 },
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = Spring.StiffnessMediumLow
            )
        ) + androidx.compose.animation.fadeIn(animationSpec = tween(260)),
        exit = androidx.compose.animation.slideOutVertically(
            targetOffsetY = { -it - 40 },
            animationSpec = tween(260)
        ) + androidx.compose.animation.fadeOut(animationSpec = tween(220)),
        modifier = modifier
    ) {
        val shape = RoundedCornerShape(22.dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp)
                .clip(shape)
                .background(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF0E1B36).copy(alpha = 0.94f),
                            Color(0xFF1A2D54).copy(alpha = 0.94f)
                        )
                    )
                )
                .border(
                    width = 1.5.dp,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            PrimaryYellow.copy(alpha = 0.92f),
                            Color.White.copy(alpha = 0.45f),
                            PrimaryYellow.copy(alpha = 0.65f)
                        )
                    ),
                    shape = shape
                )
                .drawWithContent {
                    drawContent()
                    val band = size.width * 0.28f
                    val cx = shimmerX * size.width
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                PrimaryYellow.copy(alpha = 0.14f),
                                Color.Transparent
                            ),
                            start = Offset(cx - band, 0f),
                            end = Offset(cx + band, size.height)
                        )
                    )
                }
                .padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 10.dp)
                .testTag("sign_in_welcome_banner")
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(
                            brush = Brush.linearGradient(
                                colors = listOf(PrimaryYellow, Color(0xFFFFA000))
                            )
                        )
                        .border(1.5.dp, Color.White.copy(alpha = 0.7f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = initialChar,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = TextDark
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = formattedTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 1
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium,
                        color = PrimaryYellow,
                        maxLines = 1
                    )
                    if (!email.isNullOrBlank()) {
                        Text(
                            text = email,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.72f),
                            maxLines = 1
                        )
                    }
                }

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("dismiss_welcome_banner_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = closeDesc,
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

