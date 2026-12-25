/*
 * Kittee Plus Android client
 * Copyright (C) 2026 Kittee Foundation
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */

@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package ru.kittee.plus.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import ru.kittee.plus.R
import ru.kittee.plus.data.BotCreateResponse
import ru.kittee.plus.data.BotDto
import ru.kittee.plus.data.KitteeApi
import ru.kittee.plus.data.LegalDocument
import ru.kittee.plus.data.LegalMeta
import ru.kittee.plus.data.McpTokenDto
import ru.kittee.plus.data.PrivacySettings
import ru.kittee.plus.data.formatUtc
import ru.kittee.plus.data.userMessage
import ru.kittee.plus.ui.components.InfoBanner
import ru.kittee.plus.ui.components.KitteeEmpty
import ru.kittee.plus.ui.components.KitteeError
import ru.kittee.plus.ui.components.KitteeLoading
import ru.kittee.plus.ui.components.MarkdownText
import ru.kittee.plus.ui.i18n.AppLocale
import ru.kittee.plus.ui.i18n.tr

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsTopBar(title: String, onBack: () -> Unit) {
    TopAppBar(
        title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = tr(R.string.common_back))
            }
        }
    )
}

private data class PrivacyField(
    val key: String,
    val title: String,
    val description: String,
    val options: List<String>,
    val getter: (PrivacySettings) -> String,
    val setter: (PrivacySettings, String) -> PrivacySettings
)

@Composable
private fun privacyValueLabel(value: String): String = when (value) {
    "all" -> tr(R.string.privacy_val_all)
    "request" -> tr(R.string.privacy_val_request)
    "nobody" -> tr(R.string.privacy_val_nobody)
    "friends" -> tr(R.string.privacy_val_friends)
    "friends_of_friends" -> tr(R.string.privacy_val_friends_of_friends)
    "public" -> tr(R.string.privacy_val_public)
    "private" -> tr(R.string.privacy_val_private)
    else -> value
}

@Composable
private fun privacyFields(settings: PrivacySettings): List<PrivacyField> {
    val defaults = mapOf(
        "who_can_message_first" to listOf("all", "request", "nobody"),
        "who_can_friend_request" to listOf("all", "friends_of_friends", "nobody"),
        "who_can_comment" to listOf("all", "friends", "nobody"),
        "who_can_view_posts" to listOf("all", "friends", "friends_of_friends"),
        "who_can_see_subscriptions" to listOf("all", "friends", "friends_of_friends", "nobody"),
        "who_can_see_subscribers" to listOf("all", "friends", "friends_of_friends", "nobody"),
        "profile_type" to listOf("public", "private")
    )
    fun opts(key: String): List<String> = settings.options[key]?.takeIf { it.isNotEmpty() } ?: defaults[key].orEmpty()
    return listOf(
        PrivacyField(
            "who_can_message_first", tr(R.string.privacy_field_message_title),
            tr(R.string.privacy_field_message_desc), opts("who_can_message_first"),
            { it.whoCanMessageFirst }, { s, v -> s.copy(whoCanMessageFirst = v) }
        ),
        PrivacyField(
            "who_can_friend_request", tr(R.string.privacy_field_friend_title),
            tr(R.string.privacy_field_friend_desc), opts("who_can_friend_request"),
            { it.whoCanFriendRequest }, { s, v -> s.copy(whoCanFriendRequest = v) }
        ),
        PrivacyField(
            "who_can_comment", tr(R.string.privacy_field_comment_title),
            tr(R.string.privacy_field_comment_desc), opts("who_can_comment"),
            { it.whoCanComment }, { s, v -> s.copy(whoCanComment = v) }
        ),
        PrivacyField(
            "who_can_view_posts", tr(R.string.privacy_field_view_title),
            tr(R.string.privacy_field_view_desc), opts("who_can_view_posts"),
            { it.whoCanViewPosts }, { s, v -> s.copy(whoCanViewPosts = v) }
        ),
        PrivacyField(
            "who_can_see_subscriptions", tr(R.string.privacy_field_subscriptions_title),
            tr(R.string.privacy_field_subscriptions_desc), opts("who_can_see_subscriptions"),
            { it.whoCanSeeSubscriptions }, { s, v -> s.copy(whoCanSeeSubscriptions = v) }
        ),
        PrivacyField(
            "who_can_see_subscribers", tr(R.string.privacy_field_subscribers_title),
            tr(R.string.privacy_field_subscribers_desc), opts("who_can_see_subscribers"),
            { it.whoCanSeeSubscribers }, { s, v -> s.copy(whoCanSeeSubscribers = v) }
        ),
        PrivacyField(
            "profile_type", tr(R.string.privacy_field_profile_title),
            tr(R.string.privacy_field_profile_desc), opts("profile_type"),
            { it.profileType }, { s, v -> s.copy(profileType = v) }
        )
    )
}

