/*
 * Kittee Plus Android client
 * Copyright (C) 2026 Kittee Foundation
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */

@file:OptIn(
    androidx.compose.material3.ExperimentalMaterial3Api::class,
    androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class
)

package ru.kittee.plus.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.SystemClock
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.PhotoCamera
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.Switch
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import ru.kittee.plus.BuildConfig
import ru.kittee.plus.R
import ru.kittee.plus.data.AppRelease
import ru.kittee.plus.data.AppSettings
import ru.kittee.plus.data.KitteeApi
import ru.kittee.plus.data.PostDto
import ru.kittee.plus.data.UserDto
import ru.kittee.plus.data.formatUtc
import ru.kittee.plus.data.userMessage
import ru.kittee.plus.ui.AppUiState
import ru.kittee.plus.ui.AppViewModel
import ru.kittee.plus.ui.components.InfoBanner
import ru.kittee.plus.ui.components.KitteeBadges
import ru.kittee.plus.ui.components.KitteeEmpty
import ru.kittee.plus.ui.components.KitteeLoading
import ru.kittee.plus.ui.components.KitteePullToRefreshBox
import ru.kittee.plus.ui.components.LanguageDialog
import ru.kittee.plus.ui.components.ProfileHeader
import ru.kittee.plus.ui.components.ProfileStat
import ru.kittee.plus.ui.components.SubscriptionListMode
import ru.kittee.plus.ui.components.SubscriptionsSheet
import ru.kittee.plus.ui.components.currentLanguageLabel
import ru.kittee.plus.ui.i18n.AppLocale
import ru.kittee.plus.ui.i18n.tr

/**
 * Вкладка «Профиль»: основной экран повторяет публичный профиль (шапка, счётчики,
 * публикации), а все действия и разделы — смена имени/почты/пароля, аватар и баннер,
 * админка, приватность, MCP, боты, инстансы, язык, документы, обновления и выход —
 * живут в нижней шторке. 10 быстрых нажатий по шапке по-прежнему открывают Kittee Lab.
 */
