/*
 * Kittee Plus Android client
 * Copyright (C) 2026 Kittee Foundation
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */

package ru.kittee.plus.data

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * Локальный кэш отметок «нравится» для постов.
 *
 * Публичная лента, публичный профиль и список постов пользователя не отдают
 * `liked`/`liked_by_me` в ответе, поэтому без общего кэша поставленный лайк
 * терялся при переходе между вкладками и экранами. Серверные ответы, где
 * признак лайка всё же есть (лента «Для вас» и рекомендации), обновляют кэш.
 */
object LikedPostsStore {
    private val _liked = MutableStateFlow<Map<Long, Boolean>>(emptyMap())
    val liked: StateFlow<Map<Long, Boolean>> = _liked.asStateFlow()

    private fun PostDto.explicitLiked(): Boolean? = likedByMe ?: isLiked ?: liked

    /** Запоминает серверные значения там, где сервер явно вернул статус лайка. */
    fun seedFrom(posts: Iterable<PostDto>) {
        val updates = posts.mapNotNull { post ->
            post.explicitLiked()?.let { post.id to it }
        }
        if (updates.isEmpty()) return
        _liked.update { current -> current + updates }
    }

    /** Статус лайка с учётом локального кэша; иначе значение из ответа сервера. */
    fun isLiked(post: PostDto): Boolean = _liked.value[post.id] ?: post.likedValue()

    fun setLiked(postId: Long, liked: Boolean) {
        _liked.update { it + (postId to liked) }
    }

    fun clear() {
        _liked.value = emptyMap()
    }
}
