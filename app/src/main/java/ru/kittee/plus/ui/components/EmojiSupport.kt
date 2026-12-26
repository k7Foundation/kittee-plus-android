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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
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
fun rememberMarkdownVisualTransformation(style: TextStyle): VisualTransformation {
    val emojiFamily = LocalEmojiFontFamily.current
    val colors = MaterialTheme.colorScheme
    val baseFontSize = if (style.fontSize.isSpecified) style.fontSize else 16.sp
    return remember(emojiFamily, baseFontSize, colors.primary, colors.surfaceContainerHighest, colors.onSurfaceVariant) {
        VisualTransformation { text ->
            TransformedText(
                text = markdownPreviewAnnotated(
                    text = text.text,
                    baseFontSize = baseFontSize,
                    emojiFamily = emojiFamily,
                    linkColor = colors.primary,
                    codeBackground = colors.surfaceContainerHighest,
                    mutedColor = colors.onSurfaceVariant
                ),
                offsetMapping = OffsetMapping.Identity
            )
        }
    }
}

private fun markdownPreviewAnnotated(
    text: String,
    baseFontSize: TextUnit,
    emojiFamily: FontFamily,
    linkColor: Color,
    codeBackground: Color,
    mutedColor: Color
): AnnotatedString {
    val emojiStyled = AnnotatedString(text).withEmojiStyle(emojiFamily, baseFontSize)
    return buildAnnotatedString {
        append(emojiStyled)
        val headingRegex = Regex("""^(#{1,6})\s+""")
        val quoteRegex = Regex("""^>\s?""")
        val listRegex = Regex("""^(?:[-*+]|\d+[.)])\s+(?:\[[ xX]\]\s+)?""")
        var inCode = false
        var lineStart = 0
        while (lineStart <= text.length) {
            val lineEnd = text.indexOf('\n', lineStart).let { if (it < 0) text.length else it }
            val line = text.substring(lineStart, lineEnd)
            val trimmed = line.trimStart()
            val leading = line.length - trimmed.length
            val contentStart = lineStart + leading
            if (trimmed.startsWith("```")) {
                inCode = !inCode
                addStyle(SpanStyle(fontFamily = FontFamily.Monospace, color = mutedColor), lineStart, lineEnd)
            } else if (inCode) {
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
                                fontSize = if (baseFontSize.isSpecified) baseFontSize * factor else baseFontSize
                            ),
                            markerEnd,
                            lineEnd
                        )
                    }
                    quoteRegex.containsMatchIn(trimmed) -> {
                        val marker = quoteRegex.find(trimmed)?.value.orEmpty()
                        val markerLen = marker.length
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
                    start = lineStart,
                    end = lineEnd,
                    addStyle = { from, to, style -> addStyle(style, from, to) },
                    linkColor = linkColor,
                    codeBackground = codeBackground,
                    mutedColor = mutedColor
                )
            }
            if (lineEnd >= text.length) break
            lineStart = lineEnd + 1
        }
    }
}

private fun isPreviewHorizontalRule(line: String): Boolean {
    val compact = line.replace(" ", "").replace("\t", "")
    return compact.length >= 3 &&
        (compact.all { it == '-' } || compact.all { it == '*' } || compact.all { it == '_' })
}

private fun applyInlinePreviewStyles(
    text: String,
    start: Int,
    end: Int,
    addStyle: (Int, Int, SpanStyle) -> Unit,
    linkColor: Color,
    codeBackground: Color,
    mutedColor: Color
) {
    fun stylePair(open: String, close: String, style: SpanStyle, allowEmpty: Boolean = false) {
        var i = start
        while (i + open.length <= end) {
            if (text.startsWith(open, i) && (i == start || text[i - 1] != open[0])) {
                val contentStart = i + open.length
                val closeIndex = text.indexOf(close, contentStart)
                if (closeIndex in contentStart until end && (allowEmpty || closeIndex > contentStart)) {
                    addStyle(i, contentStart, SpanStyle(color = mutedColor))
                    addStyle(contentStart, closeIndex, style)
                    addStyle(closeIndex, closeIndex + close.length, SpanStyle(color = mutedColor))
                    i = closeIndex + close.length
                    continue
                }
            }
            i++
        }
    }

    // Ссылки [текст](url)
    var i = start
    while (i < end) {
        if (text[i] == '[') {
            val closeBracket = text.indexOf(']', i + 1)
            if (closeBracket in (i + 1) until end && closeBracket + 1 < end && text[closeBracket + 1] == '(') {
                val closeParen = text.indexOf(')', closeBracket + 2)
                if (closeParen in (closeBracket + 2) until end) {
                    addStyle(i, i + 1, SpanStyle(color = mutedColor))
                    addStyle(
                        i + 1,
                        closeBracket,
                        SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline)
                    )
                    addStyle(closeBracket, closeParen + 1, SpanStyle(color = mutedColor))
                    i = closeParen + 1
                    continue
                }
            }
        }
        i++
    }

    stylePair("**", "**", SpanStyle(fontWeight = FontWeight.Bold))
    stylePair("__", "__", SpanStyle(fontWeight = FontWeight.Bold))
    stylePair("~~", "~~", SpanStyle(textDecoration = TextDecoration.LineThrough))
    stylePair("`", "`", SpanStyle(fontFamily = FontFamily.Monospace, background = codeBackground))

    // Одиночный *курсив* / _курсив_ (не трогаем уже обработанные ** и __).
    var j = start
    while (j < end) {
        val ch = text[j]
        if ((ch == '*' || ch == '_') &&
            (j == start || text[j - 1] != ch) &&
            (j + 1 >= end || text[j + 1] != ch) &&
            j + 1 < end && !text[j + 1].isWhitespace()
        ) {
            val close = text.indexOf(ch, j + 1)
            if (close in (j + 1) until end && (close + 1 >= end || text[close + 1] != ch) && close > j + 1) {
                addStyle(j, j + 1, SpanStyle(color = mutedColor))
                addStyle(j + 1, close, SpanStyle(fontStyle = FontStyle.Italic))
                addStyle(close, close + 1, SpanStyle(color = mutedColor))
                j = close + 1
                continue
            }
        }
        j++
    }
}
