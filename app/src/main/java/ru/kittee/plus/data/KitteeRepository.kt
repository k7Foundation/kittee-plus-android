/*
 * Kittee Plus Android client
 * Copyright (C) 2026 Kittee Foundation
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */

package ru.kittee.plus.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import ru.kittee.plus.R
import ru.kittee.plus.ui.i18n.AppLocale
import java.io.IOException
import java.net.URLEncoder
import java.util.UUID
import java.util.concurrent.TimeUnit

class ApiException(
    val status: Int,
    val serverMessage: String,
    val code: String? = null,
    val reason: String? = null,
    val mutedUntil: String? = null
) : Exception(serverMessage)

fun Throwable.userMessage(): String = when (this) {
    is ApiException -> when (code) {
        "email_not_verified" -> AppLocale.get(R.string.err_email_not_verified)
        "invalid_session" -> AppLocale.get(R.string.err_session_expired_short)
        "account_banned" -> AppLocale.get(R.string.err_account_banned)
        "invalid_credentials" -> AppLocale.get(R.string.err_invalid_credentials)
        "email_taken" -> AppLocale.get(R.string.err_email_taken)
        "login_taken" -> AppLocale.get(R.string.err_login_taken)
        "username_taken" -> AppLocale.get(R.string.err_username_taken)
        "posts_mobile_only" -> AppLocale.get(R.string.err_posts_mobile_only)
        "posts_private" -> AppLocale.get(R.string.err_posts_private)
        "profile_private" -> AppLocale.get(R.string.err_profile_private)
        "chat_request_required" -> AppLocale.get(R.string.err_chat_request_required)
        "chat_request_pending" -> AppLocale.get(R.string.err_chat_request_pending)
        "messages_disabled" -> AppLocale.get(R.string.err_messages_disabled)
        "subscriptions_private" -> AppLocale.get(R.string.err_subscriptions_private)
        "subscribers_private" -> AppLocale.get(R.string.err_subscribers_private)
        "account_muted" -> mutedUserMessage()
        "not_banned" -> AppLocale.get(R.string.err_not_banned)
        "unban_requires_ban_appeal" -> AppLocale.get(R.string.err_unban_requires_ban_appeal)
        "invalid_client_command" -> AppLocale.get(R.string.err_invalid_client_command)
        "invalid_url" -> AppLocale.get(R.string.err_invalid_url)
        "forbidden_admin" -> AppLocale.get(R.string.err_forbidden_admin)
        "cannot_remove_own_admin" -> AppLocale.get(R.string.err_cannot_remove_own_admin)
        "cannot_ban_self" -> AppLocale.get(R.string.err_cannot_ban_self)
        "invalid_banned_reason" -> AppLocale.get(R.string.err_invalid_banned_reason)
        "invalid_body" -> AppLocale.get(R.string.err_invalid_body)
        "too_many_images" -> AppLocale.get(R.string.err_too_many_images)
        "invalid_image" -> AppLocale.get(R.string.err_invalid_image)
        "invalid_status" -> AppLocale.get(R.string.err_invalid_status)
        "not_found" -> AppLocale.get(R.string.err_not_found)
        "cannot_delete_self" -> AppLocale.get(R.string.err_cannot_delete_self)
        "cannot_mute_self" -> AppLocale.get(R.string.err_cannot_mute_self)
        "invalid_muted_until" -> AppLocale.get(R.string.err_invalid_muted_until)
        "invalid_muted_reason" -> AppLocale.get(R.string.err_invalid_muted_reason)
        "invalid_reason" -> AppLocale.get(R.string.err_invalid_reason)
        "invalid_target" -> AppLocale.get(R.string.err_invalid_target)
        "invalid_details" -> AppLocale.get(R.string.err_invalid_details)
        "bad_request" -> AppLocale.get(R.string.err_bad_request)
        "invalid_username" -> AppLocale.get(R.string.err_invalid_username)
        "invalid_instance" -> serverMessage
        "invalid_version", "invalid_title", "invalid_text", "invalid_shortcode",
        "client_command_mismatch" -> AppLocale.get(R.string.err_invalid_client_command)
        else -> serverMessage.ifBlank { AppLocale.get(R.string.err_server, status) }
    }
    is SerializationException -> AppLocale.get(R.string.err_unexpected_format)
    else -> message?.takeIf { it.isNotBlank() } ?: AppLocale.get(R.string.err_unknown)
}

private fun ApiException.mutedUserMessage(): String {
    val reasonText = reason?.trim()?.takeIf { it.isNotEmpty() }
    val untilText = mutedUntil?.trim()?.takeIf { it.isNotEmpty() }?.let { raw ->
        formatUtc(raw).ifBlank { raw }
    }
    return when {
        reasonText != null && untilText != null ->
            AppLocale.get(R.string.err_account_muted_reason_until, reasonText, untilText)
        reasonText != null -> AppLocale.get(R.string.err_account_muted_reason, reasonText)
        untilText != null -> AppLocale.get(R.string.err_account_muted_until, untilText)
        else -> AppLocale.get(R.string.err_account_muted)
    }
}

