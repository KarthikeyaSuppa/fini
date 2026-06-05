package com.fini.presentation.richtext

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.TextFieldValue

data class StyleRange(val start: Int, val end: Int, val style: RichTextStyle)

class RichTextState {

    var textFieldValue by mutableStateOf(TextFieldValue(""))
        private set

    val styleRanges = mutableStateListOf<StyleRange>()
    val bulletLines = mutableStateListOf<Int>()

    var activeStyles by mutableStateOf(setOf<RichTextStyle>())
        private set

    private var isInternalUpdate = false

    fun setFromMarkdown(markdown: String) {
        val parsed = MarkdownParser.parseToAnnotatedString(markdown)
        styleRanges.clear()
        for (style in RichTextStyle.entries) {
            parsed.getStringAnnotations(style.tag, 0, parsed.length).forEach { ann ->
                styleRanges.add(StyleRange(ann.start, ann.end, style))
            }
        }
        bulletLines.clear()
        parsed.text.split("\n").forEachIndexed { idx, line ->
            if (line.startsWith("•  ") || line.startsWith("• ")) bulletLines.add(idx)
        }
        isInternalUpdate = true
        textFieldValue = TextFieldValue(
            annotatedString = buildStyledText(parsed.text),
            selection = TextRange(parsed.length),
        )
        isInternalUpdate = false
        activeStyles = emptySet()
    }

    fun toMarkdown(): String {
        val text = textFieldValue.text
        if (text.isEmpty()) return ""
        val lines = text.split("\n")
        val result = StringBuilder()
        var charOffset = 0
        lines.forEachIndexed { lineIndex, line ->
            val lineStart = charOffset
            val lineEnd = charOffset + line.length
            val isBullet = lineIndex in bulletLines
            val displayContent = if (isBullet && (line.startsWith("•  ") || line.startsWith("• "))) {
                val prefix = if (line.startsWith("•  ")) "•  " else "• "
                line.removePrefix(prefix)
            } else line
            val contentStart = if (isBullet && (line.startsWith("•  ") || line.startsWith("• ")))
                lineStart + (line.length - displayContent.length) else lineStart
            if (isBullet) result.append("- ")
            result.append(buildLineWithMarkdown(displayContent, contentStart))
            if (lineIndex < lines.lastIndex) result.append("\n")
            charOffset = lineEnd + 1
        }
        return result.toString()
    }

    fun toPlainText(): String = textFieldValue.text

    fun onTextFieldValueChange(newValue: TextFieldValue) {
        if (isInternalUpdate) return
        val oldText = textFieldValue.text
        val newText = newValue.text
        if (oldText != newText) {
            val lengthDiff = newText.length - oldText.length
            if (lengthDiff > 0) {
                val insertPos = findInsertionPoint(oldText, newText, newValue.selection)
                adjustRangesForInsertion(insertPos, lengthDiff)
                adjustBulletLinesForInsertion(oldText, newText, insertPos, lengthDiff)
                if (activeStyles.isNotEmpty()) {
                    for (style in activeStyles) {
                        styleRanges.add(StyleRange(insertPos, insertPos + lengthDiff, style))
                    }
                    mergeOverlappingRanges()
                }
            } else if (lengthDiff < 0) {
                val deleteLen = -lengthDiff
                val deletePos = findDeletionPoint(oldText, newText, newValue.selection)
                adjustRangesForDeletion(deletePos, deleteLen)
                adjustBulletLinesForDeletion(oldText, newText, deletePos, deleteLen)
            }
        }
        isInternalUpdate = true
        textFieldValue = TextFieldValue(
            annotatedString = buildStyledText(newText),
            selection = newValue.selection,
            composition = newValue.composition,
        )
        isInternalUpdate = false
        updateActiveStylesFromCursor()
    }

    fun toggleStyle(style: RichTextStyle) {
        val selection = textFieldValue.selection
        if (selection.collapsed) {
            activeStyles = if (style in activeStyles) activeStyles - style else activeStyles + style
        } else {
            val start = selection.min
            val end = selection.max
            if (hasStyleInRange(style, start, end)) removeStyleFromRange(style, start, end)
            else { styleRanges.add(StyleRange(start, end, style)); mergeOverlappingRanges() }
            isInternalUpdate = true
            textFieldValue = TextFieldValue(
                annotatedString = buildStyledText(textFieldValue.text),
                selection = selection,
                composition = textFieldValue.composition,
            )
            isInternalUpdate = false
        }
    }

