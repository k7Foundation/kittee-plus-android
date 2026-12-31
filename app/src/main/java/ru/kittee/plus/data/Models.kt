/*
 * Kittee Plus Android client
 * Copyright (C) 2026 Kittee Foundation
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */

package ru.kittee.plus.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import ru.kittee.plus.R
import ru.kittee.plus.ui.i18n.AppLocale

const val OFFICIAL_INSTANCE_ID = "official"
const val OFFICIAL_INSTANCE_URL = "https://kitteeplus.nikiya.xyz"
const val DEFAULT_BANNER_PATH = "/assets/standartbanner.png"

/**
 * Сервер возвращает медиа-пути относительно корня инстанса
 * (`/uploads/avatars/…`, `/assets/standartbanner.png`, `/assets/badge/…`).
 * Здесь они превращаются в абсолютные URL текущего активного инстанса.
 */
object MediaUrl {
    @Volatile
    private var root: String = OFFICIAL_INSTANCE_URL

    fun setRoot(instanceRoot: String) {
        root = instanceRoot.trim().trimEnd('/').ifBlank { OFFICIAL_INSTANCE_URL }
    }

    fun resolve(path: String?): String? {
        val value = path?.trim().orEmpty()
        if (value.isEmpty()) return null
        if (value.startsWith("http://", true) || value.startsWith("https://", true) || value.startsWith("data:", true)) {
            return value
        }
        if (value.startsWith("//")) return "https:$value"
        return root + "/" + value.trimStart('/')
    }
}

@Serializable
data class AppInstance(
    val id: String = OFFICIAL_INSTANCE_ID,
    val name: String = "Kittee Plus",
    val url: String = OFFICIAL_INSTANCE_URL,
    val apiBase: String = "/api/v1",
    val official: Boolean = true,
    val kvSupported: Boolean = false
) {
    fun apiBaseUrl(): String = url.trimEnd('/') + "/" + apiBase.trim('/')
    fun rootUrl(): String = url.trimEnd('/')
}

internal fun AppInstance.verificationTokenFor(link: String): String? {
    val root = rootUrl().toHttpUrlOrNull() ?: return null
    if (!root.isHttps || root.username.isNotEmpty() || root.password.isNotEmpty()) return null
    val endpoint = if (link.startsWith("kitteeplus://verify?")) {
        // Legacy links carry no server identity. Never route them to a custom instance.
        if (id != OFFICIAL_INSTANCE_ID || rootUrl() != OFFICIAL_INSTANCE_URL) return null
        link.replaceFirst("kitteeplus://verify", "$OFFICIAL_INSTANCE_URL/verify")
    } else link
    val url = endpoint.toHttpUrlOrNull() ?: return null
    val expected = root.newBuilder().addPathSegment("verify").build()
    if (!url.isHttps || url.host != expected.host || url.port != expected.port ||
        url.encodedPath != expected.encodedPath || url.username.isNotEmpty() || url.password.isNotEmpty()
    ) return null
    return url.queryParameterValues("token").singleOrNull()?.takeIf { it.isNotBlank() }
}

@Serializable
data class InstanceConfig(
    val service: String = "",
    @SerialName("api_version") val apiVersion: String = "",
    @SerialName("api_base") val apiBase: String = "/api/v1",
    @SerialName("instance_name") val instanceName: String = "Kittee Plus",
    @SerialName("registration_enabled") val registrationEnabled: Boolean = true,
    @SerialName("require_email_verification") val requireEmailVerification: Boolean = false,
    @SerialName("registration_disabled_reason") val registrationDisabledReason: String = "",
    @SerialName("official_instance") val officialInstance: Boolean = false,
    @SerialName("kv_supported") val kvSupported: Boolean = false
)

@Serializable
data class LoginResponse(
    val token: String = "",
    @SerialName("expires_at") val expiresAt: String? = null,
    val user: UserDto? = null
)

