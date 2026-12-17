package com.example.ui.modals

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.AppLanguage
import com.example.game.BestScore
import com.example.game.ButtonTarget
import com.example.game.ClickSoundProfile
import com.example.game.Cutoffs
import com.example.game.GameConfig
import com.example.game.GameConfigDefaults
import com.example.game.GameResult
import com.example.game.Mode
import com.example.game.ModeGrades
import com.example.game.ModeTiming
import com.example.game.ResultShareImageGenerator
import com.example.game.ShareImageFormat
import com.example.game.UiStrings
import com.example.ui.theme.BlueGradientTop
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.example.ui.components.AnimatedIconButton
import com.example.ui.components.AnimatedTextButton
import com.example.ui.components.GameCard
import com.example.ui.components.ModalScrimOverlay
import com.example.ui.components.PrimaryGameButton
import com.example.ui.components.SecondaryGameButton
import com.example.ui.components.VeryFastBadge
import com.example.ui.components.interactiveBounceClickable
import com.example.ui.theme.CorrectGreen
import com.example.ui.theme.LocalAppCustomization
import com.example.ui.theme.PendingGrey
import com.example.ui.theme.PrimaryYellow
import com.example.ui.theme.SecondaryBorder
import com.example.ui.theme.TextDark
import com.example.ui.theme.WrongRed
import com.example.ui.theme.autoContrastContentColor
import com.example.ui.theme.resolvedPrimaryColor

@Composable
fun PauseOverlay(
    strings: UiStrings,
    onResume: () -> Unit,
    onMenu: () -> Unit
) {
    BackHandler { onResume() }

    ModalScrimOverlay(onDismiss = null) {
        GameCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("pause_overlay"),
            contentPadding = 24.dp
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = strings.pauseTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )
                Spacer(modifier = Modifier.height(4.dp))
                PrimaryGameButton(
                    onClick = onResume,
                    modifier = Modifier.testTag("resume_button")
                ) {
                    Text(
                        text = strings.resume,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = LocalContentColor.current
                    )
                }
                SecondaryGameButton(
                    onClick = onMenu,
                    buttonTarget = ButtonTarget.MENU_BACK,
                    modifier = Modifier.testTag("pause_menu_button")
                ) {
                    Text(
                        text = strings.menu,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = LocalContentColor.current
                    )
                }
            }
        }
    }
}

@Composable
fun LanguageModal(
    currentLanguage: AppLanguage,
    strings: UiStrings,
    onSelect: (AppLanguage) -> Unit,
    onClose: () -> Unit
) {
    BackHandler { onClose() }

    ModalScrimOverlay(onDismiss = onClose) {
        GameCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("language_modal"),
            contentPadding = 20.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.chooseLanguage,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = TextDark
                    )
                    AnimatedIconButton(
                        onClick = onClose,
                        hoverHaloColor = TextDark.copy(alpha = 0.08f),
                        pressHaloColor = TextDark.copy(alpha = 0.16f),
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = strings.closeDesc,
                            tint = TextDark
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppLanguage.entries.forEach { lang ->
                        val selected = lang == currentLanguage
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .interactiveBounceClickable(hoverScale = 1.02f, pressScale = 0.96f) {
                                    onSelect(lang)
                                }
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (selected) LocalAppCustomization.current.resolvedPrimaryColor().copy(alpha = 0.22f) else Color(0xFFF7F8FA)
                                )
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) LocalAppCustomization.current.resolvedPrimaryColor() else SecondaryBorder,
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                                .testTag("lang_row_${lang.code}"),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${lang.flag}  ${lang.displayName}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = TextDark
                            )
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = lang.displayName,
                                    tint = CorrectGreen
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun UnlockOverlay(
    strings: UiStrings,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }

    val spin = remember { Animatable(0f) }
    val scale = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        spin.animateTo(360f, tween(600, easing = FastOutSlowInEasing))
    }
    LaunchedEffect(Unit) {
        scale.animateTo(1f, tween(600, easing = FastOutSlowInEasing))
    }

    ModalScrimOverlay(onDismiss = null) {
        GameCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("unlock_overlay"),
            contentPadding = 24.dp
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier.graphicsLayer {
                        rotationZ = spin.value
                        scaleX = scale.value
                        scaleY = scale.value
                    }
                ) {
                    VeryFastBadge(
                        unlocked = true,
                        label = strings.badgeLabel,
                        size = 96.dp,
                        showLabel = false
                    )
                }

                Text(
                    text = strings.unlockTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = PrimaryYellow
                )

                Text(
                    text = strings.badgeLabel,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = TextDark,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(4.dp))

                PrimaryGameButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("unlock_ok_button")
                ) {
                    Text(
                        text = strings.ok,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = LocalContentColor.current
                    )
                }
            }
        }
    }
}

