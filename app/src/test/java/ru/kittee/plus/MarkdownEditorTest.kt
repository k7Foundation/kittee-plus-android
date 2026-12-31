/*
 * Kittee Plus Android client
 * Copyright (C) 2026 Kittee Foundation
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */

package ru.kittee.plus

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.sp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.kittee.plus.ui.components.markdownPreview
import ru.kittee.plus.ui.components.normalizeMarkdownEdit
import ru.kittee.plus.ui.components.toggleWrap

class MarkdownEditorTest {
    private fun preview(text: String, caret: Int = text.length) = markdownPreview(
        text, FontFamily.SansSerif, TextRange(caret), 16.sp, FontFamily.Default,
        Color.Blue, Color.Gray, Color.DarkGray
    )

    @Test
    fun stylesTextWithoutPresentingMarkup() {
        val result = preview("## Привет\n**Kittee** *Plus* ~~123~~ `x`")
        assertEquals("Привет\nKittee Plus 123 x", result.text.text)
        assertTrue(result.text.spanStyles.any { it.start == 7 && it.end == 13 && it.item.fontWeight == FontWeight.Bold })
    }

    @Test
    fun selectionStaysInsideDelimitersAndPreservesEmoji() {
        val result = preview("**Я😺**!")
        assertEquals("Я😺!", result.text.text)
        assertEquals(2, result.offsetMapping.transformedToOriginal(0))
        assertEquals(5, result.offsetMapping.transformedToOriginal(3))
        for (offset in 0..result.text.length) {
            val original = result.offsetMapping.transformedToOriginal(offset)
            assertEquals(offset, result.offsetMapping.originalToTransformed(original))
        }
    }

    @Test
    fun incompleteMarkupAndCodeStayLiteral() {
        assertEquals("**abc", preview("**abc").text.text)
        assertEquals("**abc**", preview("`**abc**`").text.text)
        assertEquals("**abc**", preview("```\n**abc**\n```").text.text)
        assertEquals("my_test_name", preview("my_test_name").text.text)
    }

    @Test
    fun toolbarTogglesTheSelectedContent() {
        val original = TextFieldValue("Hi Я", TextRange(3, 4))
        val bold = toggleWrap(original, "**", "**", "text")
        assertEquals("Hi **Я**", bold.text)
        assertEquals("Hi Я", preview(bold.text).text.text)
        assertEquals(original, toggleWrap(bold, "**", "**", "text"))
        val deleted = TextFieldValue("Hi ****", TextRange(5))
        assertEquals("Hi ", normalizeMarkdownEdit(bold, deleted).text)
    }

    @Test
    fun newlineLeavesBoldMarkersOnThePreviousLine() {
        val original = TextFieldValue("**Kittee**", TextRange(8))
        val next = normalizeMarkdownEdit(original, TextFieldValue("**Kittee\n**", TextRange(9)))
        assertEquals("**Kittee**\n", next.text)
        assertEquals(TextRange(next.text.length), next.selection)
        assertEquals("Kittee\n", preview(next.text).text.text)
    }

    @Test
    fun combinesStylesAndLists() {
        assertEquals("Привет", preview("***Привет***").text.text)
        assertEquals("• One\n☑ Two", preview("- One\n- [x] Two").text.text)
        assertEquals("A B C", preview("**A ~~B~~ C**").text.text)
    }

    @Test
    fun showsLinkDestinationDuringEditing() {
        val source = "[Kittee](https://example.org)"
        assertEquals("Kittee", preview(source).text.text)
        assertTrue(preview(source, source.length - 1).text.text.contains("https://example.org"))
    }

    @Test
    fun mapsEveryCaretPositionDuringTyping() {
        val source = "# Title\n- [ ] **Hi**\n> *a*\n```\n1\n```\n[go](url)"
        for (end in 0..source.length) {
            val result = preview(source.take(end))
            val offsets = result.offsetMapping
            val forward = (0..end).map { offsets.originalToTransformed(it) }
            val reverse = (0..result.text.length).map { offsets.transformedToOriginal(it) }
            assertTrue(forward.all { it in 0..result.text.length })
            assertTrue(reverse.all { it in 0..end })
            assertEquals(forward.sorted(), forward)
            assertEquals(reverse.sorted(), reverse)
        }
    }
}
