/*
 * Kittee Plus Android client
 * Copyright (C) 2026 Kittee Foundation
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */

package ru.kittee.plus.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.BottomAppBarDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FlexibleBottomAppBar
import androidx.compose.material3.FloatingToolbarDefaults
import androidx.compose.material3.HorizontalFloatingToolbar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.foundation.layout.WindowInsets
import ru.kittee.plus.data.LabPrefs

/** Вкладка нижней навигации Kittee Plus. */
data class KitteeTab(
    val label: String,
    val icon: ImageVector
)

/**
 * Нижняя панель навигации на нативных компонентах Material 3 Expressive:
 * - обычный макет: [FlexibleBottomAppBar] (docked toolbar) с встроенной кнопкой нового поста по центру;
 * - плавающий макет: [HorizontalFloatingToolbar] только с иконками.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)
@Composable
fun KitteeBottomBar(
    tabs: List<KitteeTab>,
    selectedTab: Int,
    onTabClick: (Int) -> Unit,
    tabLayout: String,
    notifications: Int,
    onNewPost: () -> Unit,
    newPostLabel: String,
    modifier: Modifier = Modifier,
    applySystemInsets: Boolean = true
) {
    val notificationBadge = if (notifications > 0) {
        if (notifications > 99) "99+" else notifications.toString()
    } else null

    if (tabLayout == LabPrefs.TAB_LAYOUT_FLOATING) {
        Box(
            modifier = modifier
                .fillMaxWidth()
                .then(if (applySystemInsets) Modifier.navigationBarsPadding() else Modifier)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            HorizontalFloatingToolbar(
                expanded = true,
                colors = FloatingToolbarDefaults.standardFloatingToolbarColors()
            ) {
                tabs.take(2).forEachIndexed { index, tab ->
                    FloatingTabButton(
                        tab = tab,
                        selected = selectedTab == index,
                        onClick = { onTabClick(index) },
                        badge = null
                    )
                }
                FilledIconButton(
                    onClick = onNewPost,
                    modifier = Modifier.size(56.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = newPostLabel,
                        modifier = Modifier.size(24.dp)
                    )
                }
                tabs.drop(2).forEachIndexed { offset, tab ->
                    val index = offset + 2
                    FloatingTabButton(
                        tab = tab,
                        selected = selectedTab == index,
                        onClick = { onTabClick(index) },
                        badge = if (index == 2) notificationBadge else null
                    )
                }
            }
        }
    } else {
        FlexibleBottomAppBar(
            modifier = modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            windowInsets = if (applySystemInsets) BottomAppBarDefaults.windowInsets else WindowInsets(0, 0, 0, 0)
        ) {
            tabs.take(2).forEachIndexed { index, tab ->
                RegularTabItem(
                    tab = tab,
                    selected = selectedTab == index,
                    onClick = { onTabClick(index) },
                    badge = null
                )
            }
            FilledIconButton(
                onClick = onNewPost,
                modifier = Modifier.size(56.dp)
            ) {
                Icon(
                    imageVector = androidx.compose.material.icons.Icons.Rounded.Add,
                    contentDescription = newPostLabel,
                    modifier = Modifier.size(24.dp)
                )
            }
            tabs.drop(2).forEachIndexed { offset, tab ->
                val index = offset + 2
                RegularTabItem(
                    tab = tab,
                    selected = selectedTab == index,
                    onClick = { onTabClick(index) },
                    badge = if (index == 2) notificationBadge else null
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun RowScope.RegularTabItem(
    tab: KitteeTab,
    selected: Boolean,
    onClick: () -> Unit,
    badge: String?
) {
    Box(
        modifier = Modifier.weight(1f),
        contentAlignment = Alignment.Center
    ) {
        ShortNavigationBarItem(
            selected = selected,
            onClick = onClick,
            icon = { TabIcon(tab = tab, badge = badge) },
            label = {
                Text(
                    text = tab.label,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun FloatingTabButton(
    tab: KitteeTab,
    selected: Boolean,
    onClick: () -> Unit,
    badge: String?
) {
    val contentColor = if (selected) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    IconButton(
        onClick = onClick,
        colors = IconButtonDefaults.iconButtonColors(contentColor = contentColor)
    ) {
        TabIcon(tab = tab, badge = badge, tint = contentColor)
    }
}

@Composable
private fun TabIcon(tab: KitteeTab, badge: String?, tint: Color? = null) {
    if (badge != null) {
        BadgedBox(badge = { Badge { Text(badge) } }) {
            if (tint != null) {
                Icon(tab.icon, contentDescription = tab.label, tint = tint)
            } else {
                Icon(tab.icon, contentDescription = tab.label)
            }
        }
    } else {
        if (tint != null) {
            Icon(tab.icon, contentDescription = tab.label, tint = tint)
        } else {
            Icon(tab.icon, contentDescription = tab.label)
        }
    }
}