@Serializable
data class RegisterResponse(
    val status: String = "ok",
    @SerialName("user_id") val userId: Long? = null
)

@Serializable
data class UserDto(
    val id: Long? = null,
    val login: String? = null,
    @SerialName("display_name") val displayName: String? = null,
    val email: String? = null,
    @SerialName("email_verified") val emailVerified: Boolean = false,
    @SerialName("email_missing") val emailMissing: Boolean = false,
    @SerialName("avatar_url") val avatarUrl: String? = null,
    @SerialName("banner_url") val bannerUrl: String? = null,
    val username: String? = null,
    @SerialName("display_username") val displayUsername: String? = null,
    @SerialName("is_bot") val isBot: Boolean = false,
    @SerialName("bot_kind") val botKind: String? = null,
    @SerialName("is_admin") val isAdmin: Boolean = false,
    val badges: JsonElement? = null,
    val banner: JsonElement? = null,
    val kv: Boolean = false,
    @SerialName("original_kv_user") val originalKvUser: Boolean = false,
    @SerialName("account_migrated") val accountMigrated: Boolean = false,
    @SerialName("is_banned") val isBanned: Boolean = false,
    @SerialName("banned_reason") val bannedReason: String? = null,
    @SerialName("is_muted") val isMuted: Boolean = false,
    @SerialName("muted_until") val mutedUntil: String? = null,
    @SerialName("muted_reason") val mutedReason: String? = null,
    @SerialName("migrated_from_kv") val migratedFromKv: Boolean = false,
    @SerialName("created_at") val createdAt: String? = null,
    val followers: JsonElement? = null,
    val following: JsonElement? = null,
    val subscribers: JsonElement? = null,
    val subscriptions: JsonElement? = null,
    @SerialName("is_subscribed") val isSubscribed: Boolean = false,
    @SerialName("is_mutual") val isMutual: Boolean = false,
    @SerialName("is_self") val isSelf: Boolean = false,
    val posts: JsonElement? = null,
    @SerialName("posts_list") val postsList: List<PostDto>? = null
) {
    fun nameValue(): String =
        displayName?.ifBlank { null } ?: displayUsername?.ifBlank { null } ?: login?.let { "@$it" } ?: AppLocale.get(R.string.common_user_fallback)

    fun subscriberCount(): Int = subscribers.asIntOrNull() ?: followers.asIntOrNull() ?: 0
    fun subscriptionCount(): Int = subscriptions.asIntOrNull() ?: following.asIntOrNull() ?: 0
    fun postCount(): Int = posts.asIntOrNull() ?: postsList?.size ?: 0
    fun isMigratedFromKv(): Boolean =
        migratedFromKv || kv || originalKvUser || accountMigrated

    fun bannerImageUrl(): String? {
        val fromBanner: String? = when (val b = banner) {
            is JsonPrimitive -> b.contentOrNull
            is JsonObject -> (b["url"] ?: b["banner_url"] ?: b["path"] ?: b["image_url"])
                ?.let { (it as? JsonPrimitive)?.contentOrNull }
            else -> null
        }
        val usable = fromBanner?.takeIf {
            it.isNotBlank() && (it.startsWith("/") || it.startsWith("http", true) || it.startsWith("//") || it.contains("."))
        }
        // `/me` не отдаёт banner_url, поэтому баннер берётся из профиля `/users/{id}/profile`;
        // если пользовательского баннера нет — показываем стандартный баннер инстанса.
        return usable ?: bannerUrl?.takeIf { it.isNotBlank() } ?: DEFAULT_BANNER_PATH
    }

    fun badgeUrls(): List<String> = badges.stringList().mapNotNull { MediaUrl.resolve(it) }
}