enum class FeedMode(val labelRes: Int) {
    FOR_YOU(R.string.feed_mode_for_you),
    PUBLIC(R.string.feed_mode_public),
    RECOMMENDATIONS(R.string.feed_mode_recommendations)
}

data class NotificationsPage(
    val notifications: List<NotificationDto>,
    val unread: Int
)

class KitteeRepository(private val context: Context) {
    val instanceStore = InstanceStore(context)
    val tokenStore = SecureTokenStore(context)
    val json = Json {
        ignoreUnknownKeys = true
        explicitNulls = false
        encodeDefaults = true
        isLenient = true
    }
    val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(60, TimeUnit.SECONDS)
        .build()

    @Volatile
    var onUnauthorized: ((String, String) -> Unit)? = null

    @Volatile
    private var instances: List<AppInstance> = instanceStore.load()

    @Volatile
    private var activeId: String = instanceStore.activeId().let { id ->
        if (instances.any { it.id == id }) id else OFFICIAL_INSTANCE_ID
    }

    init {
        instanceStore.save(instances, activeId)
        syncMediaRoot()
    }

    private fun syncMediaRoot() {
        MediaUrl.setRoot(activeInstance().rootUrl())
    }

    fun instances(): List<AppInstance> = instances
    fun activeId(): String = activeId
    fun activeInstance(): AppInstance = instances.firstOrNull { it.id == activeId } ?: instances.first()
    fun token(): String? = tokenStore.get(activeId)
    fun tokenFor(instanceId: String): String? = tokenStore.get(instanceId)

    fun saveToken(instanceId: String, token: String) = tokenStore.save(instanceId, token)
    fun clearToken() = tokenStore.remove(activeId)

    fun setActive(id: String) {
        if (instances.any { it.id == id }) {
            activeId = id
            instanceStore.saveActive(id)
            syncMediaRoot()
        }
    }

    fun addInstance(instance: AppInstance) {
        instances = instances.filterNot { it.id == instance.id } + instance
        instanceStore.save(instances, activeId)
        if (activeId == instance.id) syncMediaRoot()
    }

    fun updateInstance(instance: AppInstance) {
        instances = instances.map { if (it.id == instance.id) instance else it }
        instanceStore.save(instances, activeId)
        if (activeId == instance.id) syncMediaRoot()
    }

    fun removeInstance(id: String) {
        if (id == OFFICIAL_INSTANCE_ID) return
        instances = instances.filterNot { it.id == id }
        tokenStore.remove(id)
        if (activeId == id) {
            activeId = OFFICIAL_INSTANCE_ID
            instanceStore.saveActive(activeId)
        }
        instanceStore.save(instances, activeId)
        syncMediaRoot()
    }

    fun newCustomInstanceId(): String = "custom-" + UUID.randomUUID().toString().take(8)

    suspend fun fetchConfig(url: String): InstanceConfig {
        val clean = url.trim().trimEnd('/')
        if (!clean.startsWith("http://") && !clean.startsWith("https://")) {
            throw ApiException(0, AppLocale.get(R.string.err_invalid_instance_url), "invalid_instance")
        }
        val request = Request.Builder()
            .url("$clean/config")
            .header("Accept", "application/json")
            .get()
            .build()
        val element = execute(request, auth = false)
        val config = try {
            json.decodeFromJsonElement(InstanceConfig.serializer(), element)
        } catch (e: Exception) {
            throw ApiException(0, AppLocale.get(R.string.err_no_config), "invalid_instance")
        }
        if (config.service != "kitteeplus" || config.apiVersion != "v1") {
            throw ApiException(
                0,
                AppLocale.get(R.string.err_not_kittee_instance, config.service, config.apiVersion),
                "invalid_instance"
            )
        }
        return config
    }

    private fun apiUrl(instance: AppInstance, path: String): String {
        return if (path.startsWith("http://") || path.startsWith("https://")) {
            path
        } else {
            instance.apiBaseUrl().trimEnd('/') + "/" + path.trimStart('/')
        }
    }

    private fun builderFor(path: String, auth: Boolean): Request.Builder {
        val instance = activeInstance()
        val builder = Request.Builder()
            .url(apiUrl(instance, path))
            .header("Accept", "application/json")
        if (auth) {
            builder.tag(AppInstance::class.java, instance)
            tokenFor(instance.id)?.let { builder.header("Authorization", "Bearer $it") }
        }
        return builder
    }

