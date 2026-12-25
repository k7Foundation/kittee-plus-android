/*
 * Kittee Plus Android client
 * Copyright (C) 2026 Kittee Foundation
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */

package ru.kittee.plus.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import ru.kittee.plus.data.KitteeApi
import ru.kittee.plus.data.KitteeRepository
import ru.kittee.plus.data.NotificationDto
import ru.kittee.plus.data.userMessage
import java.time.Instant

data class NotificationsUiState(
    val notifications: List<NotificationDto> = emptyList(),
    val unread: Int = 0,
    val loading: Boolean = false,
    val error: String? = null,
    val loadedOnce: Boolean = false,
    val connected: Boolean = false
)

class NotificationsViewModel(private val repo: KitteeRepository) : ViewModel() {
    private val api = KitteeApi(repo)
    private val _state = MutableStateFlow(NotificationsUiState())
    val state: StateFlow<NotificationsUiState> = _state.asStateFlow()

    private val json = repo.json
    private var webSocket: WebSocket? = null
    private var reconnectJob: Job? = null
    private var closed = false

    fun ensureLoaded() {
        if (!_state.value.loadedOnce && !_state.value.loading) load()
        connect()
    }

    fun load() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            try {
                val page = api.notifications()
                _state.update { current ->
                    val merged = (current.notifications + page.notifications).distinctBy { it.id }
                        .sortedByDescending { it.createdAt ?: "" }
                    current.copy(
                        notifications = merged,
                        unread = page.unread,
                        loading = false,
                        error = null,
                        loadedOnce = true
                    )
                }
            } catch (e: Exception) {
                _state.update { it.copy(loading = false, error = e.userMessage(), loadedOnce = true) }
            }
        }
    }

    fun connect() {
        if (closed || webSocket != null) return
        val socket = repo.openNotificationSocket(object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                viewModelScope.launch { _state.update { it.copy(connected = true) } }
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                val notification = parseNotification(text) ?: return
                viewModelScope.launch { onIncoming(notification) }
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                handleDisconnect()
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                handleDisconnect()
            }
        })
        if (socket == null) {
            scheduleReconnect()
        } else {
            webSocket = socket
        }
    }

    private fun onIncoming(notification: NotificationDto) {
        _state.update { current ->
            if (current.notifications.any { it.id == notification.id }) {
                current
            } else {
                current.copy(
                    notifications = listOf(notification) + current.notifications,
                    unread = if (notification.isRead) current.unread else current.unread + 1
                )
            }
        }
    }

    private fun parseNotification(text: String): NotificationDto? {
        return runCatching {
            val root = json.parseToJsonElement(text)
            val obj = root as? JsonObject ?: return null
            val target = (obj["notification"] as? JsonObject)
                ?: (obj["data"] as? JsonObject)
                ?: obj
            // Служебные события без id игнорируем.
            if (target["id"] == null) return null
            json.decodeFromJsonElement(NotificationDto.serializer(), target)
        }.getOrNull()
    }

    private fun handleDisconnect() {
        if (closed) return
        webSocket = null
        _state.update { it.copy(connected = false) }
        scheduleReconnect()
    }

    private fun scheduleReconnect() {
        if (closed || reconnectJob?.isActive == true) return
        reconnectJob = viewModelScope.launch {
            delay(5_000)
            reconnectJob = null
            if (!closed) connect()
        }
    }

    fun markRead(id: Long) {
        val target = _state.value.notifications.firstOrNull { it.id == id } ?: return
        if (target.isRead) return
        viewModelScope.launch {
            _state.update { current ->
                current.copy(
                    notifications = current.notifications.map {
                        if (it.id == id) it.copy(readAt = Instant.now().toString()) else it
                    },
                    unread = (current.unread - 1).coerceAtLeast(0)
                )
            }
            runCatching { api.markNotificationRead(id) }.onFailure { load() }
        }
    }

    fun markAllRead() {
        if (_state.value.unread == 0) return
        viewModelScope.launch {
            val now = Instant.now().toString()
            _state.update { current ->
                current.copy(
                    notifications = current.notifications.map {
                        if (it.isRead) it else it.copy(readAt = now)
                    },
                    unread = 0
                )
            }
            runCatching { api.markAllNotificationsRead() }.onFailure { load() }
        }
    }

    fun refresh() = load()

    override fun onCleared() {
        closed = true
        reconnectJob?.cancel()
        webSocket?.close(1000, "screen closed")
        webSocket = null
        super.onCleared()
    }
}

class NotificationsViewModelFactory(private val repo: KitteeRepository) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return NotificationsViewModel(repo) as T
    }
}