@Serializable
data class PostDto(
    val id: Long = 0,
    val body: String = "",
    /** Безопасный HTML после Markdown-рендера на сервере (если сервер его прислал). */
    @SerialName("body_html") val bodyHtml: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
    @SerialName("ai_generated") val aiGenerated: Boolean = false,
    val likes: JsonElement? = null,
    val comments: JsonElement? = null,
    val images: JsonElement? = null,
    val liked: Boolean? = null,
    @SerialName("liked_by_me") val likedByMe: Boolean? = null,
    @SerialName("is_liked") val isLiked: Boolean? = null,
    @SerialName("user_id") val userId: Long? = null,
    @SerialName("author_id") val authorId: Long? = null,
    val login: String? = null,
    @SerialName("username") val username: String? = null,
    @SerialName("display_name") val displayName: String? = null,
    @SerialName("display_username") val displayUsername: String? = null,
    @SerialName("avatar_url") val avatarUrl: String? = null,
    val user: UserDto? = null,
    val author: UserDto? = null,
    @SerialName("group_id") val groupId: Long? = null,
    @SerialName("group_name") val groupName: String? = null,
    val score: Double? = null,
    val reasons: JsonElement? = null,
    @SerialName("likes_count") val likesCount: Int? = null,
    @SerialName("comments_count") val commentsCount: Int? = null,
    @SerialName("markdown_enabled") val markdownEnabled: Boolean = false,
    @SerialName("client_command") val clientCommand: Map<String, JsonElement>? = null,
    @SerialName("client_commands") val clientCommands: List<ClientCommand>? = null
) {
    fun authorUser(): UserDto? = author ?: user
    fun authorIdValue(): Long? = authorId ?: userId ?: author?.id ?: user?.id
    fun authorLoginValue(): String =
        login ?: username ?: author?.login ?: user?.login ?: "unknown"
    fun authorNameValue(): String =
        displayName?.ifBlank { null } ?: author?.displayName?.ifBlank { null }
        ?: displayUsername?.ifBlank { null } ?: user?.displayName?.ifBlank { null }
        ?: author?.displayUsername?.ifBlank { null } ?: user?.displayUsername?.ifBlank { null }
        ?: authorLoginValue()
    fun authorAvatarValue(): String? =
        avatarUrl ?: author?.avatarUrl ?: user?.avatarUrl
    fun authorBadgeUrls(): List<String> =
        authorUser()?.badgeUrls().orEmpty()
    fun likeCountValue(): Int = likesCount ?: likes.asIntOrNull() ?: 0
    fun commentCountValue(): Int = commentsCount ?: comments.asIntOrNull() ?: 0
    fun likedValue(): Boolean = likedByMe ?: isLiked ?: liked ?: false
    fun imageUrls(): List<String> = images.asImageUrlList().mapNotNull { MediaUrl.resolve(it) }

    /** Клиентская команда (Client/Update) из `client_command`/`client_commands` поста. */
    fun clientUpdateInfo(): ClientUpdateInfo? {
        val cmd = clientCommand
        val supported = clientCommands?.firstOrNull {
            it.supported && it.command.equals("Client/Update", ignoreCase = true)
        }
        val param: (String) -> String? = { key ->
            cmd?.get(key)?.let { if (it is JsonPrimitive) it.contentOrNull else null }?.trim()?.ifBlank { null }
        }
        val parsed = parseClientUpdateShortcode(body)
        val command = param("command")?.takeIf { it.equals("Client/Update", ignoreCase = true) }
            ?: supported?.command
            ?: parsed?.let { "Client/Update" }
        if (!command.equals("Client/Update", ignoreCase = true)) return null
        val title = param("title").orEmpty()
        val fallbackText = param("text") ?: cmd?.get("message")?.let { if (it is JsonPrimitive) it.contentOrNull else null }
        val text = cleanClientUpdateText(body) ?: fallbackText ?: ""
        val version = param("version") ?: supported?.version?.takeIf { it.isNotBlank() } ?: parsed?.first
        val url = sanitizeClientUpdateUrl(
            param("url") ?: supported?.url?.takeIf { it.isNotBlank() } ?: parsed?.second
        )
        return ClientUpdateInfo(title = title, text = text, version = version, url = url)
    }

    companion object {
        private val clientUpdateShortcodeRegex =
            Regex("""(?i)(?:@)?#@Client/Update(?:\?([^\s]+))?""")

        fun cleanClientUpdateText(message: String?): String? {
            val cleaned = message?.replace(clientUpdateShortcodeRegex, "")?.trim()
            return cleaned?.takeIf { it.isNotBlank() }
        }

        fun sanitizeClientUpdateUrl(raw: String?): String? {
            val url = raw?.trim()?.takeIf { it.isNotBlank() } ?: return null
            return url.takeIf { it.startsWith("http://", true) || it.startsWith("https://", true) }
        }

        /** Разбирает `@#@Client/Update?version=...&url=...` без учёта регистра команды. */
        fun parseClientUpdateShortcode(message: String?): Pair<String?, String?>? {
            val match = clientUpdateShortcodeRegex.find(message ?: return null) ?: return null
            val query = match.groupValues.getOrNull(1).orEmpty()
            if (query.isBlank()) return null to null
            var version: String? = null
            var url: String? = null
            for (part in query.split('&')) {
                val key = part.substringBefore('=', "")
                val value = runCatching {
                    java.net.URLDecoder.decode(part.substringAfter('=', ""), "UTF-8")
                }.getOrDefault(part.substringAfter('=', ""))
                when (key.lowercase()) {
                    "version" -> version = value.trim().ifBlank { null }
                    "url" -> url = value.trim().ifBlank { null }
                }
            }
            return version to url
        }
    }
}