    private suspend fun execute(request: Request, auth: Boolean): JsonElement = withContext(Dispatchers.IO) {
        try {
            client.newCall(request).execute().use { response ->
                val text = response.body.string()
                if (response.isSuccessful) {
                    if (text.isBlank()) JsonObject(emptyMap())
                    else runCatching { json.parseToJsonElement(text) }.getOrElse { JsonPrimitive(text) }
                } else {
                    val obj = runCatching { json.parseToJsonElement(text) as? JsonObject }.getOrNull()
                    val message = obj?.get("error")?.let { (it as? JsonPrimitive)?.contentOrNull }
                        ?: text.take(300).ifBlank { "HTTP ${response.code}" }
                    val code = obj?.get("code")?.let { (it as? JsonPrimitive)?.contentOrNull }
                    val reason = obj?.get("reason")?.let { (it as? JsonPrimitive)?.contentOrNull }
                    val mutedUntil = obj?.get("muted_until")?.let { (it as? JsonPrimitive)?.contentOrNull }
                    if (response.code == 401 && auth) {
                        val instanceId = request.tag(AppInstance::class.java)?.id
                        val bearer = request.header("Authorization")?.removePrefix("Bearer ")
                        if (instanceId != null && bearer != null) onUnauthorized?.invoke(instanceId, bearer)
                    }
                    throw ApiException(response.code, message, code, reason, mutedUntil)
                }
            }
        } catch (e: ApiException) {
            throw e
        } catch (e: IOException) {
            throw ApiException(0, AppLocale.get(R.string.err_network), null)
        }
    }

    // Validate a new session before replacing any stored credentials.
    internal suspend fun loginGet(instance: AppInstance, token: String, path: String): JsonElement {
        val request = Request.Builder()
            .url(instance.apiBaseUrl().trimEnd('/') + path)
            .header("Accept", "application/json")
            .header("Authorization", "Bearer $token")
            .build()
        return execute(request, auth = false)
    }

    suspend fun request(
        method: String,
        path: String,
        body: JsonElement? = null,
        auth: Boolean = true
    ): JsonElement {
        val builder = builderFor(path, auth)
        val media = "application/json; charset=utf-8".toMediaType()
        val bodyText = body?.let { json.encodeToString(JsonElement.serializer(), it) }
        when (method.uppercase()) {
            "GET" -> builder.get()
            "DELETE" -> if (bodyText != null) builder.delete(bodyText.toRequestBody(media)) else builder.delete()
            else -> builder.method(method.uppercase(), (bodyText ?: "{}").toRequestBody(media))
        }
        return execute(builder.build(), auth)
    }

    internal fun parseList(element: JsonElement, vararg keys: String): List<JsonElement> {
        return when (element) {
            is JsonArray -> element
            is JsonObject -> {
                for (key in keys) {
                    (element[key] as? JsonArray)?.let { return it }
                }
                element.values.firstOrNull { it is JsonArray } as? JsonArray ?: emptyList()
            }
            else -> emptyList()
        }
    }

