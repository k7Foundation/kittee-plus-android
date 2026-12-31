/*
 * Kittee Plus Android client
 * Copyright (C) 2026 Kittee Foundation
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */

package ru.kittee.plus.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.isSpecified
import androidx.compose.ui.unit.sp
import ru.kittee.plus.ui.theme.LocalEmojiFontFamily

/** Эмодзи чуть крупнее основного текста, чтобы цветные глифы читались выразительнее. */
const val EMOJI_FONT_SCALE = 1.12f

/**
 * Символы, которые могут отображаться как цветные эмодзи. Часть из них
 * (например, ❤, ☝, ☺) по умолчанию имеют текстовое представление и без
 * явного эмодзи-шрифта рисуются тёмным монохромным глифом системного шрифта.
 */
private fun isEmojiBase(codePoint: Int): Boolean =
    codePoint in 0x1F000..0x1FAFF ||
        codePoint in 0x2600..0x27BF ||
        codePoint in 0x2300..0x23FF ||
        codePoint in 0x2B00..0x2BFF ||
        codePoint in 0x25A0..0x25FF ||
        codePoint in 0x2190..0x21FF ||
        codePoint == 0x203C || codePoint == 0x2049 ||
        codePoint == 0x2122 || codePoint == 0x2139 ||
        codePoint == 0x24C2 || codePoint == 0x2934 || codePoint == 0x2935 ||
        codePoint == 0x3030 || codePoint == 0x303D ||
        codePoint == 0x3297 || codePoint == 0x3299 ||
        codePoint == 0x00A9 || codePoint == 0x00AE

private fun isKeycapBase(codePoint: Int): Boolean =
    codePoint == 0x23 || codePoint == 0x2A || codePoint in 0x30..0x39

private fun isEmojiModifier(codePoint: Int): Boolean =
    codePoint in 0x1F3FB..0x1F3FF ||
        codePoint in 0x1F9B0..0x1F9B3 ||
        codePoint in 0xE0020..0xE007F

private fun hasKeycapSuffix(text: CharSequence, after: Int): Boolean {
    var i = after
    while (i < text.length) {
        val cp = Character.codePointAt(text, i)
        if (cp == 0xFE0F || cp == 0xFE0E) {
            i += Character.charCount(cp)
            continue
        }
        return cp == 0x20E3
    }
    return false
}

/** Диапазоны [IntRange] с эмодзи-последовательностями (включая ZWJ, скинтоны и keycap). */
internal fun emojiRanges(text: CharSequence): List<IntRange> {
    val ranges = mutableListOf<IntRange>()
    var i = 0
    while (i < text.length) {
        val cp = Character.codePointAt(text, i)
        val startEmoji = isEmojiBase(cp) || (isKeycapBase(cp) && hasKeycapSuffix(text, i + Character.charCount(cp)))
        if (!startEmoji) {
            i += Character.charCount(cp)
            continue
        }
        val start = i
        var j = i + Character.charCount(cp)
        var joinNext = false
        while (j < text.length) {
            val next = Character.codePointAt(text, j)
            when {
                next == 0xFE0F || next == 0xFE0E || next == 0x20E3 -> {
                    j += Character.charCount(next)
                    joinNext = false
                }
                isEmojiModifier(next) -> {
                    j += Character.charCount(next)
                    joinNext = false
                }
                next == 0x200D -> {
                    j += Character.charCount(next)
                    joinNext = true
                }
                joinNext && isEmojiBase(next) -> {
                    j += Character.charCount(next)
                    joinNext = false
                }
                else -> break
            }
        }
        // Не захватываем висящий ZWJ без следующего эмодзи.
        while (j > start && text[j - 1] == '\u200D') j--
        if (j > start) ranges += start until j
        i = j.coerceAtLeast(i + Character.charCount(cp))
    }
    return ranges
}

/**
 * Принудительно рисует эмодзи встроенным цветным шрифтом (Noto Color Emoji
 * или Noto 3D Emoji) и немного увеличивает их относительно базового кегля.
 */
fun AnnotatedString.withEmojiStyle(
    emojiFontFamily: FontFamily,
    baseFontSize: TextUnit
): AnnotatedString {
    if (emojiFontFamily == FontFamily.Default || text.isEmpty()) return this
    val ranges = emojiRanges(text)
    if (ranges.isEmpty()) return this
    val emojiSize = if (baseFontSize.isSpecified) baseFontSize * EMOJI_FONT_SCALE else TextUnit.Unspecified
    return buildAnnotatedString {
        append(this@withEmojiStyle)
        ranges.forEach { range ->
            val spanStyle = if (emojiSize.isSpecified) {
                SpanStyle(fontFamily = emojiFontFamily, fontSize = emojiSize)
            } else {
                SpanStyle(fontFamily = emojiFontFamily)
            }
            addStyle(spanStyle, range.first, range.last + 1)
        }
    }
}

