package com.fini.presentation.richtext

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

@Composable
fun RichTextEditor(
    richTextState: RichTextState,
    modifier: Modifier = Modifier,
    readOnly: Boolean = false,
    isEditing: Boolean = true,
    placeholder: String = "",
    minHeight: Dp = 100.dp,
    onFocusChanged: ((Boolean) -> Unit)? = null,
) {
    val borderColor by animateColorAsState(
        targetValue = if (isEditing) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline.copy(0.5f),
        animationSpec = tween(300),
        label = "rteBorder",
    )

    Card(
        modifier = modifier.fillMaxWidth().heightIn(min = minHeight),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(4.dp),
        border = BorderStroke(width = if (isEditing) 2.dp else 1.dp, color = borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Box(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
            if (richTextState.toPlainText().isEmpty() && placeholder.isNotEmpty()) {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(0.5f),
                    ),
                )
            }
            BasicTextField(
                value = richTextState.textFieldValue,
                onValueChange = { if (!readOnly) richTextState.onTextFieldValueChange(it) },
                readOnly = readOnly,
                textStyle = MaterialTheme.typography.bodyMedium.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier
                    .fillMaxWidth()
                    .onFocusChanged { onFocusChanged?.invoke(it.isFocused) },
            )
        }
    }
}
