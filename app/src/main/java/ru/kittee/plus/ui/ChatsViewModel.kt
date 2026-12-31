/*
 * Kittee Plus Android client
 * Copyright (C) 2026 Kittee Foundation
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */

package ru.kittee.plus.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.kittee.plus.R
import ru.kittee.plus.data.ApiException
import ru.kittee.plus.data.ChatDto
import ru.kittee.plus.data.KitteeApi
import ru.kittee.plus.data.KitteeRepository
import ru.kittee.plus.data.MessageDto
import ru.kittee.plus.data.UserDto
import ru.kittee.plus.data.userMessage
import ru.kittee.plus.ui.i18n.AppLocale

data class ChatsUiState(
    val chats: List<ChatDto> = emptyList(),
    val loading: Boolean = false,
    val error: String? = null,
    val loadedOnce: Boolean = false,
    val activeChat: ChatDto? = null,
    val messages: List<MessageDto> = emptyList(),
    val messagesLoading: Boolean = false,
    val messagesError: String? = null,
    val draft: String = "",
    val sending: Boolean = false,
    val actionError: String? = null
)

class ChatsViewModel(repo: KitteeRepository) : ViewModel() {
    private val api = KitteeApi(repo)
    private val _state = MutableStateFlow(ChatsUiState())
    val state: StateFlow<ChatsUiState> = _state.asStateFlow()
    private var currentUserId: Long? = null
    private val drafts = mutableMapOf<Long, String>()
    private val pendingSends = mutableSetOf<Long>()
    private var messagesJob: Job? = null

    fun setCurrentUserId(id: Long?) {
        if (currentUserId == id) return
        currentUserId = id
        // Собеседник в личном чате вычисляется по отправителям сообщений.
        // Когда ID текущего пользователя становится известен, перечитываем чаты.
        if (id != null && _state.value.loadedOnce && !_state.value.loading) loadChats()
    }

    fun ensureLoaded() {
        if (!_state.value.loadedOnce && !_state.value.loading) loadChats()
    }

