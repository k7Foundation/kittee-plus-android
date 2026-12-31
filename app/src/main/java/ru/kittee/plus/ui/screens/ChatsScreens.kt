/*
 * Kittee Plus Android client
 * Copyright (C) 2026 Kittee Foundation
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */

@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package ru.kittee.plus.ui.screens

import android.widget.Toast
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import ru.kittee.plus.R
import ru.kittee.plus.data.ApiException
import ru.kittee.plus.data.ChatDto
import ru.kittee.plus.data.KitteeApi
import ru.kittee.plus.data.MessageDto
import ru.kittee.plus.data.formatUtc
import ru.kittee.plus.data.userMessage
import ru.kittee.plus.ui.ChatsViewModel
import ru.kittee.plus.ui.components.InitialAvatar
import ru.kittee.plus.ui.components.InfoBanner
import ru.kittee.plus.ui.components.KitteeBadges
import ru.kittee.plus.ui.components.KitteeEmpty
import ru.kittee.plus.ui.components.KitteeError
import ru.kittee.plus.ui.components.KitteeLoading
import ru.kittee.plus.ui.components.KitteePullToRefreshBox
import ru.kittee.plus.ui.components.ReportDialog
import ru.kittee.plus.ui.components.ReportTarget
import ru.kittee.plus.ui.components.rememberEmojiStyled
import ru.kittee.plus.ui.i18n.AppLocale
import ru.kittee.plus.ui.i18n.tr

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatsScreen(
    viewModel: ChatsViewModel,
    currentUserId: Long?,
    onOpenChat: (ChatDto) -> Unit
) {
    val ui by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showNewChat by remember { mutableStateOf(false) }

    LaunchedEffect(currentUserId) { viewModel.setCurrentUserId(currentUserId) }
    LaunchedEffect(Unit) { viewModel.ensureLoaded() }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(tr(R.string.chats_title)) }
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showNewChat = true },
                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                text = { Text(tr(R.string.chats_new)) }
            )
        }
    ) { innerPadding ->
        KitteePullToRefreshBox(
            isRefreshing = ui.loading && ui.chats.isNotEmpty(),
            onRefresh = { viewModel.loadChats() },
            modifier = Modifier.fillMaxSize().padding(innerPadding)
        ) {
            when {
                ui.loading && ui.chats.isEmpty() -> KitteeLoading(tr(R.string.chats_loading))
                ui.error != null && ui.chats.isEmpty() -> KitteeError(
                    message = ui.error ?: tr(R.string.common_error),
                    onRetry = { viewModel.loadChats() }
                )
                ui.chats.isEmpty() -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    KitteeEmpty(
                        title = tr(R.string.chats_empty_title),
                        subtitle = tr(R.string.chats_empty_subtitle),
                        icon = Icons.Rounded.Chat
                    )
                }
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(ui.chats, key = { it.id }) { chat ->
                        ChatRow(chat = chat, onClick = { onOpenChat(chat) })
                    }
                }
            }
        }
    }

    if (showNewChat) {
        NewChatDialog(
            onDismiss = { showNewChat = false },
            onCreate = { target, onDone ->
                viewModel.createChat(target) { result ->
                    result.onSuccess { successMessage ->
                        onDone(null)
                        showNewChat = false
                        viewModel.loadChats()
                        Toast.makeText(context, successMessage, Toast.LENGTH_LONG).show()
                    }.onFailure { error ->
                        onDone(error.userMessage())
                    }
                }
            }
        )
    }
}