@Serializable
data class CommentDto(
    val id: Long = 0,
    val body: String = "",
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("post_id") val postId: Long? = null,
    @SerialName("user_id") val userId: Long? = null,
    @SerialName("author_id") val authorId: Long? = null,
    val login: String? = null,
    @SerialName("display_name") val displayName: String? = null,
    @SerialName("display_username") val displayUsername: String? = null,
    @SerialName("avatar_url") val avatarUrl: String? = null,
    val badges: JsonElement? = null,
    val user: UserDto? = null,
    val author: UserDto? = null
) {
    fun authorUser(): UserDto? = author ?: user
    fun authorIdValue(): Long? = authorId ?: userId ?: author?.id ?: user?.id
    fun authorLoginValue(): String = login ?: author?.login ?: user?.login ?: "unknown"
    fun authorNameValue(): String =
        displayName?.ifBlank { null } ?: author?.displayName?.ifBlank { null }
        ?: displayUsername?.ifBlank { null } ?: author?.displayUsername?.ifBlank { null }
        ?: authorLoginValue()
    fun authorAvatarValue(): String? = avatarUrl ?: author?.avatarUrl ?: user?.avatarUrl
    fun authorBadgeUrls(): List<String> =
        (authorUser()?.badgeUrls().orEmpty() + badges.stringList().mapNotNull { MediaUrl.resolve(it) })
            .distinct()
}

