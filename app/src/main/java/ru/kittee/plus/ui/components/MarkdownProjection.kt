/*
 * Kittee Plus Android client
 * Copyright (C) 2026 Kittee Foundation
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */

package ru.kittee.plus.ui.components

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText

/** Keep the original Markdown for editing and publishing. Compose offsets count UTF-16 units. */
internal class MarkdownProjection(private val source: String) {
    private val hidden = BooleanArray(source.length)
    private val opening = BooleanArray(source.length)
    private val display = source.toCharArray()

    fun hide(start: Int, end: Int, openingMarker: Boolean) {
        hidden.fill(true, start, end)
        opening.fill(openingMarker, start, end)
    }

    fun replace(index: Int, glyph: Char) {
        display[index] = glyph
    }

    fun render(styled: AnnotatedString): TransformedText {
        val forward = IntArray(source.length + 1)
        val reverse = IntArray(source.length + 1)
        var shown = 0
        for (index in source.indices) {
            if (!hidden[index]) {
                display[shown] = display[index]
                shown++
                reverse[shown] = index + 1
            } else if (opening[index]) {
                // A tap before formatted text belongs after its opening delimiter.
                reverse[shown] = index + 1
            }
            forward[index + 1] = shown
        }
        val preview = buildAnnotatedString {
            append(display.concatToString(0, shown))
            for (span in styled.spanStyles) {
                val from = forward[span.start]
                val to = forward[span.end]
                if (from < to) addStyle(span.item, from, to)
            }
        }
        return TransformedText(preview, object : OffsetMapping {
            override fun originalToTransformed(offset: Int) = forward[offset]
            override fun transformedToOriginal(offset: Int) = reverse[offset]
        })
    }
}
