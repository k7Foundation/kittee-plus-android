/*
 * Kittee Plus Android client
 * Copyright (C) 2026 Kittee Foundation
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */

package ru.kittee.plus.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.EmojiEmotions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ru.kittee.plus.R
import ru.kittee.plus.data.AppSettings
import ru.kittee.plus.data.LabPrefs
import ru.kittee.plus.ui.i18n.tr
import ru.kittee.plus.ui.theme.LocalEmojiDownload
import ru.kittee.plus.ui.theme.kitteeWordmarkFont

@Composable
internal fun WelcomeSettingsScreen(updated: Boolean, onContinue: () -> Unit) {
    val context = LocalContext.current
    val ram = remember(context) { LabPrefs.totalRamBytes(context) }
    val download = LocalEmojiDownload.current
    var emoji by remember(context) { mutableStateOf(LabPrefs.isThreeDEmojiEnabled(context)) }
    var amoled by remember(context) { mutableStateOf(AppSettings.isAmoledEnabled(context)) }
    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }
    val morph by animateFloatAsState(
        targetValue = if (!entered) 0f else if (updated) 0.9f else 0.54f,
        animationSpec = tween(650),
        label = "Welcome shapes"
    )
    Box(Modifier.fillMaxSize()) {
        AuthArtwork { morph }
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing),
            contentAlignment = Alignment.Center
        ) {
            val height = maxHeight
            Column(
                modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth()
                    .verticalScroll(rememberScrollState()).heightIn(min = height)
                    .padding(horizontal = 22.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(Modifier.weight(1f))
                Text(
                    "Kittee Plus",
                    fontFamily = remember(context) { kitteeWordmarkFont(context) },
                    fontWeight = FontWeight.Light,
                    fontSize = 36.sp,
                    lineHeight = 42.sp,
                    color = Color.White
                )
                Spacer(Modifier.height(26.dp))
                Text(
                    tr(if (updated) R.string.welcome_updated else R.string.welcome_setup),
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                if (updated) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        tr(R.string.welcome_changes),
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                }
                Spacer(Modifier.height(22.dp))
                Surface(
                    shape = RoundedCornerShape(30.dp),
                    color = if (amoled) Color.Black else MaterialTheme.colorScheme.surface
                ) {
                    Column {
                        WelcomeSwitch(
                            icon = Icons.Rounded.EmojiEmotions,
                            title = tr(R.string.lab_3d_title),
                            details = when {
                                ram <= 0 -> tr(R.string.lab_3d_unavailable)
                                emoji && download.failed -> tr(R.string.emoji_download_failed)
                                emoji && download.file == null -> tr(R.string.emoji_downloading, download.progress)
                                LabPrefs.isWatchExperiment(ram) -> tr(R.string.welcome_watch)
                                else -> tr(R.string.lab_phone_subtitle)
                            },
                            checked = emoji,
                            enabled = ram > 0
                        ) { checked ->
                            LabPrefs.setThreeDEmojiEnabled(context, checked)
                            emoji = checked
                        }
                        EmojiSample(Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                        HorizontalDivider(
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp),
                            color = MaterialTheme.colorScheme.outlineVariant
                        )
                        WelcomeSwitch(
                            icon = Icons.Rounded.DarkMode,
                            title = tr(R.string.amoled_title),
                            details = tr(R.string.welcome_amoled),
                            checked = amoled
                        ) { checked ->
                            AppSettings.setAmoledEnabled(context, checked)
                            amoled = checked
                        }
                    }
                }
                Spacer(Modifier.height(28.dp))
                Button(
                    onClick = onContinue,
                    colors = authButtonColors(),
                    modifier = Modifier.heightIn(min = 60.dp).widthIn(min = 172.dp)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
                    Spacer(Modifier.width(10.dp))
                    Text(tr(R.string.welcome_done), style = MaterialTheme.typography.titleMedium)
                }
                Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun WelcomeSwitch(
    icon: ImageVector,
    title: String,
    details: String,
    checked: Boolean,
    enabled: Boolean = true,
    onChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth()
            .toggleable(checked, enabled = enabled, role = Role.Switch, onValueChange = onChange)
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.width(10.dp))
        Switch(checked = checked, enabled = enabled, onCheckedChange = null)
    }
}
