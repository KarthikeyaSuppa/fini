package com.fini.presentation.main

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backspace
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.fini.domain.model.Category
import com.fini.domain.model.TransactionType
import com.fini.presentation.manual.ManualEntryScreen
import com.fini.presentation.manual.ManualEntryViewModel
import com.fini.presentation.theme.FiniGreenAccent
import com.fini.presentation.theme.FiniGreenSoft
import com.fini.presentation.theme.FiniLabelSm
import com.fini.presentation.theme.FiniRoseAccent
import com.fini.presentation.theme.FiniSpringBouncy
import com.fini.presentation.theme.FiniSpringSnappy
import com.fini.presentation.theme.FiniTextSecondary
import com.fini.presentation.theme.FiniTextTertiary
import com.fini.presentation.theme.FiniTitleSm
import com.fini.presentation.theme.GeistMonoFontFamily
import com.fini.presentation.theme.GlassCard
import com.fini.presentation.theme.LocalIsDark

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddTransactionSheet(
    onDismiss: () -> Unit,
    onMoreDetails: () -> Unit,
    viewModel: ManualEntryViewModel = hiltViewModel(),
) {
    val categories by viewModel.categories.collectAsState()
    var isSpent by remember { mutableStateOf(true) }
    var selectedCategoryId by remember { mutableStateOf("") }
    var amountDigits by remember { mutableStateOf("") }
    var noteText by remember { mutableStateOf("") }
    var showMoreDetails by remember { mutableStateOf(false) }
    var showManageCategories by remember { mutableStateOf(false) }

    LaunchedEffect(categories) {
        if (selectedCategoryId.isEmpty() && categories.isNotEmpty()) {
            selectedCategoryId = categories.first().id
        }
    }

    val amountDisplay = buildAmountString(amountDigits, isSpent)
    val amountColor = if (isSpent) FiniRoseAccent else FiniGreenSoft

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(16.dp))

        // Drag handle
        Box(
            modifier = Modifier
                .width(36.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(Color.White.copy(alpha = 0.20f)),
        )

        Spacer(Modifier.height(20.dp))

        // Spent / Earned segmented toggle
        SpentEarnedToggle(isSpent = isSpent, onToggle = { isSpent = it })

        Spacer(Modifier.height(24.dp))

        // Big amount display
        AnimatedContent(targetState = amountDisplay, label = "amountDisplay") { display ->
            Text(
                text = display,
                fontSize = 52.sp,
                fontFamily = GeistMonoFontFamily,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = (-2.2).sp,
                color = amountColor,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        Spacer(Modifier.height(20.dp))

        // Category chips horizontal scroll
        CategoryChipsRow(
            categories = categories,
            selectedId = selectedCategoryId,
            onSelect = { selectedCategoryId = it },
        )

        Spacer(Modifier.height(8.dp))

        // Manage categories link
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Text(
                "Manage categories",
                style = FiniLabelSm,
                color = FiniGreenSoft.copy(alpha = 0.7f),
                modifier = Modifier.clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) { showManageCategories = true },
            )
        }

        Spacer(Modifier.height(8.dp))

        // Note field
        OutlinedTextField(
            value = noteText,
            onValueChange = { noteText = it },
            placeholder = { Text("Add a note (optional)", color = FiniTextTertiary, fontSize = 13.sp) },
            modifier = Modifier.fillMaxWidth().height(48.dp),
            shape = RoundedCornerShape(14.dp),
            maxLines = 1,
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f),
                unfocusedContainerColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f),
                focusedBorderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.22f),
                unfocusedBorderColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f),
                focusedTextColor = MaterialTheme.colorScheme.onSurface,
                unfocusedTextColor = MaterialTheme.colorScheme.onSurface,
            ),
        )

        Spacer(Modifier.height(12.dp))

        // Numeric keypad
        NumericKeypad(
            onDigit = { d ->
                if (amountDigits.length < 9) amountDigits += d
            },
            onBackspace = {
                if (amountDigits.isNotEmpty()) amountDigits = amountDigits.dropLast(1)
            },
            onDecimal = {
                if (!amountDigits.contains('.') && amountDigits.length < 8) {
                    amountDigits += if (amountDigits.isEmpty()) "0." else "."
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )

        Spacer(Modifier.height(16.dp))

        // More details link
        Text(
            text = "More details (notes, date, tags)",
            style = FiniLabelSm,
            color = FiniTextTertiary,
            modifier = Modifier
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                ) { showMoreDetails = true },
        )

        Spacer(Modifier.height(12.dp))

        // Save button
        val canSave = amountDigits.isNotBlank() &&
            amountDigits.trimEnd('.') != "0" &&
            selectedCategoryId.isNotEmpty()
        val haptics = androidx.compose.ui.platform.LocalHapticFeedback.current
        SaveTransactionButton(
            enabled = canSave,
            onClick = {
                val amount = amountDigits.toDoubleOrNull() ?: return@SaveTransactionButton
                if (amount <= 0) return@SaveTransactionButton
                haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)
                viewModel.save(
                    amount = amount,
                    type = if (isSpent) TransactionType.DEBIT else TransactionType.CREDIT,
                    categoryId = selectedCategoryId,
                    merchant = "",
                    description = noteText,
                    dateMs = System.currentTimeMillis(),
                    color = null,
                )
                onDismiss()
            },
        )

        Spacer(Modifier.height(24.dp))
    }

    // Full-form ManualEntryScreen as nested sheet
    if (showMoreDetails) {
        ModalBottomSheet(
            onDismissRequest = { showMoreDetails = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
            scrimColor = Color.Black.copy(alpha = 0.58f),
            dragHandle = null,
        ) {
            ManualEntryScreen()
        }
    }

    if (showManageCategories) {
        ModalBottomSheet(
            onDismissRequest = { showManageCategories = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.97f),
            dragHandle = null,
        ) {
            com.fini.presentation.categories.CategoriesScreen()
        }
    }
}