@Serializable
data class ChatDto(
    val id: Long = 0,
    val type: String = "private",
    val name: String? = null,
    val title: String? = null,
    @SerialName("last_message") val lastMessage: JsonElement? = null,
    @SerialName("last_at") val lastAt: String? = null,
    @SerialName("last_message_at") val lastMessageAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    val user: UserDto? = null,
    val peer: UserDto? = null,
    @SerialName("other_user") val otherUser: UserDto? = null,
    @SerialName("user_id") val userId: Long? = null,
    @SerialName("other_user_id") val otherUserId: Long? = null,
    val members: JsonElement? = null
) {
    /** Отображаемое имя чата: для личного чата — отображаемое имя собеседника (с fallback на логин),
     * для группового — название группы. Никогда не используется fallback «Чат #XX». */
    fun titleValue(): String =
        when (type.equals("group", ignoreCase = true)) {
            true -> name?.takeIf { it.isNotBlank() }
                ?: title?.takeIf { it.isNotBlank() }
                ?: AppLocale.get(R.string.chats_kind_group)
            false -> peer?.displayName?.takeIf { it.isNotBlank() }
                ?: peer?.login?.takeIf { it.isNotBlank() }
                ?: otherUser?.displayName?.takeIf { it.isNotBlank() }
                ?: otherUser?.login?.takeIf { it.isNotBlank() }
                ?: user?.displayName?.takeIf { it.isNotBlank() }
                ?: user?.login?.takeIf { it.isNotBlank() }
                ?: AppLocale.get(R.string.common_user_fallback)
        }

    fun avatarUrlValue(): String? =
        peer?.avatarUrl ?: otherUser?.avatarUrl ?: user?.avatarUrl

    fun subtitleValue(): String? = when (val m = lastMessage) {
        is JsonPrimitive -> m.contentOrNull
        is JsonObject -> (m["body"] ?: m["text"] ?: m["message"])?.let { el ->
            if (el is JsonPrimitive) el.contentOrNull else null
        }
        else -> null
    }

    fun timestampValue(): String? = lastAt ?: lastMessageAt ?: updatedAt ?: createdAt

    /** Бейджи собеседника/создателя чата (из вложенного пользователя). */
    fun peerBadgeUrls(): List<String> =
        (peer?.badgeUrls().orEmpty() + otherUser?.badgeUrls().orEmpty() + user?.badgeUrls().orEmpty()).distinct()
}

@Serializable
data class MessageDto(
    val id: Long = 0,
    val body: String? = null,
    val text: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("user_id") val userId: Long? = null,
    @SerialName("sender_id") val senderId: Long? = null,
    @SerialName("from_id") val fromId: Long? = null,
    val login: String? = null,
    val user: UserDto? = null,
    val sender: UserDto? = null,
    @SerialName("display_name") val displayName: String? = null,
    @SerialName("display_username") val displayUsername: String? = null,
    @SerialName("avatar_url") val avatarUrl: String? = null,
    val badges: JsonElement? = null
) {
    fun textValue(): String = body ?: text ?: ""
    fun senderIdValue(): Long? = senderId ?: fromId ?: userId ?: sender?.id ?: user?.id
    fun senderNameValue(): String =
        displayName?.ifBlank { null } ?: sender?.displayName?.ifBlank { null }
        ?: displayUsername?.ifBlank { null } ?: sender?.displayUsername?.ifBlank { null }
        ?: sender?.login ?: login ?: user?.displayName?.ifBlank { null } ?: user?.login ?: AppLocale.get(R.string.common_user_fallback)
    fun senderAvatarValue(): String? = avatarUrl ?: sender?.avatarUrl ?: user?.avatarUrl
    fun senderBadgeUrls(): List<String> =
        ((sender ?: user)?.badgeUrls().orEmpty() + badges.stringList().mapNotNull { MediaUrl.resolve(it) })
            .distinct()
}

