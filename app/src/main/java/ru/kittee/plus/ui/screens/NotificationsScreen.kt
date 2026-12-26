/*
 * Kittee Plus Android client
 * Copyright (C) 2026 Kittee Foundation
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */

@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package ru.kittee.plus.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.kittee.plus.R
import ru.kittee.plus.data.ClientUpdateInfo
import ru.kittee.plus.data.NotificationDto
import ru.kittee.plus.data.formatUtc
import ru.kittee.plus.ui.NotificationsViewModel
import ru.kittee.plus.ui.components.InfoBanner
import ru.kittee.plus.ui.components.InitialAvatar
import ru.kittee.plus.ui.components.KitteeBadges
import ru.kittee.plus.ui.components.KitteeEmpty
import ru.kittee.plus.ui.components.KitteeError
import ru.kittee.plus.ui.components.KitteeLoading
import ru.kittee.plus.ui.components.KitteePullToRefreshBox
import ru.kittee.plus.ui.i18n.tr

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsScreen(viewModel: NotificationsViewModel) {
    val ui by viewModel.state.collectAsStateWithLifecycle()
    var selectedUpdate by remember { mutableStateOf<ClientUpdateInfo?>(null) }
    var showClearDialog by remember { mutableStateOf(false) }
    var clearReadOnly by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { viewModel.ensureLoaded() }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(tr(R.string.notif_title))
                        Text(
                            if (ui.connected) tr(R.string.notif_connected, ui.unread) else tr(R.string.notif_connecting),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    if (ui.notifications.isNotEmpty() && !ui.clearing) {
                        IconButton(onClick = { showClearDialog = true }) {
                            Icon(Icons.Rounded.DeleteSweep, contentDescription = tr(R.string.notif_clear_action))
                        }
                    }
                    if (ui.unread > 0) {
                        IconButton(onClick = { viewModel.markAllRead() }) {
                            Icon(Icons.Rounded.DoneAll, contentDescription = tr(R.string.notif_mark_all))
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        KitteePullToRefreshBox(
            isRefreshing = ui.loading && ui.notifications.isNotEmpty(),
            onRefresh = { viewModel.refresh() },
            modifier = Modifier.fillMaxSize().padding(innerPadding)
        ) {
            when {
                ui.loading && ui.notifications.isEmpty() -> KitteeLoading(tr(R.string.notif_loading))
                ui.error != null && ui.notifications.isEmpty() -> KitteeError(
                    message = ui.error ?: tr(R.string.common_error),
                    onRetry = { viewModel.refresh() }
                )
                ui.notifications.isEmpty() -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    KitteeEmpty(
                        title = tr(R.string.notif_empty_title),
                        subtitle = tr(R.string.notif_empty_subtitle),
                        icon = Icons.Rounded.Notifications
                    )
                }
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ui.clearError?.let { message ->
                        item(key = "clear_error") {
                            InfoBanner(text = message, isError = true)
                        }
                    }
                    items(ui.notifications, key = { it.id }) { notification ->
                        NotificationRow(
                            notification = notification,
                            onClick = {
                                viewModel.markRead(notification.id)
                                notification.clientUpdateInfo()?.let { selectedUpdate = it }
                            },
                            onDelete = { viewModel.deleteNotification(notification.id) }
                        )
                    }
                }
            }
        }
    }

    selectedUpdate?.let { update ->
        ClientUpdateDialog(
            update = update,
            onDismiss = { selectedUpdate = null },
            onOpenUrl = { selectedUpdate = null }
        )
    }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { if (!ui.clearing) showClearDialog = false },
            icon = { Icon(Icons.Rounded.DeleteSweep, contentDescription = null) },
            title = { Text(tr(R.string.notif_clear_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        tr(R.string.notif_clear_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !ui.clearing) { clearReadOnly = false },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = !clearReadOnly,
                            onClick = { if (!ui.clearing) clearReadOnly = false },
                            enabled = !ui.clearing
                        )
                        Column(modifier = Modifier.padding(start = 4.dp)) {
                            Text(tr(R.string.notif_clear_all), style = MaterialTheme.typography.bodyLarge)
                            Text(
                                tr(R.string.notif_clear_all_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = !ui.clearing) { clearReadOnly = true },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = clearReadOnly,
                            onClick = { if (!ui.clearing) clearReadOnly = true },
                            enabled = !ui.clearing
                        )
                        Column(modifier = Modifier.padding(start = 4.dp)) {
                            Text(tr(R.string.notif_clear_read), style = MaterialTheme.typography.bodyLarge)
                            Text(
                                tr(R.string.notif_clear_read_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.clearNotifications(clearReadOnly)
                        showClearDialog = false
                    },
                    enabled = !ui.clearing
                ) {
                    Text(tr(R.string.notif_clear_confirm), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showClearDialog = false },
                    enabled = !ui.clearing
                ) { Text(tr(R.string.common_cancel)) }
            }
        )
    }
}

/**
 * Диалог команды `Client/Update`: показывает заголовок/текст/версию и кнопку перехода
 * по проверенной http(s)-ссылке. Приложение ничего не скачивает и не устанавливает само.
 */
@Composable
fun ClientUpdateDialog(
    update: ClientUpdateInfo,
    onDismiss: () -> Unit,
    onOpenUrl: (String) -> Unit
) {
    val context = LocalContext.current
    val url = update.url
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Rounded.Notifications, contentDescription = null) },
        title = { Text(update.title.ifBlank { tr(R.string.notif_client_update) }) },
        text = {
            Column {
                if (!update.version.isNullOrBlank()) {
                    Text(
                        tr(R.string.client_update_version, update.version),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(8.dp))
                }
                if (update.text.isNotBlank()) {
                    Text(update.text, style = MaterialTheme.typography.bodyMedium)
                }
                if (!url.isNullOrBlank()) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        url,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        },
        confirmButton = {
            if (!url.isNullOrBlank()) {
                TextButton(
                    onClick = {
                        runCatching {
                            context.startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                        onOpenUrl(url)
                        onDismiss()
                    }
                ) { Text(tr(R.string.update_download)) }
            } else {
                TextButton(onClick = onDismiss) { Text(tr(R.string.common_close)) }
            }
        },
        dismissButton = {
            if (!url.isNullOrBlank()) {
                TextButton(onClick = onDismiss) { Text(tr(R.string.client_update_later)) }
            }
        }
    )
}