private data class CutoffDraft(
    val s: String,
    val a: String,
    val b: String,
    val c: String,
    val d: String
) {
    fun toCutoffs(): Cutoffs? {
        val sv = s.toIntOrNull() ?: return null
        val av = a.toIntOrNull() ?: return null
        val bv = b.toIntOrNull() ?: return null
        val cv = c.toIntOrNull() ?: return null
        val dv = d.toIntOrNull() ?: return null
        return Cutoffs(sv, av, bv, cv, dv)
    }

    companion object {
        fun from(c: Cutoffs) = CutoffDraft(
            s = c.s.toString(),
            a = c.a.toString(),
            b = c.b.toString(),
            c = c.c.toString(),
            d = c.d.toString()
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsModal(
    config: GameConfig,
    clickSoundProfile: ClickSoundProfile,
    strings: UiStrings,
    onButtonTap: () -> Unit,
    onPreviewClickSound: (ClickSoundProfile) -> Unit,
    onSave: (GameConfig, ClickSoundProfile) -> Unit,
    onResetDefault: () -> Unit,
    onClose: () -> Unit
) {
    BackHandler { onClose() }

    var activeTab by remember { mutableStateOf(Mode.NORMAL) }
    var normalTiming by remember(config) { mutableStateOf(config.normal) }
    var veryFastTiming by remember(config) { mutableStateOf(config.veryFast) }
    var normalCutoffs by remember(config) { mutableStateOf(CutoffDraft.from(config.grades.normal)) }
    var veryFastCutoffs by remember(config) { mutableStateOf(CutoffDraft.from(config.grades.veryFast)) }
    var draftSoundProfile by remember(clickSoundProfile) { mutableStateOf(clickSoundProfile) }
    var showResetConfirm by remember { mutableStateOf(false) }

    val parsedNormal = normalCutoffs.toCutoffs()
    val parsedVeryFast = veryFastCutoffs.toCutoffs()
    val normalValid = parsedNormal != null && GameConfigDefaults.cutoffsValid(parsedNormal)
    val veryFastValid = parsedVeryFast != null && GameConfigDefaults.cutoffsValid(parsedVeryFast)
    val allValid = normalValid && veryFastValid

    val currentTiming = if (activeTab == Mode.NORMAL) normalTiming else veryFastTiming
    val currentDraft = if (activeTab == Mode.NORMAL) normalCutoffs else veryFastCutoffs

    fun updateTiming(updated: ModeTiming) {
        if (activeTab == Mode.NORMAL) normalTiming = updated else veryFastTiming = updated
    }

    fun updateDraft(updated: CutoffDraft) {
        if (activeTab == Mode.NORMAL) normalCutoffs = updated else veryFastCutoffs = updated
    }

    ModalScrimOverlay(onDismiss = onClose) {
        GameCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("settings_modal"),
            contentPadding = 18.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.settingsTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = TextDark
                    )
                    AnimatedIconButton(
                        onClick = onClose,
                        hoverHaloColor = TextDark.copy(alpha = 0.08f),
                        pressHaloColor = TextDark.copy(alpha = 0.16f),
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("settings_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = strings.closeDesc,
                            tint = TextDark
                        )
                    }
                }

                // Two tabs: Normal | Very Fast
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFF1F3F6))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    SettingsTab(
                        label = strings.normalMode,
                        selected = activeTab == Mode.NORMAL,
                        onClick = {
                            onButtonTap()
                            activeTab = Mode.NORMAL
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_tab_normal")
                    )
                    SettingsTab(
                        label = strings.veryFastMode,
                        selected = activeTab == Mode.VERY_FAST,
                        onClick = {
                            onButtonTap()
                            activeTab = Mode.VERY_FAST
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_tab_veryfast")
                    )
                }

                // Starting time stepper
                StepperRow(
                    label = strings.startTimeLabel,
                    valueText = "${currentTiming.startTime}${strings.secondsSuffix}",
                    canDecrement = currentTiming.startTime > GameConfigDefaults.START_TIME_LIMITS.min,
                    canIncrement = currentTiming.startTime < GameConfigDefaults.START_TIME_LIMITS.max,
                    onDecrement = {
                        onButtonTap()
                        updateTiming(
                            currentTiming.copy(
                                startTime = (currentTiming.startTime - GameConfigDefaults.START_TIME_LIMITS.step)
                                    .coerceAtLeast(GameConfigDefaults.START_TIME_LIMITS.min)
                            )
                        )
                    },
                    onIncrement = {
                        onButtonTap()
                        updateTiming(
                            currentTiming.copy(
                                startTime = (currentTiming.startTime + GameConfigDefaults.START_TIME_LIMITS.step)
                                    .coerceAtMost(GameConfigDefaults.START_TIME_LIMITS.max)
                            )
                        )
                    },
                    decTag = "start_time_minus",
                    incTag = "start_time_plus"
                )

                // Streak bonus stepper
                StepperRow(
                    label = strings.streakBonusLabel,
                    valueText = "+${currentTiming.streakBonus}${strings.secondsSuffix}",
                    canDecrement = currentTiming.streakBonus > GameConfigDefaults.STREAK_BONUS_LIMITS.min,
                    canIncrement = currentTiming.streakBonus < GameConfigDefaults.STREAK_BONUS_LIMITS.max,
                    onDecrement = {
                        onButtonTap()
                        updateTiming(
                            currentTiming.copy(
                                streakBonus = (currentTiming.streakBonus - GameConfigDefaults.STREAK_BONUS_LIMITS.step)
                                    .coerceAtLeast(GameConfigDefaults.STREAK_BONUS_LIMITS.min)
                            )
                        )
                    },
                    onIncrement = {
                        onButtonTap()
                        updateTiming(
                            currentTiming.copy(
                                streakBonus = (currentTiming.streakBonus + GameConfigDefaults.STREAK_BONUS_LIMITS.step)
                                    .coerceAtMost(GameConfigDefaults.STREAK_BONUS_LIMITS.max)
                            )
                        )
                    },
                    decTag = "streak_bonus_minus",
                    incTag = "streak_bonus_plus"
                )

                // Grade cutoffs
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.gradeCutoffsLabel,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextDark
                    )
                    Text(
                        text = strings.minimumLettersHint,
                        style = MaterialTheme.typography.labelSmall,
                        color = PendingGrey
                    )
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    CutoffRow("S", currentDraft.s) { updateDraft(currentDraft.copy(s = it)) }
                    CutoffRow("A", currentDraft.a) { updateDraft(currentDraft.copy(a = it)) }
                    CutoffRow("B", currentDraft.b) { updateDraft(currentDraft.copy(b = it)) }
                    CutoffRow("C", currentDraft.c) { updateDraft(currentDraft.copy(c = it)) }
                    CutoffRow("D", currentDraft.d) { updateDraft(currentDraft.copy(d = it)) }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "F",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = WrongRed
                        )
                        Text(
                            text = strings.belowD,
                            style = MaterialTheme.typography.bodyMedium,
                            color = PendingGrey
                        )
                    }
                }

                if (!allValid) {
                    Text(
                        text = strings.invalidCutoffsError,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = WrongRed,
                        modifier = Modifier.testTag("cutoffs_error_text")
                    )
                }

                // ToneGenerator Typing Click Sound Profile Selector
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = strings.clickSoundProfileLabel,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = TextDark
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ClickSoundProfile.entries.forEach { profile ->
                            val selected = draftSoundProfile == profile
                            val label = when (profile) {
                                ClickSoundProfile.CRISP_ACK -> strings.soundProfileCrispAck
                                ClickSoundProfile.SOFT_BEEP -> strings.soundProfileSoftBeep
                                ClickSoundProfile.DUAL_CHIME -> strings.soundProfileDualChime
                                ClickSoundProfile.RETRO_DTMF -> strings.soundProfileRetroDtmf
                                ClickSoundProfile.HI_PULSE -> strings.soundProfileHiPulse
                            }
                            val chipAccent = LocalAppCustomization.current.resolvedPrimaryColor()
                            val chipAccentContent = chipAccent.autoContrastContentColor()
                            Row(
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(12.dp))
                                    .interactiveBounceClickable(hoverScale = 1.03f, pressScale = 0.94f) {
                                        draftSoundProfile = profile
                                        onPreviewClickSound(profile)
                                    }
                                    .background(if (selected) chipAccent else Color(0xFFF1F3F6))
                                    .border(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) chipAccentContent.copy(alpha = 0.25f) else SecondaryBorder,
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                    .padding(horizontal = 12.dp, vertical = 10.dp)
                                    .testTag("sound_profile_${profile.name}"),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = label,
                                    tint = if (selected) chipAccentContent else PendingGrey,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                    color = if (selected) chipAccentContent else Color(0xFF424242)
                                )
                            }
                        }
                    }
                }

                PrimaryGameButton(
                    onClick = {
                        if (parsedNormal != null && parsedVeryFast != null && allValid) {
                            onSave(
                                GameConfig(
                                    normal = normalTiming,
                                    veryFast = veryFastTiming,
                                    grades = ModeGrades(normal = parsedNormal, veryFast = parsedVeryFast)
                                ),
                                draftSoundProfile
                            )
                        }
                    },
                    enabled = allValid,
                    containerColor = if (allValid) null else Color(0xFFE0E0E0),
                    contentColor = if (allValid) null else PendingGrey,
                    modifier = Modifier.testTag("settings_save_button")
                ) {
                    Text(
                        text = strings.save,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }

                SecondaryGameButton(
                    onClick = {
                        onButtonTap()
                        showResetConfirm = true
                    },
                    modifier = Modifier.testTag("settings_reset_button")
                ) {
                    Text(
                        text = strings.resetToDefault,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                        color = LocalContentColor.current
                    )
                }
            }
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = {
                Text(
                    text = strings.resetConfirmTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )
            },
            confirmButton = {
                AnimatedTextButton(
                    onClick = {
                        showResetConfirm = false
                        onResetDefault()
                    },
                    modifier = Modifier.testTag("confirm_reset_button")
                ) {
                    Text(strings.confirm, fontWeight = FontWeight.Bold, color = WrongRed)
                }
            },
            dismissButton = {
                AnimatedTextButton(onClick = {
                    onButtonTap()
                    showResetConfirm = false
                }) {
                    Text(strings.cancel, color = TextDark)
                }
            }
        )
    }
}