@Composable
fun rememberEmojiStyled(text: String, style: TextStyle): AnnotatedString {
    val emojiFamily = LocalEmojiFontFamily.current
    return remember(text, emojiFamily, style.fontSize) {
        AnnotatedString(text).withEmojiStyle(emojiFamily, style.fontSize)
    }
}

@Composable
fun rememberEmojiStyled(text: AnnotatedString, style: TextStyle): AnnotatedString {
    val emojiFamily = LocalEmojiFontFamily.current
    return remember(text, emojiFamily, style.fontSize) {
        text.withEmojiStyle(emojiFamily, style.fontSize)
    }
}

/**
 * VisualTransformation для редактора: поле ввода само показывает форматирование
 * Markdown (заголовки, жирный, курсив, зачёркнутый, код, ссылки, списки, цитаты)
 * и цветные увеличенные эмодзи, оставаясь обычным редактируемым полем.
 */
@Composable
fun rememberMarkdownVisualTransformation(style: TextStyle, selection: TextRange): VisualTransformation {
    val emojiFamily = LocalEmojiFontFamily.current
    val boldFamily = MaterialTheme.typography.titleLarge.fontFamily ?: FontFamily.Default
    val colors = MaterialTheme.colorScheme
    val baseFontSize = if (style.fontSize.isSpecified) style.fontSize else 16.sp
    return remember(emojiFamily, boldFamily, baseFontSize, selection, colors.primary, colors.surfaceContainerHighest, colors.onSurfaceVariant) {
        VisualTransformation { text ->
            markdownPreview(
                text = text.text,
                boldFamily = boldFamily,
                selection = selection,
                baseFontSize = baseFontSize,
                emojiFamily = emojiFamily,
                linkColor = colors.primary,
                codeBackground = colors.surfaceContainerHighest,
                mutedColor = colors.onSurfaceVariant
            )
        }
    }
}

internal fun markdownPreview(
    text: String,
    boldFamily: FontFamily,
    selection: TextRange,
    baseFontSize: TextUnit,
    emojiFamily: FontFamily,
    linkColor: Color,
    codeBackground: Color,
    mutedColor: Color
): TransformedText {
    val projection = MarkdownProjection(text)
    val styled = buildAnnotatedString {
        append(text)
        val headingRegex = Regex("""^(#{1,6})\s+""")
        val quoteRegex = Regex("""^>\s?""")
        val listRegex = Regex("""^(?:[-*+]|\d+[.)])\s+(?:\[[ xX]\]\s+)?""")
        var codeStart = -1
        var lineStart = 0
        while (lineStart <= text.length) {
            val lineEnd = text.indexOf('\n', lineStart).let { if (it < 0) text.length else it }
            val line = text.substring(lineStart, lineEnd)
            val trimmed = line.trimStart()
            val leading = line.length - trimmed.length
            val contentStart = lineStart + leading
            if (trimmed.startsWith("```")) {
                if (codeStart < 0) {
                    codeStart = lineStart
                    addStyle(SpanStyle(color = mutedColor), lineStart, lineEnd)
                } else {
                    projection.hide(codeStart, text.indexOf('\n', codeStart) + 1, openingMarker = true)
                    projection.hide((lineStart - 1).coerceAtLeast(codeStart), lineEnd, openingMarker = false)
                    codeStart = -1
                }
            } else if (codeStart >= 0) {
                addStyle(
                    SpanStyle(fontFamily = FontFamily.Monospace, background = codeBackground),
                    lineStart,
                    lineEnd
                )
            } else {
                val heading = headingRegex.find(trimmed)
                when {
                    heading != null -> {
                        val markerEnd = contentStart + heading.value.length
                        addStyle(
                            SpanStyle(color = mutedColor, fontWeight = FontWeight.Bold),
                            contentStart,
                            markerEnd
                        )
                        projection.hide(contentStart, markerEnd, openingMarker = true)
                        val level = heading.groupValues[1].length
                        val factor = when (level) {
                            1 -> 1.35f
                            2 -> 1.25f
                            3 -> 1.16f
                            4 -> 1.10f
                            else -> 1.05f
                        }
                        addStyle(
                            SpanStyle(
                                fontWeight = FontWeight.Bold,
                                fontFamily = boldFamily,
                                fontSize = if (baseFontSize.isSpecified) baseFontSize * factor else baseFontSize
                            ),
                            markerEnd,
                            lineEnd
                        )
                    }
                    quoteRegex.containsMatchIn(trimmed) -> {
                        val marker = quoteRegex.find(trimmed)?.value.orEmpty()
                        val markerLen = marker.length
                        projection.replace(contentStart, '▎')
                        addStyle(
                            SpanStyle(color = linkColor, fontWeight = FontWeight.Bold),
                            contentStart,
                            (contentStart + markerLen).coerceAtMost(lineEnd)
                        )
                        addStyle(
                            SpanStyle(fontStyle = FontStyle.Italic, color = mutedColor),
                            (contentStart + markerLen).coerceAtMost(lineEnd),
                            lineEnd
                        )
                    }
                    isPreviewHorizontalRule(trimmed) -> {
                        addStyle(SpanStyle(color = mutedColor), lineStart, lineEnd)
                    }
                    else -> {
                        val listMarker = listRegex.find(trimmed)
                        if (listMarker != null) {
                            val marker = listMarker.value.trimEnd()
                            val glyph = when {
                                marker.endsWith("[ ]") -> '☐'
                                marker.endsWith("[x]", ignoreCase = true) -> '☑'
                                marker.first() in "-*+" -> '•'
                                else -> null
                            }
                            if (glyph != null) {
                                projection.replace(contentStart, glyph)
                                projection.hide(contentStart + 1, contentStart + marker.length, openingMarker = true)
                            }
                            addStyle(
                                SpanStyle(color = linkColor, fontWeight = FontWeight.Bold),
                                contentStart,
                                (contentStart + listMarker.value.length).coerceAtMost(lineEnd)
                            )
                        }
                    }
                }
                applyInlinePreviewStyles(
                    text = text,
                    projection = projection,
                    selection = selection,
                    start = contentStart + (heading?.value?.length ?: listRegex.find(trimmed)?.value?.length ?: 0),
                    end = lineEnd,
                    addStyle = { from, to, style ->
                        val resolved = if (style.fontWeight == FontWeight.Bold) style.copy(fontFamily = boldFamily) else style
                        addStyle(resolved, from, to)
                    },
                    linkColor = linkColor,
                    codeBackground = codeBackground,
                    mutedColor = mutedColor
                )
            }
            if (lineEnd >= text.length) break
            lineStart = lineEnd + 1
        }
    }
    return projection.render(styled.withEmojiStyle(emojiFamily, baseFontSize))
}