@Composable
private fun NotificationRow(
    notification: NotificationDto,
    onClick: () -> Unit,
    onDelete: () -> Unit
) {
    val unread = !notification.isRead
    val container = if (unread) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh
    val content = if (unread) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
    val badges = notification.actorBadgeUrls()
    val hasUpdateLink = notification.clientUpdateInfo()?.url?.isNotBlank() == true
    Surface(
        shape = MaterialTheme.shapes.large,
        color = container,
        contentColor = content,
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            InitialAvatar(
                name = notification.actorNameValue(),
                avatarUrl = notification.actorAvatarUrl,
                size = 44.dp
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        notification.localizedText(),
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = if (unread) FontWeight.SemiBold else FontWeight.Normal,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (badges.isNotEmpty()) {
                        Spacer(Modifier.width(5.dp))
                        KitteeBadges(badgeUrls = badges, size = 16.dp)
                    }
                }
                val time = formatUtc(notification.createdAt)
                if (time.isNotBlank() || hasUpdateLink) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (time.isNotBlank()) {
                            Text(
                                time,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (hasUpdateLink) {
                            if (time.isNotBlank()) Spacer(Modifier.width(8.dp))
                            Text(
                                tr(R.string.notif_client_update_action),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
            if (unread) {
                Spacer(Modifier.width(8.dp))
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(10.dp)
                ) {}
            }
            Spacer(Modifier.width(4.dp))
            IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                Icon(
                    Icons.Rounded.Delete,
                    contentDescription = tr(R.string.notif_delete_one),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}