@Composable
private fun SettingsTab(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalAppCustomization.current.resolvedPrimaryColor()
    val bgColor by animateColorAsState(
        targetValue = if (selected) accent else Color.Transparent,
        animationSpec = tween(durationMillis = 180),
        label = "settings_tab_bg"
    )
    val labelColor by animateColorAsState(
        targetValue = if (selected) accent.autoContrastContentColor() else PendingGrey,
        animationSpec = tween(durationMillis = 180),
        label = "settings_tab_text"
    )
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .interactiveBounceClickable(hoverScale = 1.03f, pressScale = 0.94f, onClick = onClick)
            .background(bgColor)
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.Bold,
            color = labelColor
        )
    }
}

@Composable
private fun StepperRow(
    label: String,
    valueText: String,
    canDecrement: Boolean,
    canIncrement: Boolean,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    decTag: String,
    incTag: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
            color = TextDark,
            modifier = Modifier.weight(1f)
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AnimatedIconButton(
                onClick = onDecrement,
                enabled = canDecrement,
                hoverHaloColor = PrimaryYellow.copy(alpha = 0.28f),
                pressHaloColor = PrimaryYellow.copy(alpha = 0.45f),
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFF1F3F6))
                    .testTag(decTag)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Remove,
                    contentDescription = "-",
                    tint = if (canDecrement) TextDark else PendingGrey
                )
            }
            Text(
                text = valueText,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = TextDark,
                textAlign = TextAlign.Center,
                modifier = Modifier.width(56.dp)
            )
            AnimatedIconButton(
                onClick = onIncrement,
                enabled = canIncrement,
                hoverHaloColor = PrimaryYellow.copy(alpha = 0.28f),
                pressHaloColor = PrimaryYellow.copy(alpha = 0.45f),
                modifier = Modifier
                    .size(48.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFF1F3F6))
                    .testTag(incTag)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "+",
                    tint = if (canIncrement) TextDark else PendingGrey
                )
            }
        }
    }
}

