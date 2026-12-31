/*
 * Kittee Plus Android client
 * Copyright (C) 2026 Kittee Foundation
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */

package ru.kittee.plus.ui.components

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.FormatItalic
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.HorizontalRule
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.StrikethroughS
import androidx.compose.material.icons.rounded.TableChart
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Title
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import ru.kittee.plus.R
import ru.kittee.plus.ui.i18n.tr

/**
 * WYSIWYG-редактор постов: само поле ввода одновременно служит и редактором,
 * и предпросмотром (отдельная плашка предпросмотра не нужна). Сверху —
 * панель форматирования на нативных M3-кнопках с Rounded-иконками.
 *
 * Введённый текст хранится как Markdown и отправляется на сервер в поле `body`;
 * сервер сам рендерит его в безопасный `body_html`.
 */
@Composable
fun WysiwygEditor(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    minLines: Int = 4,
    maxLines: Int = 8,
    markdownEnabled: Boolean = true,
    attachment: (@Composable () -> Unit)? = null
) {
    val focus = remember { FocusRequester() }
    var fieldValue by remember { mutableStateOf(TextFieldValue(value, TextRange(value.length))) }

    LaunchedEffect(value) {
        if (value != fieldValue.text) {
            fieldValue = fieldValue.copy(
                text = value,
                selection = TextRange(value.length)
            )
        }
    }

    fun update(newValue: TextFieldValue) {
        val next = if (markdownEnabled) normalizeMarkdownEdit(fieldValue, newValue) else newValue
        fieldValue = next
        if (next.text != value) onValueChange(next.text)
    }

    fun applyEdit(transform: (TextFieldValue) -> TextFieldValue) {
        focus.requestFocus()
        update(transform(fieldValue))
    }

    val placeholderText = tr(R.string.wysiwyg_placeholder_text)

    @Composable
    fun FormattingTools() {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(if (attachment == null) 6.dp else 0.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FormatButton(
                flat = attachment != null,
                icon = Icons.Rounded.FormatBold,
                description = tr(R.string.wysiwyg_bold),
                onClick = { applyEdit { toggleWrap(it, "**", "**", placeholderText) } }
            )
            FormatButton(
                flat = attachment != null,
                icon = Icons.Rounded.FormatItalic,
                description = tr(R.string.wysiwyg_italic),
                onClick = { applyEdit { toggleWrap(it, "*", "*", placeholderText) } }
            )
            FormatButton(
                flat = attachment != null,
                icon = Icons.Rounded.StrikethroughS,
                description = tr(R.string.wysiwyg_strikethrough),
                onClick = { applyEdit { toggleWrap(it, "~~", "~~", placeholderText) } }
            )
            FormatButton(
                flat = attachment != null,
                icon = Icons.Rounded.Code,
                description = tr(R.string.wysiwyg_code),
                onClick = { applyEdit { toggleWrap(it, "`", "`", placeholderText) } }
            )
            FormatButton(
                flat = attachment != null,
                icon = Icons.Rounded.Terminal,
                description = tr(R.string.wysiwyg_code_block),
                onClick = {
                    applyEdit { toggleWrap(it, "```\n", "\n```", placeholderText) }
                }
            )
            FormatButton(
                flat = attachment != null,
                icon = Icons.Rounded.Title,
                description = tr(R.string.wysiwyg_heading),
                onClick = { applyEdit { cycleHeading(it) } }
            )
            FormatButton(
                flat = attachment != null,
                icon = Icons.Rounded.FormatQuote,
                description = tr(R.string.wysiwyg_quote),
                onClick = { applyEdit { prefixCurrentLine(it, "> ") } }
            )
            FormatButton(
                flat = attachment != null,
                icon = Icons.AutoMirrored.Rounded.FormatListBulleted,
                description = tr(R.string.wysiwyg_list),
                onClick = { applyEdit { prefixCurrentLine(it, "- ") } }
            )
            FormatButton(
                flat = attachment != null,
                icon = Icons.Rounded.FormatListNumbered,
                description = tr(R.string.wysiwyg_numbered_list),
                onClick = { applyEdit { prefixCurrentLine(it, "1. ") } }
            )
            FormatButton(
                flat = attachment != null,
                icon = Icons.Rounded.Checklist,
                description = tr(R.string.wysiwyg_checklist),
                onClick = { applyEdit { prefixCurrentLine(it, "- [ ] ") } }
            )
            FormatButton(
                flat = attachment != null,
                icon = Icons.Rounded.Link,
                description = tr(R.string.wysiwyg_link),
                onClick = { applyEdit { insertLink(it, placeholderText) } }
            )
            FormatButton(
                flat = attachment != null,
                icon = Icons.Rounded.TableChart,
                description = tr(R.string.wysiwyg_table),
                onClick = { applyEdit { insertTable(it) } }
            )
            FormatButton(
                flat = attachment != null,
                icon = Icons.Rounded.HorizontalRule,
                description = tr(R.string.wysiwyg_divider),
                onClick = { applyEdit { insertBlock(it, "\n---\n") } }
            )
        }
    }

    val fieldStyle = if (attachment == null) LocalTextStyle.current else MaterialTheme.typography.bodyLarge
    val markdownPreview = if (markdownEnabled) {
        rememberMarkdownVisualTransformation(fieldStyle, fieldValue.selection)
    } else VisualTransformation.None
    Column(modifier = modifier.fillMaxWidth()) {
        if (attachment != null) {
            BasicTextField(
                value = fieldValue,
                onValueChange = ::update,
                textStyle = fieldStyle.copy(color = MaterialTheme.colorScheme.onSurface),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                visualTransformation = markdownPreview,
                modifier = Modifier.weight(1f).fillMaxWidth().focusRequester(focus).padding(horizontal = 8.dp, vertical = 12.dp),
                decorationBox = { input ->
                    Box {
                        if (fieldValue.text.isEmpty()) {
                            Text(placeholder, style = fieldStyle, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        input()
                    }
                }
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Row(verticalAlignment = Alignment.CenterVertically) {
                attachment()
                if (markdownEnabled) FormattingTools()
            }
            return@Column
        }
        if (markdownEnabled) {
            FormattingTools()
            Spacer(Modifier.height(8.dp))
        }
        OutlinedTextField(
            value = fieldValue,
            onValueChange = ::update,
            placeholder = { Text(placeholder) },
            minLines = minLines,
            maxLines = maxLines,
            shape = MaterialTheme.shapes.large,
            textStyle = fieldStyle,
            visualTransformation = markdownPreview,
            modifier = Modifier.fillMaxWidth().focusRequester(focus)
        )
    }
}

@Composable
private fun FormatButton(
    flat: Boolean,
    icon: ImageVector,
    description: String,
    onClick: () -> Unit
) {
    if (flat) {
        IconButton(onClick = onClick) {
            Icon(icon, contentDescription = description, modifier = Modifier.size(22.dp))
        }
        return
    }
    FilledTonalIconButton(
        onClick = onClick,
        modifier = Modifier.size(40.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            modifier = Modifier.size(20.dp)
        )
    }
}

private val inlineDelimiters = listOf("***", "**", "__", "~~", "`", "*", "_")

internal fun normalizeMarkdownEdit(previous: TextFieldValue, edited: TextFieldValue): TextFieldValue {
    if (!edited.selection.collapsed) return edited
    val caret = edited.selection.start
    val removed = previous.text.length - edited.text.length
    // The visible end of a styled line maps to the position before its closing marker.
    // Move a new paragraph outside the span so the preceding line keeps its formatting.
    if (removed == -1 && caret > 0 && edited.text[caret - 1] == '\n' &&
        previous.selection.collapsed && previous.selection.start == caret - 1
    ) {
        val at = caret - 1
        val lineStart = previous.text.lastIndexOf('\n', at - 1) + 1
        for (marker in inlineDelimiters) {
            val end = at + marker.length
            if (!previous.text.startsWith(marker, at) ||
                (end < previous.text.length && previous.text[end] != '\n')) continue
            val open = previous.text.lastIndexOf(marker, at - marker.length - 1)
            if (open >= lineStart) {
                return TextFieldValue(
                    previous.text.replaceRange(end, end, "\n"),
                    selection = TextRange(end + 1)
                )
            }
        }
    }
    if (removed <= 0) return edited
    if (previous.text.removeRange(caret, caret + removed) != edited.text) return edited
    val left = edited.text.take(caret)
    val right = edited.text.drop(caret)
    val delimiter = inlineDelimiters
        .firstOrNull { left.endsWith(it) && right.startsWith(it) } ?: return edited
    val start = caret - delimiter.length
    return TextFieldValue(edited.text.removeRange(start, caret + delimiter.length), TextRange(start))
}

internal fun toggleWrap(
    value: TextFieldValue,
    prefix: String,
    suffix: String,
    placeholder: String,
): TextFieldValue {
    val text = value.text
    val start = value.selection.min.coerceIn(0, text.length)
    val end = value.selection.max.coerceIn(0, text.length)
    val selected = text.substring(start, end)
    val before = text.substring(0, start)
    val after = text.substring(end)

    // The preview hides delimiters, so the selection normally covers just the styled text.
    if (before.endsWith(prefix) && after.startsWith(suffix) &&
        (prefix != "*" || (!before.endsWith("**") && !after.startsWith("**")))
    ) {
        val innerStart = start - prefix.length
        return TextFieldValue(
            text = before.dropLast(prefix.length) + selected + after.drop(suffix.length),
            selection = TextRange(innerStart, innerStart + selected.length)
        )
    }

    if (selected.startsWith(prefix) && selected.endsWith(suffix) &&
        selected.length >= prefix.length + suffix.length
    ) {
        val inner = selected.substring(prefix.length, selected.length - suffix.length)
        val newText = before + inner + after
        return TextFieldValue(
            text = newText,
            selection = TextRange(start, start + inner.length)
        )
    }

    val hasSelection = selected.isNotEmpty()
    val content = if (hasSelection) selected else placeholder
    val newText = before + prefix + content + suffix + after
    val contentStart = start + prefix.length
    val contentEnd = contentStart + content.length
    return TextFieldValue(
        text = newText,
        selection = TextRange(contentStart, contentEnd)
    )
}

private fun insertAtCursor(
    value: TextFieldValue,
    inserted: String,
    cursorOffset: Int = inserted.length
): TextFieldValue {
    val text = value.text
    val start = value.selection.min.coerceIn(0, text.length)
    val end = value.selection.max.coerceIn(0, text.length)
    val newText = text.substring(0, start) + inserted + text.substring(end)
    return TextFieldValue(
        text = newText,
        selection = TextRange((start + cursorOffset).coerceIn(0, newText.length))
    )
}

private fun insertBlock(value: TextFieldValue, block: String): TextFieldValue {
    val text = value.text
    val start = value.selection.min.coerceIn(0, text.length)
    val needsLeadingBreak = start > 0 && text[start - 1] != '\n'
    val inserted = (if (needsLeadingBreak) "\n" else "") + block.trimStart('\n')
    return insertAtCursor(value, inserted)
}

private fun insertTable(value: TextFieldValue): TextFieldValue {
    val table = "| A | B | C |\n| --- | --- | --- |\n|  |  |  |\n|  |  |  |\n"
    val text = value.text
    val start = value.selection.min.coerceIn(0, text.length)
    val needsLeadingBreak = start > 0 && text[start - 1] != '\n'
    val needsTrailingBreak = start < text.length && text[start] != '\n'
    val inserted = (if (needsLeadingBreak) "\n" else "") + table + (if (needsTrailingBreak) "\n" else "")
    // Ставим курсор в первую ячейку заголовка, чтобы сразу можно было печатать.
    val cursorOffset = (if (needsLeadingBreak) 1 else 0) + 2
    return insertAtCursor(value, inserted, cursorOffset)
}

private fun insertLink(value: TextFieldValue, placeholder: String): TextFieldValue {
    val text = value.text
    val start = value.selection.min.coerceIn(0, text.length)
    val end = value.selection.max.coerceIn(0, text.length)
    val selected = text.substring(start, end)
    val label = if (selected.isNotEmpty()) selected else placeholder
    val inserted = "[$label](https://)"
    val newText = text.substring(0, start) + inserted + text.substring(end)
    return TextFieldValue(
        text = newText,
        selection = TextRange(start + inserted.length - 1)
    )
}

private fun prefixCurrentLine(value: TextFieldValue, prefix: String): TextFieldValue {
    val text = value.text
    val cursor = value.selection.min.coerceIn(0, text.length)
    val lineStart = text.lastIndexOf('\n', cursor - 1).let { if (it < 0) 0 else it + 1 }
    val alreadyPrefixed = text.startsWith(prefix, lineStart)
    val newText = if (alreadyPrefixed) {
        text.removeRange(lineStart, lineStart + prefix.length)
    } else {
        text.substring(0, lineStart) + prefix + text.substring(lineStart)
    }
    val shift = if (alreadyPrefixed) -prefix.length else prefix.length
    return TextFieldValue(text = newText, selection = TextRange(
        (value.selection.start + shift).coerceIn(lineStart, newText.length),
        (value.selection.end + shift).coerceIn(lineStart, newText.length)
    ))
}

private fun cycleHeading(value: TextFieldValue): TextFieldValue {
    val text = value.text
    val cursor = value.selection.min.coerceIn(0, text.length)
    val lineStart = text.lastIndexOf('\n', cursor - 1).let { if (it < 0) 0 else it + 1 }
    val lineEnd = text.indexOf('\n', cursor).let { if (it < 0) text.length else it }
    val line = text.substring(lineStart, lineEnd)
    val match = Regex("""^(#{1,6})\s+""").find(line)
    val currentLevel = match?.groupValues?.getOrNull(1)?.length ?: 0
    val nextLevel = when {
        currentLevel == 0 -> 2
        currentLevel < 4 -> currentLevel + 1
        else -> 0
    }
    val content = if (match != null) line.removeRange(0, match.value.length) else line
    val newLine = if (nextLevel == 0) content else "#".repeat(nextLevel) + " " + content
    val newText = text.substring(0, lineStart) + newLine + text.substring(lineEnd)
    val shift = newLine.length - line.length
    return TextFieldValue(text = newText, selection = TextRange(
        (value.selection.start + shift).coerceIn(lineStart, newText.length),
        (value.selection.end + shift).coerceIn(lineStart, newText.length)
    ))
}