private fun isPreviewHorizontalRule(line: String): Boolean {
    val compact = line.replace(" ", "").replace("\t", "")
    return compact.length >= 3 &&
        (compact.all { it == '-' } || compact.all { it == '*' } || compact.all { it == '_' })
}

private fun applyInlinePreviewStyles(
    text: String,
    projection: MarkdownProjection,
    selection: TextRange,
    start: Int,
    end: Int,
    addStyle: (Int, Int, SpanStyle) -> Unit,
    linkColor: Color,
    codeBackground: Color,
    mutedColor: Color,
    depth: Int = 0
) {
    var i = start
    while (i < end) {
        if (text[i] == '\\') {
            i += 2
            continue
        }
        if (text[i] == '[') {
            val labelEnd = text.indexOf("](", i + 1)
            if (labelEnd in (i + 2) until end) {
                val urlEnd = text.indexOf(')', labelEnd + 2)
                if (urlEnd in (labelEnd + 3) until end) {
                    addStyle(i + 1, labelEnd, SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline))
                    // Keep the URL editable when the link tool has placed the caret there.
                    if (selection.start in (labelEnd + 1)..urlEnd) {
                        addStyle(labelEnd, urlEnd + 1, SpanStyle(color = mutedColor))
                    } else {
                        projection.hide(i, i + 1, openingMarker = true)
                        projection.hide(labelEnd, urlEnd + 1, openingMarker = false)
                    }
                    i = urlEnd + 1
                    continue
                }
            }
        }
        val marker = when {
            text.startsWith("***", i) -> "***"
            text.startsWith("**", i) -> "**"
            text.startsWith("__", i) -> "__"
            text.startsWith("~~", i) -> "~~"
            text[i] == '`' -> "`"
            text[i] == '*' -> "*"
            text[i] == '_' && (i == start || !text[i - 1].isLetterOrDigit()) -> "_"
            else -> { i++; continue }
        }
        val inner = i + marker.length
        val close = text.indexOf(marker, inner)
        if (close !in (inner + 1) until end || close + marker.length > end ||
            (marker != "`" && text.substring(inner, close).isBlank())
        ) {
            i = inner
            continue
        }
        val style = when (marker) {
            "***" -> SpanStyle(fontWeight = FontWeight.Bold, fontStyle = FontStyle.Italic)
            "**", "__" -> SpanStyle(fontWeight = FontWeight.Bold)
            "~~" -> SpanStyle(textDecoration = TextDecoration.LineThrough)
            "`" -> SpanStyle(fontFamily = FontFamily.Monospace, background = codeBackground)
            else -> SpanStyle(fontStyle = FontStyle.Italic)
        }
        projection.hide(i, inner, openingMarker = true)
        projection.hide(close, close + marker.length, openingMarker = false)
        addStyle(inner, close, style)
        if (marker != "`" && depth < 6) {
            applyInlinePreviewStyles(
                text, projection, selection, inner, close, addStyle,
                linkColor, codeBackground, mutedColor, depth + 1
            )
        }
        i = close + marker.length
    }
}
