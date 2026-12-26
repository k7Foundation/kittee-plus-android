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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Alignment
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Comment
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SupportAgent
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull
import java.time.Instant
import ru.kittee.plus.R
import ru.kittee.plus.data.AdminOverview
import ru.kittee.plus.data.AdminOverviewStats
import ru.kittee.plus.data.AdminPost
import ru.kittee.plus.data.AdminReport
import ru.kittee.plus.data.AdminUser
import ru.kittee.plus.data.KitteeApi
import ru.kittee.plus.data.SupportMessageDto
import ru.kittee.plus.data.adminReportStatusLabel
import ru.kittee.plus.data.adminTargetTypeLabel
import ru.kittee.plus.data.formatUtc
import ru.kittee.plus.data.supportKindLabel
import ru.kittee.plus.data.supportStatusLabel
import ru.kittee.plus.data.userMessage
import ru.kittee.plus.ui.components.InitialAvatar
import ru.kittee.plus.ui.components.InfoBanner
import ru.kittee.plus.ui.components.KitteeEmpty
import ru.kittee.plus.ui.components.KitteeError
import ru.kittee.plus.ui.components.KitteeLoading
import ru.kittee.plus.ui.components.WysiwygEditor
import ru.kittee.plus.ui.i18n.AppLocale
import ru.kittee.plus.ui.i18n.tr

private const val ADMIN_PAGE_SIZE = 30

