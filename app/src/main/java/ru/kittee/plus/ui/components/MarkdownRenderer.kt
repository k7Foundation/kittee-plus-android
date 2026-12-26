/*
 * Kittee Plus Android client
 * Copyright (C) 2026 Kittee Foundation
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */

package ru.kittee.plus.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp

/**
 * Полноценный Compose-рендер Markdown: заголовки, абзацы, списки (включая
 * нумерованные и чек-листы), цитаты, блоки кода, таблицы, разделители и
 * inline-разметка (жирный, курсив, зачёркнутый, код, ссылки).
 *
 * Используется для предпросмотра в редакторе, документов `/legal` и постов,
 * у которых сервер вернул `markdown_enabled = true`.
 */
@Composable
fun MarkdownText(markdown: String, modifier: Modifier = Modifier) {
    val linkColor = MaterialTheme.colorScheme.primary
    val lines = markdown.replace("\r\n", "\n").replace('\r', '\n').lines()
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        var i = 0
        while (i < lines.size) {
            val raw = lines[i]
            val trimmed = raw.trim()

            if (trimmed.isEmpty()) {
                i++
                continue
            }

            // Блок кода ```...```
            if (trimmed.startsWith("```")) {
                val code = mutableListOf<String>()
                i++
                while (i < lines.size && !lines[i].trim().startsWith("```")) {
                    code += lines[i]
                    i++
                }
                if (i < lines.size) i++
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = code.joinToString("\n"),
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                continue
            }

            // Таблица: строка с | и следующая строка-разделитель |---|:---:|
            if (trimmed.contains('|') && i + 1 < lines.size && isTableSeparator(lines[i + 1])) {
                val header = splitTableRow(trimmed)
                val separators = splitTableRow(lines[i + 1].trim())
                val alignments = separators.map { spec ->
                    when {
                        spec.startsWith(":") && spec.endsWith(":") -> TextAlign.Center
                        spec.endsWith(":") -> TextAlign.End
                        else -> TextAlign.Start
                    }
                }
                val rows = mutableListOf<List<String>>()
                i += 2
                while (i < lines.size) {
                    val rowLine = lines[i].trim()
                    if (rowLine.isEmpty() || !rowLine.contains('|')) break
                    rows += splitTableRow(rowLine)
                    i++
                }
                MarkdownTable(header, alignments, rows, linkColor)
                continue
            }

            // Горизонтальный разделитель
            if (isHorizontalRule(trimmed)) {
                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 6.dp),
                    color = MaterialTheme.colorScheme.outlineVariant
                )
                i++
                continue
            }

            // Заголовки # .. ######
            val headingLevel = headingLevel(trimmed)
            if (headingLevel > 0) {
                val text = trimmed.drop(headingLevel).trim()
                val style = when (headingLevel) {
                    1 -> MaterialTheme.typography.headlineSmall
                    2 -> MaterialTheme.typography.titleLarge
                    3 -> MaterialTheme.typography.titleMedium
                    4 -> MaterialTheme.typography.titleSmall
                    else -> MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.SemiBold)
                }
                Text(
                    text = rememberEmojiStyled(inlineMarkdown(text, linkColor), style),
                    style = style,
                    modifier = Modifier.padding(top = 6.dp, bottom = 2.dp)
                )
                i++
                continue
            }

            // Цитата > ...
            if (trimmed.startsWith(">")) {
                val quote = mutableListOf<String>()
                while (i < lines.size && lines[i].trim().startsWith(">")) {
                    quote += lines[i].trim().removePrefix(">").trimStart()
                    i++
                }
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .padding(vertical = 8.dp)
                                .width(4.dp)
                                .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(2.dp))
                        )
                        val quoteText = inlineMarkdown(quote.joinToString("\n"), linkColor)
                        val quoteStyle = MaterialTheme.typography.bodyMedium
                        Text(
                            text = rememberEmojiStyled(quoteText, quoteStyle),
                            style = quoteStyle,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
                continue
            }

            // Списки: маркированные, нумерованные, чек-листы
            if (isListLine(trimmed)) {
                val items = mutableListOf<String>()
                while (i < lines.size && isListLine(lines[i].trim())) {
                    items += lines[i].trim()
                    i++
                }
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items.forEachIndexed { index, item ->
                        MarkdownListItem(item, index, linkColor)
                    }
                }
                continue
            }

            // Обычный абзац: собираем подряд идущие строки до пустой/нового блока.
            val paragraph = mutableListOf<String>()
            while (i < lines.size) {
                val current = lines[i]
                val currentTrimmed = current.trim()
                if (currentTrimmed.isEmpty()) break
                if (paragraph.isNotEmpty() && startsBlock(lines, i)) break
                paragraph += currentTrimmed
                i++
            }
            val paragraphStyle = MaterialTheme.typography.bodyMedium
            Text(
                text = rememberEmojiStyled(
                    inlineMarkdown(paragraph.joinToString("\n"), linkColor),
                    paragraphStyle
                ),
                style = paragraphStyle,
                modifier = Modifier.padding(vertical = 2.dp)
            )
        }
    }
}

