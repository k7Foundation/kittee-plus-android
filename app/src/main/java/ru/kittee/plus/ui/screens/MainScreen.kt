/*
 * Kittee Plus Android client
 * Copyright (C) 2026 Kittee Foundation
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */

package ru.kittee.plus.ui.screens

import android.net.Uri
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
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
import kotlinx.coroutines.CancellationException
import ru.kittee.plus.AppContainer
import ru.kittee.plus.R
import ru.kittee.plus.data.ChatDto
import ru.kittee.plus.data.PostDto
import ru.kittee.plus.ui.AppUiState
import ru.kittee.plus.ui.AppViewModel
import ru.kittee.plus.ui.ChatsViewModel
import ru.kittee.plus.ui.ChatsViewModelFactory
import ru.kittee.plus.ui.FeedViewModel
import ru.kittee.plus.ui.FeedViewModelFactory
import ru.kittee.plus.ui.NotificationsViewModel
import ru.kittee.plus.ui.NotificationsViewModelFactory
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

    LaunchedEffect(state.activeInstanceId, state.me?.id) {
        app.refreshLegal()
    }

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

private data class MainTab(
    val label: String,
    val icon: ImageVector
)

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
    var backProgress by remember { mutableFloatStateOf(0f) }
    val notifications by notificationsViewModel.state.collectAsStateWithLifecycle()
    var handledCommandIds by remember { mutableStateOf(setOf<Long>()) }

    LaunchedEffect(Unit) { notificationsViewModel.ensureLoaded() }

    // Команда Client/Update приходит по WebSocket или в истории уведомлений.
    // Показываем только диалог с кнопкой перехода по http(s)-ссылке — без автообновления.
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

    // Системный predictive back: с любой вкладки возвращаемся на «Ленту»,
    // и только со стартовой вкладки выходим из приложения. Во время жеста
    // контент плавно масштабируется/смещается по мере progress.
    PredictiveBackHandler(enabled = selectedTab != 0) { progress ->
        try {
            progress.collect { event ->
                backProgress = event.progress.coerceIn(0f, 1f)
            }
            selectedTab = 0
        } catch (e: CancellationException) {
            throw e
        } finally {
            backProgress = 0f
        }
    }

    val tabs = listOf(
        MainTab(tr(R.string.feed_title), Icons.Rounded.Home),
        MainTab(tr(R.string.chats_title), Icons.Rounded.Chat),
        MainTab(tr(R.string.notif_title), Icons.Rounded.Notifications),
        MainTab(tr(R.string.profile_title), Icons.Rounded.Person)
    )

    Scaffold(
        modifier = Modifier.graphicsLayer {
            val p = backProgress.coerceIn(0f, 1f)
            scaleX = 1f - 0.05f * p
            scaleY = 1f - 0.05f * p
            alpha = 1f - 0.18f * p
            translationX = 16.dp.toPx() * p
        },
        bottomBar = {
            ShortNavigationBar {
                tabs.forEachIndexed { index, tab ->
                    ShortNavigationBarItem(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        icon = {
                            if (index == 2 && notifications.unread > 0) {
                                BadgedBox(
                                    badge = {
                                        Badge {
                                            Text(
                                                if (notifications.unread > 99) "99+" else notifications.unread.toString()
                                            )
                                        }
                                    }
                                ) {
                                    Icon(tab.icon, contentDescription = tab.label)
                                }
                            } else {
                                Icon(tab.icon, contentDescription = tab.label)
                            }
                        },
                        label = { Text(tab.label) }
                    )
                }
            }
        },
        floatingActionButton = {
            if (selectedTab == 0) {
                ExtendedFloatingActionButton(
                    onClick = { showComposer = true },
                    icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                    text = { Text(tr(R.string.main_new_post)) }
                )
            }
        }
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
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
                    onOpenChat = onOpenChat
                )
                2 -> NotificationsScreen(viewModel = notificationsViewModel)
                else -> ProfileScreen(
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
            }
        }
    }

    if (showComposer) {
        ComposePostSheet(
            api = container.api,
            repo = container.repository,
            onDismiss = { showComposer = false },
            onPosted = {
                feedViewModel.refresh()
            }
        )
    }
}
