/*
 * Kittee Plus Android client
 * Copyright (C) 2026 Kittee Foundation
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */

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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.Alignment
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
import coil3.compose.AsyncImage
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import ru.kittee.plus.data.AdminOverview
import ru.kittee.plus.data.AdminOverviewStats
import ru.kittee.plus.data.AdminPost
import ru.kittee.plus.data.AdminReport
import ru.kittee.plus.data.AdminUser
import ru.kittee.plus.data.KitteeApi
import ru.kittee.plus.data.adminReportStatusLabel
import ru.kittee.plus.data.adminTargetTypeLabel
import ru.kittee.plus.data.formatUtc
import ru.kittee.plus.data.userMessage
import ru.kittee.plus.ui.components.InitialAvatar
import ru.kittee.plus.ui.components.InfoBanner
import ru.kittee.plus.ui.components.KitteeEmpty
import ru.kittee.plus.ui.components.KitteeError
import ru.kittee.plus.ui.components.KitteeLoading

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
    val tabs = listOf("Обзор", "Пользователи", "Посты", "Жалобы")

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            Column {
                TopAppBar(
                    title = { Text("Админ-панель") },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Назад")
                        }
                    },
                    actions = {
                        IconButton(onClick = { reloadKey++ }) {
                            Icon(Icons.Rounded.Refresh, contentDescription = "Обновить")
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
                    text = { Text("Новый пост") }
                )
            }
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when (tab) {
                0 -> AdminOverviewTab(api, reloadKey)
                1 -> AdminUsersTab(api, reloadKey, currentUserId)
                2 -> AdminPostsTab(api, reloadKey)
                else -> AdminReportsTab(api, reloadKey)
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
        loading && overview == null -> KitteeLoading("Загружаем обзор…")
        error != null && overview == null -> KitteeError(
            message = error ?: "Ошибка",
            onRetry = { scope.launch { load() } }
        )
        else -> {
            val stats = overview?.stats ?: AdminOverviewStats()
            val cells = listOf(
                AdminStatCell("Пользователи", stats.users, Icons.Rounded.People),
                AdminStatCell("Активные", stats.activeUsers, Icons.Rounded.Person),
                AdminStatCell("Боты", stats.bots, Icons.Rounded.Memory),
                AdminStatCell("Администраторы", stats.admins, Icons.Rounded.Security),
                AdminStatCell("Заблокированы", stats.bannedUsers, Icons.Rounded.Block),
                AdminStatCell("Публикации", stats.posts, Icons.Rounded.Comment),
                AdminStatCell("Комментарии", stats.comments, Icons.Rounded.ChatBubbleOutline),
                AdminStatCell("Открытые жалобы", stats.openReports, Icons.Rounded.Flag),
                AdminStatCell("Всего жалоб", stats.reports, Icons.Rounded.Flag),
                AdminStatCell("Активные MCP-токены", stats.activeTokens, Icons.Rounded.TaskAlt)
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
                                "Сводка по инстансу",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Данные административной панели сервера в реальном времени",
                                style = MaterialTheme.typography.bodySmall
                            )
                            val updated = formatUtc(overview?.updated)
                            if (updated.isNotBlank()) {
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    "Обновлено: $updated",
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
        "all" to "Все",
        "admins" to "Админы",
        "moderators" to "Модераторы",
        "banned" to "Заблокированные",
        "bots" to "Боты"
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
            placeholder = { Text("Поиск: логин, имя или email") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Очистить")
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
            loading && users.isEmpty() -> KitteeLoading("Загружаем пользователей…")
            error != null && users.isEmpty() -> KitteeError(
                message = error ?: "Ошибка",
                onRetry = { scope.launch { load(reset = true) } }
            )
            users.isEmpty() -> KitteeEmpty(
                title = "Пользователи не найдены",
                subtitle = "Попробуйте изменить запрос или фильтр",
                icon = Icons.Rounded.People
            )
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 2.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    Text(
                        "Найдено: $total",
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
                                CircularProgressIndicator(modifier = Modifier.size(26.dp), strokeWidth = 2.dp)
                            } else {
                                OutlinedButton(
                                    onClick = { scope.launch { load(reset = false) } },
                                    shape = CircleShape
                                ) { Text("Загрузить ещё") }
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
                        AdminTag("Админ", MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                    if (user.isModer) {
                        AdminTag("Модер", MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
                    }
                    if (user.verifica) {
                        AdminTag("Верифицирован", MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.onTertiaryContainer)
                    }
                    if (user.maxVerified) {
                        AdminTag("Max", MaterialTheme.colorScheme.tertiaryContainer, MaterialTheme.colorScheme.onTertiaryContainer)
                    }
                    if (user.kitteeAccount) {
                        AdminTag("Kittee", MaterialTheme.colorScheme.surfaceContainerHighest, MaterialTheme.colorScheme.onSurface)
                    }
                    if (user.isBot) {
                        AdminTag("Бот", MaterialTheme.colorScheme.surfaceContainerHighest, MaterialTheme.colorScheme.onSurface)
                    }
                    if (user.isBanned) {
                        AdminTag("Заблокирован", MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.onErrorContainer)
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    "Постов: ${user.posts} · Подписчиков: ${user.followers} · Подписок: ${user.following}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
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
                "Роли и права",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary
            )
            AdminToggleRow(
                title = "Администратор",
                subtitle = "Доступ к этой панели и управлению пользователями",
                checked = isAdmin,
                enabled = !isSelf
            ) { isAdmin = it }
            AdminToggleRow(
                title = "Модератор",
                subtitle = "Роль модератора",
                checked = isModer
            ) { isModer = it }
            AdminToggleRow(
                title = "Верифицирован",
                subtitle = "Галочка Verified",
                checked = verifica
            ) { verifica = it }
            AdminToggleRow(
                title = "Max Verified",
                subtitle = "Галочка MaxVerified",
                checked = maxVerified
            ) { maxVerified = it }
            AdminToggleRow(
                title = "Kittee Account",
                subtitle = "Галочка KitteeAccount",
                checked = kitteeAccount
            ) { kitteeAccount = it }

            HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))
            Text(
                "Блокировка",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.error
            )
            AdminToggleRow(
                title = "Заблокирован",
                subtitle = "Все сессии пользователя будут завершены",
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
                    label = { Text("Причина блокировки") },
                    supportingText = { Text("${bannedReason.length}/500") },
                    minLines = 2,
                    maxLines = 4,
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (isSelf) {
                Spacer(Modifier.height(8.dp))
                InfoBanner("Нельзя снять права администратора или заблокировать самого себя.")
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
                            api.adminUpdateUser(
                                id = user.id,
                                isAdmin = isAdmin,
                                isModer = isModer,
                                isBanned = isBanned,
                                bannedReason = bannedReason.trim(),
                                verifica = verifica,
                                maxVerified = maxVerified,
                                kitteeAccount = kitteeAccount
                            )
                            Toast.makeText(context, "Пользователь обновлён", Toast.LENGTH_SHORT).show()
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
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text("Сохранить")
            }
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
            placeholder = { Text("Поиск по тексту или автору") },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Очистить")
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
            loading && posts.isEmpty() -> KitteeLoading("Загружаем публикации…")
            error != null && posts.isEmpty() -> KitteeError(
                message = error ?: "Ошибка",
                onRetry = { scope.launch { load(reset = true) } }
            )
            posts.isEmpty() -> KitteeEmpty(
                title = "Публикации не найдены",
                subtitle = "Попробуйте изменить поисковый запрос",
                icon = Icons.Rounded.Comment
            )
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 2.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    Text(
                        "Найдено: $total",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                }
                items(posts, key = { it.id }) { post ->
                    AdminPostCard(post = post, onDelete = { deleting = post })
                }
                if (posts.size < total) {
                    item {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (loadingMore) {
                                CircularProgressIndicator(modifier = Modifier.size(26.dp), strokeWidth = 2.dp)
                            } else {
                                OutlinedButton(
                                    onClick = { scope.launch { load(reset = false) } },
                                    shape = CircleShape
                                ) { Text("Загрузить ещё") }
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
            title = { Text("Удалить публикацию?") },
            text = {
                Text(
                    "Публикация #${post.id} от ${post.authorHandle()} будет удалена безвозвратно. " +
                        "Связанные жалобы получат статус «Обработана»."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        scope.launch {
                            deleteBusy = true
                            try {
                                api.adminDeletePost(post.id)
                                posts = posts.filterNot { it.id == post.id }
                                total = (total - 1).coerceAtLeast(0)
                                deleting = null
                                Toast.makeText(context, "Публикация удалена", Toast.LENGTH_SHORT).show()
                            } catch (e: Exception) {
                                Toast.makeText(context, e.userMessage(), Toast.LENGTH_LONG).show()
                            } finally {
                                deleteBusy = false
                            }
                        }
                    },
                    enabled = !deleteBusy
                ) { Text("Удалить") }
            },
            dismissButton = {
                TextButton(onClick = { deleting = null }, enabled = !deleteBusy) { Text("Отмена") }
            }
        )
    }
}

@Composable
private fun AdminPostCard(post: AdminPost, onDelete: () -> Unit) {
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
                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Rounded.Delete,
                        contentDescription = "Удалить публикацию",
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
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(maxItems = 4)
    ) { picked ->
        uris = (uris + picked).distinct().take(4)
    }

    ModalBottomSheet(onDismissRequest = { if (!posting) onDismiss() }) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(
                "Новый пост от администратора",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "Публикуется через админский эндпоинт от вашего имени. До 4 изображений.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(12.dp))
            OutlinedTextField(
                value = body,
                onValueChange = { body = it; error = null },
                placeholder = { Text("Текст публикации…") },
                minLines = 4,
                maxLines = 8,
                shape = MaterialTheme.shapes.large,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
            if (uris.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(uris.size) { index ->
                        val uri = uris[index]
                        Box(modifier = Modifier.size(96.dp)) {
                            AsyncImage(
                                model = uri,
                                contentDescription = "Выбранное изображение",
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
                                        contentDescription = "Убрать изображение",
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
                        error = "Можно прикрепить не более 4 изображений"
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
                Text("Прикрепить изображения (${uris.size}/4)")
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
                            api.adminCreatePost(body.trim(), imageIds)
                            Toast.makeText(context, "Пост опубликован", Toast.LENGTH_SHORT).show()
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
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(if (uris.isNotEmpty()) "Загружаем и публикуем…" else "Публикуем…")
                } else {
                    Text("Опубликовать")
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
        "all" to "Все",
        "open" to "Открытые",
        "reviewed" to "Просмотренные",
        "dismissed" to "Отклонённые",
        "actioned" to "Обработанные"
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
            loading && reports.isEmpty() -> KitteeLoading("Загружаем жалобы…")
            error != null && reports.isEmpty() -> KitteeError(
                message = error ?: "Ошибка",
                onRetry = { scope.launch { load(reset = true) } }
            )
            reports.isEmpty() -> KitteeEmpty(
                title = "Жалоб нет",
                subtitle = "В этой категории пока нет обращений",
                icon = Icons.Rounded.Flag
            )
            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 2.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    Text(
                        "Найдено: $total",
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
                                CircularProgressIndicator(modifier = Modifier.size(26.dp), strokeWidth = 2.dp)
                            } else {
                                OutlinedButton(
                                    onClick = { scope.launch { load(reset = false) } },
                                    shape = CircleShape
                                ) { Text("Загрузить ещё") }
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
                        Toast.makeText(context, "Статус обновлён", Toast.LENGTH_SHORT).show()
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
            title = { Text(if (isPost) "Удалить публикацию?" else "Удалить комментарий?") },
            text = {
                Text(
                    "Цель жалобы #${report.id} (${adminTargetTypeLabel(report.targetType)} #${report.targetId}) " +
                        "будет удалена безвозвратно, а жалоба получит статус «Обработана»."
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
                                Toast.makeText(context, "Удалено, жалоба обработана", Toast.LENGTH_SHORT).show()
                            } catch (e: Exception) {
                                Toast.makeText(context, e.userMessage(), Toast.LENGTH_LONG).show()
                            } finally {
                                actionBusy = false
                            }
                        }
                    },
                    enabled = !actionBusy
                ) { Text("Удалить") }
            },
            dismissButton = {
                TextButton(onClick = { deleteDialog = null }, enabled = !actionBusy) { Text("Отмена") }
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
                "От " + if (report.reporterLogin.isBlank()) "пользователя #${report.reporterId}" else "@${report.reporterLogin}",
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
                "Причина: ${report.reason}",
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
                    append("Создана: $created")
                    if (reviewed.isNotBlank()) {
                        append(" · Проверена: $reviewed")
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
                TextButton(onClick = onChangeStatus) { Text("Изменить статус") }
                if (report.targetType == "post" || report.targetType == "comment") {
                    TextButton(onClick = onDeleteTarget) {
                        Text(
                            if (report.targetType == "post") "Удалить пост" else "Удалить комментарий",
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
        title = { Text("Статус жалобы #${report.id}") },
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
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(6.dp))
                }
                Text("Сохранить")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, enabled = !busy) { Text("Отмена") }
        }
    )
}
