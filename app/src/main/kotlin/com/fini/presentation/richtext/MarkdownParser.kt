package com.fini.presentation.richtext

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.buildAnnotatedString

object MarkdownParser {

    const val BULLET_TAG = "BULLET"

    fun parseToAnnotatedString(markdown: String): AnnotatedString {
        return buildAnnotatedString {
            val lines = markdown.split("\n")
            lines.forEachIndexed { lineIndex, line ->
                val isBullet = line.startsWith("- ")
                val contentLine = if (isBullet) line.removePrefix("- ") else line

                if (isBullet) {
                    val startOffset = length
                    append("•  ")
                    parseInlineStyles(this, contentLine)
                    addStringAnnotation(BULLET_TAG, "true", startOffset, length)
                } else {
                    parseInlineStyles(this, contentLine)
                }

                if (lineIndex < lines.lastIndex) append("\n")
            }
        }
    }

    fun toMarkdown(annotatedString: AnnotatedString): String {
        val text = annotatedString.text
        if (text.isEmpty()) return ""
        val lines = text.split("\n")
        val result = StringBuilder()
        var charOffset = 0
        lines.forEachIndexed { lineIndex, line ->
            val lineStart = charOffset
            val lineEnd = charOffset + line.length
            val isBullet = annotatedString.getStringAnnotations(BULLET_TAG, lineStart, lineEnd).isNotEmpty()
            val displayLine = if (isBullet && line.startsWith("•  ")) line.removePrefix("•  ")
                              else if (isBullet && line.startsWith("• ")) line.removePrefix("• ")
                              else line
            if (isBullet) result.append("- ")
            val lineContentStart = if (isBullet) lineStart + (line.length - displayLine.length) else lineStart
            result.append(buildLineMarkdown(annotatedString, displayLine, lineContentStart))
            if (lineIndex < lines.lastIndex) result.append("\n")
            charOffset = lineEnd + 1
        }
        return result.toString()
    }

    private fun parseInlineStyles(builder: AnnotatedString.Builder, text: String) {
        var i = 0
        while (i < text.length) {
            when {
                text.startsWith("***", i) -> {
                    val end = text.indexOf("***", i + 3)
                    if (end != -1) {
                        val content = text.substring(i + 3, end)
                        val s = builder.length
                        builder.append(content)
                        builder.addStyle(RichTextStyle.Bold.spanStyle, s, builder.length)
                        builder.addStringAnnotation(RichTextStyle.Bold.tag, "", s, builder.length)
                        builder.addStyle(RichTextStyle.Italic.spanStyle, s, builder.length)
                        builder.addStringAnnotation(RichTextStyle.Italic.tag, "", s, builder.length)
                        i = end + 3
                    } else { builder.append(text[i]); i++ }
                }
                text.startsWith("__", i) -> {
                    val end = text.indexOf("__", i + 2)
                    if (end != -1) {
                        val content = text.substring(i + 2, end)
                        val s = builder.length
                        builder.append(content)
                        builder.addStyle(RichTextStyle.Underline.spanStyle, s, builder.length)
                        builder.addStringAnnotation(RichTextStyle.Underline.tag, "", s, builder.length)
                        i = end + 2
                    } else { builder.append(text[i]); i++ }
                }
                text.startsWith("**", i) -> {
                    val end = text.indexOf("**", i + 2)
                    if (end != -1) {
                        val content = text.substring(i + 2, end)
                        val s = builder.length
                        builder.append(content)
                        builder.addStyle(RichTextStyle.Bold.spanStyle, s, builder.length)
                        builder.addStringAnnotation(RichTextStyle.Bold.tag, "", s, builder.length)
                        i = end + 2
                    } else { builder.append(text[i]); i++ }
                }
                text.startsWith("*", i) -> {
                    val end = text.indexOf("*", i + 1)
                    if (end != -1) {
                        val content = text.substring(i + 1, end)
                        val s = builder.length
                        builder.append(content)
                        builder.addStyle(RichTextStyle.Italic.spanStyle, s, builder.length)
                        builder.addStringAnnotation(RichTextStyle.Italic.tag, "", s, builder.length)
                        i = end + 1
                    } else { builder.append(text[i]); i++ }
                }
                else -> { builder.append(text[i]); i++ }
            }
        }
    }

    private fun buildLineMarkdown(
        annotatedString: AnnotatedString,
        displayText: String,
        globalOffset: Int,
    ): String {
        if (displayText.isEmpty()) return ""
        data class SR(val start: Int, val end: Int, val style: RichTextStyle)
        val ranges = mutableListOf<SR>()
        for (style in RichTextStyle.entries) {
            annotatedString.getStringAnnotations(style.tag, globalOffset, globalOffset + displayText.length)
                .forEach { ann ->
                    val s = (ann.start - globalOffset).coerceIn(0, displayText.length)
                    val e = (ann.end - globalOffset).coerceIn(0, displayText.length)
                    if (s < e) ranges.add(SR(s, e, style))
                }
        }
        if (ranges.isEmpty()) return displayText
        data class RK(val start: Int, val end: Int)
        val grouped = ranges.groupBy { RK(it.start, it.end) }
        val result = StringBuilder()
        var pos = 0
        for (key in grouped.keys.sortedBy { it.start }) {
            if (key.start > pos) result.append(displayText.substring(pos, key.start))
            val styles = grouped[key]!!.map { it.style }.toSet()
            val content = displayText.substring(key.start, key.end)
            val hasBold = RichTextStyle.Bold in styles
            val hasItalic = RichTextStyle.Italic in styles
            val hasUnderline = RichTextStyle.Underline in styles
            when {
                hasBold && hasItalic -> result.append("***").append(content).append("***")
                hasBold              -> result.append("**").append(content).append("**")
                hasItalic            -> result.append("*").append(content).append("*")
                hasUnderline         -> result.append("__").append(content).append("__")
                else                 -> result.append(content)
            }
            pos = key.end
        }
        if (pos < displayText.length) result.append(displayText.substring(pos))
        return result.toString()
    }
}
