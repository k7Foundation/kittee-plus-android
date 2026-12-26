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
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.longOrNull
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
    val connected: Boolean = false,
    val clearing: Boolean = false,
    val clearError: String? = null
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
                    current.copy(
                        notifications = page.notifications.distinctBy { it.id }
                            .sortedByDescending { it.createdAt ?: "" },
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
                viewModelScope.launch { handleSocketMessage(text) }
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

    private fun handleSocketMessage(text: String) {
        val root = runCatching { json.parseToJsonElement(text) as? JsonObject }.getOrNull() ?: return
        when (root.stringValue("type")) {
            "notifications_cleared" -> {
                val readOnly = root["read_only"]?.let { (it as? JsonPrimitive)?.booleanOrNull } ?: false
                applyClearedLocally(readOnly)
                return
            }
            "notification_deleted" -> {
                val id = root["id"]?.let { (it as? JsonPrimitive)?.longOrNull } ?: return
                applyDeletedLocally(id)
                return
            }
        }
        val target = (root["notification"] as? JsonObject)
            ?: (root["data"] as? JsonObject)
            ?: root
        // Служебные события без id игнорируем.
        if (target["id"] == null) return
        val notification = runCatching {
            json.decodeFromJsonElement(NotificationDto.serializer(), target)
        }.getOrNull() ?: return
        onIncoming(notification)
    }

    private fun JsonObject.stringValue(key: String): String? =
        (this[key] as? JsonPrimitive)?.contentOrNull

    private fun onIncoming(notification: NotificationDto) {
        _state.update { current ->
            if (current.notifications.any { it.id == notification.id }) {
                current
            } else {
                current.copy(
                    notifications = (listOf(notification) + current.notifications).distinctBy { it.id },
                    unread = if (notification.isRead) current.unread else current.unread + 1
                )
            }
        }
    }

    private fun applyClearedLocally(readOnly: Boolean) {
        _state.update { current ->
            if (readOnly) {
                current.copy(
                    notifications = current.notifications.filterNot { it.isRead },
                    clearError = null
                )
            } else {
                current.copy(
                    notifications = emptyList(),
                    unread = 0,
                    clearError = null
                )
            }
        }
    }

    private fun applyDeletedLocally(id: Long) {
        _state.update { current ->
            val target = current.notifications.firstOrNull { it.id == id } ?: return@update current
            current.copy(
                notifications = current.notifications.filterNot { it.id == id },
                unread = if (target.isRead) current.unread else (current.unread - 1).coerceAtLeast(0),
                clearError = null
            )
        }
    }

    /** Очистка уведомлений: все или только прочитанные. Локальный список меняем только после успеха. */
    fun clearNotifications(readOnly: Boolean) {
        if (_state.value.clearing) return
        viewModelScope.launch {
            _state.update { it.copy(clearing = true, clearError = null) }
            try {
                api.clearNotifications(readOnly)
                applyClearedLocally(readOnly)
                _state.update { it.copy(clearing = false) }
            } catch (e: Exception) {
                _state.update { it.copy(clearing = false, clearError = e.userMessage()) }
            }
        }
    }

    /** Удалить одно уведомление; при ошибке список остаётся прежним. */
    fun deleteNotification(id: Long) {
        if (_state.value.clearing) return
        viewModelScope.launch {
            _state.update { it.copy(clearing = true, clearError = null) }
            try {
                api.deleteNotification(id)
                applyDeletedLocally(id)
                _state.update { it.copy(clearing = false) }
            } catch (e: Exception) {
                _state.update { it.copy(clearing = false, clearError = e.userMessage()) }
            }
        }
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
