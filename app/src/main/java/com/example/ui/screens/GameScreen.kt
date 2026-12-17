package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.GameConfigDefaults
import com.example.game.GamePhase
import com.example.game.GameState
import com.example.game.UiStrings
import com.example.ui.components.AnimatedIconButton
import com.example.ui.components.GameCard
import com.example.ui.components.interactiveBounceClickable
import com.example.ui.components.rememberPulseScaleState
import com.example.ui.theme.CorrectGreen
import com.example.ui.theme.LocalAppCustomization
import com.example.ui.theme.LocalPageFontFamily
import com.example.ui.theme.PendingGrey
import com.example.ui.theme.PrimaryYellow
import com.example.ui.theme.TextDark
import com.example.ui.theme.TextOnBlue
import com.example.ui.theme.WrongRed
import com.example.ui.theme.resolvedTypingAccent
import kotlinx.coroutines.delay
import kotlin.math.ceil
import kotlin.math.min

@Composable
fun GameScreen(
    game: GameState,
    strings: UiStrings,
    onTypeChars: (String) -> Unit,
    onPause: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pageFont = LocalPageFontFamily.current
    val typingAccent = LocalAppCustomization.current.resolvedTypingAccent()
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    var inputFieldValue by remember { mutableStateOf(TextFieldValue("")) }

    fun focusInput() {
        try {
            focusRequester.requestFocus()
            keyboardController?.show()
        } catch (_: Throwable) {
        }
    }

    // Back button pauses during countdown/playing
    BackHandler(enabled = game.phase == GamePhase.COUNTDOWN || game.phase == GamePhase.PLAYING) {
        onPause()
    }

    // Manage IME focus when switching between active play and paused/over states
    val isInputActive = game.phase == GamePhase.COUNTDOWN || game.phase == GamePhase.PLAYING
    LaunchedEffect(isInputActive) {
        if (isInputActive) {
            delay(80L)
            focusInput()
        } else {
            focusManager.clearFocus(force = true)
            keyboardController?.hide()
        }
    }

    // Wrong letter shake + 4dp red ring for 200ms
    val shakeAnim = remember { Animatable(0f) }
    var showErrorRing by remember { mutableStateOf(false) }
    LaunchedEffect(game.wrongAnimCounter) {
        if (game.wrongAnimCounter > 0) {
            showErrorRing = true
            shakeAnim.snapTo(0f)
            shakeAnim.animateTo(8f, tween(40))
            shakeAnim.animateTo(-8f, tween(40))
            shakeAnim.animateTo(6f, tween(40))
            shakeAnim.animateTo(-6f, tween(40))
            shakeAnim.animateTo(0f, tween(40))
            showErrorRing = false
        }
    }

    // Word done pop + slide-in
    val wordPopAnim = remember { Animatable(1f) }
    val wordSlideX = remember { Animatable(0f) }
    LaunchedEffect(game.wordDoneAnimCounter) {
        if (game.wordDoneAnimCounter > 0) {
            wordPopAnim.snapTo(1f)
            wordPopAnim.animateTo(1.1f, tween(100))
            wordPopAnim.animateTo(1f, tween(100))
            wordSlideX.snapTo(40f)
            wordSlideX.animateTo(0f, tween(200))
        }
    }

    // Countdown pop
    val countPopAnim = remember { Animatable(1f) }
    LaunchedEffect(game.countdownAnimCounter) {
        if (game.countdownAnimCounter > 0) {
            countPopAnim.snapTo(0.85f)
            countPopAnim.animateTo(1.1f, tween(100))
            countPopAnim.animateTo(1f, tween(100))
        }
    }

    // Streak bonus float-up (+Xs)
    val bonusOffsetY = remember { Animatable(0f) }
    val bonusAlpha = remember { Animatable(0f) }
    LaunchedEffect(game.bonusAnimCounter) {
        if (game.bonusAnimCounter > 0) {
            bonusOffsetY.snapTo(0f)
            bonusAlpha.snapTo(1f)
            bonusOffsetY.animateTo(-40f, tween(900))
        }
    }
    LaunchedEffect(game.bonusAnimCounter) {
        if (game.bonusAnimCounter > 0) {
            delay(300L)
            bonusAlpha.animateTo(0f, tween(600))
        }
    }

    val wholeSeconds = ceil(game.timeLeftMs / 1000.0).toInt().coerceAtLeast(0)
    val fraction = if (game.startTimeMs <= 0L) 0f else (game.timeLeftMs.toFloat() / game.startTimeMs.toFloat()).coerceIn(0f, 1f)
    val ringColor = when {
        wholeSeconds > 10 -> CorrectGreen
        wholeSeconds >= 5 -> PrimaryYellow
        else -> WrongRed
    }
    val pulseScaleState = rememberPulseScaleState(active = game.phase == GamePhase.PLAYING && wholeSeconds < 5)
    val showBonus by remember { derivedStateOf { bonusAlpha.value > 0.01f } }

    Box(
        modifier = modifier
            .fillMaxSize()
            .safeDrawingPadding()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { focusInput() }
            )
    ) {
        // Hidden 1x1dp input positioned top-left for reliable Android soft keyboard typing
        BasicTextField(
            value = inputFieldValue,
            onValueChange = { updated ->
                val text = updated.text
                inputFieldValue = TextFieldValue("")
                if (text.isNotEmpty()) {
                    onTypeChars(text)
                }
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Text,
                capitalization = KeyboardCapitalization.None,
                autoCorrectEnabled = false,
                imeAction = ImeAction.Next
            ),
            singleLine = true,
            modifier = Modifier
                .size(1.dp)
                .alpha(0f)
                .focusRequester(focusRequester)
                .testTag("hidden_typing_input")
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Top bar (3 columns)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                AnimatedIconButton(
                    onClick = onPause,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("pause_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Pause,
                        contentDescription = strings.pauseDesc,
                        tint = TextOnBlue,
                        modifier = Modifier.size(30.dp)
                    )
                }

                Text(
                    text = "${game.correct} ${strings.lettersUnit}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextOnBlue,
                    modifier = Modifier.testTag("letters_counter")
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.testTag("streak_dots")
                ) {
                    repeat(game.streakTarget.coerceAtLeast(1)) { idx ->
                        val filled = idx < game.streak
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(if (filled) PrimaryYellow else Color.Transparent)
                                .border(width = 2.dp, color = PrimaryYellow, shape = CircleShape)
                        )
                    }
                }
            }

            // Circular timer + floating streak bonus
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(140.dp)
                        .graphicsLayer {
                            val scale = pulseScaleState.value
                            scaleX = scale
                            scaleY = scale
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokePx = 12.dp.toPx()
                        val pad = strokePx / 2f
                        val arcSize = androidx.compose.ui.geometry.Size(
                            size.width - strokePx,
                            size.height - strokePx
                        )
                        drawArc(
                            color = Color.White.copy(alpha = 0.2f),
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = androidx.compose.ui.geometry.Offset(pad, pad),
                            size = arcSize,
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )
                        if (fraction > 0f) {
                            val sweep = 360f * fraction
                            val start = -90f + (360f - sweep)
                            drawArc(
                                color = ringColor,
                                startAngle = start,
                                sweepAngle = sweep,
                                useCenter = false,
                                topLeft = androidx.compose.ui.geometry.Offset(pad, pad),
                                size = arcSize,
                                style = Stroke(width = strokePx, cap = StrokeCap.Round)
                            )
                        }
                    }

                    Text(
                        text = wholeSeconds.toString(),
                        style = TextStyle(
                            fontFamily = pageFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = 44.sp,
                            color = TextOnBlue
                        ),
                        modifier = Modifier.testTag("timer_seconds")
                    )
                }

                if (showBonus) {
                    val bonusLabel = if (game.isDailyChallenge && game.lastBonusPoints > 0) {
                        "+${game.lastBonusSeconds}${strings.secondsSuffix} · +${game.lastBonusPoints}★"
                    } else {
                        "+${game.lastBonusSeconds}${strings.secondsSuffix}"
                    }
                    Text(
                        text = bonusLabel,
                        style = TextStyle(
                            fontFamily = pageFont,
                            fontWeight = FontWeight.Bold,
                            fontSize = if (game.isDailyChallenge) 22.sp else 26.sp,
                            color = PrimaryYellow
                        ),
                        modifier = Modifier
                            .offset(x = if (game.isDailyChallenge) 104.dp else 96.dp, y = (-20).dp)
                            .graphicsLayer {
                                translationY = bonusOffsetY.value.dp.toPx()
                                alpha = bonusAlpha.value
                            }
                    )
                }
            }

            // Word card + upcoming word
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (game.activePackName != null && game.packTotalItems > 0) {
                    val progressLabel = if (game.isDailyChallenge) {
                        "${game.activePackName} · ${game.completed}/${game.packTotalItems} · ★ ${game.dailyStreakPoints}"
                    } else {
                        "${game.activePackName} · ${game.completed}/${game.packTotalItems}"
                    }
                    Text(
                        text = progressLabel,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = if (game.isDailyChallenge) PrimaryYellow else TextOnBlue.copy(alpha = 0.85f),
                        maxLines = 1,
                        modifier = Modifier
                            .padding(bottom = 8.dp)
                            .testTag("pack_progress_text")
                    )
                }
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val columnWidthDp = maxWidth.value
                    val wordLen = game.word.length.coerceAtLeast(1)
                    val computedFontSize = min(52f, (columnWidthDp - 64f) / (wordLen * 0.62f)).coerceAtLeast(18f)

                    GameCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 112.dp)
                            .graphicsLayer {
                                translationX = shakeAnim.value.dp.toPx()
                                scaleX = wordPopAnim.value
                                scaleY = wordPopAnim.value
                            }
                            .testTag("word_card"),
                        ringError = showErrorRing,
                        contentPadding = 16.dp
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 80.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (game.phase == GamePhase.COUNTDOWN) {
                                val countLabel = if (game.count == 0) strings.go else game.count.toString()
                                Text(
                                    text = countLabel,
                                    style = TextStyle(
                                        fontFamily = pageFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 52.sp,
                                        color = TextDark
                                    ),
                                    modifier = Modifier
                                        .graphicsLayer {
                                            scaleX = countPopAnim.value
                                            scaleY = countPopAnim.value
                                        }
                                        .testTag("countdown_text"),
                                    textAlign = TextAlign.Center
                                )
                            } else {
                                val annotated = remember(game.word, game.typed, game.isCodePack, typingAccent) {
                                    buildWordAnnotatedString(game.word, game.typed, game.isCodePack, typingAccent)
                                }
                                Text(
                                    text = annotated,
                                    style = TextStyle(
                                        fontFamily = pageFont,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = if (game.isCodePack && wordLen > 18) 22.sp else computedFontSize.sp,
                                        letterSpacing = if (game.isCodePack) 0.5.sp else 1.5.sp
                                    ),
                                    maxLines = if (game.isCodePack) 3 else 1,
                                    softWrap = game.isCodePack,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .graphicsLayer {
                                            translationX = wordSlideX.value.dp.toPx()
                                        }
                                        .testTag("active_word_text")
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = if (game.phase == GamePhase.COUNTDOWN) "" else game.nextWord,
                    style = TextStyle(
                        fontFamily = pageFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = if (game.isCodePack && game.nextWord.length > 22) 16.sp else 24.sp,
                        color = TextOnBlue.copy(alpha = 0.5f)
                    ),
                    maxLines = 1,
                    modifier = Modifier.testTag("next_word_text")
                )
            }

            // Re-focus keyboard link
            Text(
                text = strings.tapHereToType,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = TextOnBlue.copy(alpha = 0.85f),
                textDecoration = TextDecoration.Underline,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(12.dp))
                    .interactiveBounceClickable { focusInput() }
                    .padding(horizontal = 16.dp, vertical = 12.dp)
                    .testTag("tap_to_type_button")
            )
        }
    }
}

private fun buildWordAnnotatedString(
    word: String,
    typedIndex: Int,
    isCodePack: Boolean,
    correctColor: Color = CorrectGreen
): AnnotatedString {
    return buildAnnotatedString {
        word.forEachIndexed { idx, ch ->
            val displayChar = if (isCodePack && ch == ' ' && idx == typedIndex) '␣' else ch
            when {
                idx < typedIndex -> {
                    withStyle(SpanStyle(color = correctColor)) {
                        append(displayChar)
                    }
                }
                idx == typedIndex -> {
                    withStyle(
                        SpanStyle(
                            color = TextDark,
                            textDecoration = TextDecoration.Underline
                        )
                    ) {
                        append(displayChar)
                    }
                }
                else -> {
                    withStyle(SpanStyle(color = PendingGrey)) {
                        append(displayChar)
                    }
                }
            }
        }
    }
}
