/*
 * Kittee Plus Android client
 * Copyright (C) 2026 Kittee Foundation
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */

package ru.kittee.plus.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.isSpecified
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

/** VisualTransformation для текстовых полей: эмодзи в поле ввода тоже цветные и чуть крупнее. */
@Composable
fun rememberEmojiVisualTransformation(baseFontSize: TextUnit): VisualTransformation {
    val emojiFamily = LocalEmojiFontFamily.current
    return remember(emojiFamily, baseFontSize) {
        VisualTransformation { text ->
            TransformedText(
                text = AnnotatedString(text.text).withEmojiStyle(emojiFamily, baseFontSize),
                offsetMapping = OffsetMapping.Identity
            )
        }
    }
}