private fun buildAmountString(digits: String, isSpent: Boolean): String {
    val prefix = if (isSpent) "−₹" else "+₹"
    if (digits.isEmpty()) return "${prefix}0"
    return prefix + digits
}

// ── SpentEarnedToggle ─────────────────────────────────────────────────────────

@Composable
private fun SpentEarnedToggle(isSpent: Boolean, onToggle: (Boolean) -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 14.dp) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            listOf(true to "Spent", false to "Earned").forEach { (value, label) ->
                val selected = isSpent == value
                val bg = if (selected) {
                    if (value) FiniRoseAccent.copy(alpha = 0.22f) else FiniGreenAccent.copy(alpha = 0.22f)
                } else {
                    Color.Transparent
                }
                val border = if (selected) {
                    if (value) FiniRoseAccent.copy(alpha = 0.55f) else FiniGreenAccent.copy(alpha = 0.55f)
                } else {
                    Color.Transparent
                }
                val textColor = if (selected) {
                    if (value) FiniRoseAccent else FiniGreenSoft
                } else {
                    FiniTextSecondary
                }

                val interactionSource = remember { MutableInteractionSource() }
                val isPressed by interactionSource.collectIsPressedAsState()
                val scale by animateFloatAsState(
                    targetValue = if (isPressed) 0.94f else 1f,
                    animationSpec = FiniSpringBouncy,
                    label = "toggleScale$label",
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        }
                        .clip(RoundedCornerShape(10.dp))
                        .background(bg)
                        .border(1.dp, border, RoundedCornerShape(10.dp))
                        .clickable(interactionSource = interactionSource, indication = null) { onToggle(value) }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(label, style = FiniTitleSm, color = textColor)
                }
            }
        }
    }
}

// ── CategoryChipsRow ──────────────────────────────────────────────────────────

@Composable
private fun CategoryChipsRow(
    categories: List<Category>,
    selectedId: String,
    onSelect: (String) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        categories.forEach { category ->
            CategoryChip(
                category = category,
                selected = selectedId == category.id,
                onClick = { onSelect(category.id) },
            )
        }
    }
}