    suspend fun uploadImage(uri: Uri): Long = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val mime = resolver.getType(uri) ?: "image/jpeg"
        val bytes = try {
            resolver.openInputStream(uri)?.use { it.readBytes() }
        } catch (e: Exception) {
            null
        } ?: throw ApiException(0, AppLocale.get(R.string.err_read_image), null)
        if (bytes.size > 15 * 1024 * 1024) {
            throw ApiException(0, AppLocale.get(R.string.err_image_too_large), null)
        }
        val extension = when (mime) {
            "image/png" -> "png"
            "image/webp" -> "webp"
            "image/gif" -> "gif"
            else -> "jpg"
        }
        val multipart = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("file", "upload_${System.currentTimeMillis()}.$extension", bytes.toRequestBody(mime.toMediaTypeOrNull()))
            .build()
        val builder = builderFor("/upload", auth = true).post(multipart)
        val result = execute(builder.build(), auth = true)
        findId(result) ?: throw ApiException(0, AppLocale.get(R.string.err_no_image_id), null)
    }

    private fun findId(element: JsonElement?): Long? = when (element) {
        is JsonObject -> {
            val direct = (element["id"] as? JsonPrimitive)?.longOrNull
                ?: (element["image_id"] as? JsonPrimitive)?.longOrNull
                ?: (element["imageId"] as? JsonPrimitive)?.longOrNull
            direct ?: findId(element["image"]) ?: findId(element["data"]) ?: findId(element["file"])
        }
        is JsonArray -> element.firstNotNullOfOrNull { findId(it) }
        else -> null
    }

    /** Загрузка аватара или баннера: multipart-поле `file`, эндпоинты `/avatar` и `/banner`. */
    suspend fun uploadProfileImage(uri: Uri, endpoint: String): String? = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val mime = resolver.getType(uri) ?: "image/jpeg"
        val bytes = try {
            resolver.openInputStream(uri)?.use { it.readBytes() }
        } catch (e: Exception) {
            null
        } ?: throw ApiException(0, AppLocale.get(R.string.err_read_image), null)
        if (bytes.size > 15 * 1024 * 1024) {
            throw ApiException(0, AppLocale.get(R.string.err_image_too_large), null)
        }
        val extension = when (mime) {
            "image/png" -> "png"
            "image/webp" -> "webp"
            "image/gif" -> "gif"
            else -> "jpg"
        }
        val multipart = MultipartBody.Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart("file", "profile_${System.currentTimeMillis()}.$extension", bytes.toRequestBody(mime.toMediaTypeOrNull()))
            .build()
        val builder = builderFor(endpoint, auth = true).post(multipart)
        val result = execute(builder.build(), auth = true)
        findMediaUrl(result)
    }

    private fun findMediaUrl(element: JsonElement?): String? = when (element) {
        is JsonObject -> {
            val direct = listOf("url", "avatar_url", "banner_url", "path", "image_url", "src")
                .firstNotNullOfOrNull { key -> (element[key] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() } }
            direct ?: listOf("user", "profile", "data", "file", "image", "result")
                .firstNotNullOfOrNull { key -> findMediaUrl(element[key]) }
        }
        is JsonArray -> element.firstNotNullOfOrNull { findMediaUrl(it) }
        else -> null
    }

    /** Последний опубликованный релиз (включая pre-release) из GitHub Releases. */
    suspend fun fetchLatestAppRelease(): AppRelease? = withContext(Dispatchers.IO) {
        val request = Request.Builder()
            .url("https://api.github.com/repos/k7Foundation/kittee-plus-android/releases?per_page=20")
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "KitteePlus-Android")
            .build()
        try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    throw ApiException(response.code, AppLocale.get(R.string.update_check_failed), null)
                }
                val array = runCatching { json.parseToJsonElement(response.body.string()) as? JsonArray }.getOrNull()
                    ?: return@use null
                val releases = array.mapNotNull { it as? JsonObject }
                    .filter { (it["draft"] as? JsonPrimitive)?.booleanOrNull != true }
                    .mapNotNull { obj ->
                        val tag = (obj["tag_name"] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                        val htmlUrl = (obj["html_url"] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                        val apkUrl = (obj["assets"] as? JsonArray)
                            ?.mapNotNull { it as? JsonObject }
                            ?.firstOrNull { (((it["name"] as? JsonPrimitive)?.contentOrNull) ?: "").endsWith(".apk", ignoreCase = true) }
                            ?.let { (it["browser_download_url"] as? JsonPrimitive)?.contentOrNull }
                        val publishedAt = (obj["published_at"] as? JsonPrimitive)?.contentOrNull
                        val createdAt = (obj["created_at"] as? JsonPrimitive)?.contentOrNull
                        AppRelease(
                            tag = tag,
                            htmlUrl = htmlUrl,
                            apkUrl = apkUrl,
                            publishedAt = publishedAt
                        ) to (publishedAt ?: createdAt ?: "")
                    }
                // Порядок ответа GitHub зависит от даты тега/коммита, а не от
                // времени публикации, поэтому явно берём самый свежий релиз.
                releases.maxByOrNull { it.second }?.first
            }
        } catch (e: ApiException) {
            throw e
        } catch (e: IOException) {
            throw ApiException(0, AppLocale.get(R.string.err_network), null)
        }
    }

    fun openNotificationSocket(
        listener: WebSocketListener
    ): WebSocket? {
        val token = token() ?: return null
        val wsBase = activeInstance().apiBaseUrl().replaceFirst("http://", "ws://").replaceFirst("https://", "wss://")
        val encoded = URLEncoder.encode(token, "UTF-8")
        val request = Request.Builder()
            .url("$wsBase/ws?token=$encoded")
            .header("Authorization", "Bearer $token")
            .build()
        return client.newWebSocket(request, listener)
    }
}

class KitteeApi(private val repo: KitteeRepository) {
    private val json get() = repo.json

    private inline fun <reified T> decode(element: JsonElement): T =
        json.decodeFromJsonElement(kotlinx.serialization.serializer<T>(), element)

    suspend fun fetchConfig(url: String): InstanceConfig = repo.fetchConfig(url)

    suspend fun latestRelease(): AppRelease? = repo.fetchLatestAppRelease()

    suspend fun login(identifier: String, password: String): LoginResponse {
        val body = buildJsonObject {
            put("identifier", identifier)
            put("password", password)
        }
        return decode(repo.request("POST", "/login", body, auth = false))
    }

    suspend fun register(email: String, login: String, password: String): RegisterResponse {
        val body = buildJsonObject {
            put("email", email)
            put("login", login)
            put("password", password)
        }
        return decode(repo.request("POST", "/register", body, auth = false))
    }

    suspend fun loginProfile(instance: AppInstance, token: String): UserDto =
        loadMe { path -> repo.loginGet(instance, token, path) }

    suspend fun me(): UserDto = loadMe { path -> repo.request("GET", path) }

