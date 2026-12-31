/*
 * Kittee Plus Android client
 * Copyright (C) 2026 Kittee Foundation
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */

package ru.kittee.plus.ui.screens

import android.content.SharedPreferences
import android.net.Uri
import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DrawerState
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import kotlinx.coroutines.launch
import ru.kittee.plus.AppContainer
import ru.kittee.plus.BuildConfig
import ru.kittee.plus.R
import ru.kittee.plus.data.AppRelease
import ru.kittee.plus.data.ChatDto
import ru.kittee.plus.data.ClientUpdateInfo
import ru.kittee.plus.data.LabPrefs
import ru.kittee.plus.data.PostDto
import ru.kittee.plus.data.userMessage
import ru.kittee.plus.ui.AppUiState
import ru.kittee.plus.ui.AppViewModel
import ru.kittee.plus.ui.ChatsViewModel
import ru.kittee.plus.ui.ChatsViewModelFactory
import ru.kittee.plus.ui.FeedViewModel
import ru.kittee.plus.ui.FeedViewModelFactory
import ru.kittee.plus.ui.NotificationsViewModel
import ru.kittee.plus.ui.NotificationsViewModelFactory
import ru.kittee.plus.ui.components.KitteeBottomBar
import ru.kittee.plus.ui.components.KitteeTab
import ru.kittee.plus.ui.components.LocalClientUpdateAction
import ru.kittee.plus.ui.i18n.tr

/** Даёт экранам авторизованной части собственный ViewModelStore, который очищается при выходе. */
@Composable
fun ScopedViewModelStore(content: @Composable () -> Unit) {
    val store = remember { ViewModelStore() }
    val owner = remember {
        object : ViewModelStoreOwner {
            override val viewModelStore: ViewModelStore = store
        }
    }
    DisposableEffect(Unit) {
        onDispose { store.clear() }
    }
    androidx.compose.runtime.CompositionLocalProvider(
        LocalViewModelStoreOwner provides owner,
        content = content
    )
}

