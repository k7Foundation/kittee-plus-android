/*
 * Kittee Plus Android client
 * Copyright (C) 2026 Kittee Foundation
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */

package ru.kittee.plus.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material.icons.rounded.Memory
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
import androidx.compose.ui.unit.sp
import ru.kittee.plus.R
import ru.kittee.plus.data.LabPrefs
import ru.kittee.plus.ui.components.InfoBanner
import ru.kittee.plus.ui.theme.LocalEmojiDownload
import ru.kittee.plus.ui.theme.LocalEmojiFontFamily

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
    val watchExperiment = LabPrefs.isWatchExperiment(ramBytes)
    val download = LocalEmojiDownload.current
    val lowRam = remember(context) { LabPrefs.isLowRamDevice(context) }
    var enabled by remember(context) { mutableStateOf(LabPrefs.isThreeDEmojiEnabled(context)) }
    var overridden by remember(context) { mutableStateOf(LabPrefs.hasOverride(context)) }
    var hideAllStrings by remember(context) { mutableStateOf(LabPrefs.isHideAllStringsEnabled(context)) }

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
                        when {
                            !enabled || download.file == null -> "Noto Color Emoji"
                            watchExperiment -> "Noto 3D Emoji · Watch"
                            else -> "Noto 3D Emoji · 192"
                        }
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
                                stringResource(if (watchExperiment) R.string.lab_watch_title else R.string.lab_3d_title),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                stringResource(if (watchExperiment) R.string.lab_3d_subtitle else R.string.lab_phone_subtitle),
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
                        watchExperiment -> InfoBanner(text = stringResource(R.string.lab_watch_manual))
                        else -> InfoBanner(text = stringResource(R.string.lab_3d_default_on))
                    }
                    Spacer(Modifier.height(12.dp))
                    EmojiSample()

                    if (enabled && download.file == null) {
                        Text(
                            if (download.failed) stringResource(R.string.emoji_download_failed)
                            else stringResource(R.string.emoji_downloading, download.progress),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(vertical = 8.dp)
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
                                    stringResource(if (watchExperiment) R.string.lab_3d_warning else R.string.lab_phone_warning),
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

@Composable
internal fun EmojiSample(modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        for (emoji in listOf("😺", "🥳", "👋🏽", "❤️", "🌍", "🚀")) {
            Text(
                emoji,
                fontFamily = LocalEmojiFontFamily.current,
                style = MaterialTheme.typography.bodyLarge,
                fontSize = 26.sp,
                maxLines = 1
            )
        }
    }
}
