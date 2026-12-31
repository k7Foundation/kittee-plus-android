/*
 * Kittee Plus Android client
 * Copyright (C) 2026 Kittee Foundation
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */

@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package ru.kittee.plus.ui.screens

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonPrimitive
import ru.kittee.plus.R
import ru.kittee.plus.data.AppInstance
import ru.kittee.plus.data.CommentDto
import ru.kittee.plus.data.FeedMode
import ru.kittee.plus.data.KitteeApi
import ru.kittee.plus.data.KitteeRepository
import ru.kittee.plus.data.LikedPostsStore
import ru.kittee.plus.data.PostDto
import ru.kittee.plus.data.UserDto
import ru.kittee.plus.data.asIntOrNull
import ru.kittee.plus.data.formatUtc
import ru.kittee.plus.data.userMessage
import ru.kittee.plus.ui.AppUiState
import ru.kittee.plus.ui.FeedViewModel
import ru.kittee.plus.ui.components.InfoBanner
import ru.kittee.plus.ui.components.InitialAvatar
import ru.kittee.plus.ui.components.KitteeBadges
import ru.kittee.plus.ui.components.KitteeEmpty
import ru.kittee.plus.ui.components.KitteeError
import ru.kittee.plus.ui.components.KitteeLoading
import ru.kittee.plus.ui.components.KitteePullToRefreshBox
import ru.kittee.plus.ui.components.PostCard
import ru.kittee.plus.ui.components.ProfileHeader
import ru.kittee.plus.ui.components.ProfileStat
import ru.kittee.plus.ui.components.ReportDialog
import ru.kittee.plus.ui.components.ReportTarget
import ru.kittee.plus.ui.components.SubscriptionListMode
import ru.kittee.plus.ui.components.SubscriptionsSheet
import ru.kittee.plus.ui.components.WysiwygEditor
import ru.kittee.plus.ui.components.rememberEmojiStyled
import ru.kittee.plus.ui.i18n.AppLocale
import ru.kittee.plus.ui.i18n.tr

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FeedScreen(
    api: KitteeApi,
    state: AppUiState,
    feedViewModel: FeedViewModel,
    onOpenPost: (PostDto) -> Unit,
    onOpenProfile: (String) -> Unit
) {
    val ui by feedViewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val listState = rememberLazyListState()
    var pendingDelete by remember { mutableStateOf<PostDto?>(null) }
    var reportTarget by remember { mutableStateOf<ReportTarget?>(null) }

    LaunchedEffect(Unit) { feedViewModel.ensureLoaded() }
    LaunchedEffect(ui.mode) {
        runCatching { listState.scrollToItem(0) }
    }
    LaunchedEffect(ui.actionError) {
        ui.actionError?.let {
            Toast.makeText(context, it, Toast.LENGTH_SHORT).show()
            feedViewModel.clearActionError()
        }
    }
    LaunchedEffect(listState, ui.posts.size, ui.mode) {
        snapshotFlow {
            listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
        }
            .distinctUntilChanged()
            .collect { last ->
                if (ui.posts.isNotEmpty() && last >= ui.posts.size - 3) {
                    feedViewModel.loadMore()
                }
            }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = { Text(tr(R.string.feed_title)) }
            )
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .padding(top = 8.dp, bottom = 6.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FeedMode.values().forEach { mode ->
                    FilterChip(
                        selected = ui.mode == mode,
                        onClick = { feedViewModel.setMode(mode) },
                        label = { Text(tr(mode.labelRes)) }
                    )
                }
            }

            KitteePullToRefreshBox(
                isRefreshing = ui.loading && ui.posts.isNotEmpty(),
                onRefresh = { feedViewModel.refresh() },
                modifier = Modifier.fillMaxWidth().weight(1f)
            ) {
            when {
                ui.loading && ui.posts.isEmpty() -> KitteeLoading(tr(R.string.feed_loading))
                ui.error != null && ui.posts.isEmpty() -> KitteeError(
                    message = ui.error ?: tr(R.string.feed_error_loading),
                    onRetry = { feedViewModel.refresh() }
                )
                ui.posts.isEmpty() && ui.loadedOnce -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.Center
                    ) {
                        KitteeEmpty(
                            title = tr(R.string.feed_empty_title),
                            subtitle = when (ui.mode) {
                                FeedMode.RECOMMENDATIONS -> tr(R.string.feed_empty_recommendations)
                                FeedMode.PUBLIC -> tr(R.string.feed_empty_public)
                                else -> tr(R.string.feed_empty_following)
                            }
                        )
                    }
                }
                else -> LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 2.dp, bottom = 110.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    val refreshError = ui.error
                    if (!refreshError.isNullOrBlank()) {
                        item(key = "feed-error") {
                            InfoBanner(
                                text = refreshError,
                                isError = true,
                                onClick = { feedViewModel.refresh() },
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                        }
                    }
                    items(ui.posts, key = { it.id }) { post ->
                        PostCard(
                            post = post,
                            currentUserId = state.me?.id,
                            onLike = { feedViewModel.toggleLike(post) },
                            onComments = { onOpenPost(post) },
                            onDelete = if (state.me?.id != null && post.authorIdValue() == state.me?.id) {
                                { pendingDelete = post }
                            } else null,
                            onAuthorClick = { onOpenProfile(post.authorLoginValue()) },
                            onReport = {
                                reportTarget = ReportTarget(
                                    type = "post",
                                    id = post.id,
                                    label = AppLocale.get(R.string.report_target_post, post.id)
                                )
                            }
                        )
                    }
                    item {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            when {
                                ui.loadingMore -> LoadingIndicator(modifier = Modifier.size(28.dp))
                                !ui.endReached -> OutlinedButton(
                                    onClick = { feedViewModel.loadMore() },
                                    shape = CircleShape
                                ) { Text(tr(R.string.feed_load_more)) }
                            }
                        }
                    }
                }
            }
            }
        }
    }

    pendingDelete?.let { post ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(tr(R.string.feed_delete_title)) },
            text = { Text(tr(R.string.feed_delete_body)) },
            confirmButton = {
                TextButton(onClick = {
                    pendingDelete = null
                    feedViewModel.deletePost(post)
                }) { Text(tr(R.string.common_delete), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text(tr(R.string.common_cancel)) }
            }
        )
    }

    reportTarget?.let { target ->
        ReportDialog(
            api = api,
            target = target,
            onDismiss = { reportTarget = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ComposePostSheet(
    author: UserDto?,
    body: String,
    onBodyChange: (String) -> Unit,
    uris: List<Uri>,
    onImagesChange: (List<Uri>) -> Unit,
    api: KitteeApi,
    repo: KitteeRepository,
    onDismiss: () -> Unit,
    onPosted: () -> Unit
) {
    var posting by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(maxItems = 4)
    ) { picked ->
        onImagesChange((uris + picked).distinct().take(4))
    }

    val busy by rememberUpdatedState(posting)
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true,
        confirmValueChange = { it != SheetValue.Hidden || !busy }
    )
    val focus = LocalFocusManager.current

    fun publish() {
        if (posting || (body.isBlank() && uris.isEmpty())) return
        focus.clearFocus()
        posting = true
        error = null
        scope.launch {
            try {
                val imageIds = uris.map { repo.uploadImage(it) }
                api.createPost(body.trim(), imageIds, markdown = true)
                onPosted()
                onDismiss()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (e: Exception) {
                error = e.userMessage()
            } finally {
                posting = false
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = { if (!posting) onDismiss() },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
        dragHandle = null
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().fillMaxHeight(0.94f)
                .padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onDismiss, enabled = !posting) {
                    Icon(Icons.Rounded.Close, contentDescription = tr(R.string.common_close))
                }
                Text(
                    tr(R.string.feed_new_post_title),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Button(
                    onClick = ::publish,
                    enabled = !posting && (body.isNotBlank() || uris.isNotEmpty()),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    if (posting) {
                        LoadingIndicator(Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary)
                    } else {
                        Text(tr(R.string.common_publish))
                    }
                }
            }
            val login = author?.login.orEmpty()
            val name = author?.displayName?.ifBlank { null } ?: login
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                InitialAvatar(name, author?.avatarUrl, size = 42.dp)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("@$login", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (uris.isNotEmpty()) {
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(uris, key = { it.toString() }) { uri ->
                        Box(Modifier.size(80.dp)) {
                            AsyncImage(
                                model = uri,
                                contentDescription = tr(R.string.common_selected_image),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize().clip(MaterialTheme.shapes.large)
                            )
                            IconButton(
                                enabled = !posting,
                                onClick = { onImagesChange(uris - uri) },
                                colors = IconButtonDefaults.filledIconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.scrim.copy(alpha = 0.65f),
                                    contentColor = Color.White
                                ),
                                modifier = Modifier.align(Alignment.TopEnd)
                            ) {
                                Icon(Icons.Rounded.Close, tr(R.string.common_remove_image), modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
            error?.let { InfoBanner(it, isError = true) }
            if (posting) {
                Text(tr(if (uris.isEmpty()) R.string.common_publishing else R.string.common_publishing_upload))
            }
            WysiwygEditor(
                value = body,
                onValueChange = { if (!posting) { onBodyChange(it); error = null } },
                placeholder = tr(R.string.feed_post_hint),
                modifier = Modifier.weight(1f),
                attachment = {
                    FilledTonalIconButton(
                        onClick = { picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        enabled = !posting && uris.size < 4
                    ) {
                        Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = tr(R.string.common_attach_images, uris.size))
                    }
                    if (uris.isNotEmpty()) Text("${uris.size}/4", style = MaterialTheme.typography.labelMedium)
                }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommentsScreen(
    api: KitteeApi,
    post: PostDto?,
    postId: Long,
    currentUserId: Long?,
    onBack: () -> Unit
) {
    var comments by remember { mutableStateOf<List<CommentDto>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var refreshing by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var text by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    var actionError by remember { mutableStateOf<String?>(null) }
    var reportTarget by remember { mutableStateOf<ReportTarget?>(null) }
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    suspend fun reload() {
        val hadComments = comments.isNotEmpty()
        loading = comments.isEmpty()
        refreshing = hadComments
        error = null
        try {
            comments = api.comments(postId)
        } catch (e: Exception) {
            error = e.userMessage()
        } finally {
            loading = false
            refreshing = false
        }
    }

    LaunchedEffect(postId) { reload() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(tr(R.string.comments_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = tr(R.string.common_back))
                    }
                }
            )
        },
        bottomBar = {
            Surface(tonalElevation = 3.dp) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    val err = actionError
                    if (!err.isNullOrBlank()) {
                        InfoBanner(err, isError = true, modifier = Modifier.padding(bottom = 6.dp))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = text,
                            onValueChange = { text = it; actionError = null },
                            placeholder = { Text(tr(R.string.comments_hint)) },
                            shape = MaterialTheme.shapes.large,
                            maxLines = 4,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        IconButton(
                            onClick = {
                                val payload = text.trim()
                                if (payload.isEmpty() || sending) return@IconButton
                                scope.launch {
                                    sending = true
                                    actionError = null
                                    try {
                                        api.addComment(postId, payload)
                                        text = ""
                                        reload()
                                    } catch (e: Exception) {
                                        actionError = e.userMessage()
                                    } finally {
                                        sending = false
                                    }
                                }
                            },
                            enabled = text.isNotBlank() && !sending,
                            modifier = Modifier
                                .size(52.dp)
                                .clip(CircleShape)
                                .let { it }
                        ) {
                            if (sending) {
                                LoadingIndicator(modifier = Modifier.size(22.dp))
                            } else {
                                Icon(
                                    Icons.AutoMirrored.Rounded.Send,
                                    contentDescription = tr(R.string.comments_send),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (post != null) {
                Card(
                    shape = MaterialTheme.shapes.large,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            "${post.authorNameValue()} · @${post.authorLoginValue()}",
                            style = MaterialTheme.typography.titleSmall
                        )
                        if (post.body.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            val postBodyStyle = MaterialTheme.typography.bodyMedium
        Text(
            rememberEmojiStyled(post.body, postBodyStyle),
            style = postBodyStyle,
            maxLines = 6,
            overflow = TextOverflow.Ellipsis
        )
                        }
                    }
                }
            }
            KitteePullToRefreshBox(
                isRefreshing = refreshing,
                onRefresh = { scope.launch { reload() } },
                modifier = Modifier.fillMaxSize()
            ) {
            when {
                loading -> KitteeLoading(tr(R.string.comments_loading))
                error != null -> KitteeError(error ?: tr(R.string.common_error), onRetry = { scope.launch { reload() } })
                comments.isEmpty() -> KitteeEmpty(
                    title = tr(R.string.comments_empty_title),
                    subtitle = tr(R.string.comments_empty_subtitle)
                )
                else -> LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(comments, key = { it.id }) { comment ->
                        CommentRow(
                            comment = comment,
                            canDelete = currentUserId != null && comment.authorIdValue() == currentUserId,
                            onDelete = {
                                scope.launch {
                                    try {
                                        api.deleteComment(comment.id)
                                        reload()
                                    } catch (e: Exception) {
                                        actionError = e.userMessage()
                                    }
                                }
                            },
                            onReport = {
                                reportTarget = ReportTarget(
                                    type = "comment",
                                    id = comment.id,
                                    label = AppLocale.get(R.string.report_target_comment, comment.id)
                                )
                            }
                        )
                    }
                }
            }
            }
        }
    }

    reportTarget?.let { target ->
        ReportDialog(api = api, target = target, onDismiss = { reportTarget = null })
    }
}

@Composable
private fun CommentRow(
    comment: CommentDto,
    canDelete: Boolean,
    onDelete: () -> Unit,
    onReport: (() -> Unit)? = null
) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        InitialAvatar(
            name = comment.authorNameValue(),
            avatarUrl = comment.authorAvatarValue(),
            size = 38.dp
        )
        Spacer(Modifier.width(10.dp))
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            modifier = Modifier.weight(1f)
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            comment.authorNameValue(),
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.weight(1f, fill = false),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val badges = comment.authorBadgeUrls()
                        if (badges.isNotEmpty()) {
                            Spacer(Modifier.width(5.dp))
                            KitteeBadges(badgeUrls = badges, size = 16.dp)
                        }
                    }
                    Text(
                        formatUtc(comment.createdAt),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (canDelete) {
                        IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                            Icon(
                                Icons.Rounded.Delete,
                                contentDescription = tr(R.string.comments_delete),
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (onReport != null) {
                        IconButton(onClick = onReport, modifier = Modifier.size(28.dp)) {
                            Icon(
                                Icons.Rounded.Flag,
                                contentDescription = tr(R.string.report_action_comment),
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
                Spacer(Modifier.height(2.dp))
                val commentStyle = MaterialTheme.typography.bodyMedium
        Text(rememberEmojiStyled(comment.body, commentStyle), style = commentStyle)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PublicProfileScreen(
    api: KitteeApi,
    username: String,
    currentUserId: Long?,
    onBack: () -> Unit,
    onOpenPost: (PostDto) -> Unit,
    onOpenUser: (String) -> Unit
) {
    var user by remember { mutableStateOf<UserDto?>(null) }
    var posts by remember { mutableStateOf<List<PostDto>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var refreshing by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var subscribing by remember { mutableStateOf(false) }
    var reportTarget by remember { mutableStateOf<ReportTarget?>(null) }
    var sheetMode by remember { mutableStateOf<SubscriptionListMode?>(null) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var reloadKey by remember { mutableIntStateOf(0) }

    LaunchedEffect(username, reloadKey) {
        if (user == null) loading = true else refreshing = true
        error = null
        try {
            val profile = api.publicProfile(username)
            user = profile
            // В /public/users/{username} список постов приходит без объекта автора —
            // подставляем профиль, чтобы у постов были аватар, имя и значки.
            val authorForPosts = profile.copy(postsList = null, posts = null)
            posts = profile.postsList.orEmpty().map { post ->
                if (post.author == null && post.user == null) post.copy(author = authorForPosts) else post
            }
        } catch (e: Exception) {
            error = e.userMessage()
        } finally {
            loading = false
            refreshing = false
        }
    }

    val loaded = user
    val isSelf = currentUserId != null && loaded?.id == currentUserId

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        loaded?.displayName?.ifBlank { null } ?: "@$username",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = tr(R.string.common_back))
                    }
                },
                actions = {
                    if (!isSelf && loaded?.id != null) {
                        IconButton(onClick = {
                            val target = loaded
                            reportTarget = ReportTarget(
                                type = "user",
                                id = target.id,
                                label = AppLocale.get(R.string.report_target_user, target.login ?: username)
                            )
                        }) {
                            Icon(Icons.Rounded.Flag, contentDescription = tr(R.string.report_action_user))
                        }
                    }
                }
            )
        }
    ) { padding ->
        KitteePullToRefreshBox(
            isRefreshing = refreshing,
            onRefresh = { reloadKey++ },
            modifier = Modifier.fillMaxSize().padding(padding)
        ) {
            when {
                loading -> KitteeLoading(tr(R.string.profile_loading))
                error != null -> KitteeError(error ?: tr(R.string.common_error), onRetry = { reloadKey++ })
                loaded != null -> {
                    val u = loaded
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = 32.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        item {
                            val displayName = u.displayName?.ifBlank { null }
                                ?: u.displayUsername?.ifBlank { null }
                                ?: u.login
                                ?: username
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                ProfileHeader(
                                    name = displayName,
                                    avatarUrl = u.avatarUrl,
                                    bannerUrl = u.bannerImageUrl()
                                )
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 20.dp)
                                        .padding(bottom = 12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            displayName,
                                            style = MaterialTheme.typography.headlineMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            textAlign = TextAlign.Center
                                        )
                                        val badges = u.badgeUrls()
                                        if (badges.isNotEmpty()) {
                                            Spacer(Modifier.width(8.dp))
                                            KitteeBadges(badgeUrls = badges, size = 26.dp)
                                        }
                                    }
                                    Text(
                                        "@${u.login ?: username}",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    val registered = formatUtc(u.createdAt)
                                    if (registered.isNotBlank()) {
                                        Text(
                                            tr(R.string.profile_on_kittee_since, registered),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    if (u.migratedFromKv) {
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            tr(R.string.profile_migrated),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                    Spacer(Modifier.height(16.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceEvenly
                                    ) {
                                        ProfileStat(
                                            label = tr(R.string.profile_posts),
                                            value = u.postCount().let { if (it == 0 && posts.isNotEmpty()) posts.size else it },
                                            modifier = Modifier.weight(1f)
                                        )
                                        ProfileStat(
                                            label = tr(R.string.profile_followers),
                                            value = u.subscriberCount(),
                                            modifier = Modifier.weight(1f),
                                            onClick = { sheetMode = SubscriptionListMode.SUBSCRIBERS }
                                        )
                                        ProfileStat(
                                            label = tr(R.string.profile_following),
                                            value = u.subscriptionCount(),
                                            modifier = Modifier.weight(1f),
                                            onClick = { sheetMode = SubscriptionListMode.SUBSCRIPTIONS }
                                        )
                                    }
                                    if (!isSelf && u.id != null) {
                                        Spacer(Modifier.height(10.dp))
                                        FilledTonalButton(
                                            onClick = {
                                                if (subscribing) return@FilledTonalButton
                                                subscribing = true
                                                scope.launch {
                                                    try {
                                                        val ref = u.login ?: username
                                                        val response = if (u.isSubscribed) {
                                                            api.unsubscribe(ref)
                                                        } else {
                                                            api.subscribe(ref)
                                                        }
                                                        val count = response.subscriberCount()
                                                        user = u.copy(
                                                            subscribers = JsonPrimitive(count),
                                                            followers = JsonPrimitive(count),
                                                            isSubscribed = response.subscribed,
                                                            isMutual = response.mutual
                                                        )
                                                        Toast.makeText(
                                                            context,
                                                            AppLocale.get(
                                                                when {
                                                                    response.subscribed && response.mutual -> R.string.profile_mutual_toast
                                                                    response.subscribed -> R.string.profile_subscribed_toast
                                                                    else -> R.string.profile_unsubscribed_toast
                                                                }
                                                            ),
                                                            Toast.LENGTH_SHORT
                                                        ).show()
                                                    } catch (e: Exception) {
                                                        Toast.makeText(
                                                            context,
                                                            e.userMessage(),
                                                            Toast.LENGTH_LONG
                                                        ).show()
                                                    } finally {
                                                        subscribing = false
                                                    }
                                                }
                                            },
                                            enabled = !subscribing,
                                            shape = CircleShape
                                        ) {
                                            if (subscribing) {
                                                LoadingIndicator(modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(8.dp))
                                            }
                                            Text(
                                                tr(
                                                    if (u.isSubscribed) R.string.profile_unsubscribe
                                                    else R.string.profile_subscribe
                                                )
                                            )
                                        }
                                        if (u.isMutual) {
                                            Spacer(Modifier.height(6.dp))
                                            Text(
                                                tr(R.string.profile_mutual),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.primary,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        if (posts.isEmpty()) {
                            item {
                                KitteeEmpty(
                                    title = tr(R.string.profile_no_posts_title),
                                    subtitle = tr(R.string.profile_no_posts_subtitle, u.login ?: username)
                                )
                            }
                        } else {
                            items(posts, key = { it.id }) { post ->
                                PostCardWithLocalLike(
                                    api = api,
                                    post = post,
                                    currentUserId = currentUserId,
                                    onOpenPost = onOpenPost,
                                    onReport = {
                                        reportTarget = ReportTarget(
                                            type = "post",
                                            id = post.id,
                                            label = AppLocale.get(R.string.report_target_post, post.id)
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    reportTarget?.let { target ->
        ReportDialog(api = api, target = target, onDismiss = { reportTarget = null })
    }

    sheetMode?.let { mode ->
        SubscriptionsSheet(
            api = api,
            userRef = loaded?.login ?: username,
            mode = mode,
            onDismiss = { sheetMode = null },
            onOpenUser = { login ->
                sheetMode = null
                onOpenUser(login)
            }
        )
    }
}

@Composable
fun PostCardWithLocalLike(
    api: KitteeApi,
    post: PostDto,
    currentUserId: Long?,
    onOpenPost: (PostDto) -> Unit,
    onReport: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null
) {
    var current by remember(post.id) { mutableStateOf(post) }
    val scope = rememberCoroutineScope()
    PostCard(
        post = current,
        currentUserId = currentUserId,
        onLike = {
            val previous = current
            val postId = current.id
            val wasLiked = LikedPostsStore.isLiked(current)
            val nextLiked = !wasLiked
            LikedPostsStore.setLiked(postId, nextLiked)
            current = current.copy(
                likedByMe = nextLiked,
                isLiked = null,
                liked = null,
                likesCount = (current.likeCountValue() + if (wasLiked) -1 else 1).coerceAtLeast(0)
            )
            scope.launch {
                runCatching {
                    if (wasLiked) api.unlikePost(postId) else api.likePost(postId)
                }.onSuccess {
                    LikedPostsStore.setLiked(postId, nextLiked)
                }.onFailure {
                    LikedPostsStore.setLiked(postId, wasLiked)
                    current = previous
                }
            }
        },
        onComments = { onOpenPost(current) },
        onDelete = onDelete,
        onReport = onReport
    )
}