/**
 * Админ-панель клиента: обзор, пользователи (роли, галочки, блокировка),
 * публикации (поиск, удаление, создание от имени администратора) и жалобы.
 * Доступна только администраторам инстанса (`me.is_admin`); сервер дополнительно
 * проверяет права и отвечает `forbidden_admin` остальным.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminScreen(
    api: KitteeApi,
    currentUserId: Long?,
    onBack: () -> Unit
) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var reloadKey by remember { mutableIntStateOf(0) }
    var showComposer by remember { mutableStateOf(false) }
    val tabs = listOf(
        tr(R.string.admin_tab_overview),
        tr(R.string.admin_tab_users),
        tr(R.string.admin_tab_posts),
        tr(R.string.admin_tab_reports),
        tr(R.string.admin_tab_support),
        tr(R.string.admin_tab_client_update)
    )

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            Column {
                TopAppBar(
                    title = { Text(tr(R.string.admin_title)) },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = tr(R.string.common_back))
                        }
                    },
                    actions = {
                        IconButton(onClick = { reloadKey++ }) {
                            Icon(Icons.Rounded.Refresh, contentDescription = tr(R.string.common_refresh))
                        }
                    }
                )
                ScrollableTabRow(selectedTabIndex = tab, edgePadding = 8.dp) {
                    tabs.forEachIndexed { index, title ->
                        Tab(
                            selected = tab == index,
                            onClick = { tab = index },
                            text = { Text(title, maxLines = 1) }
                        )
                    }
                }
            }
        },
        floatingActionButton = {
            if (tab == 2) {
                ExtendedFloatingActionButton(
                    onClick = { showComposer = true },
                    icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                    text = { Text(tr(R.string.admin_new_post)) }
                )
            }
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when (tab) {
                0 -> AdminOverviewTab(api, reloadKey)
                1 -> AdminUsersTab(api, reloadKey, currentUserId)
                2 -> AdminPostsTab(api, reloadKey)
                3 -> AdminReportsTab(api, reloadKey)
                4 -> AdminSupportTab(api, reloadKey)
                else -> AdminClientUpdateTab(api)
            }
        }
    }

    if (showComposer) {
        AdminPostComposerSheet(
            api = api,
            onDismiss = { showComposer = false },
            onPosted = {
                showComposer = false
                tab = 2
                reloadKey++
            }
        )
    }
}

// ------------------------------- Обзор -------------------------------

private data class AdminStatCell(
    val label: String,
    val value: Long,
    val icon: ImageVector
)

@Composable
private fun AdminOverviewTab(api: KitteeApi, reloadKey: Int) {
    var overview by remember { mutableStateOf<AdminOverview?>(null) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    suspend fun load() {
        loading = true
        error = null
        try {
            overview = api.adminOverview()
        } catch (e: Exception) {
            error = e.userMessage()
        } finally {
            loading = false
        }
    }

    LaunchedEffect(reloadKey) { load() }

    when {
        loading && overview == null -> KitteeLoading(tr(R.string.admin_loading_overview))
        error != null && overview == null -> KitteeError(
            message = error ?: tr(R.string.common_error),
            onRetry = { scope.launch { load() } }
        )
        else -> {
            val stats = overview?.stats ?: AdminOverviewStats()
            val cells = listOf(
                AdminStatCell(tr(R.string.admin_stat_users), stats.users, Icons.Rounded.People),
                AdminStatCell(tr(R.string.admin_stat_active), stats.activeUsers, Icons.Rounded.Person),
                AdminStatCell(tr(R.string.admin_stat_bots), stats.bots, Icons.Rounded.Memory),
                AdminStatCell(tr(R.string.admin_stat_admins), stats.admins, Icons.Rounded.Security),
                AdminStatCell(tr(R.string.admin_stat_banned), stats.bannedUsers, Icons.Rounded.Block),
                AdminStatCell(tr(R.string.admin_stat_posts), stats.posts, Icons.Rounded.Comment),
                AdminStatCell(tr(R.string.admin_stat_comments), stats.comments, Icons.Rounded.ChatBubbleOutline),
                AdminStatCell(tr(R.string.admin_stat_open_reports), stats.openReports, Icons.Rounded.Flag),
                AdminStatCell(tr(R.string.admin_stat_reports), stats.reports, Icons.Rounded.Flag),
                AdminStatCell(tr(R.string.admin_stat_tokens), stats.activeTokens, Icons.Rounded.TaskAlt)
            )
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Surface(
                        shape = MaterialTheme.shapes.extraLarge,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Text(
                                tr(R.string.admin_summary_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                tr(R.string.admin_summary_subtitle),
                                style = MaterialTheme.typography.bodySmall
                            )
                            val updated = formatUtc(overview?.updated)
                            if (updated.isNotBlank()) {
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    tr(R.string.common_updated_at, updated),
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                    }
                }
                items(cells) { cell ->
                    AdminStatCard(cell)
                }
            }
        }
    }
}

@Composable
private fun AdminStatCard(cell: AdminStatCell) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(36.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(cell.icon, contentDescription = null, modifier = Modifier.size(20.dp))
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                cell.value.toString(),
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                cell.label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

// ---------------------------- Пользователи ----------------------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminUsersTab(api: KitteeApi, reloadKey: Int, currentUserId: Long?) {
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("all") }
    var users by remember { mutableStateOf<List<AdminUser>>(emptyList()) }
    var total by remember { mutableStateOf(0L) }
    var loading by remember { mutableStateOf(true) }
    var loadingMore by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var editing by remember { mutableStateOf<AdminUser?>(null) }
    val scope = rememberCoroutineScope()
    val filters = listOf(
        "all" to tr(R.string.admin_filter_all),
        "admins" to tr(R.string.admin_filter_admins),
        "moderators" to tr(R.string.admin_filter_moderators),
        "banned" to tr(R.string.admin_filter_banned),
        "muted" to tr(R.string.admin_filter_muted),
        "bots" to tr(R.string.admin_filter_bots)
    )

    suspend fun load(reset: Boolean) {
        if (reset) {
            loading = true
            error = null
        } else {
            loadingMore = true
        }
        try {
            val page = api.adminUsers(
                q = query.trim(),
                filter = if (filter == "all") "" else filter,
                limit = ADMIN_PAGE_SIZE,
                offset = if (reset) 0 else users.size
            )
            users = if (reset) page.users else (users + page.users).distinctBy { it.id }
            total = page.total
        } catch (e: Exception) {
            error = e.userMessage()
        } finally {
            loading = false
            loadingMore = false
        }
    }

    LaunchedEffect(query, filter, reloadKey) {
        delay(300)
        load(reset = true)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text(tr(R.string.admin_search_users)) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) {
                        Icon(Icons.Rounded.Close, contentDescription = tr(R.string.common_clear))
                    }
                }
            },
            singleLine = true,
            shape = MaterialTheme.shapes.large,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .padding(top = 8.dp)
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            filters.forEach { (key, label) ->
                FilterChip(
                    selected = filter == key,
                    onClick = { filter = key },
                    label = { Text(label) }
                )
            }
        }
        if (loading && users.isNotEmpty()) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }
        val err = error
        if (!err.isNullOrBlank()) {
            InfoBanner(
                err,
                isError = true,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
            )
        }
        when {
            loading && users.isEmpty() -> KitteeLoading(tr(R.string.admin_loading_users))
            error != null && users.isEmpty() -> KitteeError(
                message = error ?: tr(R.string.common_error),
                onRetry = { scope.launch { load(reset = true) } }
            )
            users.isEmpty() -> KitteeEmpty(
                title = tr(R.string.admin_users_not_found),
                subtitle = tr(R.string.admin_try_change_query),
                icon = Icons.Rounded.People
            )
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 2.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    Text(
                        tr(R.string.admin_found_count, total),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                }
                items(users, key = { it.id }) { user ->
                    AdminUserCard(user = user, onClick = { editing = user })
                }
                if (users.size < total) {
                    item {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (loadingMore) {
                                LoadingIndicator(modifier = Modifier.size(26.dp))
                            } else {
                                OutlinedButton(
                                    onClick = { scope.launch { load(reset = false) } },
                                    shape = CircleShape
                                ) { Text(tr(R.string.admin_load_more)) }
                            }
                        }
                    }
                }
            }
        }
    }

    editing?.let { user ->
        AdminUserSheet(
            user = user,
            currentUserId = currentUserId,
            api = api,
            onDismiss = { editing = null },
            onSaved = {
                editing = null
                scope.launch { load(reset = true) }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminUserCard(user: AdminUser, onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            InitialAvatar(name = user.nameValue(), avatarUrl = user.avatarUrl, size = 46.dp)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        user.nameValue(),
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "#${user.id}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    user.handle() + if (user.email.isNotBlank()) " · ${user.email}" else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (user.isAdmin) {
                        AdminTag(tr(R.string.admin_tag_admin), MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                    if (user.isModer) {
                        AdminTag(tr(R.string.admin_tag_moder), MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
                    }
                    if (user.verifica) {
                        AdminTag(tr(R.string.admin_tag_verified), MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.onTertiaryContainer)
                    }
                    if (user.maxVerified) {
                        AdminTag("Max", MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.onTertiaryContainer)
                    }
                    if (user.kitteeAccount) {
                        AdminTag("Kittee", MaterialTheme.colorScheme.surfaceContainerHighest, MaterialTheme.colorScheme.onSurface)
                    }
                    if (user.isBot) {
                        AdminTag(tr(R.string.admin_tag_bot), MaterialTheme.colorScheme.surfaceContainerHighest, MaterialTheme.colorScheme.onSurface)
                    }
                    if (user.isBanned) {
                        AdminTag(tr(R.string.admin_tag_banned), MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.onErrorContainer)
                    }
                    if (user.isMuted) {
                        AdminTag(tr(R.string.admin_tag_muted), MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.onTertiaryContainer)
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    tr(R.string.admin_stats_line, user.posts, user.followers, user.following),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (user.isMuted) {
                    val until = formatUtc(user.mutedUntil)
                    if (until.isNotBlank()) {
                        Text(
                            until,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Icon(
                Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AdminTag(text: String, container: Color, content: Color) {
    Surface(shape = CircleShape, color = container, contentColor = content) {
        Text(
            text,
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdminUserSheet(
    user: AdminUser,
    currentUserId: Long?,
    api: KitteeApi,
    onDismiss: () -> Unit,
    onSaved: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val isSelf = user.id == currentUserId
    var isAdmin by remember(user.id) { mutableStateOf(user.isAdmin) }
    var isModer by remember(user.id) { mutableStateOf(user.isModer) }
    var verifica by remember(user.id) { mutableStateOf(user.verifica) }
    var maxVerified by remember(user.id) { mutableStateOf(user.maxVerified) }
    var kitteeAccount by remember(user.id) { mutableStateOf(user.kitteeAccount) }
    var isBanned by remember(user.id) { mutableStateOf(user.isBanned) }
    var bannedReason by remember(user.id) { mutableStateOf(user.bannedReason.orEmpty()) }
    var isMuted by remember(user.id) { mutableStateOf(user.isMuted) }
    var mutedReason by remember(user.id) { mutableStateOf(user.mutedReason.orEmpty()) }
    var muteDurationHours by remember(user.id) { mutableStateOf(0) }
    var muteDurationTouched by remember(user.id) { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var requestBusy by remember { mutableStateOf(false) }
    var deleteBusy by remember { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = { if (!saving) onDismiss() }) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                InitialAvatar(name = user.nameValue(), avatarUrl = user.avatarUrl, size = 48.dp)
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        user.nameValue(),
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        "${user.handle()} · ID ${user.id}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            Text(
                tr(R.string.admin_roles_heading),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary
            )
            AdminToggleRow(
                title = tr(R.string.admin_role_admin),
                subtitle = tr(R.string.admin_role_admin_desc),
                checked = isAdmin,
                enabled = !isSelf
            ) { isAdmin = it }
            AdminToggleRow(
                title = tr(R.string.admin_role_moderator),
                subtitle = tr(R.string.admin_role_moderator_desc),
                checked = isModer
            ) { isModer = it }
            AdminToggleRow(
                title = tr(R.string.admin_role_verified),
                subtitle = tr(R.string.admin_role_verified_desc),
                checked = verifica
            ) { verifica = it }
            AdminToggleRow(
                title = tr(R.string.admin_role_max),
                subtitle = tr(R.string.admin_role_max_desc),
                checked = maxVerified
            ) { maxVerified = it }
            AdminToggleRow(
                title = tr(R.string.admin_role_kittee),
                subtitle = tr(R.string.admin_role_kittee_desc),
                checked = kitteeAccount
            ) { kitteeAccount = it }

            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
            Text(
                tr(R.string.admin_section_mute),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary
            )
            AdminToggleRow(
                title = tr(R.string.admin_muted_toggle),
                subtitle = tr(R.string.admin_muted_toggle_desc),
                checked = isMuted,
                enabled = !isSelf
            ) {
                isMuted = it
                error = null
            }
            if (isMuted) {
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        0 to tr(R.string.admin_mute_forever),
                        1 to tr(R.string.admin_mute_hour),
                        24 to tr(R.string.admin_mute_day),
                        168 to tr(R.string.admin_mute_week)
                    ).forEach { (hours, label) ->
                        FilterChip(
                            selected = muteDurationHours == hours,
                            onClick = {
                                muteDurationHours = hours
                                muteDurationTouched = true
                            },
                            label = { Text(label) }
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = mutedReason,
                    onValueChange = { mutedReason = it.take(500); error = null },
                    label = { Text(tr(R.string.admin_mute_reason_label)) },
                    supportingText = { Text("${mutedReason.length}/500") },
                    minLines = 1,
                    maxLines = 3,
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
            Text(
                tr(R.string.admin_section_ban),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.error
            )
            AdminToggleRow(
                title = tr(R.string.admin_banned_toggle),
                subtitle = tr(R.string.admin_banned_toggle_desc),
                checked = isBanned,
                enabled = !isSelf
            ) {
                isBanned = it
                error = null
            }
            if (isBanned) {
                Spacer(Modifier.height(6.dp))
                OutlinedTextField(
                    value = bannedReason,
                    onValueChange = { bannedReason = it.take(500); error = null },
                    label = { Text(tr(R.string.admin_ban_reason_label)) },
                    supportingText = { Text("${bannedReason.length}/500") },
                    minLines = 2,
                    maxLines = 4,
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (isSelf) {
                Spacer(Modifier.height(8.dp))
                InfoBanner(tr(R.string.admin_self_warning))
            }
            val err = error
            if (!err.isNullOrBlank()) {
                Spacer(Modifier.height(10.dp))
                InfoBanner(err, isError = true)
            }
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = {
                    scope.launch {
                        saving = true
                        error = null
                        try {
                            val mutedUntilValue: String? = if (!isMuted) null else when {
                                !muteDurationTouched && user.isMuted && !user.mutedUntil.isNullOrBlank() -> user.mutedUntil
                                muteDurationHours == 0 -> null
                                else -> Instant.now().plusSeconds(muteDurationHours * 3600L).toString()
                            }
                            api.adminUpdateUser(
                                id = user.id,
                                isAdmin = isAdmin,
                                isModer = isModer,
                                isBanned = isBanned,
                                bannedReason = bannedReason.trim(),
                                verifica = verifica,
                                maxVerified = maxVerified,
                                kitteeAccount = kitteeAccount,
                                isMuted = isMuted,
                                mutedUntil = mutedUntilValue,
                                mutedReason = mutedReason.trim()
                            )
                            Toast.makeText(context, AppLocale.get(R.string.admin_user_updated), Toast.LENGTH_SHORT).show()
                            onSaved()
                        } catch (e: Exception) {
                            error = e.userMessage()
                        } finally {
                            saving = false
                        }
                    }
                },
                enabled = !saving,
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                if (saving) {
                    LoadingIndicator(
                        modifier = Modifier.size(18.dp),
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(tr(R.string.common_save))
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = {
                    scope.launch {
                        requestBusy = true
                        error = null
                        try {
                            api.adminRequestEmail(user.id)
                            Toast.makeText(
                                context,
                                AppLocale.get(R.string.admin_request_email_sent),
                                Toast.LENGTH_SHORT
                            ).show()
                        } catch (e: Exception) {
                            error = e.userMessage()
                        } finally {
                            requestBusy = false
                        }
                    }
                },
                enabled = !saving && !requestBusy && !deleteBusy,
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) { Text(tr(R.string.admin_request_email)) }
            if (!isSelf) {
                Spacer(Modifier.height(8.dp))
                TextButton(
                    onClick = { confirmDelete = true },
                    enabled = !saving && !deleteBusy,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(tr(R.string.admin_delete_account), color = MaterialTheme.colorScheme.error)
                }
            }
        }
        if (confirmDelete) {
            AlertDialog(
                onDismissRequest = { if (!deleteBusy) confirmDelete = false },
                icon = { Icon(Icons.Rounded.Delete, contentDescription = null) },
                title = { Text(tr(R.string.admin_delete_account_title)) },
                text = {
                    Text(tr(R.string.admin_delete_account_body, "${user.handle()} · ID ${user.id}"))
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            scope.launch {
                                deleteBusy = true
                                error = null
                                try {
                                    val result = api.adminDeleteUser(user.id)
                                    val media = ((result as? JsonObject)?.get("media_deleted") as? JsonPrimitive)?.intOrNull ?: 0
                                    confirmDelete = false
                                    Toast.makeText(
                                        context,
                                        AppLocale.get(R.string.admin_delete_account_deleted, media),
                                        Toast.LENGTH_LONG
                                    ).show()
                                    onSaved()
                                } catch (e: Exception) {
                                    deleteBusy = false
                                    confirmDelete = false
                                    error = e.userMessage()
                                }
                            }
                        },
                        enabled = !deleteBusy
                    ) { Text(tr(R.string.admin_delete_account_confirm), color = MaterialTheme.colorScheme.error) }
                },
                dismissButton = {
                    TextButton(onClick = { confirmDelete = false }, enabled = !deleteBusy) {
                        Text(tr(R.string.common_cancel))
                    }
                }
            )
        }
    }
}

@Composable
private fun AdminToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    enabled: Boolean = true,
    onChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onChange, enabled = enabled)
    }
}

// ------------------------------- Посты -------------------------------

@Composable
private fun AdminPostsTab(api: KitteeApi, reloadKey: Int) {
    var query by remember { mutableStateOf("") }
    var posts by remember { mutableStateOf<List<AdminPost>>(emptyList()) }
    var total by remember { mutableStateOf(0L) }
    var loading by remember { mutableStateOf(true) }
    var loadingMore by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var deleting by remember { mutableStateOf<AdminPost?>(null) }
    var deleteBusy by remember { mutableStateOf(false) }
    var hiding by remember { mutableStateOf<AdminPost?>(null) }
    var hideReason by remember { mutableStateOf("") }
    var hideBusy by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    suspend fun load(reset: Boolean) {
        if (reset) {
            loading = true
            error = null
        } else {
            loadingMore = true
        }
        try {
            val page = api.adminPosts(
                q = query.trim(),
                limit = ADMIN_PAGE_SIZE,
                offset = if (reset) 0 else posts.size
            )
            posts = if (reset) page.posts else (posts + page.posts).distinctBy { it.id }
            total = page.total
        } catch (e: Exception) {
            error = e.userMessage()
        } finally {
            loading = false
            loadingMore = false
        }
    }

    LaunchedEffect(query, reloadKey) {
        delay(300)
        load(reset = true)
    }

    Column(modifier = Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text(tr(R.string.admin_search_posts)) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) {
                        Icon(Icons.Rounded.Close, contentDescription = tr(R.string.common_clear))
                    }
                }
            },
            singleLine = true,
            shape = MaterialTheme.shapes.large,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
                .padding(top = 8.dp, bottom = 8.dp)
        )
        if (loading && posts.isNotEmpty()) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }
        val err = error
        if (!err.isNullOrBlank()) {
            InfoBanner(
                err,
                isError = true,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
            )
        }
        when {
            loading && posts.isEmpty() -> KitteeLoading(tr(R.string.admin_loading_posts))
            error != null && posts.isEmpty() -> KitteeError(
                message = error ?: tr(R.string.common_error),
                onRetry = { scope.launch { load(reset = true) } }
            )
            posts.isEmpty() -> KitteeEmpty(
                title = tr(R.string.admin_posts_not_found),
                subtitle = tr(R.string.admin_try_change_search),
                icon = Icons.Rounded.Comment
            )
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 2.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    Text(
                        tr(R.string.admin_found_count, total),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                }
                items(posts, key = { it.id }) { post ->
                    AdminPostCard(
                        post = post,
                        onHide = {
                            hiding = post
                            hideReason = ""
                        },
                        onUnhide = {
                            scope.launch {
                                try {
                                    api.adminUnhidePost(post.id)
                                    posts = posts.map {
                                        if (it.id == post.id) it.copy(hidden = false, hiddenReason = null, hiddenAt = null) else it
                                    }
                                    Toast.makeText(
                                        context,
                                        AppLocale.get(R.string.admin_post_unhidden_toast),
                                        Toast.LENGTH_SHORT
                                    ).show()
                                } catch (e: Exception) {
                                    Toast.makeText(context, e.userMessage(), Toast.LENGTH_LONG).show()
                                }
                            }
                        },
                        onDelete = { deleting = post }
                    )
                }
                if (posts.size < total) {
                    item {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (loadingMore) {
                                LoadingIndicator(modifier = Modifier.size(26.dp))
                            } else {
                                OutlinedButton(
                                    onClick = { scope.launch { load(reset = false) } },
                                    shape = CircleShape
                                ) { Text(tr(R.string.admin_load_more)) }
                            }
                        }
                    }
                }
            }
        }
    }

    deleting?.let { post ->
        AlertDialog(
            onDismissRequest = { if (!deleteBusy) deleting = null },
            icon = { Icon(Icons.Rounded.Delete, contentDescription = null) },
            title = { Text(tr(R.string.admin_delete_post_title)) },
            text = {
                Text(
                    tr(R.string.admin_delete_post_body, post.id, post.authorHandle())
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            deleteBusy = true
                            try {
                                val result = api.adminDeletePost(post.id)
                                val media = ((result as? JsonObject)?.get("media_deleted") as? JsonPrimitive)?.intOrNull ?: 0
                                posts = posts.filterNot { it.id == post.id }
                                total = (total - 1).coerceAtLeast(0)
                                deleting = null
                                val msg = if (media > 0) {
                                    AppLocale.get(R.string.admin_post_deleted_media, media)
                                } else {
                                    AppLocale.get(R.string.admin_post_deleted)
                                }
                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            } catch (e: Exception) {
                                Toast.makeText(context, e.userMessage(), Toast.LENGTH_LONG).show()
                            } finally {
                                deleteBusy = false
                            }
                        }
                    },
                    enabled = !deleteBusy
                ) { Text(tr(R.string.common_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { deleting = null }, enabled = !deleteBusy) { Text(tr(R.string.common_cancel)) }
            }
        )
    }

    hiding?.let { post ->
        AlertDialog(
            onDismissRequest = { if (!hideBusy) hiding = null },
            icon = { Icon(Icons.Rounded.Block, contentDescription = null) },
            title = { Text(tr(R.string.admin_hide_post_title)) },
            text = {
                Column {
                    Text(tr(R.string.admin_hide_post_body))
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = hideReason,
                        onValueChange = { hideReason = it.take(500) },
                        label = { Text(tr(R.string.admin_hide_reason_label)) },
                        supportingText = { Text("${hideReason.length}/500") },
                        minLines = 1,
                        maxLines = 3,
                        shape = MaterialTheme.shapes.large,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            hideBusy = true
                            try {
                                val reason = hideReason.trim()
                                api.adminHidePost(post.id, reason)
                                posts = posts.map {
                                    if (it.id == post.id) it.copy(
                                        hidden = true,
                                        hiddenReason = reason.ifBlank { null },
                                        hiddenAt = Instant.now().toString()
                                    ) else it
                                }
                                hiding = null
                                Toast.makeText(
                                    context,
                                    AppLocale.get(R.string.admin_post_hidden_toast),
                                    Toast.LENGTH_SHORT
                                ).show()
                            } catch (e: Exception) {
                                Toast.makeText(context, e.userMessage(), Toast.LENGTH_LONG).show()
                            } finally {
                                hideBusy = false
                            }
                        }
                    },
                    enabled = !hideBusy
                ) { Text(tr(R.string.admin_hide_post)) }
            },
            dismissButton = {
                TextButton(onClick = { hiding = null }, enabled = !hideBusy) { Text(tr(R.string.common_cancel)) }
            }
        )
    }
}

@Composable
private fun AdminPostCard(
    post: AdminPost,
    onHide: () -> Unit,
    onUnhide: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                InitialAvatar(
                    name = post.authorDisplay(),
                    avatarUrl = post.authorAvatarUrl,
                    size = 40.dp
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        post.authorDisplay(),
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        "#${post.id} · ${post.authorHandle()} · ${formatUtc(post.createdAt)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (post.hidden) {
                    AdminTag(
                        tr(R.string.admin_post_hidden_tag),
                        MaterialTheme.colorScheme.errorContainer,
                        MaterialTheme.colorScheme.onErrorContainer
                    )
                    Spacer(Modifier.width(4.dp))
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Rounded.Delete,
                        contentDescription = tr(R.string.common_delete_post),
                        tint = MaterialTheme.colorScheme.error
                    )
                }
            }
            if (post.body.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    post.body,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AdminMetric(Icons.Rounded.FavoriteBorder, post.likes.toString())
                AdminMetric(Icons.Rounded.ChatBubbleOutline, post.comments.toString())
                AdminMetric(Icons.Rounded.Image, post.images.toString())
                if (post.aiGenerated) {
                    AdminTag(
                        "AI",
                        MaterialTheme.colorScheme.tertiaryContainer,
                        MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
            }
            if (post.hidden && !post.hiddenReason.isNullOrBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    tr(R.string.admin_reason, post.hiddenReason),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (post.hidden) {
                    TextButton(onClick = onUnhide) { Text(tr(R.string.admin_unhide_post)) }
                } else {
                    TextButton(onClick = onHide) { Text(tr(R.string.admin_hide_post)) }
                }
            }
        }
    }
}

@Composable
private fun AdminMetric(icon: ImageVector, value: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(4.dp))
        Text(
            value,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** Включение Markdown в админском композере при вводе типичного синтаксиса. */