@Composable
private fun CutoffRow(
    grade: String,
    value: String,
    onValueChange: (String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = grade,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = TextDark,
            modifier = Modifier.width(32.dp)
        )
        OutlinedTextField(
            value = value,
            onValueChange = { raw ->
                val digitsOnly = raw.filter { it.isDigit() }.take(5)
                onValueChange(digitsOnly)
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            textStyle = MaterialTheme.typography.bodyLarge.copy(
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.End,
                color = TextDark
            ),
            modifier = Modifier
                .width(120.dp)
                .testTag("cutoff_input_$grade")
        )
    }
}

@Composable
fun LockedModeInfoModal(
    config: GameConfig,
    bestNormal: BestScore?,
    strings: UiStrings,
    onButtonTap: () -> Unit,
    onPlayNormal: () -> Unit,
    onDismiss: () -> Unit
) {
    BackHandler { onDismiss() }

    val minLettersForA = config.grades.normal.a

    ModalScrimOverlay(onDismiss = onDismiss) {
        GameCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("locked_mode_info_modal"),
            contentPadding = 22.dp
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(32.dp))
                        .background(PrimaryYellow.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = strings.unlockRequirementTitle,
                        tint = TextDark,
                        modifier = Modifier.size(32.dp)
                    )
                }

                Text(
                    text = strings.unlockRequirementTitle,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = TextDark,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = strings.unlockRequirementDesc,
                    style = MaterialTheme.typography.bodyMedium,
                    color = PendingGrey,
                    textAlign = TextAlign.Center
                )

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xFFF7F9FC))
                        .border(1.dp, SecondaryBorder, RoundedCornerShape(14.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RequirementRow(
                        label = strings.requiredModeLabel,
                        value = strings.normalMode,
                        highlightColor = BlueGradientTop
                    )
                    HorizontalDivider(color = SecondaryBorder)
                    RequirementRow(
                        label = strings.requiredGradeLabel,
                        value = "A / S",
                        highlightColor = CorrectGreen
                    )
                    HorizontalDivider(color = SecondaryBorder)
                    RequirementRow(
                        label = strings.minimumScoreLabel,
                        value = "$minLettersForA+ ${strings.lettersUnit} (${strings.accuracyMinimumHint})",
                        highlightColor = TextDark
                    )
                    if (bestNormal != null) {
                        HorizontalDivider(color = SecondaryBorder)
                        RequirementRow(
                            label = strings.yourBestProgressLabel,
                            value = "${bestNormal.grade.name} · ${bestNormal.letters} ${strings.lettersUnit}",
                            highlightColor = PendingGrey
                        )
                    }
                }

                PrimaryGameButton(
                    onClick = {
                        onButtonTap()
                        onPlayNormal()
                    },
                    minHeight = 52.dp,
                    buttonTarget = ButtonTarget.PLAY,
                    modifier = Modifier.testTag("play_normal_from_lock_button")
                ) {
                    Text(
                        text = strings.playNormalNow,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = LocalContentColor.current
                    )
                }

                SecondaryGameButton(
                    onClick = onDismiss,
                    minHeight = 48.dp,
                    modifier = Modifier.testTag("locked_info_ok_button")
                ) {
                    Text(
                        text = strings.gotIt,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                        color = LocalContentColor.current
                    )
                }
            }
        }
    }
}