@Composable
fun MainScreen(container: AppContainer, app: AppViewModel, state: AppUiState) {
    val navController = rememberNavController()
    val feedViewModel: FeedViewModel = viewModel(
        key = "feed-${state.activeInstanceId}",
        factory = FeedViewModelFactory(container.repository)
    )
    val chatsViewModel: ChatsViewModel = viewModel(
        key = "chats-${state.activeInstanceId}",
        factory = ChatsViewModelFactory(container.repository)
    )
    val notificationsViewModel: NotificationsViewModel = viewModel(
        key = "notifications-${state.activeInstanceId}",
        factory = NotificationsViewModelFactory(container.repository)
    )

    var selectedPost by remember { mutableStateOf<PostDto?>(null) }
    var selectedChat by remember { mutableStateOf<ChatDto?>(null) }
    var postUpdateInfo by remember { mutableStateOf<ClientUpdateInfo?>(null) }
    val startupRelease by app.startupRelease.collectAsStateWithLifecycle()
    LaunchedEffect(Unit) { app.checkUpdatesOnce() }

    LaunchedEffect(state.activeInstanceId, state.me?.id) {
        app.refreshLegal()
    }

    CompositionLocalProvider(
        LocalClientUpdateAction provides { info -> postUpdateInfo = info }
    ) {
    NavHost(navController = navController, startDestination = "home") {
        composable("home") {
            MainTabs(
                container = container,
                app = app,
                state = state,
                feedViewModel = feedViewModel,
                chatsViewModel = chatsViewModel,
                notificationsViewModel = notificationsViewModel,
                onOpenPost = { post ->
                    selectedPost = post
                    navController.navigate("comments/${post.id}")
                },
                onOpenChat = { chat ->
                    selectedChat = chat
                    navController.navigate("chat/${chat.id}")
                },
                onOpenPublicProfile = { username ->
                    navController.navigate("public/${Uri.encode(username)}")
                },
                onOpenPrivacy = { navController.navigate("privacy") },
                onOpenSupport = { navController.navigate("support") },
                onOpenMcp = { navController.navigate("mcp") },
                onOpenBots = { navController.navigate("bots") },
                onOpenInstances = { navController.navigate("instances") },
                onOpenLegal = {
                    app.acknowledgeLegalUpdates()
                    navController.navigate("legal")
                },
                onOpenLab = { navController.navigate("lab") },
                onOpenAdmin = { navController.navigate("admin") }
            )
        }
        composable(
            route = "comments/{postId}",
            arguments = listOf(navArgument("postId") { type = NavType.LongType })
        ) { backStackEntry ->
            val postId = backStackEntry.arguments?.getLong("postId") ?: 0L
            val post = selectedPost?.takeIf { it.id == postId }
            CommentsScreen(
                api = container.api,
                post = post,
                postId = postId,
                currentUserId = state.me?.id,
                onBack = { navController.popBackStack() }
            )
        }
        composable(
            route = "chat/{chatId}",
            arguments = listOf(navArgument("chatId") { type = NavType.LongType })
        ) { backStackEntry ->
            val chatId = backStackEntry.arguments?.getLong("chatId") ?: 0L
            val chat = selectedChat?.takeIf { it.id == chatId }
            if (chat != null) {
                ChatRoomScreen(
                    api = container.api,
                    viewModel = chatsViewModel,
                    chat = chat,
                    currentUserId = state.me?.id,
                    onBack = { navController.popBackStack() }
                )
            } else {
                LaunchedBack { navController.popBackStack() }
            }
        }
        composable(
            route = "public/{username}",
            arguments = listOf(navArgument("username") { type = NavType.StringType })
        ) { backStackEntry ->
            val username = backStackEntry.arguments?.getString("username") ?: ""
            PublicProfileScreen(
                api = container.api,
                username = username,
                currentUserId = state.me?.id,
                onBack = { navController.popBackStack() },
                onOpenPost = { post ->
                    selectedPost = post
                    navController.navigate("comments/${post.id}")
                },
                onOpenUser = { login ->
                    if (!login.isNullOrBlank() && login != state.me?.login) {
                        navController.navigate("public/${Uri.encode(login)}")
                    }
                }
            )
        }
        composable("privacy") {
            PrivacyScreen(api = container.api, onBack = { navController.popBackStack() })
        }
        composable("support") {
            SupportScreen(
                api = container.api,
                me = state.me,
                onBack = { navController.popBackStack() }
            )
        }
        composable("mcp") {
            McpTokensScreen(api = container.api, onBack = { navController.popBackStack() })
        }
        composable("bots") {
            BotsScreen(api = container.api, onBack = { navController.popBackStack() })
        }
        composable("instances") {
            InstanceManagerScreen(app = app, state = state, onBack = { navController.popBackStack() })
        }
        composable("legal") {
            LegalScreen(
                api = container.api,
                onBack = { navController.popBackStack() },
                onOpenDocument = { docId -> navController.navigate("legal/${Uri.encode(docId)}") }
            )
        }
        composable("lab") {
            LabScreen(onBack = { navController.popBackStack() })
        }
        composable("admin") {
            AdminScreen(
                api = container.api,
                currentUserId = state.me?.id,
                onBack = { navController.popBackStack() }
            )
        }
        composable(
            route = "legal/{docId}",
            arguments = listOf(navArgument("docId") { type = NavType.StringType })
        ) { backStackEntry ->
            val docId = backStackEntry.arguments?.getString("docId") ?: "privacy"
            LegalDocumentScreen(
                api = container.api,
                documentId = docId,
                onBack = { navController.popBackStack() }
            )
        }
    }
    }

    postUpdateInfo?.let { info ->
        PostClientUpdateDialog(
            update = info,
            checkRelease = { container.api.latestRelease() },
            onDismiss = { postUpdateInfo = null }
        )
    }
    if (state.legalUpdates.isEmpty() && postUpdateInfo == null) {
        startupRelease?.let { release ->
            val context = LocalContext.current
            AlertDialog(
                onDismissRequest = app::dismissStartupRelease,
                title = { Text(tr(R.string.update_dialog_title)) },
                text = { Text(tr(R.string.update_available, BuildConfig.RELEASE_TAG, release.tag)) },
                confirmButton = {
                    TextButton(onClick = {
                        app.dismissStartupRelease()
                        val uri = Uri.parse(release.apkUrl ?: release.htmlUrl)
                        context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, uri))
                    }) { Text(tr(R.string.update_download)) }
                },
                dismissButton = {
                    TextButton(onClick = app::dismissStartupRelease) { Text(tr(R.string.client_update_later)) }
                }
            )
        }
    }

    if (state.legalUpdates.isNotEmpty()) {
        LegalUpdateDialog(
            updates = state.legalUpdates,
            onOpenDocument = { docId ->
                app.acknowledgeLegalUpdates()
                navController.navigate("legal/${Uri.encode(docId)}")
            },
            onAcknowledge = { app.acknowledgeLegalUpdates() }
        )
    }
}

