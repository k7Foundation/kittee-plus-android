/*
 * Kittee Plus Android client
 * Copyright (C) 2026 Kittee Foundation
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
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
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import ru.kittee.plus.BuildConfig
import ru.kittee.plus.R
import ru.kittee.plus.data.AppRelease
import ru.kittee.plus.data.KitteeApi
import ru.kittee.plus.data.formatUtc
import ru.kittee.plus.data.userMessage
import ru.kittee.plus.ui.AppUiState
import ru.kittee.plus.ui.AppViewModel
import ru.kittee.plus.ui.components.InfoBanner
import ru.kittee.plus.ui.components.KitteeBadges
import ru.kittee.plus.ui.components.ProfileHeader
import ru.kittee.plus.ui.i18n.AppLocale
import ru.kittee.plus.ui.i18n.tr

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileScreen(
    api: KitteeApi,
    app: AppViewModel,
    state: AppUiState,
    onOpenPrivacy: () -> Unit,
    onOpenMcp: () -> Unit,
    onOpenBots: () -> Unit,
    onOpenInstances: () -> Unit,
    onOpenLegal: () -> Unit,
    onOpenLab: () -> Unit,
    onOpenAdmin: () -> Unit,
    onLoggedOut: () -> Unit
) {
    val me = state.me
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showEditName by remember { mutableStateOf(false) }
    var showEditEmail by remember { mutableStateOf(false) }
    var showChangePassword by remember { mutableStateOf(false) }
    var avatarBusy by remember { mutableStateOf(false) }
    var bannerBusy by remember { mutableStateOf(false) }
    var updateChecking by remember { mutableStateOf(false) }
    var updateRelease by remember { mutableStateOf<AppRelease?>(null) }
    var updateError by remember { mutableStateOf<String?>(null) }
    var showUpdateDialog by remember { mutableStateOf(false) }
    var profileRefreshing by remember { mutableStateOf(false) }
    // Секретный жест: 10 быстрых нажатий на шапку профиля открывают Kittee Lab.
    var labTaps by remember { mutableIntStateOf(0) }
    var lastLabTapAt by remember { mutableLongStateOf(0L) }

    LaunchedEffect(Unit) { app.refreshMe() }

    val avatarPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                avatarBusy = true
                try {
                    api.uploadAvatar(uri)
                    app.refreshMe()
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
                    app.refreshMe()
                    Toast.makeText(context, AppLocale.get(R.string.profile_banner_updated), Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    Toast.makeText(context, e.userMessage(), Toast.LENGTH_LONG).show()
                } finally {
                    bannerBusy = false
                }
            }
        }
    }

    if (me == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    val name = me.displayName?.ifBlank { null } ?: me.login ?: "?"
    val badgeUrls = me.badgeUrls()
    val scrollState = rememberScrollState()
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(tr(R.string.profile_title))
                        Text(
                            "@${me.login ?: "unknown"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { app.refreshMe() }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = tr(R.string.common_refresh_profile))
                    }
                }
            )
        }
    ) { innerPadding ->
    PullToRefreshBox(
        isRefreshing = profileRefreshing,
        onRefresh = {
            profileRefreshing = true
            app.refreshMe { profileRefreshing = false }
        },
        modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)
    ) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(bottom = 32.dp)
    ) {
        Card(
            shape = MaterialTheme.shapes.extraLarge,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null
                    ) {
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
            ) {
                ProfileHeader(
                    name = name,
                    avatarUrl = me.avatarUrl,
                    bannerUrl = me.bannerImageUrl(),
                    onEditAvatar = {
                        avatarPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onEditBanner = {
                        bannerPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    avatarBusy = avatarBusy,
                    bannerBusy = bannerBusy
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .padding(bottom = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            name,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center
                        )
                        if (badgeUrls.isNotEmpty()) {
                            Spacer(Modifier.width(8.dp))
                            KitteeBadges(badgeUrls = badgeUrls, size = 24.dp)
                        }
                    }
                    Text(
                        "@${me.login ?: "unknown"}" + (me.id?.let { " · ID $it" }.orEmpty()),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val registeredAt = formatUtc(me.createdAt)
                    if (registeredAt.isNotBlank()) {
                        Text(
                            tr(R.string.profile_on_kittee_since, registeredAt),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    // KV — статус аккаунта, а не бейдж: только текстовая пометка на профиле.
                    if (me.kv || me.originalKvUser || me.accountMigrated) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            tr(R.string.profile_migrated),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                    if (!me.email.isNullOrBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            me.email,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (!me.emailVerified) {
                            Spacer(Modifier.height(4.dp))
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer
                            ) {
                                Text(
                                    tr(R.string.profile_email_not_verified),
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }

                    val chips = buildList {
                        if (me.isAdmin && badgeUrls.isEmpty()) add(tr(R.string.profile_role_admin))
                        if (me.isBot) add(tr(R.string.profile_role_bot) + (me.botKind?.let { " · $it" } ?: ""))
                    }
                    if (chips.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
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
                }
            }
        }

        Spacer(Modifier.height(12.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
        ) {
            FilledTonalButton(
                onClick = { showEditName = true },
                shape = CircleShape,
                modifier = Modifier.weight(1f)
            ) { Text(tr(R.string.profile_action_name)) }
            OutlinedButton(
                onClick = { showEditEmail = true },
                shape = CircleShape,
                modifier = Modifier.weight(1f)
            ) { Text(tr(R.string.profile_action_email)) }
            OutlinedButton(
                onClick = { showChangePassword = true },
                shape = CircleShape,
                modifier = Modifier.weight(1f)
            ) { Text(tr(R.string.profile_action_password)) }
        }

        Spacer(Modifier.height(16.dp))
        Card(
            shape = MaterialTheme.shapes.extraLarge,
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp)
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                if (me.isAdmin) {
                    ProfileMenuItem(
                        icon = Icons.Rounded.AdminPanelSettings,
                        title = tr(R.string.profile_menu_admin_title),
                        subtitle = tr(R.string.profile_menu_admin_subtitle),
                        onClick = onOpenAdmin
                    )
                    ProfileMenuDivider()
                }
                ProfileMenuItem(
                    icon = Icons.Rounded.Lock,
                    title = tr(R.string.profile_menu_privacy_title),
                    subtitle = tr(R.string.profile_menu_privacy_subtitle),
                    onClick = onOpenPrivacy
                )
                ProfileMenuDivider()
                ProfileMenuItem(
                    icon = Icons.Rounded.Key,
                    title = tr(R.string.profile_menu_mcp_title),
                    subtitle = tr(R.string.profile_menu_mcp_subtitle),
                    onClick = onOpenMcp
                )
                ProfileMenuDivider()
                ProfileMenuItem(
                    icon = Icons.Rounded.SmartToy,
                    title = tr(R.string.profile_menu_bots_title),
                    subtitle = tr(R.string.profile_menu_bots_subtitle),
                    onClick = onOpenBots
                )
                ProfileMenuDivider()
                ProfileMenuItem(
                    icon = Icons.Rounded.Public,
                    title = tr(R.string.profile_menu_instances_title),
                    subtitle = tr(R.string.profile_menu_instances_subtitle),
                    onClick = onOpenInstances
                )
                ProfileMenuDivider()
                ProfileMenuItem(
                    icon = Icons.Rounded.Description,
                    title = tr(R.string.profile_menu_legal_title),
                    subtitle = tr(R.string.profile_menu_legal_subtitle),
                    onClick = onOpenLegal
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
                        app.logout()
                        onLoggedOut()
                    }
                )
            }
        }

        Spacer(Modifier.height(12.dp))
    }
    }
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
                val email = value.trim()
                if (!email.contains("@") || !email.contains(".")) {
                    done(Result.failure(IllegalArgumentException(AppLocale.get(R.string.profile_email_invalid))))
                } else {
                    app.changeEmail(email) { result ->
                        result.onSuccess {
                            Toast.makeText(context, AppLocale.get(R.string.profile_email_sent), Toast.LENGTH_LONG).show()
                            showEditEmail = false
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
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = next,
                        onValueChange = { next = it; error = null },
                        label = { Text(tr(R.string.profile_new_password)) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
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
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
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
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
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
                shape = RoundedCornerShape(12.dp),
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