@Composable
private fun ChatRow(chat: ChatDto, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            InitialAvatar(
                name = chat.titleValue(),
                avatarUrl = chat.avatarUrlValue(),
                size = 52.dp
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            chat.titleValue(),
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        val peerBadges = chat.peerBadgeUrls()
                        if (peerBadges.isNotEmpty()) {
                            Spacer(Modifier.width(6.dp))
                            KitteeBadges(badgeUrls = peerBadges, size = 16.dp)
                        }
                    }
                    if (chat.type.equals("group", ignoreCase = true)) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        ) {
                            Text(
                                tr(R.string.common_group),
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                val subtitle = chat.subtitleValue()
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                val time = formatUtc(chat.timestampValue())
                if (time.isNotBlank()) {
                    Text(
                        time,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun NewChatDialog(
    onDismiss: () -> Unit,
    onCreate: (String, (String?) -> Unit) -> Unit
) {
    var target by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text(tr(R.string.chats_new_title)) },
        text = {
            Column {
                Text(
                    tr(R.string.chats_new_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = target,
                    onValueChange = { value ->
                        target = value.filter { it.isLetterOrDigit() || it == '_' || it == '@' }.take(33)
                        error = null
                    },
                    label = { Text(tr(R.string.chats_target_label)) },
                    singleLine = true,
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
                    val value = target.trim()
                    if (value.isEmpty() || !Regex("^@?[A-Za-z0-9_]+$").matches(value)) {
                        error = AppLocale.get(R.string.chats_target_error)
                    } else {
                        busy = true
                        onCreate(value) { message ->
                            busy = false
                            error = message
                        }
                    }
                },
                enabled = !busy
            ) {
                if (busy) {
                    LoadingIndicator(modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                }
                Text(tr(R.string.chats_open))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !busy) { Text(tr(R.string.common_cancel)) }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatRoomScreen(
    api: KitteeApi,
    viewModel: ChatsViewModel,
    chat: ChatDto,
    currentUserId: Long?,
    onBack: () -> Unit
) {
    val ui by viewModel.state.collectAsStateWithLifecycle()
    val activeChat = ui.activeChat?.takeIf { it.id == chat.id } ?: chat
    val text = if (ui.activeChat?.id == chat.id) ui.draft else ""
    var reportTarget by remember { mutableStateOf<ReportTarget?>(null) }
    val listState = rememberLazyListState()

    LaunchedEffect(currentUserId) { viewModel.setCurrentUserId(currentUserId) }
    LaunchedEffect(chat.id) { viewModel.openChat(activeChat) }
    DisposableEffect(chat.id) {
        onDispose { viewModel.closeChat() }
    }
    LaunchedEffect(ui.messages.lastOrNull()?.id, chat.id) {
        if (ui.messages.isNotEmpty()) {
            runCatching { listState.animateScrollToItem(ui.messages.lastIndex) }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        InitialAvatar(
                            name = activeChat.titleValue(),
                            avatarUrl = activeChat.avatarUrlValue(),
                            size = 36.dp
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            activeChat.titleValue(),
                            style = MaterialTheme.typography.titleMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = tr(R.string.common_back))
                    }
                }
            )
        },
        bottomBar = {
            Surface(tonalElevation = 3.dp) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    if (ui.messagesError != null && ui.messages.isNotEmpty()) {
                        InfoBanner(tr(R.string.chats_refresh_failed), isError = true)
                        TextButton(onClick = { viewModel.refreshMessages() }) {
                            Text(tr(R.string.common_retry))
                        }
                    }
                    val err = ui.actionError
                    if (!err.isNullOrBlank()) {
                        InfoBanner(err, isError = true, modifier = Modifier.padding(bottom = 6.dp))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = text,
                            onValueChange = { viewModel.editDraft(chat.id, it) },
                            placeholder = { Text(tr(R.string.chats_message_hint)) },
                            shape = MaterialTheme.shapes.large,
                            maxLines = 4,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        IconButton(
                            onClick = { viewModel.sendMessage(chat.id) },
                            enabled = text.isNotBlank() && !ui.sending,
                            modifier = Modifier.size(52.dp)
                        ) {
                            if (ui.sending) {
                                LoadingIndicator(modifier = Modifier.size(22.dp))
                            } else {
                                Icon(
                                    Icons.AutoMirrored.Rounded.Send,
                                    contentDescription = tr(R.string.chats_send),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { padding ->
        KitteePullToRefreshBox(
            isRefreshing = ui.messagesLoading && ui.messages.isNotEmpty(),
            onRefresh = { viewModel.refreshMessages() },
            modifier = Modifier.fillMaxSize().padding(padding)
        ) {
            when {
                ui.messagesLoading && ui.messages.isEmpty() -> KitteeLoading(tr(R.string.chats_messages_loading))
                ui.messagesError != null && ui.messages.isEmpty() -> KitteeError(
                    message = ui.messagesError ?: tr(R.string.common_error),
                    onRetry = { viewModel.refreshMessages() }
                )
                ui.messages.isEmpty() -> KitteeEmpty(
                    title = tr(R.string.chats_messages_empty_title),
                    subtitle = tr(R.string.chats_messages_empty_subtitle),
                    icon = Icons.Rounded.Chat
                )
                else -> LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(ui.messages, key = { it.id }) { message ->
                        MessageBubble(
                            message = message,
                            isMine = currentUserId != null && message.senderIdValue() == currentUserId,
                            onReport = {
                                reportTarget = ReportTarget(
                                    type = "message",
                                    id = message.id,
                                    label = AppLocale.get(R.string.report_target_message, message.id)
                                )
                            }
                        )
                    }
                }
            }
        }
    }

    reportTarget?.let { target ->
        ReportDialog(api = api, target = target, onDismiss = { reportTarget = null })
    }
}

@Composable
private fun MessageBubble(message: MessageDto, isMine: Boolean, onReport: (() -> Unit)? = null) {
    val bubbleColor = if (isMine) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh
    val textColor = if (isMine) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isMine) Arrangement.End else Arrangement.Start
    ) {
        if (!isMine) {
            InitialAvatar(
                name = message.senderNameValue(),
                avatarUrl = message.senderAvatarValue(),
                size = 32.dp
            )
            Spacer(Modifier.width(8.dp))
        }
        Column(horizontalAlignment = if (isMine) Alignment.End else Alignment.Start) {
            if (!isMine) {
                val senderBadges = message.senderBadgeUrls()
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(start = 4.dp, bottom = 2.dp)
                ) {
                    Text(
                        message.senderNameValue(),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (senderBadges.isNotEmpty()) {
                        Spacer(Modifier.width(4.dp))
                        KitteeBadges(badgeUrls = senderBadges, size = 14.dp)
                    }
                }
            }
            Surface(
                shape = RoundedCornerShape(
                    topStart = 18.dp,
                    topEnd = 18.dp,
                    bottomStart = if (isMine) 18.dp else 4.dp,
                    bottomEnd = if (isMine) 4.dp else 18.dp
                ),
                color = bubbleColor,
                contentColor = textColor,
                modifier = Modifier.widthIn(max = 280.dp)
            ) {
                val messageStyle = MaterialTheme.typography.bodyMedium
                Text(
                    rememberEmojiStyled(message.textValue(), messageStyle),
                    style = messageStyle,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }
            val time = formatUtc(message.createdAt)
            if (time.isNotBlank() || onReport != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (time.isNotBlank()) {
                        Text(
                            time,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }
                    if (onReport != null) {
                        IconButton(onClick = onReport, modifier = Modifier.size(28.dp)) {
                            Icon(
                                Icons.Rounded.Flag,
                                contentDescription = tr(R.string.report_action_message),
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