private fun looksLikeMarkdown(text: String): Boolean =
    text.contains("**") ||
        text.contains("~~") ||
        text.contains("`") ||
        Regex("""(?m)^(#{1,6}\s|>\s|[-*+]\s|\d+[.)]\s)""").containsMatchIn(text) ||
        Regex("""(?m)^\|.*\|.*\n\|?\s*:?-{2,}:?\s*\|""").containsMatchIn(text) ||
        Regex("""\[[^\]]+]\([^)]+\)""").containsMatchIn(text) ||
        Regex("""(?<!\*)\*[^*\n]+\*(?!\*)""").containsMatchIn(text) ||
        Regex("""_[^_\n]+_""").containsMatchIn(text)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AdminPostComposerSheet(
    api: KitteeApi,
    onDismiss: () -> Unit,
    onPosted: () -> Unit
) {
    var body by remember { mutableStateOf("") }
    var uris by remember { mutableStateOf<List<Uri>>(emptyList()) }
    var posting by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var markdown by remember { mutableStateOf(true) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(maxItems = 4)
    ) { picked ->
        uris = (uris + picked).distinct().take(4)
    }

    Dialog(
        onDismissRequest = { if (!posting) onDismiss() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.surface
        ) {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                topBar = {
                    TopAppBar(
                        title = { Text(tr(R.string.admin_post_composer_title)) },
                        navigationIcon = {
                            IconButton(onClick = { if (!posting) onDismiss() }) {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = tr(R.string.common_close)
                                )
                            }
                        }
                    )
                }
            ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                tr(R.string.admin_post_composer_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
            WysiwygEditor(
                value = body,
                onValueChange = { newBody ->
                    body = newBody
                    error = null
                    if (looksLikeMarkdown(newBody)) {
                        markdown = true
                    }
                },
                placeholder = tr(R.string.admin_post_composer_placeholder),
                minLines = 12,
                maxLines = Int.MAX_VALUE,
                markdownEnabled = markdown,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Switch(
                    checked = markdown,
                    onCheckedChange = { markdown = it }
                )
                Text(
                    text = tr(R.string.admin_post_markdown),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
            Spacer(Modifier.height(12.dp))
            if (uris.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(uris.size) { index ->
                        val uri = uris[index]
                        Box(modifier = Modifier.size(96.dp)) {
                            AsyncImage(
                                model = uri,
                                contentDescription = tr(R.string.common_selected_image),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(MaterialTheme.shapes.medium)
                            )
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.scrim.copy(alpha = 0.6f),
                                contentColor = MaterialTheme.colorScheme.inverseOnSurface,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(4.dp)
                                    .size(26.dp)
                            ) {
                                IconButton(
                                    onClick = { uris = uris.filterIndexed { i, _ -> i != index } },
                                    modifier = Modifier.size(26.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Close,
                                        contentDescription = tr(R.string.common_remove_image),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
            OutlinedButton(
                onClick = {
                    if (uris.size >= 4) {
                        error = AppLocale.get(R.string.common_max_images)
                    } else {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                },
                enabled = !posting && uris.size < 4,
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(tr(R.string.common_attach_images, uris.size))
            }
            val err = error
            if (!err.isNullOrBlank()) {
                Spacer(Modifier.height(10.dp))
                InfoBanner(err, isError = true)
            }
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = {
                    scope.launch {
                        posting = true
                        error = null
                        try {
                            val imageIds = uris.map { api.uploadImage(it) }
                            api.adminCreatePost(body.trim(), imageIds, markdown = markdown)
                            Toast.makeText(context, AppLocale.get(R.string.admin_post_published), Toast.LENGTH_SHORT).show()
                            onPosted()
                        } catch (e: Exception) {
                            error = e.userMessage()
                        } finally {
                            posting = false
                        }
                    }
                },
                enabled = !posting && (body.isNotBlank() || uris.isNotEmpty()),
                shape = CircleShape,
                modifier = Modifier.fillMaxWidth().height(54.dp)
            ) {
                if (posting) {
                    LoadingIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(tr(if (uris.isNotEmpty()) R.string.common_publishing_upload else R.string.common_publishing))
                } else {
                    Text(tr(R.string.common_publish))
                }
            }
        }
            }
        }
    }
}

// ------------------------------- Жалобы -------------------------------

@Composable
private fun AdminReportsTab(api: KitteeApi, reloadKey: Int) {
    var statusFilter by remember { mutableStateOf("all") }
    var reports by remember { mutableStateOf<List<AdminReport>>(emptyList()) }
    var total by remember { mutableStateOf(0L) }
    var loading by remember { mutableStateOf(true) }
    var loadingMore by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var statusDialog by remember { mutableStateOf<AdminReport?>(null) }
    var deleteDialog by remember { mutableStateOf<AdminReport?>(null) }
    var actionBusy by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val filters = listOf(
        "all" to tr(R.string.admin_filter_all),
        "open" to tr(R.string.admin_report_status_open),
        "reviewed" to tr(R.string.admin_report_status_reviewed),
        "dismissed" to tr(R.string.admin_report_status_dismissed),
        "actioned" to tr(R.string.admin_report_status_actioned)
    )

    suspend fun load(reset: Boolean) {
        if (reset) {
            loading = true
            error = null
        } else {
            loadingMore = true
        }
        try {
            val page = api.adminReports(
                status = if (statusFilter == "all") "" else statusFilter,
                limit = ADMIN_PAGE_SIZE,
                offset = if (reset) 0 else reports.size
            )
            reports = if (reset) page.reports else (reports + page.reports).distinctBy { it.id }
            total = page.total
        } catch (e: Exception) {
            error = e.userMessage()
        } finally {
            loading = false
            loadingMore = false
        }
    }

    LaunchedEffect(statusFilter, reloadKey) { load(reset = true) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            filters.forEach { (key, label) ->
                FilterChip(
                    selected = statusFilter == key,
                    onClick = { statusFilter = key },
                    label = { Text(label) }
                )
            }
        }
        if (loading && reports.isNotEmpty()) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }
        val err = error
        if (!err.isNullOrBlank()) {
            InfoBanner(
                err,
                isError = true,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
            )
        }
        when {
            loading && reports.isEmpty() -> KitteeLoading(tr(R.string.admin_reports_loading))
            error != null && reports.isEmpty() -> KitteeError(
                message = error ?: tr(R.string.common_error),
                onRetry = { scope.launch { load(reset = true) } }
            )
            reports.isEmpty() -> KitteeEmpty(
                title = tr(R.string.admin_reports_empty_title),
                subtitle = tr(R.string.admin_reports_empty_subtitle),
                icon = Icons.Rounded.Flag
            )
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 2.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    Text(
                        tr(R.string.admin_found_count, total),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                }
                items(reports, key = { it.id }) { report ->
                    AdminReportCard(
                        report = report,
                        onChangeStatus = { statusDialog = report },
                        onDeleteTarget = { deleteDialog = report }
                    )
                }
                if (reports.size < total) {
                    item {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (loadingMore) {
                                LoadingIndicator(modifier = Modifier.size(26.dp))
                            } else {
                                OutlinedButton(
                                    onClick = { scope.launch { load(reset = false) } },
                                    shape = CircleShape
                                ) { Text(tr(R.string.admin_load_more)) }
                            }
                        }
                    }
                }
            }
        }
    }

    statusDialog?.let { report ->
        AdminReportStatusDialog(
            report = report,
            busy = actionBusy,
            onDismiss = { if (!actionBusy) statusDialog = null },
            onApply = { newStatus ->
                scope.launch {
                    actionBusy = true
                    try {
                        api.adminUpdateReport(report.id, newStatus)
                        reports = reports.map { if (it.id == report.id) it.copy(status = newStatus) else it }
                        statusDialog = null
                        Toast.makeText(context, AppLocale.get(R.string.admin_status_updated), Toast.LENGTH_SHORT).show()
                    } catch (e: Exception) {
                        Toast.makeText(context, e.userMessage(), Toast.LENGTH_LONG).show()
                    } finally {
                        actionBusy = false
                    }
                }
            }
        )
    }

    deleteDialog?.let { report ->
        val isPost = report.targetType == "post"
        AlertDialog(
            onDismissRequest = { if (!actionBusy) deleteDialog = null },
            icon = { Icon(Icons.Rounded.Delete, contentDescription = null) },
            title = { Text(tr(if (isPost) R.string.admin_delete_report_post_title else R.string.admin_delete_report_comment_title)) },
            text = {
                Text(
                    tr(R.string.admin_delete_report_body, report.id, adminTargetTypeLabel(report.targetType), report.targetId)
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            actionBusy = true
                            try {
                                if (isPost) api.adminDeletePost(report.targetId)
                                else api.adminDeleteComment(report.targetId)
                                reports = reports.map {
                                    if (it.id == report.id) it.copy(status = "actioned") else it
                                }
                                deleteDialog = null
                                Toast.makeText(context, AppLocale.get(R.string.admin_deleted_report_actioned), Toast.LENGTH_SHORT).show()
                            } catch (e: Exception) {
                                Toast.makeText(context, e.userMessage(), Toast.LENGTH_LONG).show()
                            } finally {
                                actionBusy = false
                            }
                        }
                    },
                    enabled = !actionBusy
                ) { Text(tr(R.string.common_delete)) }
            },
            dismissButton = {
                TextButton(onClick = { deleteDialog = null }, enabled = !actionBusy) { Text(tr(R.string.common_cancel)) }
            }
        )
    }
}