    fun loadChats() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            try {
                val chats = enrichChats(api.chats())
                _state.update { it.copy(chats = chats, loading = false, loadedOnce = true, error = null) }
            } catch (e: Exception) {
                _state.update { it.copy(loading = false, loadedOnce = true, error = e.userMessage()) }
            }
        }
    }

    /**
     * Сервер отдаёт список чатов без данных собеседника. Для личных чатов
     * достаём имя и аватар из последних сообщений, чтобы не показывать
     * безликое «Пользователь» и букву вместо аватарки.
     */
    private suspend fun enrichChats(chats: List<ChatDto>): List<ChatDto> = coroutineScope {
        chats.map { chat ->
            if (chat.type.equals("group", ignoreCase = true) ||
                chat.peer != null || chat.otherUser != null || chat.user != null
            ) {
                async { chat }
            } else {
                async {
                    val messages = runCatching { api.messages(chat.id) }.getOrNull().orEmpty()
                    val peer = peerFromMessages(messages)
                    if (peer != null) chat.copy(peer = peer) else chat
                }
            }
        }.awaitAll()
    }

    private fun peerFromMessages(messages: List<MessageDto>): UserDto? {
        val peerMessage = messages.lastOrNull { message ->
            val senderId = message.senderIdValue()
            senderId != null && senderId != currentUserId
        } ?: return null
        val sender = peerMessage.sender ?: peerMessage.user
        val login = sender?.login?.takeIf { it.isNotBlank() }
            ?: peerMessage.login?.takeIf { it.isNotBlank() }
            ?: sender?.username?.takeIf { it.isNotBlank() }
        val displayName = sender?.displayName?.takeIf { it.isNotBlank() }
            ?: peerMessage.displayName?.takeIf { it.isNotBlank() }
        val displayUsername = sender?.displayUsername?.takeIf { it.isNotBlank() }
            ?: peerMessage.displayUsername?.takeIf { it.isNotBlank() }
        val avatarUrl = sender?.avatarUrl?.takeIf { it.isNotBlank() }
            ?: peerMessage.avatarUrl?.takeIf { it.isNotBlank() }
        if (login == null && displayName == null && displayUsername == null && avatarUrl == null &&
            peerMessage.senderIdValue() == null
        ) {
            return null
        }
        return UserDto(
            id = peerMessage.senderIdValue(),
            login = login,
            username = login,
            displayName = displayName,
            displayUsername = displayUsername,
            avatarUrl = avatarUrl,
            badges = sender?.badges ?: peerMessage.badges
        )
    }

    fun openChat(chat: ChatDto) {
        _state.update {
            it.copy(
                activeChat = chat,
                messages = emptyList(),
                messagesError = null,
                actionError = null,
                draft = drafts[chat.id].orEmpty(),
                sending = chat.id in pendingSends
            )
        }
        loadMessages(chat.id)
    }

    fun refreshMessages() {
        _state.value.activeChat?.let { loadMessages(it.id) }
    }

    private fun loadMessages(chatId: Long) {
        messagesJob?.cancel()
        messagesJob = viewModelScope.launch {
            _state.update { it.copy(messagesLoading = true, messagesError = null) }
            try {
                val messages = api.messages(chatId)
                if (_state.value.activeChat?.id == chatId) {
                    val active = _state.value.activeChat
                    val peer = if (active != null && !active.type.equals("group", ignoreCase = true) &&
                        active.peer == null && active.otherUser == null
                    ) {
                        peerFromMessages(messages)
                    } else null
                    val enriched = if (active != null && peer != null) active.copy(peer = peer) else active
                    _state.update { current ->
                        current.copy(
                            activeChat = enriched,
                            messages = messages,
                            messagesLoading = false,
                            messagesError = null,
                            chats = if (peer != null) {
                                current.chats.map { chat ->
                                    if (chat.id == chatId) chat.copy(peer = peer) else chat
                                }
                            } else current.chats
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (_state.value.activeChat?.id == chatId) {
                    _state.update { it.copy(messagesLoading = false, messagesError = e.userMessage()) }
                }
            }
        }
    }

    fun editDraft(chatId: Long, text: String) {
        if (_state.value.activeChat?.id != chatId) return
        if (text.isEmpty()) drafts.remove(chatId) else drafts[chatId] = text
        _state.update { it.copy(draft = text, actionError = null) }
    }

    fun sendMessage(chatId: Long) {
        if (_state.value.activeChat?.id != chatId) return
        val draft = drafts[chatId] ?: return
        if (draft.isBlank() || !pendingSends.add(chatId)) return
        _state.update { it.copy(sending = true, actionError = null) }
        viewModelScope.launch {
            try {
                api.sendMessage(chatId, draft.trim())
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (_state.value.activeChat?.id == chatId) {
                    _state.update { it.copy(actionError = e.userMessage()) }
                }
                return@launch
            } finally {
                pendingSends.remove(chatId)
                if (_state.value.activeChat?.id == chatId) {
                    _state.update { it.copy(sending = false) }
                }
            }

            if (drafts[chatId] == draft) drafts.remove(chatId)
            if (_state.value.activeChat?.id == chatId) {
                _state.update { it.copy(draft = drafts[chatId].orEmpty()) }
                loadMessages(chatId)
            }
            refreshChatsQuietly()
        }
    }

    fun createChat(userId: String, onResult: (Result<String>) -> Unit) {
        viewModelScope.launch {
            val result = runCatching {
                try {
                    api.createChat(userId)
                    AppLocale.get(R.string.chats_created)
                } catch (e: ApiException) {
                    if (e.code == "chat_request_required") {
                        api.sendChatRequest(userId)
                        AppLocale.get(R.string.chats_request_sent)
                    } else {
                        throw e
                    }
                }
            }
            if (result.isSuccess) refreshChatsQuietly()
            onResult(result)
        }
    }

    private fun refreshChatsQuietly() {
        viewModelScope.launch {
            runCatching { api.chats() }.onSuccess { chats ->
                _state.update { it.copy(chats = chats) }
            }
        }
    }

    fun closeChat() {
        messagesJob?.cancel()
        _state.update {
            it.copy(
                activeChat = null, messages = emptyList(), messagesLoading = false,
                messagesError = null, actionError = null, sending = false, draft = ""
            )
        }
    }
}

class ChatsViewModelFactory(private val repo: KitteeRepository) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return ChatsViewModel(repo) as T
    }
}
