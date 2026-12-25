/*
 * Kittee Plus Android client
 * Copyright (C) 2026 Kittee Foundation
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */

package ru.kittee.plus.ui.components

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import ru.kittee.plus.R
import ru.kittee.plus.ui.i18n.AppLocale
import ru.kittee.plus.ui.i18n.tr

private data class LanguageOption(
    val tag: String,
    val label: String,
    val description: String
)

@Composable
private fun languageOptions(): List<LanguageOption> = listOf(
    LanguageOption(
        tag = AppLocale.TAG_SYSTEM,
        label = tr(R.string.language_system),
        description = tr(R.string.language_system_description)
    ),
    LanguageOption(
        tag = AppLocale.TAG_EN,
        label = tr(R.string.language_english),
        description = tr(R.string.language_english_description)
    ),
    LanguageOption(
        tag = AppLocale.TAG_RU,
        label = tr(R.string.language_russian),
        description = tr(R.string.language_russian_description)
    )
)

/** Локализованное название выбранного языка для подписи пункта меню. */
@Composable
fun currentLanguageLabel(): String = when (AppLocale.currentTag()) {
    AppLocale.TAG_EN -> tr(R.string.language_english)
    AppLocale.TAG_RU -> tr(R.string.language_russian)
    else -> tr(R.string.language_system)
}

/** Диалог выбора языка интерфейса: системный, English или Русский. */
@Composable
fun LanguageDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val current = AppLocale.currentTag()
    val options = languageOptions()

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.Translate, contentDescription = null) },
        title = { Text(tr(R.string.language_title)) },
        text = {
            Column(modifier = Modifier.fillMaxWidth().selectableGroup()) {
                options.forEach { option ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .selectable(
                                selected = current == option.tag,
                                onClick = {
                                    if (current != option.tag) {
                                        AppLocale.setLanguage(context, option.tag)
                                        context.findActivity()?.recreate()
                                    }
                                    onDismiss()
                                },
                                role = Role.RadioButton
                            )
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = current == option.tag,
                            onClick = null
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(option.label, style = MaterialTheme.typography.titleMedium)
                            Text(
                                option.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(tr(R.string.common_close)) }
        }
    )
}

/** Находит Activity в цепочке ContextWrapper (например, из themed-контекста Compose). */
fun Context.findActivity(): Activity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}
