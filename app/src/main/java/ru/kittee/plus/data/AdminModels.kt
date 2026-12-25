/*
 * Kittee Plus Android client
 * Copyright (C) 2026 Kittee Foundation
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */

package ru.kittee.plus.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import ru.kittee.plus.R
import ru.kittee.plus.ui.i18n.AppLocale

/** Ответ `GET /api/v1/admin/overview`. */
@Serializable
data class AdminOverview(
    val stats: AdminOverviewStats = AdminOverviewStats(),
    val updated: String? = null
)

@Serializable
data class AdminOverviewStats(
    val users: Long = 0,
    @SerialName("active_users") val activeUsers: Long = 0,
    val bots: Long = 0,
    val admins: Long = 0,
    @SerialName("banned_users") val bannedUsers: Long = 0,
    val posts: Long = 0,
    val comments: Long = 0,
    @SerialName("open_reports") val openReports: Long = 0,
    val reports: Long = 0,
    @SerialName("active_tokens") val activeTokens: Long = 0
)

/** Пользователь в админ-панели (`GET /api/v1/admin/users`). */
@Serializable
data class AdminUser(
    val id: Long = 0,
    val login: String = "",
    @SerialName("display_name") val displayName: String? = null,
    val name: String? = null,
    val email: String = "",
    @SerialName("email_verified") val emailVerified: Boolean = false,
    @SerialName("avatar_url") val avatarUrl: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("last_login_at") val lastLoginAt: String? = null,
    @SerialName("last_seen") val lastSeen: String? = null,
    @SerialName("is_bot") val isBot: Boolean = false,
    @SerialName("bot_kind") val botKind: String? = null,
    @SerialName("is_admin") val isAdmin: Boolean = false,
    @SerialName("is_moder") val isModer: Boolean = false,
    @SerialName("is_banned") val isBanned: Boolean = false,
    @SerialName("banned_reason") val bannedReason: String? = null,
    val verifica: Boolean = false,
    @SerialName("maxed_verifica") val maxVerified: Boolean = false,
    @SerialName("kittee_account") val kitteeAccount: Boolean = false,
    @SerialName("is_muted") val isMuted: Boolean = false,
    @SerialName("muted_until") val mutedUntil: String? = null,
    @SerialName("muted_reason") val mutedReason: String? = null,
    val posts: Long = 0,
    val followers: Long = 0,
    val following: Long = 0
) {
    fun nameValue(): String =
        displayName?.ifBlank { null } ?: name?.ifBlank { null } ?: "@$login"

    fun handle(): String = "@$login"
}

@Serializable
data class AdminUsersPage(
    val users: List<AdminUser> = emptyList(),
    val total: Long = 0,
    val limit: Int = 50,
    val offset: Int = 0
)

/** Публикация в админ-панели (`GET /api/v1/admin/posts`). */
@Serializable
data class AdminPost(
    val id: Long = 0,
    @SerialName("user_id") val userId: Long = 0,
    @SerialName("author_login") val authorLogin: String = "",
    @SerialName("author_name") val authorName: String? = null,
    @SerialName("author_avatar_url") val authorAvatarUrl: String? = null,
    val body: String = "",
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("ai_generated") val aiGenerated: Boolean = false,
    val likes: Long = 0,
    val comments: Long = 0,
    val images: Long = 0,
    val hidden: Boolean = false,
    @SerialName("hidden_reason") val hiddenReason: String? = null,
    @SerialName("hidden_at") val hiddenAt: String? = null,
    @SerialName("markdown_enabled") val markdownEnabled: Boolean = false,
    @SerialName("client_command") val clientCommand: Map<String, JsonElement>? = null,
    @SerialName("client_commands") val clientCommands: List<ClientCommand>? = null
) {
    fun authorHandle(): String = if (authorLogin.isBlank()) "@unknown" else "@$authorLogin"
    fun authorDisplay(): String = authorName?.ifBlank { null } ?: authorHandle()
}

@Serializable
data class AdminPostsPage(
    val posts: List<AdminPost> = emptyList(),
    val total: Long = 0,
    val limit: Int = 50,
    val offset: Int = 0
)

/** Жалоба в админ-панели (`GET /api/v1/admin/reports`). */
@Serializable
data class AdminReport(
    val id: Long = 0,
    @SerialName("reporter_id") val reporterId: Long = 0,
    @SerialName("reporter_login") val reporterLogin: String = "",
    @SerialName("target_type") val targetType: String = "",
    @SerialName("target_id") val targetId: Long = 0,
    @SerialName("target_excerpt") val targetExcerpt: String? = null,
    val reason: String = "",
    val details: String? = null,
    val status: String = "open",
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("reviewed_at") val reviewedAt: String? = null,
    @SerialName("reviewed_by") val reviewedBy: Long? = null,
    @SerialName("reviewed_by_login") val reviewedByLogin: String = ""
)

@Serializable
data class AdminReportsPage(
    val reports: List<AdminReport> = emptyList(),
    val total: Long = 0,
    val limit: Int = 50,
    val offset: Int = 0
)

/** Человекочитаемые названия статусов жалоб. */
fun adminReportStatusLabel(status: String): String = when (status) {
    "open" -> AppLocale.get(R.string.admin_report_status_open)
    "reviewed" -> AppLocale.get(R.string.admin_report_status_reviewed)
    "dismissed" -> AppLocale.get(R.string.admin_report_status_dismissed)
    "actioned" -> AppLocale.get(R.string.admin_report_status_actioned)
    else -> status
}

/** Человекочитаемые названия типов целей жалоб. */
fun adminTargetTypeLabel(type: String): String = when (type) {
    "post" -> AppLocale.get(R.string.admin_target_post)
    "comment" -> AppLocale.get(R.string.admin_target_comment)
    "user" -> AppLocale.get(R.string.admin_target_user)
    "message" -> AppLocale.get(R.string.admin_target_message)
    else -> type
}