@Serializable
data class NotificationDto(
    val id: Long = 0,
    val type: String? = null,
    val template: String? = null,
    val params: Map<String, JsonElement> = emptyMap(),
    @SerialName("actor_id") val actorId: Long? = null,
    @SerialName("actor_login") val actorLogin: String? = null,
    @SerialName("actor_avatar_url") val actorAvatarUrl: String? = null,
    @SerialName("actor_badges") val actorBadges: JsonElement? = null,
    @SerialName("post_id") val postId: Long? = null,
    val message: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("read_at") val readAt: String? = null
) {
    val isRead: Boolean get() = !readAt.isNullOrBlank()

    fun actorNameValue(): String {
        val actor = params["actor"]?.let { if (it is JsonPrimitive) it.contentOrNull else null }
            ?: actorLogin?.let { if (it.startsWith("@")) it else "@$it" }
            ?: AppLocale.get(R.string.notif_someone)
        return actor
    }

    fun actorBadgeUrls(): List<String> =
        actorBadges.stringList().mapNotNull { MediaUrl.resolve(it) }

    fun localizedText(): String {
        val actor = params["actor"]?.let { if (it is JsonPrimitive) it.contentOrNull else null }
            ?: actorLogin?.let { if (it.startsWith("@")) it else "@$it" }
            ?: AppLocale.get(R.string.notif_someone)
        val preview = params["preview"]?.let { if (it is JsonPrimitive) it.contentOrNull else null }
        return when (template) {
            "like_post" -> AppLocale.get(R.string.notif_like_post, actor)
            "like_photos" -> AppLocale.get(R.string.notif_like_photos, actor)
            "comment_post" -> AppLocale.get(R.string.notif_comment_post, actor, preview ?: "…")
            "follow_user" -> AppLocale.get(R.string.notif_follow_user, actor)
            "post_hidden" -> {
                val reason = params["reason"]?.let { if (it is JsonPrimitive) it.contentOrNull else null }
                if (reason.isNullOrBlank()) AppLocale.get(R.string.notif_post_hidden_no_reason, actor)
                else AppLocale.get(R.string.notif_post_hidden, actor, reason)
            }
            "request_email" -> AppLocale.get(R.string.notif_request_email, actor)
            "client_update" -> clientUpdateInfo()?.let { info ->
                info.title.ifBlank { info.text.lineSequence().firstOrNull().orEmpty().trim() }
            }?.takeIf { it.isNotBlank() } ?: AppLocale.get(R.string.notif_client_update)
            "support_reply" -> {
                val reply = message?.trim().orEmpty().ifBlank {
                    params["message"]?.let { if (it is JsonPrimitive) it.contentOrNull else null }.orEmpty()
                }
                if (reply.isBlank()) AppLocale.get(R.string.notif_support_reply_empty, actor)
                else AppLocale.get(R.string.notif_support_reply, actor, reply)
            }
            else -> message ?: when (type) {
                "like" -> AppLocale.get(R.string.notif_like_post, actor)
                "comment" -> AppLocale.get(R.string.notif_comment_post, actor, preview ?: "…")
                "follow" -> AppLocale.get(R.string.notif_follow_user, actor)
                "client_command" -> clientUpdateInfo()?.let { info ->
                    info.title.ifBlank { info.text.lineSequence().firstOrNull().orEmpty().trim() }
                }?.takeIf { it.isNotBlank() } ?: AppLocale.get(R.string.notif_client_update)
                "support_reply" -> AppLocale.get(R.string.notif_support_reply_empty, actor)
                else -> AppLocale.get(R.string.notif_default)
            }
        }
    }

    fun isClientCommand(): Boolean =
        type == "client_command" || template == "client_update" ||
            Regex("""(?i)(?:@)?#@Client/Update""").containsMatchIn(message.orEmpty())

    /**
     * Разбирает команду `Client/Update` из структурных `params` или шорткода в `message`.
     * Возвращает null, если это не команда обновления. Произвольные команды не исполняются.
     */
    fun clientUpdateInfo(): ClientUpdateInfo? {
        if (!isClientCommand()) return null
        val param: (String) -> String? = { key ->
            params[key]?.let { if (it is JsonPrimitive) it.contentOrNull else null }?.trim()?.ifBlank { null }
        }
        val parsed = PostDto.parseClientUpdateShortcode(message)
        val command = param("command") ?: if (parsed != null) "Client/Update" else null
        if (!command.equals("Client/Update", ignoreCase = true)) return null
        val title: String = param("title").orEmpty()
        val fallbackText: String? =
            param("text") ?: params["message"]?.let { if (it is JsonPrimitive) it.contentOrNull else null }
        val text: String = PostDto.cleanClientUpdateText(message) ?: fallbackText ?: ""
        val version = param("version") ?: parsed?.first
        val url = PostDto.sanitizeClientUpdateUrl(param("url") ?: parsed?.second)
        return ClientUpdateInfo(title = title, text = text, version = version, url = url)
    }
}