@Composable
fun PrivacyScreen(api: KitteeApi, onBack: () -> Unit) {
    var settings by remember { mutableStateOf<PrivacySettings?>(null) }
    var draft by remember { mutableStateOf<PrivacySettings?>(null) }
    var loading by remember { mutableStateOf(true) }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var info by remember { mutableStateOf<String?>(null) }
    var pickerField by remember { mutableStateOf<PrivacyField?>(null) }
    val scope = rememberCoroutineScope()

    suspend fun load() {
        loading = true
        error = null
        try {
            val loaded = api.privacy()
            settings = loaded
            draft = loaded
        } catch (e: Exception) {
            error = e.userMessage()
        } finally {
            loading = false
        }
    }

    LaunchedEffect(Unit) { load() }

    Scaffold(topBar = { SettingsTopBar(tr(R.string.privacy_title), onBack) }) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when {
                loading && draft == null -> KitteeLoading(tr(R.string.privacy_loading))
                error != null && draft == null -> KitteeError(error ?: tr(R.string.common_error), onRetry = { scope.launch { load() } })
                draft != null -> {
                    val d = draft!!
                    val fields = privacyFields(d)
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp)
                            .padding(bottom = 28.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            tr(R.string.privacy_intro),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        val infoText = info
                        if (!infoText.isNullOrBlank()) InfoBanner(infoText)
                        val errText = error
                        if (!errText.isNullOrBlank()) InfoBanner(errText, isError = true)

                        fields.forEach { field ->
                            val current = field.getter(d)
                            Card(
                                shape = MaterialTheme.shapes.large,
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                                modifier = Modifier.fillMaxWidth().clickable { pickerField = field }
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text(field.title, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        field.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                    ) {
                                        Text(
                                            privacyValueLabel(current),
                                            style = MaterialTheme.typography.labelLarge,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(4.dp))
                        Button(
                            onClick = {
                                scope.launch {
                                    saving = true
                                    error = null
                                    info = null
                                    try {
                                        val patch = buildJsonObject {
                                            fields.forEach { field ->
                                                put(field.key, field.getter(d))
                                            }
                                        }
                                        api.updatePrivacy(patch)
                                        settings = d
                                        info = AppLocale.get(R.string.privacy_saved)
                                    } catch (e: Exception) {
                                        error = e.userMessage()
                                    } finally {
                                        saving = false
                                    }
                                }
                            },
                            enabled = !saving,
                            shape = MaterialTheme.shapes.large,
                            modifier = Modifier.fillMaxWidth().height(52.dp)
                        ) {
                            if (saving) {
                                LoadingIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(Modifier.width(8.dp))
                            }
                            Text(tr(R.string.privacy_save))
                        }
                    }
                }
            }
        }
    }

    val picker = pickerField
    val d = draft
    if (picker != null && d != null) {
        var selected by remember(picker.key) { mutableStateOf(picker.getter(d)) }
        AlertDialog(
            onDismissRequest = { pickerField = null },
            title = { Text(picker.title) },
            text = {
                Column {
                    picker.options.forEach { option ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .selectable(selected = selected == option, onClick = { selected = option })
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = selected == option, onClick = { selected = option })
                            Spacer(Modifier.width(8.dp))
                            Text(
                                privacyValueLabel(option),
                                style = MaterialTheme.typography.bodyLarge
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    draft = picker.setter(d, selected)
                    info = null
                    pickerField = null
                }) { Text(tr(R.string.privacy_choose)) }
            },
            dismissButton = {
                TextButton(onClick = { pickerField = null }) { Text(tr(R.string.common_cancel)) }
            }
        )
    }
}