@Composable
private fun MarkdownTable(
    header: List<String>,
    alignments: List<TextAlign>,
    rows: List<List<String>>,
    linkColor: Color
) {
    val columns = maxOf(header.size, rows.maxOfOrNull { it.size } ?: 0)
    if (columns == 0) return
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
            ) {
                for (column in 0 until columns) {
                    val headerStyle = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    Text(
                        text = rememberEmojiStyled(
                            inlineMarkdown(header.getOrElse(column) { "" }, linkColor),
                            headerStyle
                        ),
                        style = headerStyle,
                        textAlign = alignments.getOrElse(column) { TextAlign.Start },
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 8.dp, vertical = 8.dp)
                    )
                }
            }
            rows.forEachIndexed { rowIndex, row ->
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(modifier = Modifier.fillMaxWidth()) {
                    for (column in 0 until columns) {
                        val cellStyle = MaterialTheme.typography.bodySmall
                        Text(
                            text = rememberEmojiStyled(
                                inlineMarkdown(row.getOrElse(column) { "" }, linkColor),
                                cellStyle
                            ),
                            style = cellStyle,
                            textAlign = alignments.getOrElse(column) { TextAlign.Start },
                            modifier = Modifier
                                .weight(1f)
                                .padding(horizontal = 8.dp, vertical = 7.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MarkdownListItem(item: String, index: Int, linkColor: Color) {
    val task = Regex("""^[-*+]\s+\[([ xX])]\s+(.*)$""").find(item)
    val ordered = Regex("""^(\d+)[.)]\s+(.*)$""").find(item)
    val bullet = item.startsWith("- ") || item.startsWith("* ") || item.startsWith("+ ")
    val marker: String
    val content: String
    when {
        task != null -> {
            marker = if (task.groupValues[1].equals("x", ignoreCase = true)) "☑" else "☐"
            content = task.groupValues[2]
        }
        ordered != null -> {
            marker = "${ordered.groupValues[1]}."
            content = ordered.groupValues[2]
        }
        bullet -> {
            marker = "•"
            content = item.drop(2)
        }
        else -> {
            marker = "•"
            content = item
        }
    }
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Text(
            text = marker,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.widthIn(min = 22.dp)
        )
        val itemStyle = MaterialTheme.typography.bodyMedium
        Text(
            text = rememberEmojiStyled(inlineMarkdown(content, linkColor), itemStyle),
            style = itemStyle,
            modifier = Modifier.weight(1f)
        )
    }
}

private fun startsBlock(lines: List<String>, index: Int): Boolean {
    val line = lines[index].trim()
    if (line.startsWith("```") || headingLevel(line) > 0 || line.startsWith(">")) return true
    if (isHorizontalRule(line) || isListLine(line)) return true
    return line.contains('|') && index + 1 < lines.size && isTableSeparator(lines[index + 1])
}

private fun headingLevel(line: String): Int {
    var count = 0
    while (count < line.length && line[count] == '#') count++
    if (count in 1..6 && count < line.length && line[count] == ' ') return count
    return 0
}

private fun isHorizontalRule(line: String): Boolean {
    val compact = line.replace(" ", "")
    return compact.length >= 3 && (compact.all { it == '-' } || compact.all { it == '*' } || compact.all { it == '_' })
}

private fun isListLine(line: String): Boolean =
    line.startsWith("- ") || line.startsWith("* ") || line.startsWith("+ ") ||
        Regex("""^\d+[.)]\s+""").containsMatchIn(line)

private fun isTableSeparator(line: String): Boolean {
    val trimmed = line.trim()
    if (!trimmed.contains('-')) return false
    val cells = splitTableRow(trimmed)
    if (cells.isEmpty()) return false
    return cells.all { Regex("""^:?-{2,}:?$""").matches(it.replace(" ", "")) }
}

private fun splitTableRow(line: String): List<String> {
    var content = line.trim()
    if (content.startsWith("|")) content = content.drop(1)
    if (content.endsWith("|")) content = content.dropLast(1)
    return content.split('|').map { it.trim() }
}

private fun inlineMarkdown(text: String, linkColor: Color): AnnotatedString = buildAnnotatedString {
    var index = 0
    while (index < text.length) {
        when {
            text.startsWith("```", index) -> {
                val end = text.indexOf("```", index + 3)
                if (end > index) {
                    withStyle(SpanStyle(fontFamily = FontFamily.Monospace)) {
                        append(text.substring(index + 3, end))
                    }
                    index = end + 3
                } else {
                    append("```")
                    index += 3
                }
            }
            text.startsWith("**", index) || text.startsWith("__", index) -> {
                val marker = text.substring(index, index + 2)
                val end = text.indexOf(marker, index + 2)
                if (end > index) {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                        append(text.substring(index + 2, end))
                    }
                    index = end + 2
                } else {
                    append(marker)
                    index += 2
                }
            }
            text.startsWith("~~", index) -> {
                val end = text.indexOf("~~", index + 2)
                if (end > index) {
                    withStyle(SpanStyle(textDecoration = TextDecoration.LineThrough)) {
                        append(text.substring(index + 2, end))
                    }
                    index = end + 2
                } else {
                    append("~~")
                    index += 2
                }
            }
            text[index] == '`' -> {
                val end = text.indexOf('`', index + 1)
                if (end > index) {
                    withStyle(SpanStyle(fontFamily = FontFamily.Monospace)) {
                        append(text.substring(index + 1, end))
                    }
                    index = end + 1
                } else {
                    append(text[index])
                    index++
                }
            }
            (text[index] == '_' || text[index] == '*') &&
                index + 1 < text.length && !text[index + 1].isWhitespace() -> {
                val marker = text[index]
                val end = text.indexOf(marker, index + 1)
                if (end > index) {
                    withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                        append(text.substring(index + 1, end))
                    }
                    index = end + 1
                } else {
                    append(text[index])
                    index++
                }
            }
            text[index] == '!' && index + 1 < text.length && text[index + 1] == '[' -> {
                val altEnd = text.indexOf(']', index + 2)
                val openParen = if (altEnd > index) text.indexOf('(', altEnd + 1) else -1
                val closeParen = if (openParen > altEnd) text.indexOf(')', openParen + 1) else -1
                if (altEnd > index && openParen == altEnd + 1 && closeParen > openParen) {
                    append(text.substring(index + 2, altEnd))
                    index = closeParen + 1
                } else {
                    append(text[index])
                    index++
                }
            }
            text[index] == '[' -> {
                val closeBracket = text.indexOf(']', index + 1)
                val openParen = if (closeBracket > index) text.indexOf('(', closeBracket + 1) else -1
                val closeParen = if (openParen > closeBracket) text.indexOf(')', openParen + 1) else -1
                if (closeBracket > index && openParen == closeBracket + 1 && closeParen > openParen) {
                    val label = text.substring(index + 1, closeBracket)
                    val url = text.substring(openParen + 1, closeParen).trim()
                    val linkStyle = SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline)
                    if (url.startsWith("http://", true) || url.startsWith("https://", true)) {
                        withLink(LinkAnnotation.Url(url, TextLinkStyles(style = linkStyle))) {
                            append(label)
                        }
                    } else {
                        withStyle(linkStyle) { append(label) }
                    }
                    index = closeParen + 1
                } else {
                    append(text[index])
                    index++
                }
            }
            else -> {
                append(text[index])
                index++
            }
        }
    }
}