/** Одна клиентская команда из `client_commands`/`client_command`. */
@Serializable
data class ClientCommand(
    val command: String = "",
    val supported: Boolean = true,
    val version: String? = null,
    val url: String? = null,
    @SerialName("shortcode") val shortcode: String? = null
)

/** Разобранная команда обновления клиента (`Client/Update`). */
data class ClientUpdateInfo(
    val title: String = "",
    val text: String = "",
    val version: String? = null,
    val url: String? = null
)

/** Обращение в поддержку (`/support/contact`, `/support/appeal`, `/support/messages`). */
@Serializable
data class SupportMessageDto(
    val id: Long = 0,
    @SerialName("user_id") val userId: Long? = null,
    val login: String? = null,
    @SerialName("display_name") val displayName: String? = null,
    @SerialName("avatar_url") val avatarUrl: String? = null,
    val kind: String = "contact",
    val body: String = "",
    val status: String = "open",
    @SerialName("admin_reply") val adminReply: String? = null,
    @SerialName("admin_reply_at") val adminReplyAt: String? = null,
    @SerialName("resolved_at") val resolvedAt: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("is_banned") val isBanned: Boolean = false,
    @SerialName("is_muted") val isMuted: Boolean = false
) {
    fun authorNameValue(): String =
        displayName?.ifBlank { null } ?: login?.let { "@$it" } ?: AppLocale.get(R.string.common_user_fallback)

    fun authorBadgeUrls(): List<String> = emptyList()
}

@Serializable
data class SupportCreateResponse(
    val status: String = "ok",
    val id: Long = 0,
    val kind: String? = null,
    @SerialName("created_at") val createdAt: String? = null
)

@Serializable
data class SupportMessagesPage(
    val messages: List<SupportMessageDto> = emptyList(),
    val limit: Int = 50,
    val offset: Int = 0
)

/** Ответ `POST /api/v1/admin/client-commands`. */
@Serializable
data class AdminClientCommandResponse(
    val status: String = "ok",
    val id: Long = 0,
    val notified: Long = 0,
    val command: String? = null,
    val version: String? = null,
    val url: String? = null,
    val shortcode: String? = null
)

/** Человекочитаемые названия типов обращений. */
fun supportKindLabel(kind: String): String = when (kind) {
    "ban_appeal" -> AppLocale.get(R.string.support_kind_appeal)
    else -> AppLocale.get(R.string.support_kind_contact)
}

/** Человекочитаемые названия статусов обращений. */
fun supportStatusLabel(status: String): String = when (status) {
    "open" -> AppLocale.get(R.string.support_status_open)
    "in_review" -> AppLocale.get(R.string.support_status_in_review)
    "resolved" -> AppLocale.get(R.string.support_status_resolved)
    "rejected" -> AppLocale.get(R.string.support_status_rejected)
    else -> status
}

@Serializable
data class McpTokenDto(
    val id: Long = 0,
    val name: String? = null,
    val token: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("last_used_at") val lastUsedAt: String? = null,
    @SerialName("revoked_at") val revokedAt: String? = null,
    val revoked: Boolean = false,
    @SerialName("token_id") val tokenId: Long? = null
)

@Serializable
data class BotDto(
    val id: Long = 0,
    val username: String? = null,
    val login: String? = null,
    @SerialName("display_username") val displayUsername: String? = null,
    val kind: String? = null,
    @SerialName("is_bot") val isBot: Boolean = true,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("token_id") val tokenId: Long? = null
)

@Serializable
data class BotCreateResponse(
    val status: String = "ok",
    val bot: BotDto? = null,
    val token: String? = null,
    @SerialName("token_id") val tokenId: Long? = null
)

@Serializable
data class LegalMeta(
    val id: String = "",
    val title: String = "",
    val format: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
    val url: String? = null
)

