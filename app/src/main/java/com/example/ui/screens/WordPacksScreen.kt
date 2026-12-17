package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.cloud.UiState
import com.example.cloud.WordPack
import com.example.cloud.WordPackKind
import com.example.game.UiStrings
import com.example.ui.components.AnimatedIconButton
import com.example.ui.components.AnimatedTextButton
import com.example.ui.components.GameCard
import com.example.ui.components.ModalScrimOverlay
import com.example.ui.components.PrimaryGameButton
import com.example.ui.components.SecondaryGameButton
import com.example.ui.components.interactiveBounceClickable
import com.example.ui.theme.BlueGradientTop
import com.example.ui.theme.CorrectGreen
import com.example.ui.theme.LocalAppCustomization
import com.example.ui.theme.PendingGrey
import com.example.ui.theme.PrimaryYellow
import com.example.ui.theme.SecondaryBorder
import com.example.ui.theme.TextDark
import com.example.ui.theme.TextOnBlue
import com.example.ui.theme.WrongRed
import com.example.ui.theme.autoContrastContentColor
import com.example.ui.theme.resolvedPrimaryColor

@Composable
fun WordPacksScreen(
    strings: UiStrings,
    packsState: UiState<List<WordPack>>,
    activeCustomPack: WordPack?,
    isSaving: Boolean,
    statusMessage: String?,
    onClearStatus: () -> Unit,
    onButtonTap: () -> Unit,
    onSelectBuiltIn: () -> Unit,
    onSelectPack: (WordPack) -> Unit,
    onSavePack: (editingId: String?, name: String, kind: WordPackKind, rawText: String, onDone: (String?) -> Unit) -> Unit,
    onDeletePack: (String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onBack() }

    var showEditor by remember { mutableStateOf(false) }
    var editingPack by remember { mutableStateOf<WordPack?>(null) }
    var pendingDelete by remember { mutableStateOf<WordPack?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp, vertical = 12.dp)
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
                    .testTag("word_packs_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = strings.backDesc,
                    tint = TextOnBlue,
                    modifier = Modifier.size(28.dp)
                )
            }

            Text(
                text = strings.wordPacks,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = TextOnBlue
            )

            AnimatedIconButton(
                onClick = {
                    onButtonTap()
                    onClearStatus()
                    editingPack = null
                    showEditor = true
                },
                modifier = Modifier
                    .size(48.dp)
                    .testTag("create_word_pack_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = strings.createPack,
                    tint = PrimaryYellow,
                    modifier = Modifier.size(32.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            contentPadding = PaddingValues(bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Built-in dictionary option
            item {
                val isBuiltInActive = activeCustomPack == null
                GameCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .interactiveBounceClickable(hoverScale = 1.015f, pressScale = 0.97f) {
                            onButtonTap()
                            onSelectBuiltIn()
                        }
                        .testTag("builtin_dictionary_card"),
                    contentPadding = 16.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.builtInDictionary,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = TextDark
                            )
                            Text(
                                text = strings.builtInDictionaryDesc,
                                style = MaterialTheme.typography.bodyMedium,
                                color = PendingGrey
                            )
                        }
                        if (isBuiltInActive) {
                            ActivePill(strings.activeTag)
                        } else {
                            SelectPill(strings.usePack) {
                                onButtonTap()
                                onSelectBuiltIn()
                            }
                        }
                    }
                }
            }

            when (packsState) {
                is UiState.Loading -> {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 32.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(color = PrimaryYellow)
                        }
                    }
                }
                is UiState.Error -> {
                    item {
                        GameCard(modifier = Modifier.fillMaxWidth(), contentPadding = 16.dp) {
                            Text(
                                text = packsState.message,
                                style = MaterialTheme.typography.bodyLarge,
                                color = WrongRed
                            )
                        }
                    }
                }
                is UiState.Success -> {
                    val packs = packsState.data
                    if (packs.isEmpty()) {
                        item {
                            GameCard(modifier = Modifier.fillMaxWidth(), contentPadding = 20.dp) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Text(
                                        text = strings.noPacksYet,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = PendingGrey
                                    )
                                    PrimaryGameButton(
                                        onClick = {
                                            onButtonTap()
                                            onClearStatus()
                                            editingPack = null
                                            showEditor = true
                                        }
                                    ) {
                                        Text(
                                            text = strings.createPack,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = LocalContentColor.current
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        items(packs, key = { it.id }) { pack ->
                            val isSelected = activeCustomPack?.id == pack.id
                            val kind = pack.resolvedKind()
                            GameCard(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .interactiveBounceClickable(hoverScale = 1.015f, pressScale = 0.97f) {
                                        onButtonTap()
                                        onSelectPack(pack)
                                    }
                                    .testTag("word_pack_card_${pack.id}"),
                                contentPadding = 16.dp
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            modifier = Modifier.weight(1f),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (kind == WordPackKind.CODE) Icons.Rounded.Code else Icons.Rounded.TextFields,
                                                contentDescription = kind.name,
                                                tint = BlueGradientTop,
                                                modifier = Modifier.size(22.dp)
                                            )
                                            Text(
                                                text = pack.name,
                                                style = MaterialTheme.typography.titleMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = TextDark,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }

                                        if (isSelected) {
                                            ActivePill(strings.activeTag)
                                        } else {
                                            SelectPill(strings.usePack) {
                                                onButtonTap()
                                                onSelectPack(pack)
                                            }
                                        }
                                    }

                                    val preview = pack.items.take(3).joinToString(" · ")
                                    Text(
                                        text = "${pack.items.size} · $preview",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = PendingGrey,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        AnimatedIconButton(
                                            onClick = {
                                                onButtonTap()
                                                onClearStatus()
                                                editingPack = pack
                                                showEditor = true
                                            },
                                            hoverHaloColor = TextDark.copy(alpha = 0.08f),
                                            pressHaloColor = TextDark.copy(alpha = 0.16f),
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Edit,
                                                contentDescription = strings.editPack,
                                                tint = TextDark
                                            )
                                        }
                                        AnimatedIconButton(
                                            onClick = {
                                                onButtonTap()
                                                pendingDelete = pack
                                            },
                                            hoverHaloColor = WrongRed.copy(alpha = 0.10f),
                                            pressHaloColor = WrongRed.copy(alpha = 0.20f),
                                            modifier = Modifier.size(48.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Delete,
                                                contentDescription = strings.deleteLabel,
                                                tint = WrongRed
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditor) {
        WordPackEditorModal(
            strings = strings,
            initial = editingPack,
            isSaving = isSaving,
            errorMessage = statusMessage,
            onButtonTap = onButtonTap,
            onSave = { name, kind, rawText ->
                onSavePack(editingPack?.id, name, kind, rawText) { savedId ->
                    if (savedId != null) {
                        showEditor = false
                        editingPack = null
                    }
                }
            },
            onClose = {
                onClearStatus()
                showEditor = false
                editingPack = null
            }
        )
    }

    pendingDelete?.let { pack ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = {
                Text(
                    text = strings.deletePackConfirm,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )
            },
            confirmButton = {
                AnimatedTextButton(onClick = {
                    val id = pack.id
                    pendingDelete = null
                    onDeletePack(id)
                }) {
                    Text(strings.deleteLabel, fontWeight = FontWeight.Bold, color = WrongRed)
                }
            },
            dismissButton = {
                AnimatedTextButton(onClick = {
                    onButtonTap()
                    pendingDelete = null
                }) {
                    Text(strings.cancel, color = TextDark)
                }
            }
        )
    }
}

@Composable
private fun ActivePill(label: String) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(CorrectGreen.copy(alpha = 0.14f))
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = label,
            tint = CorrectGreen,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = CorrectGreen
        )
    }
}

@Composable
private fun SelectPill(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .interactiveBounceClickable(hoverScale = 1.06f, pressScale = 0.92f, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        val accent = LocalAppCustomization.current.resolvedPrimaryColor()
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(accent)
                .padding(horizontal = 14.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = accent.autoContrastContentColor()
            )
        }
    }
}

