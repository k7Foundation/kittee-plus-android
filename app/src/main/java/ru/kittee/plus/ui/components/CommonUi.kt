/*
 * Kittee Plus Android client
 * Copyright (C) 2026 Kittee Foundation
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */

@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package ru.kittee.plus.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.fromHtml
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import ru.kittee.plus.R
import ru.kittee.plus.data.ClientUpdateInfo
import ru.kittee.plus.data.LikedPostsStore
import ru.kittee.plus.data.MediaUrl
import ru.kittee.plus.data.PostDto
import ru.kittee.plus.data.formatUtc
import ru.kittee.plus.ui.i18n.tr

/**
 * Аватар пользователя: реальная картинка с инстанса (относительные пути вроде
 * `/uploads/avatars/…` разрешаются через [MediaUrl]), а пока она грузится или
 * отсутствует — цветной круг с первой буквой имени.
 */
@Composable
fun InitialAvatar(
    name: String,
    avatarUrl: String?,
    size: Dp = 44.dp,
    modifier: Modifier = Modifier
) {
    val resolved = MediaUrl.resolve(avatarUrl)
    Surface(
        modifier = modifier.size(size),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
    ) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = name.trim().take(1).uppercase().ifBlank { "?" },
                style = when {
                    size >= 72.dp -> MaterialTheme.typography.headlineMedium
                    size >= 48.dp -> MaterialTheme.typography.titleLarge
                    else -> MaterialTheme.typography.titleMedium
                },
                fontWeight = FontWeight.Black
            )
            if (resolved != null) {
                AsyncImage(
                    model = resolved,
                    contentDescription = name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

/** Серверные значки пользователя (`/assets/badge/Admin.png`, `MaxVerified.png` и т.п.). */
@Composable
fun KitteeBadges(
    badgeUrls: List<String>,
    size: Dp = 20.dp,
    modifier: Modifier = Modifier
) {
    if (badgeUrls.isEmpty()) return
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        badgeUrls.forEach { url ->
            val resolved = MediaUrl.resolve(url) ?: return@forEach
            AsyncImage(
                model = resolved,
                contentDescription = tr(R.string.common_badge),
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(size)
            )
        }
    }
}

/**
 * Шапка профиля: настоящий баннер с инстанса (или фирменная подложка, если его нет)
 * и перекрывающий его аватар. Кнопки камеры показываются только в своём профиле.
 */
@Composable
fun ProfileHeader(
    name: String,
    avatarUrl: String?,
    bannerUrl: String?,
    modifier: Modifier = Modifier,
    onEditAvatar: (() -> Unit)? = null,
    onEditBanner: (() -> Unit)? = null,
    avatarBusy: Boolean = false,
    bannerBusy: Boolean = false
) {
    val resolvedBanner = MediaUrl.resolve(bannerUrl)
    val resolvedAvatar = MediaUrl.resolve(avatarUrl)
    var previewUrl by remember { mutableStateOf<String?>(null) }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(204.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(152.dp)
                .align(Alignment.TopCenter)
        ) {
            if (resolvedBanner != null) {
                AsyncImage(
                    model = resolvedBanner,
                    contentDescription = tr(R.string.common_banner),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable { previewUrl = resolvedBanner }
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    KitteeMarkLogo(modifier = Modifier.size(56.dp))
                }
            }
            if (onEditBanner != null) {
                FilledTonalIconButton(
                    onClick = onEditBanner,
                    enabled = !bannerBusy,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(10.dp)
                ) {
                    if (bannerBusy) {
                        LoadingIndicator(modifier = Modifier.size(18.dp))
                    } else {
                        Icon(Icons.Rounded.PhotoCamera, contentDescription = tr(R.string.common_change_banner))
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .size(108.dp)
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Box(modifier = Modifier.fillMaxSize().padding(4.dp), contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier
                            .size(100.dp)
                            .clip(CircleShape)
                            .then(
                                if (resolvedAvatar != null) {
                                    Modifier.clickable { previewUrl = resolvedAvatar }
                                } else {
                                    Modifier
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        InitialAvatar(name = name, avatarUrl = avatarUrl, size = 100.dp)
                    }
                }
            }
            if (onEditAvatar != null) {
                Surface(
                    onClick = onEditAvatar,
                    enabled = !avatarBusy,
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(36.dp)
                ) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        if (avatarBusy) {
                            LoadingIndicator(
                                modifier = Modifier.size(16.dp),
                                color = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            Icon(
                                Icons.Rounded.PhotoCamera,
                                contentDescription = tr(R.string.common_change_avatar),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
    previewUrl?.let { url ->
        ImagePreviewDialog(
            imageUrl = url,
            onDismiss = { previewUrl = null },
            contentDescription = name
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun KitteeLoading(message: String? = null, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        LoadingIndicator(modifier = Modifier.size(48.dp))
        Spacer(Modifier.height(16.dp))
        Text(
            text = message ?: tr(R.string.common_loading),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
fun KitteeEmpty(
    title: String,
    subtitle: String? = null,
    icon: ImageVector = Icons.Rounded.Inbox,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.size(72.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(34.dp))
            }
        }
        Spacer(Modifier.height(16.dp))
        Text(title, style = MaterialTheme.typography.titleLarge, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        if (!subtitle.isNullOrBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}

@Composable
fun KitteeError(
    message: String,
    modifier: Modifier = Modifier,
    onRetry: (() -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            Icons.Rounded.ErrorOutline,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(48.dp)
        )
        Spacer(Modifier.height(12.dp))
        Text(
            message,
            style = MaterialTheme.typography.bodyLarge,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        if (onRetry != null) {
            Spacer(Modifier.height(16.dp))
            Button(onClick = onRetry) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(tr(R.string.common_retry))
            }
        }
    }
}

@Composable
fun InfoBanner(
    text: String,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    val container = if (isError) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.secondaryContainer
    val content = if (isError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSecondaryContainer
    val shape = MaterialTheme.shapes.large
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) Modifier.clip(shape).clickable(onClick = onClick) else Modifier
            ),
        shape = shape,
        color = container,
        contentColor = content
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (isError) Icons.Rounded.ErrorOutline else Icons.Rounded.Info,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(10.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.weight(1f)
            )
            if (onClick != null) {
                Spacer(Modifier.width(6.dp))
                Icon(
                    Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier.padding(horizontal = 4.dp)
    )
}

@Composable
fun PostCard(
    post: PostDto,
    currentUserId: Long?,
    onLike: () -> Unit,
    onComments: () -> Unit,
    onDelete: (() -> Unit)? = null,
    onAuthorClick: (() -> Unit)? = null,
    onReport: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    var previewUrl by remember(post.id) { mutableStateOf<String?>(null) }
    val likedOverrides by LikedPostsStore.liked.collectAsState()
    val liked = likedOverrides[post.id] ?: post.likedValue()
    val likeTint by animateColorAsState(
        targetValue = if (liked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSecondaryContainer,
        label = "likeTint"
    )
    val likeCount = post.likeCountValue()
    val commentCount = post.commentCountValue()
    val images = post.imageUrls()
    val badges = post.authorBadgeUrls()
    val isOwn = currentUserId != null && post.authorIdValue() == currentUserId
    val authorModifier = if (onAuthorClick != null) {
        Modifier.clip(CircleShape).clickable(onClick = onAuthorClick)
    } else Modifier
    val clientUpdate = post.clientUpdateInfo()

    Card(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 5.dp),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                InitialAvatar(
                    name = post.authorNameValue(),
                    avatarUrl = post.authorAvatarValue(),
                    size = 48.dp,
                    modifier = authorModifier
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = post.authorNameValue(),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (badges.isNotEmpty()) {
                            Spacer(Modifier.width(6.dp))
                            KitteeBadges(badgeUrls = badges, size = 20.dp)
                        }
                    }
                    Text(
                        text = "@${post.authorLoginValue()}" + formatUtc(post.createdAt).takeIf { it.isNotBlank() }?.let { " · $it" }.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (post.aiGenerated) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                    ) {
                        Text(
                            "AI",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                }
                if (isOwn && onDelete != null) {
                    IconButton(onClick = onDelete) {
                        Icon(
                            Icons.Rounded.Delete,
                            contentDescription = tr(R.string.common_delete_post),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            val bodyHtml = post.bodyHtml?.takeIf { it.isNotBlank() }?.let { stripClientUpdateButton(it) }
            if (bodyHtml != null) {
                Spacer(Modifier.height(12.dp))
                PostBodyHtml(html = bodyHtml)
            } else if (post.body.isNotBlank()) {
                Spacer(Modifier.height(12.dp))
                Text(
                    post.body,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            clientUpdate?.let { update ->
                Spacer(Modifier.height(12.dp))
                ClientUpdatePostButton(update = update)
            }

            if (images.isNotEmpty()) {
                Spacer(Modifier.height(12.dp))
                if (images.size == 1) {
                    AsyncImage(
                        model = images.first(),
                        contentDescription = tr(R.string.common_post_image),
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 200.dp, max = 380.dp)
                            .clip(MaterialTheme.shapes.large)
                            .clickable { previewUrl = images.first() }
                    )
                } else {
                    androidx.compose.foundation.lazy.LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(images.size) { index ->
                            AsyncImage(
                                model = images[index],
                                contentDescription = tr(R.string.common_post_image),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(200.dp)
                                    .clip(MaterialTheme.shapes.large)
                                    .clickable { previewUrl = images[index] }
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                FilledTonalIconButton(onClick = onLike) {
                    Icon(
                        imageVector = if (liked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = tr(if (liked) R.string.common_unlike else R.string.common_like),
                        tint = likeTint
                    )
                }
                Spacer(Modifier.width(6.dp))
                Text(
                    text = likeCount.toString(),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (liked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.width(14.dp))
                FilledTonalIconButton(onClick = onComments) {
                    Icon(
                        Icons.Rounded.ChatBubbleOutline,
                        contentDescription = tr(R.string.common_comments),
                        tint = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
                Spacer(Modifier.width(6.dp))
                Text(
                    text = commentCount.toString(),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (onReport != null) {
                    Spacer(Modifier.weight(1f))
                    IconButton(onClick = onReport) {
                        Icon(
                            Icons.Rounded.Flag,
                            contentDescription = tr(R.string.report_action_post),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
    previewUrl?.let { url ->
        ImagePreviewDialog(
            imageUrl = url,
            onDismiss = { previewUrl = null },
            contentDescription = tr(R.string.common_post_image)
        )
    }
}

/**
 * Безопасный HTML поста (`body_html` после Markdown-рендера и очистки на сервере).
 * Ссылки открываются во внешнем браузере; сам текст остаётся обычным Compose-текстом
 * с фирменными шрифтами темы.
 */
@Composable
private fun PostBodyHtml(html: String) {
    val uriHandler = LocalUriHandler.current
    val linkColor = MaterialTheme.colorScheme.primary
    val text = remember(html, linkColor) {
        AnnotatedString.fromHtml(
            htmlString = html,
            linkStyles = TextLinkStyles(
                style = SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline)
            ),
            linkInteractionListener = { link: LinkAnnotation ->
                val href = (link as? LinkAnnotation.Url)?.url
                if (!href.isNullOrBlank() &&
                    (href.startsWith("http://", true) || href.startsWith("https://", true))
                ) {
                    runCatching { uriHandler.openUri(href) }
                }
            }
        )
    }
    Text(
        text = text,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurface
    )
}

/** Удаляет серверную кнопку {@code <button class="client-update-button">} из body_html,
 * чтобы клиент отобразил свою M3-кнопку обновления вместо вшитой HTML-кнопки. */
private fun stripClientUpdateButton(html: String): String {
    return Regex("""(?s)<button\b[^>]*\bclass="client-update-button"[^>]*>.*?</button>""").replace(html, "")
}

/** Кнопка обновления клиента в посте: при нажатии открывает ссылку на скачивание.
 * URL открывается только по явному действию пользователя, автооткрытия нет. */
@Composable
private fun ClientUpdatePostButton(update: ClientUpdateInfo) {
    val context = LocalContext.current
    val hasUrl = update.url?.isNotBlank() == true
    Button(
        onClick = {
            if (hasUrl) {
                val url = update.url!!
                context.startActivity(
                    android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url))
                        .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                )
            }
        },
        colors = ButtonDefaults.buttonColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
        ),
        shape = MaterialTheme.shapes.large,
        modifier = Modifier.fillMaxWidth().height(44.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Rounded.SystemUpdate,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = if (hasUrl) tr(R.string.update_download) else tr(R.string.update_menu_title),
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

/** Счётчик в шапке профиля (публикации, подписчики, подписки). */
@Composable
fun ProfileStat(
    label: String,
    value: Int,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    Column(
        modifier = modifier.then(
            if (onClick != null) Modifier.clip(CircleShape).clickable(onClick = onClick) else Modifier
        ).padding(horizontal = 8.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            value.toString(),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Black
        )
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

/** Мини-рендер Markdown-документов из /api/v1/legal. */
@Composable
fun MarkdownText(markdown: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier.fillMaxWidth()) {
        for (line in markdown.lines()) {
            val trimmed = line.trim()
            when {
                trimmed.isEmpty() -> Spacer(Modifier.height(8.dp))
                trimmed.startsWith("# ") -> {
                    Text(
                        inlineMarkdown(trimmed.removePrefix("# ")),
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.padding(top = 8.dp, bottom = 10.dp)
                    )
                }
                trimmed.startsWith("## ") -> {
                    Text(
                        inlineMarkdown(trimmed.removePrefix("## ")),
                        style = MaterialTheme.typography.titleLarge,
                        modifier = Modifier.padding(top = 12.dp, bottom = 8.dp)
                    )
                }
                trimmed.startsWith("### ") -> {
                    Text(
                        inlineMarkdown(trimmed.removePrefix("### ")),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.padding(top = 10.dp, bottom = 6.dp)
                    )
                }
                trimmed.startsWith("- ") || trimmed.startsWith("* ") -> {
                    Row(modifier = Modifier.padding(vertical = 3.dp)) {
                        Text("•", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(8.dp))
                        Text(inlineMarkdown(trimmed.drop(2)), style = MaterialTheme.typography.bodyMedium)
                    }
                }
                trimmed.startsWith("> ") -> {
                    Row(
                        modifier = Modifier
                            .padding(vertical = 4.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                            .padding(10.dp)
                    ) {
                        Text(inlineMarkdown(trimmed.removePrefix("> ")), style = MaterialTheme.typography.bodyMedium)
                    }
                }
                else -> {
                    Text(
                        inlineMarkdown(trimmed),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(vertical = 3.dp)
                    )
                }
            }
        }
    }
}

private fun inlineMarkdown(text: String): AnnotatedString = buildAnnotatedString {
    var index = 0
    while (index < text.length) {
        when {
            text.startsWith("**", index) -> {
                val end = text.indexOf("**", index + 2)
                if (end > index) {
                    withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                        append(text.substring(index + 2, end))
                    }
                    index = end + 2
                } else {
                    append("**")
                    index += 2
                }
            }
            text[index] == '`' -> {
                val end = text.indexOf('`', index + 1)
                if (end > index) {
                    withStyle(
                        SpanStyle(
                            fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace,
                            background = Color.Unspecified
                        )
                    ) { append(text.substring(index + 1, end)) }
                    index = end + 1
                } else {
                    append(text[index])
                    index++
                }
            }
            (text[index] == '_' || text[index] == '*') &&
                index + 1 < text.length && !text[index + 1].isWhitespace() -> {
                val marker = text[index]
                val end = text.indexOf(marker, index + 1)
                if (end > index) {
                    withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                        append(text.substring(index + 1, end))
                    }
                    index = end + 1
                } else {
                    append(text[index])
                    index++
                }
            }
            text[index] == '[' -> {
                val closeBracket = text.indexOf(']', index + 1)
                val openParen = if (closeBracket > index) text.indexOf('(', closeBracket + 1) else -1
                val closeParen = if (openParen > closeBracket) text.indexOf(')', openParen + 1) else -1
                if (closeBracket > index && openParen == closeBracket + 1 && closeParen > openParen) {
                    withStyle(SpanStyle(textDecoration = TextDecoration.Underline)) {
                        append(text.substring(index + 1, closeBracket))
                    }
                    index = closeParen + 1
                } else {
                    append(text[index])
                    index++
                }
            }
            else -> {
                append(text[index])
                index++
            }
        }
    }
}