@Serializable
data class LegalDocument(
    val id: String = "",
    val title: String = "",
    val format: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
    val url: String? = null,
    val content: String = ""
)

@Serializable
data class PrivacySettings(
    @SerialName("who_can_message_first") val whoCanMessageFirst: String = "all",
    @SerialName("who_can_friend_request") val whoCanFriendRequest: String = "all",
    @SerialName("who_can_comment") val whoCanComment: String = "all",
    @SerialName("who_can_view_posts") val whoCanViewPosts: String = "all",
    @SerialName("who_can_see_subscriptions") val whoCanSeeSubscriptions: String = "all",
    @SerialName("who_can_see_subscribers") val whoCanSeeSubscribers: String = "all",
    @SerialName("profile_type") val profileType: String = "public",
    val options: Map<String, List<String>> = emptyMap()
)

@Serializable
data class VerifyStatusResponse(
    @SerialName("need_verify") val needVerify: Boolean = false,
    @SerialName("verification_requested_at") val verificationRequestedAt: String? = null
)

@Serializable
data class StatusResponse(
    val status: String = "ok",
    val message: String? = null
)

/** Пользователь в списках подписчиков и подписок (`/users/{id}/subscribers|subscriptions`). */
@Serializable
data class SubscriptionUserDto(
    val id: Long = 0,
    val login: String? = null,
    @SerialName("display_name") val displayName: String? = null,
    @SerialName("avatar_url") val avatarUrl: String? = null,
    val badges: JsonElement? = null,
    val mutual: Boolean = false
) {
    fun nameValue(): String =
        displayName?.ifBlank { null } ?: login?.let { "@$it" } ?: AppLocale.get(R.string.common_user_fallback)

    fun badgeUrls(): List<String> = badges.stringList().mapNotNull { MediaUrl.resolve(it) }
}

/** Ответ `POST|DELETE /api/v1/users/{id}/subscribe`. */
@Serializable
data class SubscribeResponse(
    val status: String = "ok",
    val subscribed: Boolean = false,
    val mutual: Boolean = false,
    val subscribers: JsonElement? = null
) {
    fun subscriberCount(): Int = subscribers.asIntOrNull() ?: 0
}

/** Ответ `POST /api/v1/reports` (`201 Created`). */
@Serializable
data class ReportCreateResponse(
    val status: String = "ok",
    val id: Long = 0,
    @SerialName("report_status") val reportStatus: String? = null,
    @SerialName("created_at") val createdAt: String? = null
)

/** Flexible parsing helpers. */
fun JsonElement?.asIntOrNull(): Int? {
    val el = this ?: return null
    return when (el) {
        is JsonPrimitive -> el.intOrNull ?: el.doubleOrNull?.toInt()
        is JsonArray -> el.size
        else -> null
    }
}

fun JsonElement?.asDoubleOrNull(): Double? =
    (this as? JsonPrimitive)?.doubleOrNull

fun JsonElement?.asBoolOrNull(): Boolean? =
    (this as? JsonPrimitive)?.booleanOrNull

fun JsonElement?.stringList(): List<String> = when (this) {
    is JsonArray -> mapNotNull { el ->
        when (el) {
            is JsonPrimitive -> el.contentOrNull
            is JsonObject -> (el["url"] ?: el["image_url"] ?: el["src"] ?: el["path"])
                ?.let { if (it is JsonPrimitive) it.contentOrNull else null }
            else -> null
        }
    }
    is JsonPrimitive -> listOfNotNull(contentOrNull)
    else -> emptyList()
}

fun JsonElement?.asImageUrlList(): List<String> = when (this) {
    is JsonArray -> mapNotNull { el ->
        when (el) {
            is JsonPrimitive -> el.contentOrNull
            is JsonObject -> (el["url"] ?: el["image_url"] ?: el["src"] ?: el["path"] ?: el["uri"])
                ?.let { if (it is JsonPrimitive) it.contentOrNull else null }
            else -> null
        }
    }
    else -> emptyList()
}
