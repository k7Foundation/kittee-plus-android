/*
 * Kittee Plus Android client
 * Copyright (C) 2026 Kittee Foundation
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */

package ru.kittee.plus.ui.components

import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow

/** Вкладка нижней навигации Kittee Plus. */
data class KitteeTab(
    val label: String,
    val icon: ImageVector
)

/**
 * Нижняя панель навигации на нативном Material 3 [NavigationBar]:
 * все разделы и кнопка нового поста «+» отображаются как вкладки-капсулы.
 */
@Composable
fun KitteeBottomBar(
    tabs: List<KitteeTab>,
    selectedTab: Int,
    onTabClick: (Int) -> Unit,
    notifications: Int,
    onNewPost: () -> Unit,
    newPostLabel: String,
    modifier: Modifier = Modifier
) {
    val notificationBadge = if (notifications > 0) {
        if (notifications > 99) "99+" else notifications.toString()
    } else null

    NavigationBar(modifier = modifier.fillMaxWidth()) {
        tabs.take(2).forEachIndexed { index, tab ->
            BottomBarItem(
                tab = tab,
                selected = selectedTab == index,
                onClick = { onTabClick(index) },
                badge = null
            )
        }
        // Кнопка «+» — такая же вкладка-капсула, как и остальные пункты панели.
        BottomBarItem(
            tab = KitteeTab(newPostLabel, Icons.Rounded.Add),
            selected = true,
            onClick = onNewPost,
            badge = null
        )
        tabs.drop(2).forEachIndexed { offset, tab ->
            val index = offset + 2
            BottomBarItem(
                tab = tab,
                selected = selectedTab == index,
                onClick = { onTabClick(index) },
                badge = if (index == 2) notificationBadge else null
            )
        }
    }
}

@Composable
private fun RowScope.BottomBarItem(
    tab: KitteeTab,
    selected: Boolean,
    onClick: () -> Unit,
    badge: String?
) {
    NavigationBarItem(
        modifier = Modifier.weight(1f),
        selected = selected,
        onClick = onClick,
        icon = {
            if (badge != null) {
                BadgedBox(badge = { Badge { Text(badge) } }) {
                    Icon(tab.icon, contentDescription = tab.label)
                }
            } else {
                Icon(tab.icon, contentDescription = tab.label)
            }
        },
        label = {
            Text(
                text = tab.label,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    )
}
