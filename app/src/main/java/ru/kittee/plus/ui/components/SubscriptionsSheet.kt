/*
 * Kittee Plus Android client
 * Copyright (C) 2026 Kittee Foundation
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */

@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package ru.kittee.plus.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import ru.kittee.plus.R
import ru.kittee.plus.data.KitteeApi
import ru.kittee.plus.data.SubscriptionUserDto
import ru.kittee.plus.data.userMessage
import ru.kittee.plus.ui.i18n.tr

enum class SubscriptionListMode(val titleRes: Int, val emptyRes: Int) {
    SUBSCRIBERS(R.string.profile_subscribers_title, R.string.profile_subscriptions_empty_subscribers),
    SUBSCRIPTIONS(R.string.profile_subscriptions_title, R.string.profile_subscriptions_empty_subscriptions)
}

/**
 * Шторка со списком подписчиков или подписок пользователя.
 * Показывает взаимность (`mutual`) и бейджи из ответа API.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubscriptionsSheet(
    api: KitteeApi,
    userRef: String,
    mode: SubscriptionListMode,
    onDismiss: () -> Unit,
    onOpenUser: ((String) -> Unit)? = null
) {
    var items by remember(userRef, mode) { mutableStateOf<List<SubscriptionUserDto>?>(null) }
    var error by remember(userRef, mode) { mutableStateOf<String?>(null) }
    var loading by remember(userRef, mode) { mutableStateOf(true) }
    var reloadKey by remember(userRef, mode) { mutableIntStateOf(0) }

    LaunchedEffect(userRef, mode, reloadKey) {
        loading = true
        error = null
        try {
            items = if (mode == SubscriptionListMode.SUBSCRIBERS) {
                api.subscribers(userRef)
            } else {
                api.subscriptions(userRef)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            error = e.userMessage()
        } finally {
            loading = false
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp)) {
            Text(
                tr(mode.titleRes),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier.padding(horizontal = 20.dp)
            )
            Spacer(Modifier.padding(top = 8.dp))
            when {
                loading && items == null -> Box(
                    modifier = Modifier.fillMaxWidth().padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    LoadingIndicator(modifier = Modifier.size(36.dp))
                }
                error != null && items == null -> Column(
                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(error ?: tr(R.string.common_error), color = MaterialTheme.colorScheme.error)
                    TextButton(onClick = { reloadKey++ }) { Text(tr(R.string.common_retry)) }
                }
                items.isNullOrEmpty() -> Text(
                    tr(mode.emptyRes),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 24.dp)
                )
                else -> LazyColumn(
                    modifier = Modifier.fillMaxWidth().heightIn(max = 520.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(items.orEmpty(), key = { it.id }) { item ->
                        SubscriptionUserRow(
                            user = item,
                            onClick = onOpenUser?.let { open ->
                                item.login?.takeIf { it.isNotBlank() }?.let { login ->
                                    { open(login) }
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SubscriptionUserRow(
    user: SubscriptionUserDto,
    onClick: (() -> Unit)?
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = Color.Transparent,
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            InitialAvatar(
                name = user.nameValue(),
                avatarUrl = user.avatarUrl,
                size = 44.dp
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        user.nameValue(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    val badges = user.badgeUrls()
                    if (badges.isNotEmpty()) {
                        Spacer(Modifier.width(6.dp))
                        KitteeBadges(badgeUrls = badges, size = 18.dp)
                    }
                    if (user.mutual) {
                        Spacer(Modifier.width(6.dp))
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                        ) {
                            Text(
                                tr(R.string.profile_mutual_badge),
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                val login = user.login
                if (!login.isNullOrBlank()) {
                    Text(
                        "@$login",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
