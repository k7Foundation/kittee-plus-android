/*
 * Kittee Plus Android client
 * Copyright (C) 2026 Kittee Foundation
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */

package ru.kittee.plus.ui.screens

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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.vector.ImageVector
import ru.kittee.plus.R
import ru.kittee.plus.data.LabPrefs
import ru.kittee.plus.ui.components.InfoBanner

/**
 * Kittee Lab — скрытое меню экспериментальных функций.
 * Открывается 10 быстрыми нажатиями на шапку профиля в разделе «Профиль».
 *
 * Здесь намеренно используется обычный [stringResource], а не `tr`: при включённой
 * настройке «Выключить все стринги» Lab должен оставаться читаемым, чтобы её можно было вернуть.
 */
@Composable
fun LabScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val supports3D = remember(context) { LabPrefs.supportsThreeDEmoji(context) }
    val default3D = remember(context) { LabPrefs.defaultThreeDEmoji(context) }
    val ramBytes = remember(context) { LabPrefs.totalRamBytes(context) }
    val ramText = remember(ramBytes) { LabPrefs.formatRam(ramBytes) }
    val lowRam = remember(context) { LabPrefs.isLowRamDevice(context) }
    var enabled by remember(context) { mutableStateOf(LabPrefs.isThreeDEmojiEnabled(context)) }
    var overridden by remember(context) { mutableStateOf(LabPrefs.hasOverride(context)) }
    var hideAllStrings by remember(context) { mutableStateOf(LabPrefs.isHideAllStringsEnabled(context)) }
    var tabLayout by remember(context) { mutableStateOf(LabPrefs.tabLayout(context)) }

    Scaffold(topBar = { SettingsTopBar("Lab", onBack) }) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Заглавная карточка Lab.
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(52.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Rounded.Science,
                                contentDescription = null,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        stringResource(R.string.lab_title),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        stringResource(R.string.lab_subtitle),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            // Информация об устройстве.
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.Memory,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            stringResource(R.string.lab_device_section),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    LabInfoRow(
                        stringResource(R.string.lab_ram),
                        ramText + if (lowRam) " · low-RAM" else ""
                    )
                    LabInfoRow(
                        stringResource(R.string.lab_default_3d),
                        stringResource(if (default3D) R.string.lab_enabled else R.string.lab_disabled)
                    )
                    LabInfoRow(
                        stringResource(R.string.lab_currently_using),
                        if (enabled) "Noto 3D Emoji" else "Noto Color Emoji"
                    )
                }
            }

            // Переключатель 3D-эмодзи.
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                            contentColor = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Rounded.EmojiEmotions,
                                    contentDescription = null,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                stringResource(R.string.lab_3d_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                stringResource(R.string.lab_3d_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Switch(
                            checked = enabled,
                            enabled = supports3D,
                            onCheckedChange = { value ->
                                LabPrefs.setThreeDEmojiEnabled(context, value)
                                enabled = LabPrefs.isThreeDEmojiEnabled(context)
                                overridden = LabPrefs.hasOverride(context)
                            }
                        )
                    }

                    Spacer(Modifier.height(12.dp))
                    when {
                        !supports3D -> InfoBanner(
                            text = stringResource(R.string.lab_3d_unavailable)
                        )
                        else -> InfoBanner(
                            text = stringResource(
                                if (default3D) R.string.lab_3d_default_on else R.string.lab_3d_manual
                            )
                        )
                    }

                    if (supports3D) {
                        Spacer(Modifier.height(10.dp))
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Rounded.WarningAmber,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    stringResource(R.string.lab_3d_warning),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }

                    if (overridden && supports3D) {
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = {
                                LabPrefs.setThreeDEmojiEnabled(context, null)
                                enabled = LabPrefs.isThreeDEmojiEnabled(context)
                                overridden = LabPrefs.hasOverride(context)
                            },
                            shape = CircleShape
                        ) {
                            Icon(
                                Icons.Rounded.RestartAlt,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.lab_3d_reset))
                        }
                    }
                }
            }

            // «Забавные настройки».
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.EmojiEmotions,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            stringResource(R.string.lab_fun_section),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                stringResource(R.string.lab_fun_hide_strings_title),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                stringResource(R.string.lab_fun_hide_strings_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Switch(
                            checked = hideAllStrings,
                            onCheckedChange = { value ->
                                LabPrefs.setHideAllStringsEnabled(context, value)
                                hideAllStrings = LabPrefs.isHideAllStringsEnabled(context)
                            }
                        )
                    }
                }
            }

            // Подсказка о секретном жесте.
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Rounded.Smartphone,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        stringResource(R.string.lab_howto),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Макет вкладок (Lower nav bar layout).
            Surface(
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surfaceContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        stringResource(R.string.tab_layout_title),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        stringResource(R.string.tab_layout_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(14.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TabLayoutOption(
                            selected = tabLayout == LabPrefs.TAB_LAYOUT_REGULAR,
                            title = stringResource(R.string.tab_layout_regular),
                            subtitle = stringResource(R.string.tab_layout_regular_subtitle),
                            onClick = {
                                LabPrefs.setTabLayout(context, LabPrefs.TAB_LAYOUT_REGULAR)
                                tabLayout = LabPrefs.TAB_LAYOUT_REGULAR
                            },
                            modifier = Modifier.weight(1f)
                        )
                        TabLayoutOption(
                            selected = tabLayout == LabPrefs.TAB_LAYOUT_FLOATING,
                            title = stringResource(R.string.tab_layout_floating),
                            subtitle = stringResource(R.string.tab_layout_floating_subtitle),
                            onClick = {
                                LabPrefs.setTabLayout(context, LabPrefs.TAB_LAYOUT_FLOATING)
                                tabLayout = LabPrefs.TAB_LAYOUT_FLOATING
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    // Визуальный превью выбранного макета.
                    TabLayoutPreview(layout = tabLayout)
                }
            }
        }
    }
}

@Composable
private fun TabLayoutOption(
    selected: Boolean,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(12.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2
            )
        }
    }
}

@Composable
private fun TabLayoutPreview(layout: String) {
    val floating = layout == LabPrefs.TAB_LAYOUT_FLOATING
    val container = if (floating) MaterialTheme.colorScheme.surfaceContainerHigh
    else MaterialTheme.colorScheme.surfaceContainer
    Surface(
        shape = if (floating) MaterialTheme.shapes.extraLarge else MaterialTheme.shapes.large,
        color = container,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = if (floating) 12.dp else 0.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(if (floating) 60.dp else 72.dp)
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PreviewTab(Icons.Rounded.Home, stringResource(R.string.feed_title), selected = true, showLabel = !floating)
                PreviewTab(Icons.Rounded.Chat, stringResource(R.string.chats_title), selected = false, showLabel = !floating)
            }
            NewPostPreview(small = floating)
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                PreviewTab(Icons.Rounded.Notifications, stringResource(R.string.notif_title), selected = false, showLabel = !floating)
                PreviewTab(Icons.Rounded.Person, stringResource(R.string.profile_title), selected = false, showLabel = !floating)
            }
        }
    }
}

@Composable
private fun PreviewTab(icon: ImageVector, label: String, selected: Boolean, showLabel: Boolean) {
    val tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
        if (showLabel) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = tint,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun NewPostPreview(small: Boolean = false) {
    Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primary,
        contentColor = MaterialTheme.colorScheme.onPrimary,
        modifier = Modifier.size(if (small) 42.dp else 52.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Rounded.Add,
                contentDescription = null,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
private fun LabInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(12.dp))
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            textAlign = TextAlign.End
        )
    }
}