@Composable
private fun AdminReportCard(
    report: AdminReport,
    onChangeStatus: () -> Unit,
    onDeleteTarget: () -> Unit
) {
    val (container, content) = when (report.status) {
        "open" -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        "reviewed" -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
        "actioned" -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.surfaceContainerHighest to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "#${report.id} · ${adminTargetTypeLabel(report.targetType)} #${report.targetId}",
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                AdminTag(adminReportStatusLabel(report.status), container, content)
            }
            Spacer(Modifier.height(4.dp))
            Text(
                tr(
                    R.string.admin_from,
                    if (report.reporterLogin.isBlank()) tr(R.string.admin_reporter_user, report.reporterId) else "@${report.reporterLogin}"
                ),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            val excerpt = report.targetExcerpt?.takeIf { it.isNotBlank() }
            if (excerpt != null) {
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        excerpt,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                tr(R.string.admin_reason, report.reason),
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold
            )
            val details = report.details?.takeIf { it.isNotBlank() }
            if (details != null) {
                Spacer(Modifier.height(2.dp))
                Text(
                    details,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(Modifier.height(6.dp))
            val created = formatUtc(report.createdAt)
            val reviewed = formatUtc(report.reviewedAt)
            Text(
                buildString {
                    append(tr(R.string.admin_created_at, created))
                    if (reviewed.isNotBlank()) {
                        append(tr(R.string.admin_reviewed_at, reviewed))
                        if (report.reviewedByLogin.isNotBlank()) append(" (@${report.reviewedByLogin})")
                    }
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                TextButton(onClick = onChangeStatus) { Text(tr(R.string.admin_change_status)) }
                if (report.targetType == "post" || report.targetType == "comment") {
                    TextButton(onClick = onDeleteTarget) {
                        Text(
                            tr(if (report.targetType == "post") R.string.admin_delete_post_action else R.string.admin_delete_comment_action),
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminReportStatusDialog(
    report: AdminReport,
    busy: Boolean,
    onDismiss: () -> Unit,
    onApply: (String) -> Unit
) {
    var selected by remember(report.id) { mutableStateOf(report.status) }
    val options = listOf("open", "reviewed", "dismissed", "actioned")
    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text(tr(R.string.admin_report_status_title, report.id)) },
        text = {
            Column {
                options.forEach { status ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.medium)
                            .clickable(enabled = !busy) { selected = status }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selected == status,
                            onClick = { selected = status },
                            enabled = !busy
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(adminReportStatusLabel(status), style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onApply(selected) },
                enabled = !busy && selected != report.status
            ) {
                if (busy) {
                    LoadingIndicator(modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                }
                Text(tr(R.string.common_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !busy) { Text(tr(R.string.common_cancel)) }
        }
    )
}

// ------------------------------- Обращения в поддержку -------------------------------

@Composable
private fun AdminSupportTab(api: KitteeApi, reloadKey: Int) {
    var statusFilter by remember { mutableStateOf("all") }
    var messages by remember { mutableStateOf<List<SupportMessageDto>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var loadingMore by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var replyTo by remember { mutableStateOf<SupportMessageDto?>(null) }
    var resolveTarget by remember { mutableStateOf<SupportMessageDto?>(null) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val filters = listOf("all", "open", "in_review", "resolved", "rejected")

    suspend fun load(reset: Boolean) {
        if (reset) {
            loading = true
            error = null
        } else {
            loadingMore = true
        }
        try {
            val page = api.adminSupportMessages(
                status = statusFilter,
                limit = ADMIN_PAGE_SIZE,
                offset = if (reset) 0 else messages.size
            )
            messages = if (reset) page.messages else messages + page.messages
        } catch (e: Exception) {
            error = e.userMessage()
        } finally {
            loading = false
            loadingMore = false
        }
    }

    LaunchedEffect(reloadKey, statusFilter) { load(true) }

    when {
        loading && messages.isEmpty() -> KitteeLoading(tr(R.string.admin_support_loading))
        error != null && messages.isEmpty() -> KitteeError(
            message = error ?: tr(R.string.common_error),
            onRetry = { scope.launch { load(true) } }
        )
        else -> LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(filters) { filter ->
                        FilterChip(
                            selected = statusFilter == filter,
                            onClick = { statusFilter = filter },
                            label = {
                                Text(
                                    if (filter == "all") tr(R.string.admin_filter_all)
                                    else supportStatusLabel(filter)
                                )
                            }
                        )
                    }
                }
            }
            val err = error
            if (!err.isNullOrBlank()) item { InfoBanner(err, isError = true) }
            if (messages.isEmpty()) {
                item {
                    KitteeEmpty(
                        title = tr(R.string.admin_support_empty_title),
                        subtitle = tr(R.string.admin_support_empty_subtitle),
                        icon = Icons.Rounded.SupportAgent
                    )
                }
            } else {
                items(messages, key = { it.id }) { message ->
                    AdminSupportCard(
                        message = message,
                        onReply = { replyTo = message },
                        onResolve = { resolveTarget = message }
                    )
                }
                if (messages.size >= ADMIN_PAGE_SIZE) {
                    item {
                        OutlinedButton(
                            onClick = { scope.launch { load(false) } },
                            enabled = !loadingMore,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (loadingMore) {
                                LoadingIndicator(modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(8.dp))
                            }
                            Text(tr(R.string.admin_load_more))
                        }
                    }
                }
            }
        }
    }

    val replyMessage = replyTo
    if (replyMessage != null) {
        AdminSupportReplyDialog(
            message = replyMessage,
            api = api,
            onDismiss = { replyTo = null },
            onDone = {
                replyTo = null
                Toast.makeText(
                    context,
                    AppLocale.get(R.string.admin_support_reply_sent),
                    Toast.LENGTH_SHORT
                ).show()
                scope.launch { load(true) }
            }
        )
    }

    val resolveMessage = resolveTarget
    if (resolveMessage != null) {
        AdminSupportResolveDialog(
            message = resolveMessage,
            api = api,
            onDismiss = { resolveTarget = null },
            onDone = {
                resolveTarget = null
                Toast.makeText(
                    context,
                    AppLocale.get(R.string.admin_support_done),
                    Toast.LENGTH_SHORT
                ).show()
                scope.launch { load(true) }
            }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AdminSupportCard(
    message: SupportMessageDto,
    onReply: () -> Unit,
    onResolve: () -> Unit
) {
    val closed = message.status == "resolved" || message.status == "rejected"
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                InitialAvatar(
                    name = message.authorNameValue(),
                    avatarUrl = message.avatarUrl,
                    size = 40.dp
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        message.authorNameValue(),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val login = message.login
                    val meta = buildList {
                        if (!login.isNullOrBlank()) add("@$login")
                        formatUtc(message.createdAt).takeIf { it.isNotBlank() }?.let { add(it) }
                    }.joinToString(" · ")
                    if (meta.isNotBlank()) {
                        Text(
                            meta,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AdminTag(
                    text = supportKindLabel(message.kind),
                    container = MaterialTheme.colorScheme.secondaryContainer,
                    content = MaterialTheme.colorScheme.onSecondaryContainer
                )
                AdminTag(
                    text = supportStatusLabel(message.status),
                    container = MaterialTheme.colorScheme.tertiaryContainer,
                    content = MaterialTheme.colorScheme.onTertiaryContainer
                )
                if (message.isBanned) {
                    AdminTag(
                        text = tr(R.string.admin_support_user_banned),
                        container = MaterialTheme.colorScheme.errorContainer,
                        content = MaterialTheme.colorScheme.onErrorContainer
                    )
                }
                if (message.isMuted) {
                    AdminTag(
                        text = tr(R.string.admin_support_user_muted),
                        container = MaterialTheme.colorScheme.surfaceContainerHighest,
                        content = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                message.body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            val reply = message.adminReply?.takeIf { it.isNotBlank() }
            if (reply != null) {
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            tr(R.string.support_admin_reply),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(reply, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                TextButton(onClick = onReply, enabled = !closed) {
                    Text(tr(R.string.admin_support_reply_action))
                }
                TextButton(onClick = onResolve, enabled = !closed) {
                    Text(tr(R.string.admin_support_resolve_action))
                }
            }
        }
    }
}

@Composable
private fun AdminSupportReplyDialog(
    message: SupportMessageDto,
    api: KitteeApi,
    onDismiss: () -> Unit,
    onDone: () -> Unit
) {
    var draft by remember(message.id) { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    AlertDialog(
        onDismissRequest = { if (!sending) onDismiss() },
        title = { Text(tr(R.string.admin_support_reply_title, message.id)) },
        text = {
            Column {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { value ->
                        if (value.length <= 5000) draft = value
                        error = null
                    },
                    label = { Text(tr(R.string.admin_support_reply_label)) },
                    placeholder = { Text(tr(R.string.admin_support_reply_placeholder)) },
                    minLines = 3,
                    maxLines = 6,
                    enabled = !sending,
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
                    val body = draft.trim()
                    if (body.isEmpty()) {
                        error = AppLocale.get(R.string.admin_support_reply_required)
                        return@TextButton
                    }
                    scope.launch {
                        sending = true
                        error = null
                        try {
                            api.adminSupportReply(message.id, body)
                            onDone()
                        } catch (e: Exception) {
                            error = e.userMessage()
                        } finally {
                            sending = false
                        }
                    }
                },
                enabled = !sending && draft.isNotBlank()
            ) {
                if (sending) {
                    LoadingIndicator(modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                }
                Text(tr(R.string.admin_support_reply_send))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !sending) { Text(tr(R.string.common_cancel)) }
        }
    )
}

@Composable
private fun AdminSupportResolveDialog(
    message: SupportMessageDto,
    api: KitteeApi,
    onDismiss: () -> Unit,
    onDone: () -> Unit
) {
    var status by remember(message.id) { mutableStateOf("resolved") }
    var unban by remember(message.id) { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val canUnban = message.kind == "ban_appeal"

    AlertDialog(
        onDismissRequest = { if (!busy) onDismiss() },
        title = { Text(tr(R.string.admin_support_resolve_title, message.id)) },
        text = {
            Column {
                listOf("resolved", "rejected").forEach { option ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.medium)
                            .clickable(enabled = !busy) { status = option }
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = status == option,
                            onClick = { status = option },
                            enabled = !busy
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(supportStatusLabel(option), style = MaterialTheme.typography.bodyLarge)
                    }
                }
                if (canUnban) {
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                tr(R.string.admin_support_unban),
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                tr(R.string.admin_support_unban_desc),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = unban,
                            onCheckedChange = { unban = it },
                            enabled = !busy
                        )
                    }
                }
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
                    scope.launch {
                        busy = true
                        error = null
                        try {
                            api.adminSupportResolve(
                                id = message.id,
                                status = status,
                                unban = canUnban && unban
                            )
                            onDone()
                        } catch (e: Exception) {
                            error = e.userMessage()
                        } finally {
                            busy = false
                        }
                    }
                },
                enabled = !busy
            ) {
                if (busy) {
                    LoadingIndicator(modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                }
                Text(tr(R.string.common_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !busy) { Text(tr(R.string.common_cancel)) }
        }
    )
}

// ------------------------------- Рассылка Client/Update -------------------------------

@Composable
private fun AdminClientUpdateTab(api: KitteeApi) {
    var version by remember { mutableStateOf("") }
    var url by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var text by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = MaterialTheme.colorScheme.primaryContainer,
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.Notifications, contentDescription = null, modifier = Modifier.size(22.dp))
                    Text(
                        tr(R.string.admin_client_update_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    tr(R.string.admin_client_update_subtitle),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
        OutlinedTextField(
            value = version,
            onValueChange = { value -> if (value.length <= 64) version = value; error = null },
            label = { Text(tr(R.string.admin_client_update_version)) },
            placeholder = { Text(tr(R.string.admin_client_update_version_hint)) },
            singleLine = true,
            enabled = !sending,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = url,
            onValueChange = { value -> if (value.length <= 1000) url = value; error = null },
            label = { Text(tr(R.string.admin_client_update_url)) },
            placeholder = { Text(tr(R.string.admin_client_update_url_hint)) },
            singleLine = true,
            enabled = !sending,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = title,
            onValueChange = { value -> if (value.length <= 200) title = value; error = null },
            label = { Text(tr(R.string.admin_client_update_notification_title)) },
            placeholder = { Text(tr(R.string.admin_client_update_notification_title_hint)) },
            singleLine = true,
            enabled = !sending,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = text,
            onValueChange = { value -> if (value.length <= 5000) text = value; error = null },
            label = { Text(tr(R.string.admin_client_update_text)) },
            placeholder = { Text(tr(R.string.admin_client_update_text_hint)) },
            minLines = 4,
            maxLines = 9,
            enabled = !sending,
            modifier = Modifier.fillMaxWidth()
        )
        val err = error
        if (!err.isNullOrBlank()) {
            InfoBanner(err, isError = true)
        }
        Button(
            onClick = {
                val link = url.trim()
                if (link.isNotEmpty() && !link.startsWith("http://", true) && !link.startsWith("https://", true)) {
                    error = AppLocale.get(R.string.admin_client_update_invalid_url)
                    return@Button
                }
                scope.launch {
                    sending = true
                    error = null
                    try {
                        val response = api.adminClientCommand(
                            version = version.trim(),
                            url = link,
                            title = title.trim(),
                            text = text.trim()
                        )
                        Toast.makeText(
                            context,
                            AppLocale.get(R.string.admin_client_update_sent, response.notified),
                            Toast.LENGTH_SHORT
                        ).show()
                        url = ""
                        title = ""
                        text = ""
                    } catch (e: Exception) {
                        error = e.userMessage()
                    } finally {
                        sending = false
                    }
                }
            },
            enabled = !sending && (version.isNotBlank() || url.isNotBlank() || title.isNotBlank() || text.isNotBlank()),
            modifier = Modifier.fillMaxWidth().height(52.dp)
        ) {
            if (sending) {
                LoadingIndicator(modifier = Modifier.size(18.dp), color = MaterialTheme.colorScheme.onPrimary)
                Spacer(Modifier.width(8.dp))
            }
            Text(tr(R.string.admin_client_update_send))
        }
    }
}
