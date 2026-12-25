/*
 * Kittee Plus Android client
 * Copyright (C) 2026 Kittee Foundation
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */

package ru.kittee.plus.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.kittee.plus.data.FeedMode
import ru.kittee.plus.data.KitteeApi
import ru.kittee.plus.data.KitteeRepository
import ru.kittee.plus.data.PostDto
import ru.kittee.plus.data.userMessage

data class FeedUiState(
    val mode: FeedMode = FeedMode.FOR_YOU,
    val posts: List<PostDto> = emptyList(),
    val loading: Boolean = false,
    val loadingMore: Boolean = false,
    val error: String? = null,
    val actionError: String? = null,
    val endReached: Boolean = false,
    val loadedOnce: Boolean = false
)

class FeedViewModel(repo: KitteeRepository) : ViewModel() {
    private val api = KitteeApi(repo)
    private val _state = MutableStateFlow(FeedUiState())
    val state: StateFlow<FeedUiState> = _state.asStateFlow()

    fun ensureLoaded() {
        if (!_state.value.loadedOnce && !_state.value.loading) {
            load(_state.value.mode, reset = true)
        }
    }

    fun setMode(mode: FeedMode) {
        if (mode == _state.value.mode && _state.value.loadedOnce) return
        _state.update { it.copy(mode = mode) }
        load(mode, reset = true)
    }

    fun refresh() {
        load(_state.value.mode, reset = true)
    }

    fun loadMore() {
        val s = _state.value
        if (s.loading || s.loadingMore || s.endReached || s.posts.isEmpty()) return
        load(s.mode, reset = false)
    }

    private fun load(mode: FeedMode, reset: Boolean) {
        viewModelScope.launch {
            if (reset) {
                _state.update { it.copy(loading = true, error = null, endReached = false) }
            } else {
                _state.update { it.copy(loadingMore = true, actionError = null) }
            }
            try {
                val offset = if (reset) 0 else _state.value.posts.size
                val fresh = api.feed(mode, limit = 20, offset = offset)
                if (mode != _state.value.mode) return@launch
                _state.update { current ->
                    if (reset) {
                        current.copy(
                            posts = fresh,
                            loading = false,
                            loadingMore = false,
                            error = null,
                            endReached = fresh.size < 20,
                            loadedOnce = true
                        )
                    } else {
                        val merged = (current.posts + fresh).distinctBy { it.id }
                        current.copy(
                            posts = merged,
                            loadingMore = false,
                            error = null,
                            endReached = fresh.size < 20,
                            loadedOnce = true
                        )
                    }
                }
            } catch (e: Exception) {
                _state.update {
                    it.copy(
                        loading = false,
                        loadingMore = false,
                        error = if (reset) e.userMessage() else it.error,
                        actionError = if (reset) null else e.userMessage(),
                        loadedOnce = true
                    )
                }
            }
        }
    }

    fun toggleLike(post: PostDto) {
        viewModelScope.launch {
            val current = _state.value.posts.firstOrNull { it.id == post.id } ?: return@launch
            val wasLiked = current.likedValue()
            val optimistic = current.copy(
                likedByMe = !wasLiked,
                isLiked = null,
                liked = null,
                likesCount = (current.likeCountValue() + if (wasLiked) -1 else 1).coerceAtLeast(0)
            )
            _state.update { s -> s.copy(posts = s.posts.map { if (it.id == current.id) optimistic else it }) }
            try {
                if (wasLiked) api.unlikePost(current.id) else api.likePost(current.id)
            } catch (e: Exception) {
                _state.update { s ->
                    s.copy(
                        posts = s.posts.map { if (it.id == current.id) current else it },
                        actionError = e.userMessage()
                    )
                }
            }
        }
    }

    fun deletePost(post: PostDto, onResult: (Result<Unit>) -> Unit = {}) {
        viewModelScope.launch {
            try {
                api.deletePost(post.id)
                _state.update { s -> s.copy(posts = s.posts.filterNot { it.id == post.id }) }
                onResult(Result.success(Unit))
            } catch (e: Exception) {
                _state.update { it.copy(actionError = e.userMessage()) }
                onResult(Result.failure(e))
            }
        }
    }

    fun clearActionError() {
        _state.update { it.copy(actionError = null) }
    }
}

class FeedViewModelFactory(private val repo: KitteeRepository) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return FeedViewModel(repo) as T
    }
}