    private suspend fun loadMe(get: suspend (String) -> JsonElement): UserDto {
        val me = decode<UserDto>(get("/me"))
        // `/me` отдаёт только `banner` (продвинутый баннер), а обычный `banner_url`
        // и полный набор полей живёт в `/users/{id}/profile` — объединяем ответы.
        val profile = me.id?.let { id ->
            runCatching { decodeProfile(get("/users/$id/profile")) }.getOrNull()
        }
            ?: return me
        return me.copy(
            avatarUrl = me.avatarUrl?.takeIf { it.isNotBlank() } ?: profile.avatarUrl,
            bannerUrl = profile.bannerUrl ?: me.bannerUrl,
            createdAt = me.createdAt ?: profile.createdAt,
            badges = profile.badges ?: me.badges,
            followers = profile.followers ?: me.followers,
            following = profile.following ?: me.following,
            subscribers = profile.subscribers ?: me.subscribers,
            subscriptions = profile.subscriptions ?: me.subscriptions,
            isSubscribed = me.isSubscribed || profile.isSubscribed,
            isMutual = me.isMutual || profile.isMutual,
            posts = profile.posts ?: me.posts,
            kv = me.kv || profile.kv,
            originalKvUser = me.originalKvUser || profile.originalKvUser,
            accountMigrated = me.accountMigrated || profile.accountMigrated,
            email = me.email?.takeIf { it.isNotBlank() } ?: profile.email,
            displayUsername = me.displayUsername?.takeIf { it.isNotBlank() } ?: profile.displayUsername
        )
    }

    suspend fun userProfile(id: Long): UserDto =
        decodeProfile(repo.request("GET", "/users/$id/profile"))

    private fun decodeProfile(root: JsonElement): UserDto {
        val obj = root as? JsonObject
        val inner = (obj?.get("user") ?: obj?.get("profile") ?: obj?.get("data")) as? JsonObject
        return decode(inner ?: root)
    }

    /** Последние публикации пользователя (`GET /api/v1/users/{id}/posts`). */
    suspend fun userPosts(id: Long): List<PostDto> {
        val root = repo.request("GET", "/users/$id/posts")
        val posts = repo.parseList(root, "posts", "items").mapNotNull { el ->
            runCatching { decode<PostDto>(el) }.getOrNull()
        }
        LikedPostsStore.seedFrom(posts)
        return posts
    }

    /**
     * Свой профиль для вкладки «Профиль»: публичный эндпоинт отдаёт посты с картинками и
     * счётчики, но закрытый профиль доступен только через `/users/{id}/profile` + `/users/{id}/posts`.
     */
    suspend fun ownProfile(id: Long, login: String?): UserDto {
        val public = if (!login.isNullOrBlank()) {
            try {
                publicProfile(login)
            } catch (e: ApiException) {
                if (e.code == "profile_private") null else throw e
            }
        } else {
            null
        }
        if (public != null) return public
        val profile = userProfile(id)
        val posts = userPosts(id)
        return profile.copy(postsList = posts)
    }

    suspend fun updateMe(displayName: String): JsonElement =
        repo.request("PATCH", "/me", buildJsonObject { put("display_name", displayName) })

    suspend fun uploadAvatar(uri: Uri): String? = repo.uploadProfileImage(uri, "/avatar")

    suspend fun uploadImage(uri: Uri): Long = repo.uploadImage(uri)

    suspend fun uploadBanner(uri: Uri): String? = repo.uploadProfileImage(uri, "/banner")

    suspend fun submitEmail(email: String): JsonElement =
        repo.request("POST", "/me/email", buildJsonObject { put("email", email) })

    suspend fun changePassword(currentPassword: String, newPassword: String): JsonElement =
        repo.request(
            "POST", "/me/password",
            buildJsonObject {
                put("current_password", currentPassword)
                put("new_password", newPassword)
            }
        )

    suspend fun resendVerification(email: String): JsonElement =
        repo.request("POST", "/resend-verification", buildJsonObject { put("email", email) }, auth = false)

    suspend fun verifyEmail(token: String): StatusResponse =
        decode(repo.request("GET", "/verify?token=${URLEncoder.encode(token, "UTF-8")}", auth = false))

    suspend fun checkVerifyNeed(email: String?): VerifyStatusResponse {
        val body = if (!email.isNullOrBlank()) {
            buildJsonObject { put("email", email) }
        } else {
            JsonObject(emptyMap())
        }
        return decode(repo.request("POST", "/doineedtoreverifyemail", body, auth = email.isNullOrBlank()))
    }

    suspend fun privacy(): PrivacySettings = decode(repo.request("GET", "/privacy"))

    suspend fun updatePrivacy(patch: JsonObject): JsonElement =
        repo.request("PATCH", "/privacy", patch)

    suspend fun legalList(): List<LegalMeta> =
        parseLegalMetas(repo.request("GET", "/legal", auth = false))

    suspend fun legalDocument(id: String): LegalDocument =
        decode(repo.request("GET", "/legal/${id.trim('/')}", auth = false))

    suspend fun feed(mode: FeedMode, limit: Int = 20, offset: Int = 0): List<PostDto> {
        val path = when (mode) {
            FeedMode.FOR_YOU -> "/feed?limit=$limit&offset=$offset"
            FeedMode.PUBLIC -> "/feed/public?limit=$limit&offset=$offset"
            FeedMode.RECOMMENDATIONS -> "/recommendations?limit=$limit&offset=$offset"
        }
        val auth = mode != FeedMode.PUBLIC
        val root = repo.request("GET", path, auth = auth)
        val posts = repo.parseList(root, "posts", "items", "feed", "recommendations").mapNotNull { el ->
            runCatching { decode<PostDto>(el) }.getOrNull()
        }
        LikedPostsStore.seedFrom(posts)
        return posts
    }