@Composable
private fun LaunchedBack(onBack: () -> Unit) {
    androidx.compose.runtime.LaunchedEffect(Unit) { onBack() }
}

@Composable
private fun MainTabs(
    container: AppContainer,
    app: AppViewModel,
    state: AppUiState,
    feedViewModel: FeedViewModel,
    chatsViewModel: ChatsViewModel,
    notificationsViewModel: NotificationsViewModel,
    onOpenPost: (PostDto) -> Unit,
    onOpenChat: (ChatDto) -> Unit,
    onOpenPublicProfile: (String) -> Unit,
    onOpenPrivacy: () -> Unit,
    onOpenSupport: () -> Unit,
    onOpenMcp: () -> Unit,
    onOpenBots: () -> Unit,
    onOpenInstances: () -> Unit,
    onOpenLegal: () -> Unit,
    onOpenLab: () -> Unit,
    onOpenAdmin: () -> Unit
) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var showComposer by rememberSaveable { mutableStateOf(false) }
    var draftText by rememberSaveable(state.activeInstanceId, state.me?.id) { mutableStateOf("") }
    var draftImages by rememberSaveable(state.activeInstanceId, state.me?.id) { mutableStateOf(arrayListOf<Uri>()) }
    val drawerState = remember { DrawerState(DrawerValue.Closed) }
    val tabStates = rememberSaveableStateHolder()
    var backProgress by remember { mutableFloatStateOf(0f) }
    var backEdge by remember { mutableIntStateOf(BackEventCompat.EDGE_LEFT) }
    val progress by animateFloatAsState(
        targetValue = backProgress,
        animationSpec = if (backProgress == 0f) tween(180) else snap(),
        label = "Tab return"
    )
    val notifications by notificationsViewModel.state.collectAsStateWithLifecycle()
    var handledCommandIds by rememberSaveable { mutableStateOf(listOf<Long>()) }
    LaunchedEffect(Unit) { notificationsViewModel.ensureLoaded() }

    // Explicit Client/Update commands are independent of the startup check.
    val pendingUpdate = notifications.notifications.firstOrNull { item ->
        !item.isRead && item.id !in handledCommandIds && item.clientUpdateInfo() != null
    }?.let { it to it.clientUpdateInfo()!! }
    if (pendingUpdate != null) {
        val (notification, update) = pendingUpdate
        ClientUpdateDialog(
            update = update,
            onDismiss = {
                handledCommandIds = handledCommandIds + notification.id
                notificationsViewModel.markRead(notification.id)
            },
            onOpenUrl = { url ->
                handledCommandIds = handledCommandIds + notification.id
                notificationsViewModel.markRead(notification.id)
            }
        )
    }

    PredictiveBackHandler(enabled = selectedTab != 0 && !showComposer && drawerState.isClosed && !drawerState.isAnimationRunning) { events ->
        try {
            events.collect { event ->
                backEdge = event.swipeEdge
                backProgress = event.progress.coerceIn(0f, 1f)
            }
            selectedTab = 0
        } finally {
            backProgress = 0f
        }
    }

    val tabs = listOf(
        KitteeTab(tr(R.string.feed_title), Icons.Rounded.Home),
        KitteeTab(tr(R.string.chats_title), Icons.AutoMirrored.Rounded.Chat),
        KitteeTab(tr(R.string.notif_title), Icons.Rounded.Notifications),
        KitteeTab(tr(R.string.profile_title), Icons.Rounded.Person)
    )
    val bottomBar: @Composable () -> Unit = {
        KitteeBottomBar(
            tabs = tabs,
            selectedTab = selectedTab,
            onTabClick = { selectedTab = it },
            notifications = notifications.unread,
            onNewPost = { showComposer = true },
            newPostLabel = tr(R.string.main_new_post)
        )
    }
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainer)) {
        Box(Modifier.fillMaxSize().graphicsLayer {
            val p = if (selectedTab == 0) 0f else progress
            scaleX = 1f - 0.08f * p
            scaleY = 1f - 0.08f * p
            translationX = 24.dp.toPx() * p * if (backEdge == BackEventCompat.EDGE_LEFT) 1f else -1f
            shape = RoundedCornerShape(28.dp * p)
            clip = p > 0f
        }) {
            tabStates.SaveableStateProvider(selectedTab) {
                if (selectedTab == 3) {
                    ProfileScreen(
                        drawerState = drawerState,
                        bottomBar = bottomBar,
                        api = container.api,
                        app = app,
                        state = state,
                        onOpenPrivacy = onOpenPrivacy,
                        onOpenSupport = onOpenSupport,
                        onOpenMcp = onOpenMcp,
                        onOpenBots = onOpenBots,
                        onOpenInstances = onOpenInstances,
                        onOpenLegal = onOpenLegal,
                        onOpenLab = onOpenLab,
                        onOpenAdmin = onOpenAdmin,
                        onOpenPost = onOpenPost,
                        onOpenUser = { login ->
                            if (!login.isNullOrBlank() && login != state.me?.login) {
                                onOpenPublicProfile(login)
                            }
                        },
                        onLoggedOut = {}
                    )
                } else {
                    Scaffold(bottomBar = bottomBar) { innerPadding ->
                        Box(Modifier.fillMaxSize().padding(innerPadding)) {
                            when (selectedTab) {
                                0 -> FeedScreen(
                                    api = container.api,
                                    state = state,
                                    feedViewModel = feedViewModel,
                                    onOpenPost = onOpenPost,
                                    onOpenProfile = { username ->
                                        if (username == state.me?.login) {
                                            selectedTab = 3
                                        } else {
                                            onOpenPublicProfile(username)
                                        }
                                    }
                                )
                                1 -> ChatsScreen(
                                    viewModel = chatsViewModel,
                                    currentUserId = state.me?.id,
                                    onOpenChat = onOpenChat
                                )
                                2 -> NotificationsScreen(viewModel = notificationsViewModel)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showComposer) {
        ComposePostSheet(
            author = state.me,
            body = draftText,
            onBodyChange = { draftText = it },
            uris = draftImages,
            onImagesChange = { draftImages = ArrayList(it) },
            api = container.api,
            repo = container.repository,
            onDismiss = { showComposer = false },
            onPosted = {
                draftText = ""
                draftImages = arrayListOf()
                feedViewModel.refresh()
            }
        )
    }
}

/** Диалог команды Client/Update из поста: текст команды + проверка последнего релиза. */
@Composable
private fun PostClientUpdateDialog(
    update: ClientUpdateInfo,
    checkRelease: suspend () -> AppRelease?,
    onDismiss: () -> Unit
) {
    var checking by remember(update) { mutableStateOf(true) }
    var release by remember(update) { mutableStateOf<AppRelease?>(null) }
    var error by remember(update) { mutableStateOf<String?>(null) }
    LaunchedEffect(update) {
        if (!update.url.isNullOrBlank()) {
            checking = false
            return@LaunchedEffect
        }
        checking = true
        error = null
        try {
            release = checkRelease()
        } catch (e: Exception) {
            error = e.userMessage()
        } finally {
            checking = false
        }
    }
    val context = LocalContext.current
    val installedTag = BuildConfig.RELEASE_TAG
    val available = release
    val hasUpdate = error == null && available != null && available.tag != installedTag
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(update.title.ifBlank { tr(R.string.update_dialog_title) }) },
        text = {
            Text(
                buildString {
                    if (update.text.isNotBlank()) appendLine(update.text.trim())
                    if (!update.version.isNullOrBlank()) {
                        appendLine(tr(R.string.client_update_version, update.version))
                    }
                    val status = when {
                        checking -> tr(R.string.update_menu_checking)
                        error != null -> tr(R.string.update_error, error.orEmpty())
                        available == null -> tr(R.string.update_no_releases)
                        installedTag == "dev" -> tr(R.string.update_dev_build, available.tag)
                        available.tag == installedTag -> tr(R.string.update_up_to_date, available.tag)
                        else -> tr(R.string.update_available, installedTag, available.tag)
                    }
                    append(status)
                }.trim()
            )
        },
        confirmButton = {
            if (hasUpdate && available != null) {
                TextButton(
                    onClick = {
                        val url = available.apkUrl ?: available.htmlUrl
                        runCatching {
                            context.startActivity(
                                android.content.Intent(android.content.Intent.ACTION_VIEW, Uri.parse(url))
                                    .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        }
                        onDismiss()
                    }
                ) { Text(tr(R.string.update_download)) }
            } else {
                TextButton(onClick = onDismiss) { Text(tr(R.string.common_close)) }
            }
        },
        dismissButton = {
            if (hasUpdate) {
                TextButton(onClick = onDismiss) { Text(tr(R.string.client_update_later)) }
            }
        }
    )
}