@Composable
private fun RequirementRow(
    label: String,
    value: String,
    highlightColor: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = PendingGrey,
            modifier = Modifier.padding(end = 8.dp)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = highlightColor,
            textAlign = TextAlign.End
        )
    }
}

@Composable
fun ResultSharePreviewModal(
    result: GameResult,
    language: AppLanguage,
    strings: UiStrings,
    onButtonTap: () -> Unit,
    onClose: () -> Unit
) {
    BackHandler { onClose() }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var selectedFormat by remember { mutableStateOf(ShareImageFormat.STORY_9_16) }
    var previewBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isSharing by remember { mutableStateOf(false) }

    LaunchedEffect(result.runId, selectedFormat, language) {
        previewBitmap = null
        val bmp = withContext(Dispatchers.Default) {
            ResultShareImageGenerator.renderBitmap(
                context = context,
                result = result,
                language = language,
                strings = strings,
                format = selectedFormat
            )
        }
        previewBitmap = bmp
    }

    ModalScrimOverlay(onDismiss = onClose) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .systemBarsPadding()
        ) {
            val isStory = selectedFormat == ShareImageFormat.STORY_9_16
            val previewRatio = if (isStory) 9f / 16f else 1f
            // Reserve space for header, ratio toggle, stage padding, caption, and share CTA so the
            // preview stays strictly inside its slot and never overlaps neighboring controls.
            val maxPreviewHeight = (maxHeight - 296.dp).coerceIn(
                minimumValue = 176.dp,
                maximumValue = if (isStory) 304.dp else 252.dp
            )
            val maxStageInnerWidth = (maxWidth - 56.dp).coerceAtLeast(120.dp)
            val widthLimit = if (isStory) maxStageInnerWidth * 0.62f else maxStageInnerWidth * 0.82f
            val heightAtWidthLimit = widthLimit / previewRatio
            val (previewWidth, previewHeight) = if (heightAtWidthLimit <= maxPreviewHeight) {
                widthLimit to heightAtWidthLimit
            } else {
                (maxPreviewHeight * previewRatio) to maxPreviewHeight
            }

            GameCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("result_share_preview_modal"),
                contentPadding = 16.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.sharePreviewTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = TextDark
                        )
                        AnimatedIconButton(
                            onClick = onClose,
                            hoverHaloColor = TextDark.copy(alpha = 0.08f),
                            pressHaloColor = TextDark.copy(alpha = 0.16f),
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("share_preview_close_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = strings.closeDesc,
                                tint = TextDark
                            )
                        }
                    }

                    // Story (9:16) vs Square (1:1) format switcher
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFE9EDF4))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        SettingsTab(
                            label = strings.storyFormatLabel,
                            selected = isStory,
                            onClick = {
                                onButtonTap()
                                selectedFormat = ShareImageFormat.STORY_9_16
                            },
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("share_format_story")
                        )
                        SettingsTab(
                            label = strings.postFormatLabel,
                            selected = !isStory,
                            onClick = {
                                onButtonTap()
                                selectedFormat = ShareImageFormat.SQUARE_1_1
                            },
                            modifier = Modifier
                                .weight(1f)
                                .minimumInteractiveComponentSize()
                                .testTag("share_format_square")
                        )
                    }

                    // Framed preview stage keeping the exact 9:16 or 1:1 ratio clearly visible
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFFF3F5F9))
                            .border(1.dp, Color(0xFFE2E7F0), RoundedCornerShape(16.dp))
                            .padding(12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            modifier = Modifier
                                .size(width = previewWidth, height = previewHeight)
                                .testTag("share_preview_image_container"),
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFFE2E7F0),
                            shadowElevation = 6.dp
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                val bmp = previewBitmap
                                if (bmp != null) {
                                    Image(
                                        bitmap = bmp.asImageBitmap(),
                                        contentDescription = strings.sharePreviewTitle,
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    CircularProgressIndicator(
                                        color = PrimaryYellow,
                                        modifier = Modifier.size(28.dp),
                                        strokeWidth = 3.dp
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = strings.shareViaAppsHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = PendingGrey,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 4.dp)
                    )

                    PrimaryGameButton(
                        onClick = {
                            val bmp = previewBitmap
                            if (bmp != null && !isSharing) {
                                onButtonTap()
                                isSharing = true
                                scope.launch {
                                    val uri = withContext(Dispatchers.IO) {
                                        ResultShareImageGenerator.saveShareableImage(
                                            context = context,
                                            bitmap = bmp,
                                            result = result,
                                            format = selectedFormat
                                        )
                                    }
                                    isSharing = false
                                    ResultShareImageGenerator.launchShareChooser(
                                        context = context,
                                        imageUri = uri,
                                        result = result,
                                        strings = strings
                                    )
                                }
                            }
                        },
                        enabled = previewBitmap != null && !isSharing,
                        minHeight = 52.dp,
                        buttonTarget = ButtonTarget.SHARE,
                        modifier = Modifier.testTag("share_photo_action_button")
                    ) {
                        if (isSharing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = LocalContentColor.current,
                                strokeWidth = 2.5.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Share,
                                contentDescription = strings.shareNow,
                                tint = LocalContentColor.current,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = strings.shareNow,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = LocalContentColor.current
                            )
                        }
                    }
                }
            }
        }
    }
}