    suspend fun createPost(body: String, imageIds: List<Long>, markdown: Boolean = true): JsonElement {
        val payload = buildJsonObject {
            put("body", body)
            putJsonArray("image_ids") { imageIds.forEach { add(JsonPrimitive(it)) } }
            put("group_id", JsonNull)
            put("ai_generated", false)
            put("markdown", markdown)
        }
        return repo.request("POST", "/posts", payload)
    }

    suspend fun deletePost(postId: Long): JsonElement = repo.request("DELETE", "/posts/$postId")

    suspend fun likePost(postId: Long): JsonElement = repo.request("POST", "/posts/$postId/like")

    suspend fun unlikePost(postId: Long): JsonElement = repo.request("DELETE", "/posts/$postId/like")

    suspend fun comments(postId: Long): List<CommentDto> {
        val root = repo.request("GET", "/posts/$postId/comments")
        return repo.parseList(root, "comments", "items").mapNotNull { el ->
            runCatching { decode<CommentDto>(el) }.getOrNull()
        }
    }

    suspend fun addComment(postId: Long, body: String): JsonElement =
        repo.request("POST", "/posts/$postId/comments", buildJsonObject { put("body", body) })

    suspend fun deleteComment(commentId: Long): JsonElement =
        repo.request("DELETE", "/comments/$commentId")

    suspend fun follow(userId: Long): JsonElement = repo.request("POST", "/users/$userId/follow")

    suspend fun unfollow(userId: Long): JsonElement = repo.request("DELETE", "/users/$userId/follow")

    suspend fun publicProfile(username: String): UserDto {
        val clean = username.trim().trimStart('@')
        val root = repo.request("GET", "/public/users/${URLEncoder.encode(clean, "UTF-8")}")
        val obj = root as? JsonObject
        val inner = (obj?.get("user") ?: obj?.get("profile") ?: obj?.get("data")) as? JsonObject
        val user = decode<UserDto>(inner ?: root)
        LikedPostsStore.seedFrom(user.postsList.orEmpty())
        return user
    }

    // --- Подписки (взаимная подписка автоматически создаёт дружбу на сервере) ---

    private fun userRefPath(ref: String): String =
        URLEncoder.encode(ref.trim().trimStart('@'), "UTF-8")

    suspend fun subscribe(userRef: String): SubscribeResponse =
        decode(repo.request("POST", "/users/${userRefPath(userRef)}/subscribe"))

    suspend fun unsubscribe(userRef: String): SubscribeResponse =
        decode(repo.request("DELETE", "/users/${userRefPath(userRef)}/subscribe"))

    suspend fun subscribers(userRef: String): List<SubscriptionUserDto> {
        val root = repo.request("GET", "/users/${userRefPath(userRef)}/subscribers")
        return repo.parseList(root, "subscribers", "items").mapNotNull { el ->
            runCatching { decode<SubscriptionUserDto>(el) }.getOrNull()
        }
    }

    suspend fun subscriptions(userRef: String): List<SubscriptionUserDto> {
        val root = repo.request("GET", "/users/${userRefPath(userRef)}/subscriptions")
        return repo.parseList(root, "subscriptions", "items").mapNotNull { el ->
            runCatching { decode<SubscriptionUserDto>(el) }.getOrNull()
        }
    }

    suspend fun mySubscriptions(): List<SubscriptionUserDto> {
        val root = repo.request("GET", "/subscriptions")
        return repo.parseList(root, "subscriptions", "items").mapNotNull { el ->
            runCatching { decode<SubscriptionUserDto>(el) }.getOrNull()
        }
    }

    // --- Жалобы/репорты: доступны обычным пользователям и ботам ---

    suspend fun submitReport(
        targetType: String,
        targetId: Long,
        reason: String,
        details: String = ""
    ): ReportCreateResponse {
        val payload = buildJsonObject {
            put("target_type", targetType)
            put("target_id", targetId)
            put("reason", reason.trim())
            if (details.isNotBlank()) put("details", details.trim())
        }
        return decode(repo.request("POST", "/reports", payload))
    }

    suspend fun chats(): List<ChatDto> {
        val root = repo.request("GET", "/chats")
        val chats = repo.parseList(root, "chats", "items").mapNotNull { el ->
            runCatching { decode<ChatDto>(el) }.getOrNull()
        }
        return chats.sortedWith(
            compareByDescending<ChatDto> { it.timestampValue() ?: "" }
                .thenByDescending { it.id }
        )
    }

    suspend fun messages(chatId: Long): List<MessageDto> {
        val root = repo.request("GET", "/chats/$chatId/messages")
        val messages = repo.parseList(root, "messages", "items").mapNotNull { el ->
            runCatching { decode<MessageDto>(el) }.getOrNull()
        }
        // Сервер отдаёт последние 50 сообщений от новых к старым; в чате
        // показываем их по порядку, чтобы новые были внизу.
        return messages.sortedBy { it.id }
    }