@Composable
private fun CopyableTokenDialog(
    title: String,
    token: String,
    note: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                Text(note, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(12.dp))
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    SelectionContainer {
                        Text(
                            token,
                            fontFamily = FontFamily.Monospace,
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                clipboard.setPrimaryClip(ClipData.newPlainText("Kittee Plus token", token))
                Toast.makeText(context, AppLocale.get(R.string.token_copied), Toast.LENGTH_SHORT).show()
            }) {
                Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(tr(R.string.token_copy))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(tr(R.string.token_close)) }
        }
    )
}

@Composable
fun McpTokensScreen(api: KitteeApi, onBack: () -> Unit) {
    var tokens by remember { mutableStateOf<List<McpTokenDto>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var showCreate by remember { mutableStateOf(false) }
    var createdToken by remember { mutableStateOf<McpTokenDto?>(null) }
    var revokeTarget by remember { mutableStateOf<McpTokenDto?>(null) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    suspend fun reload() {
        error = null
        try {
            tokens = api.mcpTokens()
        } catch (e: Exception) {
            error = e.userMessage()
        } finally {
            loading = false
        }
    }

    LaunchedEffect(Unit) { reload() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(tr(R.string.mcp_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = tr(R.string.common_back))
                    }
                },
                actions = {
                    IconButton(onClick = { scope.launch { reload() } }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = tr(R.string.settings_refresh_list))
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Text(
                    tr(R.string.mcp_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = { showCreate = true },
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(tr(R.string.mcp_create))
                }
                val err = error
                if (!err.isNullOrBlank()) {
                    Spacer(Modifier.height(10.dp))
                    InfoBanner(err, isError = true)
                }
                Spacer(Modifier.height(8.dp))
            }
            when {
                loading && tokens.isEmpty() -> KitteeLoading(tr(R.string.mcp_loading))
                tokens.isEmpty() -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    KitteeEmpty(
                        title = tr(R.string.mcp_empty_title),
                        subtitle = tr(R.string.mcp_empty_subtitle),
                        icon = Icons.Rounded.Key
                    )
                }
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(tokens, key = { it.id }) { token ->
                        val revoked = token.revoked || !token.revokedAt.isNullOrBlank()
                        Card(
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            token.name?.ifBlank { null } ?: tr(R.string.mcp_unnamed),
                                            style = MaterialTheme.typography.titleMedium
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        if (revoked) {
                                            Surface(
                                                shape = CircleShape,
                                                color = MaterialTheme.colorScheme.errorContainer,
                                                contentColor = MaterialTheme.colorScheme.onErrorContainer
                                            ) {
                                                Text(
                                                    tr(R.string.mcp_revoked),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(
                                        tr(R.string.mcp_id_created, token.id, formatUtc(token.createdAt)),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (!token.lastUsedAt.isNullOrBlank()) {
                                        Text(
                                            tr(R.string.mcp_used, formatUtc(token.lastUsedAt)),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                if (!revoked) {
                                    IconButton(onClick = { revokeTarget = token }) {
                                        Icon(
                                            Icons.Rounded.Delete,
                                            contentDescription = tr(R.string.mcp_revoke_token),
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        var name by remember { mutableStateOf("") }
        var busy by remember { mutableStateOf(false) }
        var dialogError by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { if (!busy) showCreate = false },
            title = { Text(tr(R.string.mcp_new_title)) },
            text = {
                Column {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it; dialogError = null },
                        label = { Text(tr(R.string.mcp_name_label)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    val err = dialogError
                    if (!err.isNullOrBlank()) {
                        Spacer(Modifier.height(8.dp))
                        InfoBanner(err, isError = true)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (name.trim().isEmpty()) {
                            dialogError = AppLocale.get(R.string.mcp_name_required)
                        } else {
                            busy = true
                            scope.launch {
                                try {
                                    val created = api.createMcpToken(name.trim())
                                    busy = false
                                    showCreate = false
                                    createdToken = created
                                    reload()
                                } catch (e: Exception) {
                                    busy = false
                                    dialogError = e.userMessage()
                                }
                            }
                        }
                    },
                    enabled = !busy
                ) {
                    if (busy) {
                        LoadingIndicator(modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(tr(R.string.common_create))
                }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }, enabled = !busy) { Text(tr(R.string.common_cancel)) } }
        )
    }

    createdToken?.let { created ->
        val tokenValue = created.token
        if (!tokenValue.isNullOrBlank()) {
            CopyableTokenDialog(
                title = tr(R.string.mcp_created_title),
                token = tokenValue,
                note = tr(R.string.mcp_created_note),
                onDismiss = { createdToken = null }
            )
        } else {
            createdToken = null
        }
    }

    revokeTarget?.let { token ->
        AlertDialog(
            onDismissRequest = { revokeTarget = null },
            title = { Text(tr(R.string.mcp_revoke_title)) },
            text = { Text(tr(R.string.mcp_revoke_body)) },
            confirmButton = {
                TextButton(onClick = {
                    revokeTarget = null
                    scope.launch {
                        try {
                            api.revokeMcpToken(token.id)
                            Toast.makeText(context, AppLocale.get(R.string.mcp_revoked_toast), Toast.LENGTH_SHORT).show()
                            reload()
                        } catch (e: Exception) {
                            error = e.userMessage()
                        }
                    }
                }) { Text(tr(R.string.common_revoke), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { revokeTarget = null }) { Text(tr(R.string.common_cancel)) } }
        )
    }
}

@Composable
fun BotsScreen(api: KitteeApi, onBack: () -> Unit) {
    var bots by remember { mutableStateOf<List<BotDto>>(emptyList()) }
    var tokenIds by remember { mutableStateOf<Map<Long, Long>>(emptyMap()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var showCreate by remember { mutableStateOf(false) }
    var created by remember { mutableStateOf<BotCreateResponse?>(null) }
    var revokeTarget by remember { mutableStateOf<Pair<BotDto, Long>?>(null) }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current

    suspend fun reload() {
        error = null
        try {
            bots = api.bots()
        } catch (e: Exception) {
            error = e.userMessage()
        } finally {
            loading = false
        }
    }

    LaunchedEffect(Unit) { reload() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(tr(R.string.bots_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = tr(R.string.common_back))
                    }
                },
                actions = {
                    IconButton(onClick = { scope.launch { reload() } }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = tr(R.string.settings_refresh_list))
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                Text(
                    tr(R.string.bots_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = { showCreate = true },
                    shape = MaterialTheme.shapes.large,
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(tr(R.string.bots_create))
                }
                val err = error
                if (!err.isNullOrBlank()) {
                    Spacer(Modifier.height(10.dp))
                    InfoBanner(err, isError = true)
                }
                Spacer(Modifier.height(8.dp))
            }
            when {
                loading && bots.isEmpty() -> KitteeLoading(tr(R.string.bots_loading))
                bots.isEmpty() -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    KitteeEmpty(
                        title = tr(R.string.bots_empty_title),
                        subtitle = tr(R.string.bots_empty_subtitle),
                        icon = Icons.Rounded.SmartToy
                    )
                }
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(bots, key = { it.id }) { bot ->
                        val tokenId = tokenIds[bot.id] ?: bot.tokenId
                        Card(
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.tertiaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.SmartToy, contentDescription = null, modifier = Modifier.size(24.dp))
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        bot.displayUsername ?: bot.username ?: "@${bot.login ?: "bot"}",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    val username = bot.username ?: bot.login?.let { "@$it" } ?: ""
                                    Text(
                                        tr(
                                            R.string.bots_item_meta,
                                            username,
                                            if ((bot.kind ?: "mcp") == "regular") tr(R.string.bots_kind_regular) else tr(R.string.bots_kind_mcp),
                                            formatUtc(bot.createdAt)
                                        ),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (tokenId != null) {
                                    IconButton(onClick = { revokeTarget = bot to tokenId }) {
                                        Icon(
                                            Icons.Rounded.Delete,
                                            contentDescription = tr(R.string.bots_revoke_token),
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreate) {
        var username by remember { mutableStateOf("") }
        var name by remember { mutableStateOf("") }
        var kind by remember { mutableStateOf("mcp") }
        var busy by remember { mutableStateOf(false) }
        var dialogError by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { if (!busy) showCreate = false },
            title = { Text(tr(R.string.bots_new_title)) },
            text = {
                Column {
                    OutlinedTextField(
                        value = username,
                        onValueChange = { username = it; dialogError = null },
                        label = { Text(tr(R.string.bots_username_label)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(tr(R.string.bots_display_name)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = kind == "mcp",
                            onClick = { kind = "mcp" },
                            label = { Text(tr(R.string.bots_kind_mcp)) },
                            leadingIcon = if (kind == "mcp") {
                                { Icon(Icons.Rounded.Key, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            } else null
                        )
                        FilterChip(
                            selected = kind == "regular",
                            onClick = { kind = "regular" },
                            label = { Text(tr(R.string.bots_kind_regular)) }
                        )
                    }
                    val err = dialogError
                    if (!err.isNullOrBlank()) {
                        Spacer(Modifier.height(8.dp))
                        InfoBanner(err, isError = true)
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val clean = username.trim()
                        if (clean.length !in 3..33 || !clean.removePrefix("@").matches(Regex("[A-Za-z0-9_]+"))) {
                            dialogError = AppLocale.get(R.string.bots_username_invalid)
                        } else {
                            busy = true
                            scope.launch {
                                try {
                                    val response = api.createBot(clean, kind, name.trim())
                                    busy = false
                                    showCreate = false
                                    created = response
                                    response.tokenId?.let { tid ->
                                        response.bot?.id?.let { bid -> tokenIds = tokenIds + (bid to tid) }
                                    }
                                    reload()
                                } catch (e: Exception) {
                                    busy = false
                                    dialogError = e.userMessage()
                                }
                            }
                        }
                    },
                    enabled = !busy
                ) {
                    if (busy) {
                        LoadingIndicator(modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(tr(R.string.common_create))
                }
            },
            dismissButton = { TextButton(onClick = { showCreate = false }, enabled = !busy) { Text(tr(R.string.common_cancel)) } }
        )
    }

    created?.let { response ->
        val token = response.token
        if (!token.isNullOrBlank()) {
            CopyableTokenDialog(
                title = tr(R.string.bots_created_title, response.bot?.username ?: tr(R.string.bots_created_fallback)),
                token = token,
                note = tr(R.string.bots_created_note),
                onDismiss = { created = null }
            )
        } else {
            created = null
        }
    }

    revokeTarget?.let { (bot, tokenId) ->
        AlertDialog(
            onDismissRequest = { revokeTarget = null },
            title = { Text(tr(R.string.bots_revoke_title)) },
            text = { Text(tr(R.string.bots_revoke_body, bot.username ?: bot.login.orEmpty())) },
            confirmButton = {
                TextButton(onClick = {
                    revokeTarget = null
                    scope.launch {
                        try {
                            api.revokeBotToken(tokenId)
                            Toast.makeText(context, AppLocale.get(R.string.bots_revoked_toast), Toast.LENGTH_SHORT).show()
                            reload()
                        } catch (e: Exception) {
                            error = e.userMessage()
                        }
                    }
                }) { Text(tr(R.string.common_revoke), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = { TextButton(onClick = { revokeTarget = null }) { Text(tr(R.string.common_cancel)) } }
        )
    }
}

@Composable
fun LegalScreen(api: KitteeApi, onBack: () -> Unit, onOpenDocument: (String) -> Unit) {
    var docs by remember { mutableStateOf<List<LegalMeta>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    suspend fun load() {
        loading = true
        error = null
        try {
            docs = api.legalList()
        } catch (e: Exception) {
            error = e.userMessage()
        } finally {
            loading = false
        }
    }

    LaunchedEffect(Unit) { load() }

    Scaffold(topBar = { SettingsTopBar(tr(R.string.legal_title), onBack) }) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when {
                loading && docs.isEmpty() -> KitteeLoading(tr(R.string.legal_loading_docs))
                error != null && docs.isEmpty() -> Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
                    KitteeError(error ?: tr(R.string.common_error), onRetry = { scope.launch { load() } })
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        OutlinedButton(onClick = { onOpenDocument("privacy") }) { Text(tr(R.string.legal_policy_short)) }
                        Spacer(Modifier.width(8.dp))
                        OutlinedButton(onClick = { onOpenDocument("terms") }) { Text(tr(R.string.legal_terms_short)) }
                    }
                }
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Text(
                            tr(R.string.legal_server_docs),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    items(docs, key = { it.id }) { doc ->
                        Surface(
                            onClick = { onOpenDocument(doc.id) },
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(42.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(22.dp))
                                    }
                                }
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(doc.title.ifBlank { doc.id }, style = MaterialTheme.typography.titleMedium)
                                    val updated = doc.updatedAt
                                    if (!updated.isNullOrBlank()) {
                                        Text(
                                            tr(R.string.common_updated_at, updated),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                    if (docs.none { it.id == "privacy" }) {
                        item {
                            OutlinedButton(
                                onClick = { onOpenDocument("privacy") },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text(tr(R.string.legal_doc_privacy)) }
                        }
                    }
                    if (docs.none { it.id == "terms" }) {
                        item {
                            OutlinedButton(
                                onClick = { onOpenDocument("terms") },
                                modifier = Modifier.fillMaxWidth()
                            ) { Text(tr(R.string.legal_doc_terms)) }
                        }
                    }
                    item {
                        Spacer(Modifier.height(4.dp))
                        Card(
                            shape = MaterialTheme.shapes.large,
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text(
                                    tr(R.string.legal_client_license),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    tr(R.string.legal_license_body),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LegalDocumentScreen(api: KitteeApi, documentId: String, onBack: () -> Unit) {
    var doc by remember { mutableStateOf<LegalDocument?>(null) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var reloadKey by remember { mutableStateOf(0) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(documentId, reloadKey) {
        loading = true
        error = null
        try {
            doc = api.legalDocument(documentId)
        } catch (e: Exception) {
            error = e.userMessage()
        } finally {
            loading = false
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(doc?.title?.ifBlank { null } ?: tr(R.string.legal_document_fallback), maxLines = 1, overflow = TextOverflow.Ellipsis)
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = tr(R.string.common_back))
                    }
                },
                actions = {
                    IconButton(onClick = { reloadKey++ }) {
                        Icon(Icons.Rounded.Refresh, contentDescription = tr(R.string.legal_refresh_document))
                    }
                }
            )
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when {
                loading -> KitteeLoading(tr(R.string.legal_loading_doc))
                error != null -> KitteeError(error ?: tr(R.string.common_error), onRetry = { scope.launch { reloadKey++ } })
                doc != null -> {
                    val d = doc!!
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 18.dp, vertical = 8.dp)
                    ) {
                        val updated = d.updatedAt
                        if (!updated.isNullOrBlank()) {
                            Text(
                                tr(R.string.common_updated_at, updated),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(8.dp))
                        }
                        MarkdownText(d.content)
                        Spacer(Modifier.height(24.dp))
                    }
                }
            }
        }
    }
}
