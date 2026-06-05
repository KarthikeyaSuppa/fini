package com.fini.presentation.richtext

import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration

enum class RichTextStyle(
    val tag: String,
    val spanStyle: SpanStyle,
) {
    Bold("BOLD", SpanStyle(fontWeight = FontWeight.Bold)),
    Italic("ITALIC", SpanStyle(fontStyle = FontStyle.Italic)),
    Underline("UNDERLINE", SpanStyle(textDecoration = TextDecoration.Underline));

    companion object {
        fun fromTag(tag: String): RichTextStyle? = entries.find { it.tag == tag }
    }
}