    suspend fun sendMessage(chatId: Long, body: String): JsonElement =
        repo.request("POST", "/chats/$chatId/messages", buildJsonObject { put("body", body) })

    /** Личный чат: `user_id` может быть числовым ID или username (`@name` / `name`). */
    suspend fun createChat(userId: String): JsonElement =
        repo.request("POST", "/chats", buildJsonObject { putUserId(userId) })

    /** Запрос на чат, если приватность собеседника требует подтверждения (`type: "request"`). */
    suspend fun sendChatRequest(userId: String): JsonElement =
        repo.request("POST", "/chats", buildJsonObject {
            put("type", "request")
            putUserId(userId)
        })

    private fun kotlinx.serialization.json.JsonObjectBuilder.putUserId(raw: String) {
        val value = raw.trim()
        val numeric = value.toLongOrNull()
        if (numeric != null) put("user_id", numeric) else put("user_id", value)
    }

    suspend fun notifications(): NotificationsPage {
        val root = repo.request("GET", "/notifications?limit=30&offset=0")
        val list = repo.parseList(root, "notifications", "items").mapNotNull { el ->
            runCatching { decode<NotificationDto>(el) }.getOrNull()
        }
        val unread = ((root as? JsonObject)?.get("unread"))?.asIntOrNull()
            ?: list.count { !it.isRead }
        return NotificationsPage(list, unread)
    }

    suspend fun markNotificationRead(id: Long): JsonElement =
        repo.request("POST", "/notifications/$id/read")

    suspend fun markAllNotificationsRead(): JsonElement =
        repo.request("POST", "/notifications/read-all")

    suspend fun clearNotifications(readOnly: Boolean): JsonElement =
        repo.request("DELETE", if (readOnly) "/notifications?read=true" else "/notifications")

    suspend fun deleteNotification(id: Long): JsonElement =
        repo.request("DELETE", "/notifications/$id")

    suspend fun mcpTokens(): List<McpTokenDto> {
        val root = repo.request("GET", "/mcp/tokens")
        return repo.parseList(root, "tokens", "items").mapNotNull { el ->
            runCatching { decode<McpTokenDto>(el) }.getOrNull()
        }
    }

    suspend fun createMcpToken(name: String): McpTokenDto =
        decode(repo.request("POST", "/mcp/tokens", buildJsonObject { put("name", name) }))

    suspend fun revokeMcpToken(id: Long): JsonElement =
        repo.request("DELETE", "/mcp/tokens/$id")

    suspend fun bots(): List<BotDto> {
        val root = repo.request("GET", "/mcp/bots")
        return repo.parseList(root, "bots", "items").mapNotNull { el ->
            runCatching { decode<BotDto>(el) }.getOrNull()
        }
    }

    suspend fun createBot(username: String, kind: String, name: String): BotCreateResponse {
        val payload = buildJsonObject {
            put("username", username)
            put("kind", kind)
            if (name.isNotBlank()) put("name", name)
        }
        return decode(repo.request("POST", "/mcp/bots", payload))
    }

    suspend fun revokeBotToken(tokenId: Long): JsonElement =
        repo.request("DELETE", "/mcp/tokens/$tokenId")

    // --- Обращения к администраторам и апелляция на бан (доступны и забаненным) ---

    suspend fun supportContact(body: String): SupportCreateResponse =
        decode(repo.request("POST", "/support/contact", buildJsonObject { put("body", body.trim()) }))

    suspend fun supportAppeal(body: String): SupportCreateResponse =
        decode(repo.request("POST", "/support/appeal", buildJsonObject { put("body", body.trim()) }))

    suspend fun supportMessages(limit: Int = 50, offset: Int = 0): SupportMessagesPage {
        val root = repo.request("GET", "/support/messages?limit=$limit&offset=$offset")
        val obj = root as? JsonObject
        val messages = repo.parseList(root, "messages", "items").mapNotNull { el ->
            runCatching { decode<SupportMessageDto>(el) }.getOrNull()
        }
        return SupportMessagesPage(
            messages = messages,
            limit = (obj?.get("limit") as? JsonPrimitive)?.intOrNull ?: limit,
            offset = (obj?.get("offset") as? JsonPrimitive)?.intOrNull ?: offset
        )
    }

    // --- Админ-панель (доступна только при is_admin; сервер отвечает forbidden_admin) ---

    private fun queryString(params: List<Pair<String, String>>): String =
        params.filter { it.second.isNotBlank() }
            .joinToString("&") { "${it.first}=${URLEncoder.encode(it.second, "UTF-8")}" }

    suspend fun adminOverview(): AdminOverview =
        decode(repo.request("GET", "/admin/overview"))

    suspend fun adminUsers(
        q: String = "",
        filter: String = "",
        limit: Int = 30,
        offset: Int = 0
    ): AdminUsersPage {
        val qs = queryString(
            listOf(
                "q" to q,
                "filter" to filter,
                "limit" to limit.toString(),
                "offset" to offset.toString()
            )
        )
        return decode(repo.request("GET", "/admin/users?$qs"))
    }