@Composable
private fun CategoryChip(
    category: Category,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1f,
        animationSpec = FiniSpringBouncy,
        label = "catChipScale${category.id}",
    )
    val chipShape = RoundedCornerShape(14.dp)
    val catColor = runCatching { Color(android.graphics.Color.parseColor(category.colorHex)) }
        .getOrDefault(FiniGreenAccent)
    val bgBrush = if (selected) {
        Brush.horizontalGradient(listOf(catColor.copy(alpha = 0.30f), catColor.copy(alpha = 0.18f)))
    } else {
        null
    }
    val dark = LocalIsDark.current
    val bgColor = if (selected) {
        Color.Transparent
    } else if (dark) {
        Color.White.copy(alpha = 0.06f)
    } else {
        Color.Black.copy(alpha = 0.05f)
    }
    val borderColor = if (selected) {
        catColor.copy(alpha = 0.55f)
    } else if (dark) {
        Color.White.copy(alpha = 0.12f)
    } else {
        Color.Black.copy(alpha = 0.12f)
    }

    Box(
        modifier = Modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .then(
                if (selected) {
                    Modifier.shadow(
                        elevation = 4.dp,
                        shape = chipShape,
                        ambientColor = catColor.copy(alpha = 0.25f),
                        spotColor = catColor.copy(alpha = 0.15f),
                    )
                } else {
                    Modifier
                },
            )
            .clip(chipShape)
            .then(if (bgBrush != null) Modifier.background(bgBrush) else Modifier.background(bgColor))
            .border(1.dp, borderColor, chipShape)
            .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(category.icon, fontSize = 16.sp)
            Text(
                text = category.name,
                style = FiniLabelSm,
                color = if (selected) (if (dark) Color.White else catColor) else FiniTextSecondary,
                maxLines = 1,
            )
        }
    }
}

// ── NumericKeypad ─────────────────────────────────────────────────────────────

@Composable
private fun NumericKeypad(
    onDigit: (String) -> Unit,
    onBackspace: () -> Unit,
    onDecimal: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val rows: List<List<KeypadKey>> = listOf(
        listOf(KeypadKey.Digit("1"), KeypadKey.Digit("2"), KeypadKey.Digit("3")),
        listOf(KeypadKey.Digit("4"), KeypadKey.Digit("5"), KeypadKey.Digit("6")),
        listOf(KeypadKey.Digit("7"), KeypadKey.Digit("8"), KeypadKey.Digit("9")),
        listOf(KeypadKey.Decimal, KeypadKey.Digit("0"), KeypadKey.Backspace),
    )

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(10.dp)) {
        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                row.forEach { key ->
                    KeypadButton(
                        key = key,
                        onDigit = onDigit,
                        onBackspace = onBackspace,
                        onDecimal = onDecimal,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

private sealed interface KeypadKey {
    data class Digit(val value: String) : KeypadKey
    object Decimal : KeypadKey
    object Backspace : KeypadKey
}

@Composable
private fun KeypadButton(
    key: KeypadKey,
    onDigit: (String) -> Unit,
    onBackspace: () -> Unit,
    onDecimal: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.90f else 1f,
        animationSpec = FiniSpringSnappy,
        label = "keypadScale",
    )
    val shape = RoundedCornerShape(20.dp)
    val isDark = LocalIsDark.current
    val keyBg = if (isDark) Color.White.copy(alpha = 0.04f) else Color.Black.copy(alpha = 0.04f)
    val keyBorder = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.08f)

    Box(
        modifier = modifier
            .height(56.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clip(shape)
            .background(keyBg)
            .border(1.dp, keyBorder, shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
            ) {
                when (key) {
                    is KeypadKey.Digit -> onDigit(key.value)
                    KeypadKey.Backspace -> onBackspace()
                    KeypadKey.Decimal -> onDecimal()
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        when (key) {
            is KeypadKey.Digit -> Text(
                text = key.value,
                fontSize = 22.sp,
                fontFamily = GeistMonoFontFamily,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
            )
            KeypadKey.Backspace -> Icon(
                imageVector = Icons.Default.Backspace,
                contentDescription = "Backspace",
                tint = FiniTextSecondary,
                modifier = Modifier.size(22.dp),
            )
            KeypadKey.Decimal -> Text(
                text = ".",
                fontSize = 22.sp,
                fontFamily = GeistMonoFontFamily,
                fontWeight = FontWeight.SemiBold,
                color = FiniTextSecondary,
            )
        }
    }
}

// ── SaveTransactionButton ─────────────────────────────────────────────────────

@Composable
private fun SaveTransactionButton(enabled: Boolean, onClick: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = FiniSpringBouncy,
        label = "saveBtnScale",
    )
    val bgAlpha by animateFloatAsState(
        targetValue = if (enabled) 1f else 0.38f,
        animationSpec = FiniSpringSnappy,
        label = "saveBtnAlpha",
    )
    val shape = RoundedCornerShape(18.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(56.dp)
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = bgAlpha
            }
            .clip(shape)
            .background(
                Brush.horizontalGradient(
                    listOf(FiniGreenAccent, Color(0xFF16A34A)),
                ),
            )
            .then(
                if (enabled) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onClick,
                    )
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "Save transaction",
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
            letterSpacing = (-0.2).sp,
        )
    }
}
