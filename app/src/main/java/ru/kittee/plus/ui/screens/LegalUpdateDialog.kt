/*
 * Kittee Plus Android client
 * Copyright (C) 2026 Kittee Foundation
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */

package ru.kittee.plus.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Gavel
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import ru.kittee.plus.R
import ru.kittee.plus.data.LegalMeta
import ru.kittee.plus.data.formatUtc
import ru.kittee.plus.ui.i18n.tr

/**
 * Оповещение о том, что на инстансе изменились политика конфиденциальности
 * или условия использования. Показывается после входа и при возвращении
 * в приложение, пока пользователь не ознакомится с изменениями.
 */
@Composable
fun LegalUpdateDialog(
    updates: List<LegalMeta>,
    onOpenDocument: (String) -> Unit,
    onAcknowledge: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onAcknowledge,
        icon = {
            Icon(Icons.Rounded.Gavel, contentDescription = null)
        },
        title = {
            Text(
                tr(R.string.legal_update_title),
                fontWeight = FontWeight.ExtraBold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    tr(R.string.legal_update_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(2.dp))
                updates.forEach { doc ->
                    Surface(
                        onClick = { onOpenDocument(doc.id) },
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    doc.title.ifBlank {
                                        if (doc.id == "privacy") tr(R.string.legal_doc_privacy) else tr(R.string.legal_doc_terms)
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                                val updated = formatUtc(doc.updatedAt)
                                if (updated.isNotBlank()) {
                                    Text(
                                        tr(R.string.common_updated_at, updated),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            Spacer(Modifier.width(8.dp))
                            Icon(
                                Icons.Rounded.ChevronRight,
                                contentDescription = tr(R.string.common_open_document),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onAcknowledge) {
                Text(tr(R.string.legal_update_ack))
            }
        }
    )
}
