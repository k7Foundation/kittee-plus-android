/*
 * Kittee Plus Android client
 * Copyright (C) 2026 Kittee Foundation
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */

package ru.kittee.plus.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.FormatItalic
import androidx.compose.material.icons.rounded.FormatQuote
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.unit.dp
import ru.kittee.plus.R
import ru.kittee.plus.ui.i18n.tr

/**
 * WYSIWYG-редактор постов: поле ввода с Markdown-разметкой, панель форматирования
 * на нативных M3-кнопках с Rounded-иконками и живой предпросмотр результата.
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
    markdownEnabled: Boolean = true
) {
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
        fieldValue = newValue
        if (newValue.text != value) onValueChange(newValue.text)
    }

    fun applyEdit(transform: (TextFieldValue) -> TextFieldValue) {
        update(transform(fieldValue))
    }

    val placeholderText = tr(R.string.wysiwyg_placeholder_text)

    Column(modifier = modifier.fillMaxWidth()) {
        if (markdownEnabled) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FormatButton(
                    icon = Icons.Rounded.FormatBold,
                    description = tr(R.string.wysiwyg_bold),
                    onClick = {
                        applyEdit { toggleWrap(it, "**", "**", placeholderText) }
                    }
                )
                FormatButton(
                    icon = Icons.Rounded.FormatItalic,
                    description = tr(R.string.wysiwyg_italic),
                    onClick = {
                        applyEdit { toggleWrap(it, "*", "*", placeholderText) }
                    }
                )
                FormatButton(
                    icon = Icons.Rounded.Code,
                    description = tr(R.string.wysiwyg_code),
                    onClick = {
                        applyEdit { toggleWrap(it, "`", "`", placeholderText) }
                    }
                )
                FormatButton(
                    icon = Icons.Rounded.Link,
                    description = tr(R.string.wysiwyg_link),
                    onClick = {
                        applyEdit { insertLink(it, placeholderText) }
                    }
                )
                FormatButton(
                    icon = Icons.Rounded.FormatQuote,
                    description = tr(R.string.wysiwyg_quote),
                    onClick = {
                        applyEdit { prefixCurrentLine(it, "> ") }
                    }
                )
                FormatButton(
                    icon = Icons.AutoMirrored.Rounded.FormatListBulleted,
                    description = tr(R.string.wysiwyg_list),
                    onClick = {
                        applyEdit { prefixCurrentLine(it, "- ") }
                    }
                )
            }
            Spacer(Modifier.height(8.dp))
        }

        OutlinedTextField(
            value = fieldValue,
            onValueChange = {
                fieldValue = it
                onValueChange(it.text)
            },
            placeholder = { Text(placeholder) },
            minLines = minLines,
            maxLines = maxLines,
            shape = MaterialTheme.shapes.large,
            modifier = Modifier.fillMaxWidth()
        )

        if (markdownEnabled) {
            Spacer(Modifier.height(10.dp))
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = tr(R.string.wysiwyg_preview_title),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(6.dp))
                    if (fieldValue.text.isBlank()) {
                        Text(
                            text = tr(R.string.wysiwyg_empty_preview),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        MarkdownText(markdown = fieldValue.text)
                    }
                }
            }
        }
    }
}

@Composable
private fun FormatButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit
) {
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

private fun toggleWrap(
    value: TextFieldValue,
    prefix: String,
    suffix: String,
    placeholder: String
): TextFieldValue {
    val text = value.text
    val start = value.selection.min.coerceIn(0, text.length)
    val end = value.selection.max.coerceIn(0, text.length)
    val selected = text.substring(start, end)
    val before = text.substring(0, start)
    val after = text.substring(end)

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
        selection = if (hasSelection) TextRange(contentStart, contentEnd) else TextRange(contentEnd)
    )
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
    val lineStart = text.lastIndexOf('\n', (cursor - 1).coerceAtLeast(0)).let { if (it < 0) 0 else it + 1 }
    val alreadyPrefixed = text.startsWith(prefix, lineStart)
    val newText = if (alreadyPrefixed) {
        text.removeRange(lineStart, lineStart + prefix.length)
    } else {
        text.substring(0, lineStart) + prefix + text.substring(lineStart)
    }
    val delta = if (alreadyPrefixed) -prefix.length else prefix.length
    val newCursor = (cursor + delta).coerceIn(0, newText.length)
    return TextFieldValue(text = newText, selection = TextRange(newCursor))
}