    suspend fun adminUpdateUser(
        id: Long,
        isAdmin: Boolean,
        isModer: Boolean,
        isBanned: Boolean,
        bannedReason: String,
        verifica: Boolean,
        maxVerified: Boolean,
        kitteeAccount: Boolean,
        isMuted: Boolean? = null,
        mutedUntil: String? = null,
        mutedReason: String? = null
    ): JsonElement {
        val body = buildJsonObject {
            put("is_admin", isAdmin)
            put("is_moder", isModer)
            put("is_banned", isBanned)
            put("banned_reason", bannedReason)
            put("verifica", verifica)
            put("maxed_verifica", maxVerified)
            put("kittee_account", kitteeAccount)
            if (isMuted != null) {
                put("is_muted", isMuted)
                if (isMuted) {
                    if (mutedUntil != null) put("muted_until", mutedUntil) else put("muted_until", JsonNull)
                    put("muted_reason", mutedReason.orEmpty().trim())
                }
            }
        }
        return repo.request("PATCH", "/admin/users/$id", body)
    }

    suspend fun adminRequestEmail(id: Long): JsonElement =
        repo.request("POST", "/admin/users/$id/request-email")

    suspend fun adminDeleteUser(id: Long): JsonElement =
        repo.request("DELETE", "/admin/users/$id")

    suspend fun adminHidePost(id: Long, reason: String): JsonElement =
        repo.request("POST", "/admin/posts/$id/hide", buildJsonObject { put("reason", reason.trim()) })

    suspend fun adminUnhidePost(id: Long): JsonElement =
        repo.request("POST", "/admin/posts/$id/unhide")

    suspend fun adminPosts(
        q: String = "",
        limit: Int = 30,
        offset: Int = 0
    ): AdminPostsPage {
        val qs = queryString(
            listOf(
                "q" to q,
                "limit" to limit.toString(),
                "offset" to offset.toString()
            )
        )
        return decode(repo.request("GET", "/admin/posts?$qs"))
    }

    suspend fun adminCreatePost(
        body: String,
        imageIds: List<Long>,
        aiGenerated: Boolean = false,
        markdown: Boolean = true
    ): JsonElement {
        val payload = buildJsonObject {
            put("body", body)
            putJsonArray("image_ids") { imageIds.forEach { add(JsonPrimitive(it)) } }
            put("ai_generated", aiGenerated)
            put("markdown", markdown)
        }
        return repo.request("POST", "/admin/posts", payload)
    }

    suspend fun adminDeletePost(id: Long): JsonElement =
        repo.request("DELETE", "/admin/posts/$id")

    suspend fun adminDeleteComment(id: Long): JsonElement =
        repo.request("DELETE", "/admin/comments/$id")

    suspend fun adminReports(
        status: String = "",
        limit: Int = 30,
        offset: Int = 0
    ): AdminReportsPage {
        val qs = queryString(
            listOf(
                "status" to status,
                "limit" to limit.toString(),
                "offset" to offset.toString()
            )
        )
        return decode(repo.request("GET", "/admin/reports?$qs"))
    }

    suspend fun adminUpdateReport(id: Long, status: String): JsonElement =
        repo.request("PATCH", "/admin/reports/$id", buildJsonObject { put("status", status) })

    suspend fun adminSupportMessages(
        status: String = "",
        limit: Int = 50,
        offset: Int = 0
    ): SupportMessagesPage {
        val qs = queryString(
            listOf(
                "status" to status,
                "limit" to limit.toString(),
                "offset" to offset.toString()
            )
        )
        val root = repo.request("GET", "/admin/support-messages?$qs")
        val obj = root as? JsonObject
        val messages = repo.parseList(root, "messages", "items").mapNotNull { el ->
            runCatching { decode<SupportMessageDto>(el) }.getOrNull()
        }
        return SupportMessagesPage(
            messages = messages,
            limit = (obj?.get("limit") as? JsonPrimitive)?.intOrNull ?: limit,
            offset = (obj?.get("offset") as? JsonPrimitive)?.intOrNull ?: offset
        )
    }

    suspend fun adminSupportReply(id: Long, body: String): JsonElement =
        repo.request(
            "POST", "/admin/support-messages/$id/reply",
            buildJsonObject { put("body", body.trim()) }
        )

    suspend fun adminSupportResolve(id: Long, status: String, unban: Boolean = false): JsonElement =
        repo.request(
            "POST", "/admin/support-messages/$id/resolve",
            buildJsonObject {
                put("status", status)
                put("unban", unban)
            }
        )

    suspend fun adminClientCommand(
        version: String,
        url: String,
        title: String,
        text: String
    ): AdminClientCommandResponse {
        val payload = buildJsonObject {
            put("command", "Client/Update")
            put("version", version.trim())
            put("url", url.trim())
            put("title", title.trim())
            put("text", text.trim())
        }
        return decode(repo.request("POST", "/admin/client-commands", payload))
    }
}