@Composable
private fun WordPackEditorModal(
    strings: UiStrings,
    initial: WordPack?,
    isSaving: Boolean,
    errorMessage: String?,
    onButtonTap: () -> Unit,
    onSave: (name: String, kind: WordPackKind, rawText: String) -> Unit,
    onClose: () -> Unit
) {
    BackHandler { onClose() }

    var name by remember(initial) { mutableStateOf(initial?.name ?: "") }
    var kind by remember(initial) { mutableStateOf(initial?.resolvedKind() ?: WordPackKind.WORDS) }
    var itemsText by remember(initial) { mutableStateOf(initial?.items?.joinToString("\n") ?: "") }

    ModalScrimOverlay(onDismiss = onClose) {
        GameCard(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("word_pack_editor_modal"),
            contentPadding = 18.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (initial == null) strings.createPack else strings.editPack,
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

                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 50) name = it },
                    label = { Text(strings.packNameLabel) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pack_name_input")
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFF1F3F6))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    KindChip(
                        label = strings.wordsKindLabel,
                        selected = kind == WordPackKind.WORDS,
                        onClick = {
                            onButtonTap()
                            kind = WordPackKind.WORDS
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pack_kind_words")
                    )
                    KindChip(
                        label = strings.codeKindLabel,
                        selected = kind == WordPackKind.CODE,
                        onClick = {
                            onButtonTap()
                            kind = WordPackKind.CODE
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("pack_kind_code")
                    )
                }

                OutlinedTextField(
                    value = itemsText,
                    onValueChange = { itemsText = it },
                    label = { Text(strings.itemsInputLabel) },
                    placeholder = { Text(strings.itemsInputHint, fontSize = 13.sp) },
                    minLines = 5,
                    maxLines = 8,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("pack_items_input")
                )

                if (errorMessage != null) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = WrongRed
                    )
                }

                PrimaryGameButton(
                    onClick = { onSave(name, kind, itemsText) },
                    enabled = !isSaving,
                    modifier = Modifier.testTag("pack_save_button")
                ) {
                    if (isSaving) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = LocalContentColor.current,
                            strokeWidth = 2.5.dp
                        )
                    } else {
                        Text(
                            text = strings.save,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = LocalContentColor.current
                        )
                    }
                }

                SecondaryGameButton(onClick = onClose) {
                    Text(
                        text = strings.cancel,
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
private fun KindChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalAppCustomization.current.resolvedPrimaryColor()
    val bgColor by animateColorAsState(
        targetValue = if (selected) accent else Color.Transparent,
        animationSpec = tween(durationMillis = 180),
        label = "kind_chip_bg"
    )
    val labelColor by animateColorAsState(
        targetValue = if (selected) accent.autoContrastContentColor() else PendingGrey,
        animationSpec = tween(durationMillis = 180),
        label = "kind_chip_text"
    )
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .interactiveBounceClickable(hoverScale = 1.03f, pressScale = 0.94f, onClick = onClick)
            .background(bgColor)
            .border(
                width = if (selected) 0.dp else 1.dp,
                color = if (selected) Color.Transparent else SecondaryBorder,
                shape = RoundedCornerShape(10.dp)
            )
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = labelColor
        )
    }
}
