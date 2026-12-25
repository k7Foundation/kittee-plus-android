/*
 * Kittee Plus Android client
 * Copyright (C) 2026 Kittee Foundation
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */

@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package ru.kittee.plus.ui.screens

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import ru.kittee.plus.R
import ru.kittee.plus.data.KitteeApi
import ru.kittee.plus.data.SupportMessageDto
import ru.kittee.plus.data.UserDto
import ru.kittee.plus.data.formatUtc
import ru.kittee.plus.data.supportKindLabel
import ru.kittee.plus.data.supportStatusLabel
import ru.kittee.plus.data.userMessage
import ru.kittee.plus.ui.components.InfoBanner
import ru.kittee.plus.ui.components.KitteeEmpty
import ru.kittee.plus.ui.components.KitteeError
import ru.kittee.plus.ui.components.KitteeLoading
import ru.kittee.plus.ui.components.KitteePullToRefreshBox
import ru.kittee.plus.ui.i18n.AppLocale
import ru.kittee.plus.ui.i18n.tr

private const val SUPPORT_MESSAGE_LIMIT = 5000

/**
 * Поддержка: обращение к администраторам, апелляция на бан (только для забаненных)
 * и история обращений с ответами администрации. Доступна и забаненным, и заглушённым.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SupportScreen(
    api: KitteeApi,
    me: UserDto?,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var messages by remember { mutableStateOf<List<SupportMessageDto>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var refreshing by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var draft by remember { mutableStateOf("") }
    var kind by remember { mutableStateOf("contact") }
    var sending by remember { mutableStateOf(false) }
    var sendError by remember { mutableStateOf<String?>(null) }
    val isBanned = me?.isBanned == true

    suspend fun load() {
        error = null
        try {
            messages = api.supportMessages(limit = 50, offset = 0).messages
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            error = e.userMessage()
        } finally {
            loading = false
        }
    }

    LaunchedEffect(Unit) { load() }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(tr(R.string.support_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = tr(R.string.common_back))
                    }
                }
            )
        }
    ) { padding ->
        KitteePullToRefreshBox(
            isRefreshing = refreshing,
            onRefresh = {
                scope.launch {
                    refreshing = true
                    load()
                    refreshing = false
                }
            },
            modifier = Modifier.fillMaxSize().padding(padding)
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (isBanned || me?.isMuted == true) {
                    item {
                        val note = when {
                            isBanned && !me?.bannedReason.isNullOrBlank() ->
                                tr(R.string.support_banned_note_reason, me?.bannedReason.orEmpty())
                            isBanned -> tr(R.string.support_banned_note)
                            !me?.mutedReason.isNullOrBlank() ->
                                tr(R.string.support_muted_note_reason, me?.mutedReason.orEmpty())
                            else -> tr(R.string.support_muted_note)
                        }
                        InfoBanner(note, isError = isBanned)
                    }
                }

                item {
                    Card(
                        shape = MaterialTheme.shapes.extraLarge,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                tr(R.string.support_compose_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                tr(R.string.support_compose_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (isBanned) {
                                Spacer(Modifier.height(10.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(
                                        selected = kind == "contact",
                                        onClick = { kind = "contact"; sendError = null },
                                        label = { Text(tr(R.string.support_kind_contact)) }
                                    )
                                    FilterChip(
                                        selected = kind == "ban_appeal",
                                        onClick = { kind = "ban_appeal"; sendError = null },
                                        label = { Text(tr(R.string.support_kind_appeal)) }
                                    )
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(
                                value = draft,
                                onValueChange = { value ->
                                    if (value.length <= SUPPORT_MESSAGE_LIMIT) draft = value
                                    sendError = null
                                },
                                label = { Text(tr(R.string.support_message_label)) },
                                placeholder = { Text(tr(R.string.support_message_placeholder)) },
                                minLines = 4,
                                maxLines = 8,
                                shape = MaterialTheme.shapes.large,
                                supportingText = {
                                    Text(tr(R.string.support_message_counter, draft.length, SUPPORT_MESSAGE_LIMIT))
                                },
                                modifier = Modifier.fillMaxWidth()
                            )
                            val err = sendError
                            if (!err.isNullOrBlank()) {
                                Spacer(Modifier.height(6.dp))
                                InfoBanner(err, isError = true)
                            }
                            Spacer(Modifier.height(10.dp))
                            Button(
                                onClick = {
                                    val body = draft.trim()
                                    if (body.isEmpty()) {
                                        sendError = AppLocale.get(R.string.support_message_required)
                                        return@Button
                                    }
                                    if (body.length > SUPPORT_MESSAGE_LIMIT) {
                                        sendError = AppLocale.get(R.string.support_message_too_long)
                                        return@Button
                                    }
                                    scope.launch {
                                        sending = true
                                        sendError = null
                                        try {
                                            if (usingAppeal(kind, isBanned)) {
                                                api.supportAppeal(body)
                                            } else {
                                                api.supportContact(body)
                                            }
                                            draft = ""
                                            kind = "contact"
                                            Toast.makeText(
                                                context,
                                                AppLocale.get(R.string.support_sent),
                                                Toast.LENGTH_SHORT
                                            ).show()
                                            load()
                                        } catch (e: CancellationException) {
                                            throw e
                                        } catch (e: Exception) {
                                            sendError = e.userMessage()
                                        } finally {
                                            sending = false
                                        }
                                    }
                                },
                                enabled = !sending && draft.isNotBlank(),
                                shape = MaterialTheme.shapes.large,
                                modifier = Modifier.fillMaxWidth().height(52.dp)
                            ) {
                                if (sending) {
                                    LoadingIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                    Spacer(Modifier.width(8.dp))
                                }
                                Text(tr(if (usingAppeal(kind, isBanned)) R.string.support_send_appeal else R.string.support_send))
                            }
                        }
                    }
                }

                item {
                    Text(
                        tr(R.string.support_history_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp)
                    )
                }

                when {
                    loading && messages.isEmpty() -> item {
                        KitteeLoading(tr(R.string.support_loading))
                    }
                    error != null && messages.isEmpty() -> item {
                        KitteeError(
                            message = error ?: tr(R.string.common_error),
                            onRetry = {
                                loading = true
                                scope.launch { load() }
                            }
                        )
                    }
                    messages.isEmpty() && error == null -> item {
                        KitteeEmpty(
                            title = tr(R.string.support_empty_title),
                            subtitle = tr(R.string.support_empty_subtitle),
                            icon = Icons.Rounded.SupportAgent
                        )
                    }
                    else -> {
                        val err = error
                        if (!err.isNullOrBlank()) {
                            item { InfoBanner(err, isError = true) }
                        }
                        items(messages, key = { it.id }) { message ->
                            SupportMessageCard(message)
                        }
                    }
                }
            }
        }
    }
}

private fun usingAppeal(kind: String, isBanned: Boolean): Boolean = isBanned && kind == "ban_appeal"

@Composable
private fun SupportMessageCard(message: SupportMessageDto) {
    Card(
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                ) {
                    Text(
                        supportKindLabel(message.kind),
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                ) {
                    Text(
                        supportStatusLabel(message.status),
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                val created = formatUtc(message.createdAt)
                if (created.isNotBlank()) {
                    Text(
                        created,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                message.body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            val reply = message.adminReply?.takeIf { it.isNotBlank() }
            if (reply != null) {
                Spacer(Modifier.height(10.dp))
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            tr(R.string.support_admin_reply),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(reply, style = MaterialTheme.typography.bodyMedium)
                        val replyAt = formatUtc(message.adminReplyAt)
                        if (replyAt.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(
                                replyAt,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.75f)
                            )
                        }
                    }
                }
            }
            val resolved = formatUtc(message.resolvedAt)
            if (resolved.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    tr(R.string.support_resolved_at, resolved),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
