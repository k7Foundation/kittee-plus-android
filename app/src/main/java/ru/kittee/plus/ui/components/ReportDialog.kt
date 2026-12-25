/*
 * Kittee Plus Android client
 * Copyright (C) 2026 Kittee Foundation
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */

package ru.kittee.plus.ui.components

import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import ru.kittee.plus.R
import ru.kittee.plus.data.KitteeApi
import ru.kittee.plus.data.userMessage
import ru.kittee.plus.ui.i18n.AppLocale
import ru.kittee.plus.ui.i18n.tr

/** Цель жалобы: `post`, `comment`, `user` или `message` и её реальный ID из загруженного контента. */
data class ReportTarget(
    val type: String,
    val id: Long,
    val label: String
)

/**
 * Двухшаговая жалоба по CLIENT_GUIDE: форма с обязательной причиной (1–200 символов) и
 * необязательными подробностями (до 2000), затем подтверждение и `POST /api/v1/reports`.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ReportDialog(
    api: KitteeApi,
    target: ReportTarget,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var reason by remember { mutableStateOf("") }
    var details by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var confirming by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }

    val validate: () -> String? = {
        val cleanReason = reason.trim()
        when {
            cleanReason.isEmpty() -> AppLocale.get(R.string.report_reason_required)
            cleanReason.length > 200 -> AppLocale.get(R.string.report_reason_too_long)
            details.trim().length > 2000 -> AppLocale.get(R.string.report_details_too_long)
            else -> null
        }
    }

    if (!confirming) {
        AlertDialog(
            onDismissRequest = onDismiss,
            icon = { Icon(Icons.Rounded.Flag, contentDescription = null) },
            title = { Text(tr(R.string.report_title)) },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text(
                        tr(R.string.report_intro),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            tr(R.string.report_target_label, target.label),
                            style = MaterialTheme.typography.labelLarge,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = reason,
                        onValueChange = {
                            reason = it.take(200)
                            error = null
                        },
                        label = { Text(tr(R.string.report_reason_label)) },
                        placeholder = { Text(tr(R.string.report_reason_hint)) },
                        supportingText = { Text("${reason.length}/200") },
                        minLines = 2,
                        maxLines = 4,
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = details,
                        onValueChange = {
                            details = it.take(2000)
                            error = null
                        },
                        label = { Text(tr(R.string.report_details_label)) },
                        placeholder = { Text(tr(R.string.report_details_hint)) },
                        supportingText = { Text("${details.length}/2000") },
                        minLines = 2,
                        maxLines = 5,
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier.fillMaxWidth()
                    )
                    val err = error
                    if (!err.isNullOrBlank()) {
                        Spacer(Modifier.height(8.dp))
                        InfoBanner(err, isError = true)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val problem = validate()
                        if (problem != null) {
                            error = problem
                        } else {
                            error = null
                            confirming = true
                        }
                    }
                ) { Text(tr(R.string.report_title)) }
            },
            dismissButton = {
                TextButton(onClick = onDismiss) { Text(tr(R.string.common_cancel)) }
            }
        )
    } else {
        AlertDialog(
            onDismissRequest = { if (!busy) confirming = false },
            icon = { Icon(Icons.Rounded.Flag, contentDescription = null) },
            title = { Text(tr(R.string.report_confirm_title)) },
            text = {
                Column {
                    Text(
                        tr(R.string.report_confirm_body, target.label, reason.trim()),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    val err = error
                    if (!err.isNullOrBlank()) {
                        Spacer(Modifier.height(8.dp))
                        InfoBanner(err, isError = true)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (busy) return@TextButton
                        busy = true
                        error = null
                        scope.launch {
                            try {
                                api.submitReport(target.type, target.id, reason.trim(), details.trim())
                                Toast.makeText(
                                    context,
                                    AppLocale.get(R.string.report_sent),
                                    Toast.LENGTH_LONG
                                ).show()
                                onDismiss()
                            } catch (e: Exception) {
                                error = e.userMessage()
                                busy = false
                                confirming = false
                            }
                        }
                    },
                    enabled = !busy
                ) {
                    if (busy) {
                        LoadingIndicator(modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(tr(R.string.report_confirm_send))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { confirming = false },
                    enabled = !busy
                ) { Text(tr(R.string.report_back)) }
            }
        )
    }
}