    fun toggleBulletList() {
        val text = textFieldValue.text
        val cursorPos = textFieldValue.selection.start.coerceIn(0, text.length)
        val lineIndex = text.substring(0, cursorPos).count { it == '\n' }
        val lines = text.split("\n")
        if (lineIndex >= lines.size) return
        val lineStart = lines.take(lineIndex).sumOf { it.length + 1 }
        val currentLine = lines[lineIndex]
        if (lineIndex in bulletLines) {
            bulletLines.remove(lineIndex)
            val newText = if (currentLine.startsWith("•  "))
                text.substring(0, lineStart) + currentLine.removePrefix("•  ") + text.substring(lineStart + currentLine.length)
            else text
            val prefixLen = if (currentLine.startsWith("•  ")) 3 else 0
            if (prefixLen > 0) adjustRangesForDeletion(lineStart, prefixLen)
            val newCursor = (cursorPos - prefixLen).coerceIn(0, newText.length)
            isInternalUpdate = true
            textFieldValue = TextFieldValue(buildStyledText(newText), TextRange(newCursor))
            isInternalUpdate = false
        } else {
            bulletLines.add(lineIndex)
            val bulletPrefix = "•  "
            val newText = text.substring(0, lineStart) + bulletPrefix + currentLine + text.substring(lineStart + currentLine.length)
            adjustRangesForInsertion(lineStart, bulletPrefix.length)
            val newCursor = (cursorPos + bulletPrefix.length).coerceIn(0, newText.length)
            isInternalUpdate = true
            textFieldValue = TextFieldValue(buildStyledText(newText), TextRange(newCursor))
            isInternalUpdate = false
        }
    }

    fun isStyleActive(style: RichTextStyle): Boolean = style in activeStyles
    fun isBulletListActive(): Boolean {
        val text = textFieldValue.text
        val cursorPos = textFieldValue.selection.start.coerceIn(0, text.length)
        return text.substring(0, cursorPos).count { it == '\n' } in bulletLines
    }

    private fun buildStyledText(text: String): AnnotatedString = buildAnnotatedString {
        append(text)
        for (range in styleRanges) {
            val s = range.start.coerceIn(0, text.length)
            val e = range.end.coerceIn(0, text.length)
            if (s < e) {
                addStyle(range.style.spanStyle, s, e)
                addStringAnnotation(range.style.tag, "", s, e)
            }
        }
    }

    private fun findInsertionPoint(oldText: String, newText: String, selection: TextRange): Int =
        (selection.start - (newText.length - oldText.length)).coerceIn(0, oldText.length)

    private fun findDeletionPoint(oldText: String, newText: String, selection: TextRange): Int =
        selection.start.coerceIn(0, newText.length)

    private fun adjustRangesForInsertion(insertPos: Int, insertLen: Int) {
        val adjusted = styleRanges.map { r ->
            when {
                r.end <= insertPos -> r
                r.start >= insertPos -> r.copy(start = r.start + insertLen, end = r.end + insertLen)
                else -> r.copy(end = r.end + insertLen)
            }
        }
        styleRanges.clear(); styleRanges.addAll(adjusted)
    }

    private fun adjustRangesForDeletion(deletePos: Int, deleteLen: Int) {
        val deleteEnd = deletePos + deleteLen
        val adjusted = styleRanges.mapNotNull { r ->
            when {
                r.end <= deletePos -> r
                r.start >= deleteEnd -> r.copy(start = r.start - deleteLen, end = r.end - deleteLen)
                r.start >= deletePos && r.end <= deleteEnd -> null
                r.start < deletePos && r.end <= deleteEnd -> r.copy(end = deletePos)
                r.start >= deletePos && r.end > deleteEnd -> r.copy(start = deletePos, end = r.end - deleteLen)
                else -> r.copy(end = r.end - deleteLen)
            }
        }.filter { it.start < it.end }
        styleRanges.clear(); styleRanges.addAll(adjusted)
    }

    private fun adjustBulletLinesForInsertion(oldText: String, newText: String, insertPos: Int, insertLen: Int) {
        val newlines = newText.substring(insertPos, insertPos + insertLen).count { it == '\n' }
        if (newlines == 0) return
        val insertLineIndex = oldText.substring(0, insertPos.coerceIn(0, oldText.length)).count { it == '\n' }
        val adjusted = bulletLines.map { if (it > insertLineIndex) it + newlines else it }
        bulletLines.clear(); bulletLines.addAll(adjusted)
    }

