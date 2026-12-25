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
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import ru.kittee.plus.data.FeedMode
import ru.kittee.plus.data.KitteeApi
import ru.kittee.plus.data.KitteeRepository
import ru.kittee.plus.data.LikedPostsStore
import ru.kittee.plus.data.PostDto
import ru.kittee.plus.data.userMessage

private const val FEED_PAGE_SIZE = 20

private fun orderForDisplay(mode: FeedMode, posts: List<PostDto>): List<PostDto> =
    // В любимой ленте и рекомендациях посты, которые уже понравились,
    // не должны висеть наверху; публичная лента остаётся хронологической.
    if (mode == FeedMode.PUBLIC) posts else posts.sortedBy { LikedPostsStore.isLiked(it) }

data class FeedUiState(
    val mode: FeedMode = FeedMode.FOR_YOU,
    val posts: List<PostDto> = emptyList(),
    val loading: Boolean = false,
    val loadingMore: Boolean = false,
    val error: String? = null,
    val actionError: String? = null,
    val endReached: Boolean = false,
    val loadedOnce: Boolean = false,
    val nextOffset: Int = 0
)

class FeedViewModel(repo: KitteeRepository) : ViewModel() {
    private val api = KitteeApi(repo)
    private val _state = MutableStateFlow(FeedUiState())
    val state: StateFlow<FeedUiState> = _state.asStateFlow()

    private var loadJob: Job? = null
    private var generation = 0

    fun ensureLoaded() {
        if (!_state.value.loadedOnce && !_state.value.loading) {
            load(_state.value.mode, reset = true, keepPosts = false)
        }
    }

    fun setMode(mode: FeedMode) {
        if (mode == _state.value.mode && _state.value.loadedOnce) return
        // Смена режима не должна показывать посты прошлой ленты под новым чипом.
        _state.update { FeedUiState(mode = mode) }
        load(mode, reset = true, keepPosts = false)
    }

    fun refresh() {
        val mode = _state.value.mode
        load(mode, reset = true, keepPosts = _state.value.posts.isNotEmpty())
    }

    fun loadMore() {
        val s = _state.value
        if (s.loading || s.loadingMore || s.endReached || s.posts.isEmpty()) return
        load(s.mode, reset = false, keepPosts = true)
    }

    private fun load(mode: FeedMode, reset: Boolean, keepPosts: Boolean) {
        loadJob?.cancel()
        val requestGeneration = ++generation
        val previousOffset = if (reset) 0 else _state.value.nextOffset
        if (reset) {
            _state.update { current ->
                current.copy(
                    mode = mode,
                    loading = true,
                    loadingMore = false,
                    error = null,
                    posts = if (keepPosts) current.posts else emptyList(),
                    endReached = if (keepPosts) current.endReached else false,
                    loadedOnce = if (keepPosts) current.loadedOnce else false,
                    nextOffset = if (keepPosts) current.nextOffset else 0
                )
            }
        } else {
            _state.update { it.copy(loadingMore = true, actionError = null) }
        }
        loadJob = viewModelScope.launch {
            try {
                val fresh = api.feed(mode, limit = FEED_PAGE_SIZE, offset = previousOffset)
                if (mode != _state.value.mode || requestGeneration != generation) return@launch
                _state.update { current ->
                    if (reset) {
                        current.copy(
                            posts = orderForDisplay(mode, fresh.distinctBy { it.id }),
                            loading = false,
                            loadingMore = false,
                            error = null,
                            endReached = fresh.size < FEED_PAGE_SIZE,
                            loadedOnce = true,
                            nextOffset = fresh.size
                        )
                    } else {
                        current.copy(
                            posts = orderForDisplay(mode, (current.posts + fresh).distinctBy { it.id }),
                            loading = false,
                            loadingMore = false,
                            error = null,
                            // Смещение считаем по сырому ответу сервера, а не по размеру
                            // списка после дедупликации, иначе страницы могут пропускаться.
                            endReached = fresh.size < FEED_PAGE_SIZE,
                            loadedOnce = true,
                            nextOffset = previousOffset + fresh.size
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (mode != _state.value.mode || requestGeneration != generation) return@launch
                _state.update { current ->
                    if (reset) {
                        current.copy(
                            loading = false,
                            loadingMore = false,
                            error = e.userMessage(),
                            loadedOnce = true
                        )
                    } else {
                        current.copy(
                            loadingMore = false,
                            actionError = e.userMessage()
                        )
                    }
                }
            }
        }
    }

    fun toggleLike(post: PostDto) {
        viewModelScope.launch {
            val current = _state.value.posts.firstOrNull { it.id == post.id } ?: return@launch
            val wasLiked = LikedPostsStore.isLiked(current)
            val nextLiked = !wasLiked
            LikedPostsStore.setLiked(current.id, nextLiked)
            val optimistic = current.copy(
                likedByMe = nextLiked,
                isLiked = null,
                liked = null,
                likesCount = (current.likeCountValue() + if (wasLiked) -1 else 1).coerceAtLeast(0)
            )
            _state.update { s -> s.copy(posts = s.posts.map { if (it.id == current.id) optimistic else it }) }
            try {
                if (wasLiked) api.unlikePost(current.id) else api.likePost(current.id)
                LikedPostsStore.setLiked(current.id, nextLiked)
            } catch (e: Exception) {
                LikedPostsStore.setLiked(current.id, wasLiked)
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