@Composable
fun ProfileScreen(
    api: KitteeApi,
    app: AppViewModel,
    state: AppUiState,
    onOpenPrivacy: () -> Unit,
    onOpenSupport: () -> Unit,
    onOpenMcp: () -> Unit,
    onOpenBots: () -> Unit,
    onOpenInstances: () -> Unit,
    onOpenLegal: () -> Unit,
    onOpenLab: () -> Unit,
    onOpenAdmin: () -> Unit,
    onOpenPost: (PostDto) -> Unit,
    onOpenUser: (String) -> Unit,
    onLoggedOut: () -> Unit
) {
    val me = state.me ?: return
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var ownProfile by remember { mutableStateOf<UserDto?>(null) }
    var loadingProfile by remember { mutableStateOf(false) }
    var refreshing by remember { mutableStateOf(false) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var reloadKey by remember { mutableIntStateOf(0) }

    var showSheet by remember { mutableStateOf(false) }
    var showLanguage by remember { mutableStateOf(false) }
    var showEditName by remember { mutableStateOf(false) }
    var showEditEmail by remember { mutableStateOf(false) }
    var showChangePassword by remember { mutableStateOf(false) }
    var avatarBusy by remember { mutableStateOf(false) }
    var bannerBusy by remember { mutableStateOf(false) }
    var updateChecking by remember { mutableStateOf(false) }
    var updateRelease by remember { mutableStateOf<AppRelease?>(null) }
    var updateError by remember { mutableStateOf<String?>(null) }
    var showUpdateDialog by remember { mutableStateOf(false) }
    var sheetMode by remember { mutableStateOf<SubscriptionListMode?>(null) }
    var pendingDelete by remember { mutableStateOf<PostDto?>(null) }

    // Секретный жест: 10 быстрых нажатий на шапку профиля открывают Kittee Lab.
    var labTaps by remember { mutableIntStateOf(0) }
    var lastLabTapAt by remember { mutableLongStateOf(0L) }

    LaunchedEffect(Unit) { app.refreshMe() }

    LaunchedEffect(me.id, state.activeInstanceId, reloadKey) {
        if (ownProfile == null) loadingProfile = true else refreshing = true
        loadError = null
        try {
            val dto = api.ownProfile(me.id ?: 0L, me.login)
            // В публичном профиле посты приходят без автора — подставляем профиль,
            // чтобы у публикаций были аватар, имя и значки.
            val authorForPosts = dto.copy(postsList = null, posts = null)
            val posts = dto.postsList.orEmpty().map { post ->
                if (post.author == null && post.user == null) post.copy(author = authorForPosts) else post
            }
            ownProfile = dto.copy(postsList = posts)
        } catch (e: Exception) {
            loadError = e.userMessage()
        } finally {
            loadingProfile = false
            refreshing = false
        }
    }

    val avatarPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                avatarBusy = true
                try {
                    api.uploadAvatar(uri)
                    app.refreshMe { reloadKey++ }
                    Toast.makeText(context, AppLocale.get(R.string.profile_avatar_updated), Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    Toast.makeText(context, e.userMessage(), Toast.LENGTH_LONG).show()
                } finally {
                    avatarBusy = false
                }
            }
        }
    }

    val bannerPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                bannerBusy = true
                try {
                    api.uploadBanner(uri)
                    app.refreshMe { reloadKey++ }
                    Toast.makeText(context, AppLocale.get(R.string.profile_banner_updated), Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    Toast.makeText(context, e.userMessage(), Toast.LENGTH_LONG).show()
                } finally {
                    bannerBusy = false
                }
            }
        }
    }

    val profile = ownProfile
    val user = profile ?: me
    val posts = profile?.postsList.orEmpty()
    val displayName = user.displayName?.ifBlank { null }
        ?: user.displayUsername?.ifBlank { null }
        ?: me.displayName?.ifBlank { null }
        ?: me.login
        ?: AppLocale.get(R.string.common_user_fallback)
    val login = user.login ?: me.login ?: "unknown"
    val badgeUrls = user.badgeUrls().ifEmpty { me.badgeUrls() }
    val email = user.email?.takeIf { it.isNotBlank() } ?: me.email?.takeIf { it.isNotBlank() }
    val emailVerified = if (!user.email.isNullOrBlank()) user.emailVerified else me.emailVerified
    val isAdmin = user.isAdmin || me.isAdmin
    val isBot = user.isBot || me.isBot
    val botKind = user.botKind ?: me.botKind
    val migratedFromKv = user.isMigratedFromKv() || me.isMigratedFromKv()
    val postCount = user.postCount().let { if (it == 0 && posts.isNotEmpty()) posts.size else it }
    val subscriberCount = if (profile != null) user.subscriberCount() else me.subscriberCount()
    val subscriptionCount = if (profile != null) user.subscriptionCount() else me.subscriptionCount()
    val registeredAt = formatUtc(user.createdAt ?: me.createdAt)

    val handleLabTap: () -> Unit = {
        val now = SystemClock.elapsedRealtime()
        if (now - lastLabTapAt > 1500L) labTaps = 0
        lastLabTapAt = now
        labTaps += 1
        when {
            labTaps >= 10 -> {
                labTaps = 0
                lastLabTapAt = 0L
                onOpenLab()
            }
            labTaps >= 5 -> Toast.makeText(
                context,
                AppLocale.get(R.string.profile_lab_toast, 10 - labTaps),
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    val drawerState = rememberDrawerState(DrawerValue.Closed)
    LaunchedEffect(showSheet) {
        if (showSheet) drawerState.open() else drawerState.close()
    }
    LaunchedEffect(drawerState.currentValue) {
        if (drawerState.currentValue == DrawerValue.Closed) showSheet = false
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = showSheet,
        drawerContent = {
            ModalDrawerSheet {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 28.dp)
                ) {
                Text(tr(R.string.profile_sheet_title), style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(4.dp))
                Text(
                    "$displayName · @$login",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))

                Text(
                    tr(R.string.profile_sheet_account),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
                )
                Card(
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        ListItem(
                            headlineContent = {
                                Text(
                                    email ?: tr(R.string.profile_sheet_change_email_empty),
                                    style = MaterialTheme.typography.titleMedium
                                )
                            },
                            supportingContent = {
                                if (email != null) {
                                    Text(
                                        tr(if (emailVerified) R.string.profile_sheet_email_verified else R.string.profile_email_not_verified),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (emailVerified) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                                    )
                                }
                            },
                            leadingContent = {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                    contentColor = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(22.dp))
                                    }
                                }
                            },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                        )
                        ProfileMenuDivider()
                        ProfileMenuItem(
                            icon = Icons.Rounded.Edit,
                            title = tr(R.string.profile_display_name_title),
                            subtitle = tr(R.string.profile_sheet_edit_name_subtitle),
                            onClick = {
                                showSheet = false
                                showEditName = true
                            }
                        )
                        ProfileMenuDivider()
                        ProfileMenuItem(
                            icon = Icons.Rounded.Email,
                            title = tr(R.string.profile_action_email),
                            subtitle = when {
                                email == null -> tr(R.string.profile_sheet_change_email_empty)
                                !emailVerified -> tr(R.string.profile_sheet_change_email_unverified, email)
                                else -> tr(R.string.profile_sheet_change_email_subtitle, email)
                            },
                            onClick = {
                                showSheet = false
                                showEditEmail = true
                            }
                        )
                        ProfileMenuDivider()
                        ProfileMenuItem(
                            icon = Icons.Rounded.Lock,
                            title = tr(R.string.profile_change_password_title),
                            subtitle = tr(R.string.profile_sheet_change_password_subtitle),
                            onClick = {
                                showSheet = false
                                showChangePassword = true
                            }
                        )
                        ProfileMenuDivider()
                        ProfileMenuItem(
                            icon = Icons.Rounded.PhotoCamera,
                            title = tr(R.string.profile_sheet_change_avatar_title),
                            subtitle = tr(R.string.profile_sheet_change_avatar_subtitle),
                            onClick = {
                                showSheet = false
                                avatarPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        )
                        ProfileMenuDivider()
                        ProfileMenuItem(
                            icon = Icons.Rounded.PhotoCamera,
                            title = tr(R.string.profile_sheet_change_banner_title),
                            subtitle = tr(R.string.profile_sheet_change_banner_subtitle),
                            onClick = {
                                showSheet = false
                                bannerPicker.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                        )
                        ProfileMenuDivider()
                        ProfileMenuItem(
                            icon = Icons.Rounded.Translate,
                            title = tr(R.string.language_menu_title),
                            subtitle = tr(R.string.language_menu_subtitle, currentLanguageLabel()),
                            onClick = {
                                showSheet = false
                                showLanguage = true
                            }
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))
                Text(
                    tr(R.string.profile_sheet_sections),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
                )
                Card(
                    shape = MaterialTheme.shapes.extraLarge,
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        ListItem(
                            headlineContent = {
                                Text(
                                    tr(R.string.amoled_title),
                                    style = MaterialTheme.typography.titleMedium
                                )
                            },
                            supportingContent = {
                                Text(
                                    tr(R.string.amoled_subtitle),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            },
                            leadingContent = {
                                Surface(
                                    shape = MaterialTheme.shapes.large,
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                    contentColor = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.DarkMode, contentDescription = null, modifier = Modifier.size(22.dp))
                                    }
                                }
                            },
                            trailingContent = {
                                var amoled by remember { mutableStateOf(AppSettings.isAmoledEnabled(context)) }
                                Switch(
                                    checked = amoled,
                                    onCheckedChange = { value ->
                                        amoled = value
                                        AppSettings.setAmoledEnabled(context, value)
                                    }
                                )
                            },
                            colors = ListItemDefaults.colors(containerColor = Color.Transparent)
                        )
                        ProfileMenuDivider()
                        if (isAdmin) {
                            ProfileMenuItem(
                                icon = Icons.Rounded.AdminPanelSettings,
                                title = tr(R.string.profile_menu_admin_title),
                                subtitle = tr(R.string.profile_menu_admin_subtitle),
                                onClick = {
                                    showSheet = false
                                    onOpenAdmin()
                                }
                            )
                            ProfileMenuDivider()
                        }
                        ProfileMenuItem(
                            icon = Icons.Rounded.Lock,
                            title = tr(R.string.profile_menu_privacy_title),
                            subtitle = tr(R.string.profile_menu_privacy_subtitle),
                            onClick = {
                                showSheet = false
                                onOpenPrivacy()
                            }
                        )
                        ProfileMenuDivider()
                        ProfileMenuItem(
                            icon = Icons.Rounded.SupportAgent,
                            title = tr(R.string.profile_menu_support_title),
                            subtitle = tr(R.string.profile_menu_support_subtitle),
                            onClick = {
                                showSheet = false
                                onOpenSupport()
                            }
                        )
                        ProfileMenuDivider()
                        ProfileMenuItem(
                            icon = Icons.Rounded.Key,
                            title = tr(R.string.profile_menu_mcp_title),
                            subtitle = tr(R.string.profile_menu_mcp_subtitle),
                            onClick = {
                                showSheet = false
                                onOpenMcp()
                            }
                        )
                        ProfileMenuDivider()
                        ProfileMenuItem(
                            icon = Icons.Rounded.SmartToy,
                            title = tr(R.string.profile_menu_bots_title),
                            subtitle = tr(R.string.profile_menu_bots_subtitle),
                            onClick = {
                                showSheet = false
                                onOpenBots()
                            }
                        )
                        ProfileMenuDivider()
                        ProfileMenuItem(
                            icon = Icons.Rounded.Public,
                            title = tr(R.string.profile_menu_instances_title),
                            subtitle = tr(R.string.profile_menu_instances_subtitle),
                            onClick = {
                                showSheet = false
                                onOpenInstances()
                            }
                        )
                        ProfileMenuDivider()
                        ProfileMenuItem(
                            icon = Icons.Rounded.Description,
                            title = tr(R.string.profile_menu_legal_title),
                            subtitle = tr(R.string.profile_menu_legal_subtitle),
                            onClick = {
                                showSheet = false
                                onOpenLegal()
                            }
                        )
                        ProfileMenuDivider()
                        ProfileMenuItem(
                            icon = Icons.Rounded.Refresh,
                            title = tr(R.string.update_menu_title),
                            subtitle = if (updateChecking) {
                                tr(R.string.update_menu_checking)
                            } else {
                                tr(R.string.update_menu_subtitle, BuildConfig.RELEASE_TAG)
                            },
                            onClick = {
                                showSheet = false
                                if (!updateChecking) {
                                    scope.launch {
                                        updateChecking = true
                                        updateError = null
                                        updateRelease = null
                                        try {
                                            updateRelease = api.latestRelease()
                                        } catch (e: Exception) {
                                            updateError = e.userMessage()
                                        } finally {
                                            updateChecking = false
                                            showUpdateDialog = true
                                        }
                                    }
                                }
                            }
                        )
                        ProfileMenuDivider()
                        ProfileMenuItem(
                            icon = Icons.Rounded.Logout,
                            title = tr(R.string.profile_menu_logout_title),
                            subtitle = tr(R.string.profile_menu_logout_subtitle),
                            tint = MaterialTheme.colorScheme.error,
                            onClick = {
                                showSheet = false
                                app.logout()
                                onLoggedOut()
                            }
                        )
                    }
                }
                }
            }
        }
    ) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(displayName, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            "@$login",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { showSheet = true }) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Rounded.Settings,
                                    contentDescription = tr(R.string.profile_menu_open),
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        KitteePullToRefreshBox(
            isRefreshing = refreshing,
            onRefresh = {
                if (ownProfile != null) refreshing = true else loadingProfile = true
                reloadKey++
                app.refreshMe()
            },
            modifier = Modifier.fillMaxSize().padding(innerPadding)
        ) {
            LazyProfileColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 32.dp)
            ) {
                item {
                    Card(
                        shape = MaterialTheme.shapes.extraLarge,
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = handleLabTap
                                )
                        ) {
                            ProfileHeader(
                                name = displayName,
                                avatarUrl = user.avatarUrl ?: me.avatarUrl,
                                bannerUrl = user.bannerImageUrl()
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp)
                                    .padding(bottom = 16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        displayName,
                                        style = MaterialTheme.typography.headlineMedium,
                                        fontWeight = FontWeight.ExtraBold,
                                        textAlign = TextAlign.Center
                                    )
                                    if (badgeUrls.isNotEmpty()) {
                                        Spacer(Modifier.width(8.dp))
                                        KitteeBadges(badgeUrls = badgeUrls, size = 26.dp)
                                    }
                                }
                                Text(
                                    "@$login" + (me.id?.let { " · ID $it" }.orEmpty()),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                                if (registeredAt.isNotBlank()) {
                                    Text(
                                        tr(R.string.profile_on_kittee_since, registeredAt),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                }
                                // KV — статус аккаунта, а не бейдж: только текстовая пометка.
                                if (migratedFromKv) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        tr(R.string.profile_migrated),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        textAlign = TextAlign.Center
                                    )
                                }
                                val chips = buildList {
                                    if (isAdmin) add(tr(R.string.profile_role_admin))
                                    if (isBot) add(tr(R.string.profile_role_bot) + (botKind?.let { " · $it" } ?: ""))
                                }
                                if (chips.isNotEmpty()) {
                                    Spacer(Modifier.height(8.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                                    ) {
                                        chips.take(2).forEach { chip ->
                                            Surface(
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                                contentColor = MaterialTheme.colorScheme.onTertiaryContainer
                                            ) {
                                                Text(
                                                    chip,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                                Spacer(Modifier.height(16.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceEvenly
                                ) {
                                    ProfileStat(
                                        label = tr(R.string.profile_posts),
                                        value = postCount,
                                        modifier = Modifier.weight(1f)
                                    )
                                    ProfileStat(
                                        label = tr(R.string.profile_followers),
                                        value = subscriberCount,
                                        modifier = Modifier.weight(1f),
                                        onClick = { sheetMode = SubscriptionListMode.SUBSCRIBERS }
                                    )
                                    ProfileStat(
                                        label = tr(R.string.profile_following),
                                        value = subscriptionCount,
                                        modifier = Modifier.weight(1f),
                                        onClick = { sheetMode = SubscriptionListMode.SUBSCRIPTIONS }
                                    )
                                }
                            }
                        }
                    }
                }

                val error = loadError
                if (!error.isNullOrBlank()) {
                    item {
                        InfoBanner(
                            text = error,
                            isError = true,
                            onClick = { reloadKey++ },
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                when {
                    loadingProfile && ownProfile == null -> item {
                        KitteeLoading(tr(R.string.profile_loading))
                    }
                    posts.isEmpty() -> item {
                        KitteeEmpty(
                            title = tr(R.string.profile_no_posts_title),
                            subtitle = tr(R.string.profile_no_posts_subtitle, login)
                        )
                    }
                    else -> items(posts, key = { it.id }) { post ->
                        PostCardWithLocalLike(
                            api = api,
                            post = post,
                            currentUserId = me.id,
                            onOpenPost = onOpenPost,
                            onDelete = { pendingDelete = post }
                        )
                    }
                }
            }
        }
    }
    }

    if (showLanguage) {
        LanguageDialog(onDismiss = { showLanguage = false })
    }

    if (showEditName) {
        InputDialog(
            title = tr(R.string.profile_display_name_title),
            initial = me.displayName.orEmpty(),
            label = tr(R.string.profile_display_name_label),
            confirmText = tr(R.string.common_save),
            onDismiss = { showEditName = false },
            onConfirm = { value, done ->
                if (value.trim().isEmpty() || value.trim().length > 64) {
                    done(Result.failure(IllegalArgumentException(AppLocale.get(R.string.profile_display_name_error))))
                } else {
                    app.updateDisplayName(value.trim()) { result ->
                        result.onSuccess {
                            Toast.makeText(context, AppLocale.get(R.string.profile_name_updated), Toast.LENGTH_SHORT).show()
                            showEditName = false
                            reloadKey++
                            app.refreshMe()
                        }
                        done(result)
                    }
                }
            }
        )
    }

    if (showEditEmail) {
        InputDialog(
            title = tr(R.string.profile_email_dialog_title),
            initial = me.email.orEmpty(),
            label = tr(R.string.profile_email_label),
            confirmText = tr(R.string.profile_send_email),
            onDismiss = { showEditEmail = false },
            onConfirm = { value, done ->
                val emailValue = value.trim()
                if (!emailValue.contains("@") || !emailValue.contains(".")) {
                    done(Result.failure(IllegalArgumentException(AppLocale.get(R.string.profile_email_invalid))))
                } else {
                    app.changeEmail(emailValue) { result ->
                        result.onSuccess {
                            Toast.makeText(context, AppLocale.get(R.string.profile_email_sent), Toast.LENGTH_LONG).show()
                            showEditEmail = false
                            reloadKey++
                            app.refreshMe()
                        }
                        done(result)
                    }
                }
            }
        )
    }

    if (showChangePassword) {
        var current by remember { mutableStateOf("") }
        var next by remember { mutableStateOf("") }
        var error by remember { mutableStateOf<String?>(null) }
        var busy by remember { mutableStateOf(false) }
        AlertDialog(
            onDismissRequest = { if (!busy) showChangePassword = false },
            title = { Text(tr(R.string.profile_change_password_title)) },
            text = {
                Column {
                    OutlinedTextField(
                        value = current,
                        onValueChange = { current = it; error = null },
                        label = { Text(tr(R.string.profile_current_password)) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = next,
                        onValueChange = { next = it; error = null },
                        label = { Text(tr(R.string.profile_new_password)) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier.fillMaxWidth()
                    )
                    val err = error
                    if (!err.isNullOrBlank()) {
                        Spacer(Modifier.height(8.dp))
                        InfoBanner(err, isError = true)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (current.isBlank()) {
                            error = AppLocale.get(R.string.profile_current_password_required)
                        } else if (next.length < 8) {
                            error = AppLocale.get(R.string.profile_new_password_short)
                        } else {
                            busy = true
                            app.changePassword(current, next) { result ->
                                busy = false
                                result.onSuccess {
                                    Toast.makeText(context, AppLocale.get(R.string.profile_password_changed), Toast.LENGTH_SHORT).show()
                                    showChangePassword = false
                                }.onFailure { error = it.userMessage() }
                            }
                        }
                    },
                    enabled = !busy
                ) {
                    if (busy) {
                        LoadingIndicator(modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(tr(R.string.common_edit))
                }
            },
            dismissButton = {
                TextButton(onClick = { showChangePassword = false }, enabled = !busy) { Text(tr(R.string.common_cancel)) }
            }
        )
    }

    if (showUpdateDialog) {
        val release = updateRelease
        val error = updateError
        val installedTag = BuildConfig.RELEASE_TAG
        val hasUpdate = error == null && release != null && release.tag != installedTag
        AlertDialog(
            onDismissRequest = { showUpdateDialog = false },
            icon = { Icon(Icons.Rounded.Refresh, contentDescription = null) },
            title = { Text(tr(R.string.update_dialog_title)) },
            text = {
                Text(
                    when {
                        error != null -> tr(R.string.update_error, error)
                        release == null -> tr(R.string.update_no_releases)
                        installedTag == "dev" -> tr(R.string.update_dev_build, release.tag)
                        release.tag == installedTag -> tr(R.string.update_up_to_date, release.tag)
                        else -> tr(R.string.update_available, installedTag, release.tag)
                    }
                )
            },
            confirmButton = {
                if (hasUpdate && release != null) {
                    TextButton(
                        onClick = {
                            val url = release.apkUrl ?: release.htmlUrl
                            runCatching {
                                context.startActivity(
                                    Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                )
                            }
                            showUpdateDialog = false
                        }
                    ) { Text(tr(R.string.update_download)) }
                }
            },
            dismissButton = {
                TextButton(onClick = { showUpdateDialog = false }) { Text(tr(R.string.common_close)) }
            }
        )
    }

    sheetMode?.let { mode ->
        SubscriptionsSheet(
            api = api,
            userRef = me.id?.toString() ?: me.login.orEmpty(),
            mode = mode,
            onDismiss = { sheetMode = null },
            onOpenUser = { username ->
                sheetMode = null
                onOpenUser(username)
            }
        )
    }

    pendingDelete?.let { post ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(tr(R.string.feed_delete_title)) },
            text = { Text(tr(R.string.feed_delete_body)) },
            confirmButton = {
                TextButton(onClick = {
                    pendingDelete = null
                    scope.launch {
                        try {
                            api.deletePost(post.id)
                            ownProfile = ownProfile?.let { dto ->
                                dto.copy(postsList = dto.postsList.orEmpty().filterNot { it.id == post.id })
                            }
                        } catch (e: Exception) {
                            Toast.makeText(context, e.userMessage(), Toast.LENGTH_LONG).show()
                        }
                    }
                }) { Text(tr(R.string.common_delete), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text(tr(R.string.common_cancel)) }
            }
        )
    }
}

/** Обёртка над LazyColumn, чтобы не тянуть отдельный импорт в сигнатуру экрана. */
@Composable
private fun LazyProfileColumn(
    modifier: Modifier,
    contentPadding: androidx.compose.foundation.layout.PaddingValues,
    content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit
) {
    androidx.compose.foundation.lazy.LazyColumn(
        modifier = modifier,
        contentPadding = contentPadding,
        verticalArrangement = Arrangement.spacedBy(4.dp),
        content = content
    )
}

@Composable
private fun InputDialog(
    title: String,
    initial: String,
    label: String,
    confirmText: String,
    onDismiss: () -> Unit,
    onConfirm: (String, (Result<Unit>) -> Unit) -> Unit
) {
    var value by remember { mutableStateOf(initial) }
    var error by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text(title) },
        text = {
            Column {
                OutlinedTextField(
                    value = value,
                    onValueChange = { value = it; error = null },
                    label = { Text(label) },
                    singleLine = true,
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth()
                )
                val err = error
                if (!err.isNullOrBlank()) {
                    Spacer(Modifier.height(8.dp))
                    InfoBanner(err, isError = true)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    busy = true
                    error = null
                    onConfirm(value) { result ->
                        busy = false
                        result.onFailure { error = it.userMessage() }
                    }
                },
                enabled = !busy
            ) {
                if (busy) {
                    LoadingIndicator(modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                }
                Text(confirmText)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !busy) { Text(tr(R.string.common_cancel)) }
        }
    )
}

@Composable
private fun ProfileMenuDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 72.dp, end = 16.dp),
        color = MaterialTheme.colorScheme.outlineVariant
    )
}

@Composable
private fun ProfileMenuItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    tint: Color = MaterialTheme.colorScheme.primary
) {
    ListItem(
        headlineContent = {
            Text(title, style = MaterialTheme.typography.titleMedium)
        },
        supportingContent = {
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        leadingContent = {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = tint.copy(alpha = 0.14f),
                contentColor = tint,
                modifier = Modifier.size(40.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, modifier = Modifier.size(22.dp))
                }
            }
        },
        trailingContent = {
            Icon(
                Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = Modifier.clickable(onClick = onClick)
    )
}