    private fun adjustBulletLinesForDeletion(oldText: String, newText: String, deletePos: Int, deleteLen: Int) {
        val newlines = oldText.substring(deletePos, (deletePos + deleteLen).coerceIn(0, oldText.length)).count { it == '\n' }
        if (newlines == 0) return
        val deleteLineIndex = oldText.substring(0, deletePos.coerceIn(0, oldText.length)).count { it == '\n' }
        val adjusted = bulletLines.mapNotNull { li ->
            when {
                li <= deleteLineIndex -> li
                li > deleteLineIndex + newlines -> li - newlines
                else -> null
            }
        }
        bulletLines.clear(); bulletLines.addAll(adjusted)
    }

    private fun hasStyleInRange(style: RichTextStyle, start: Int, end: Int): Boolean {
        val sorted = styleRanges.filter { it.style == style }.sortedBy { it.start }
        if (sorted.isEmpty()) return false
        var covered = start
        for (r in sorted) {
            if (r.start > covered) return false
            if (r.end > covered) covered = r.end
            if (covered >= end) return true
        }
        return covered >= end
    }

    private fun removeStyleFromRange(style: RichTextStyle, start: Int, end: Int) {
        val toRemove = mutableListOf<StyleRange>()
        val toAdd = mutableListOf<StyleRange>()
        for (r in styleRanges) {
            if (r.style != style || r.end <= start || r.start >= end) continue
            toRemove.add(r)
            if (r.start < start) toAdd.add(r.copy(end = start))
            if (r.end > end) toAdd.add(r.copy(start = end))
        }
        styleRanges.removeAll(toRemove); styleRanges.addAll(toAdd)
    }

    private fun mergeOverlappingRanges() {
        for (style in RichTextStyle.entries) {
            val matching = styleRanges.filter { it.style == style }.sortedBy { it.start }
            if (matching.size <= 1) continue
            val merged = mutableListOf<StyleRange>()
            var current = matching[0]
            for (i in 1 until matching.size) {
                val next = matching[i]
                current = if (next.start <= current.end) current.copy(end = maxOf(current.end, next.end))
                           else { merged.add(current); next }
            }
            merged.add(current)
            styleRanges.removeAll { it.style == style }; styleRanges.addAll(merged)
        }
    }

    private fun updateActiveStylesFromCursor() {
        val selection = textFieldValue.selection
        if (!selection.collapsed) return
        val pos = selection.start
        if (pos <= 0) return
        activeStyles = styleRanges.filter { pos > it.start && pos <= it.end }.map { it.style }.toSet()
    }

    private fun buildLineWithMarkdown(content: String, globalOffset: Int): String {
        if (content.isEmpty()) return ""
        data class SR(val start: Int, val end: Int, val styles: Set<RichTextStyle>)
        val boundaries = mutableSetOf(0, content.length)
        for (r in styleRanges) {
            val s = (r.start - globalOffset).coerceIn(0, content.length)
            val e = (r.end - globalOffset).coerceIn(0, content.length)
            if (s < e) { boundaries.add(s); boundaries.add(e) }
        }
        val sortedB = boundaries.sorted()
        val segments = (0 until sortedB.size - 1).mapNotNull { i ->
            val segStart = sortedB[i]; val segEnd = sortedB[i + 1]
            if (segStart >= segEnd) return@mapNotNull null
            val styles = styleRanges.filter {
                val s = (it.start - globalOffset).coerceIn(0, content.length)
                val e = (it.end - globalOffset).coerceIn(0, content.length)
                s <= segStart && e >= segEnd
            }.map { it.style }.toSet()
            SR(segStart, segEnd, styles)
        }
        val result = StringBuilder()
        for (seg in segments) {
            val text = content.substring(seg.start, seg.end)
            val hasBold = RichTextStyle.Bold in seg.styles
            val hasItalic = RichTextStyle.Italic in seg.styles
            val hasUnderline = RichTextStyle.Underline in seg.styles
            when {
                hasBold && hasItalic -> result.append("***").append(text).append("***")
                hasBold              -> result.append("**").append(text).append("**")
                hasItalic            -> result.append("*").append(text).append("*")
                hasUnderline         -> result.append("__").append(text).append("__")
                else                 -> result.append(text)
            }
        }
        return result.toString()
    }
}
