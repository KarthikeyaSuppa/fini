package com.fini.presentation.richtext

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun FormattingToolbar(
    richTextState: RichTextState,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(
                MaterialTheme.colorScheme.surfaceVariant.copy(0.5f),
                RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp),
            )
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FormatButton("B",  fontWeight = FontWeight.ExtraBold,
            isActive = richTextState.isStyleActive(RichTextStyle.Bold),
            onClick = { richTextState.toggleStyle(RichTextStyle.Bold) })
        FormatButton("I",  fontStyle = FontStyle.Italic,
            isActive = richTextState.isStyleActive(RichTextStyle.Italic),
            onClick = { richTextState.toggleStyle(RichTextStyle.Italic) })
        FormatButton("U",  textDecoration = TextDecoration.Underline,
            isActive = richTextState.isStyleActive(RichTextStyle.Underline),
            onClick = { richTextState.toggleStyle(RichTextStyle.Underline) })
        FormatButton("•",  fontSize = 20,
            isActive = richTextState.isBulletListActive(),
            onClick = { richTextState.toggleBulletList() })
    }
}

@Composable
private fun FormatButton(
    label: String,
    isActive: Boolean,
    onClick: () -> Unit,
    fontWeight: FontWeight = FontWeight.SemiBold,
    fontStyle: FontStyle = FontStyle.Normal,
    textDecoration: TextDecoration = TextDecoration.None,
    fontSize: Int = 16,
) {
    val haptics = LocalHapticFeedback.current
    val bgColor by animateColorAsState(
        targetValue = if (isActive) MaterialTheme.colorScheme.primaryContainer
                      else MaterialTheme.colorScheme.surfaceVariant.copy(0.01f),
        animationSpec = tween(200), label = "fmtBg",
    )
    val textColor by animateColorAsState(
        targetValue = if (isActive) MaterialTheme.colorScheme.onPrimaryContainer
                      else MaterialTheme.colorScheme.onSurfaceVariant,
        animationSpec = tween(200), label = "fmtText",
    )
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(bgColor)
            .clickable {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label, fontSize = fontSize.sp,
            fontWeight = fontWeight, fontStyle = fontStyle,
            textDecoration = textDecoration, color = textColor,
        )
    }
}
