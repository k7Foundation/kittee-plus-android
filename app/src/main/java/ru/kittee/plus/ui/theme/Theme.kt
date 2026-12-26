/*
 * Kittee Plus Android client
 * Copyright (C) 2026 Kittee Foundation
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */

package ru.kittee.plus.ui.theme

import android.content.SharedPreferences
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import ru.kittee.plus.data.AppSettings
import ru.kittee.plus.data.LabPrefs
import ru.kittee.plus.ui.i18n.LocalHideAllStrings

/** Формы M3 Expressive: крупные скругления для акцентных поверхностей. */
val KitteeShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

@Composable
fun KitteePlusTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    // Тема подписана на настройку 3D-эмодзи из Lab: переключатель в Lab сразу
    // пересобирает типографику, без перезапуска приложения.
    val prefs = remember(context) { LabPrefs.prefs(context) }
    val use3DEmoji = remember(context) { mutableStateOf(LabPrefs.isThreeDEmojiEnabled(context)) }
    // «Забавные настройки»: скрытие всех строк интерфейса вне Lab.
    val hideStrings = remember(context) { mutableStateOf(LabPrefs.isHideAllStringsEnabled(context)) }
    val settingsPrefs = remember(context) { AppSettings.prefs(context) }
    val amoled = remember(context) { mutableStateOf(AppSettings.isAmoledEnabled(context)) }
    DisposableEffect(prefs) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == null || key == LabPrefs.KEY_THREE_D_EMOJI) {
                use3DEmoji.value = LabPrefs.isThreeDEmojiEnabled(context)
            }
            if (key == null || key == LabPrefs.KEY_FUN_HIDE_ALL_STRINGS) {
                hideStrings.value = LabPrefs.isHideAllStringsEnabled(context)
            }
        }
        prefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { prefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    DisposableEffect(settingsPrefs) {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == null || key == AppSettings.KEY_AMOLED) {
                amoled.value = AppSettings.isAmoledEnabled(context)
            }
        }
        settingsPrefs.registerOnSharedPreferenceChangeListener(listener)
        onDispose { settingsPrefs.unregisterOnSharedPreferenceChangeListener(listener) }
    }
    // Любая ошибка загрузки кастомных шрифтов на конкретном устройстве/OEM не должна
    // ронять приложение — в этом случае откатываемся на стандартную типографику Material.
    val typography = remember(context, use3DEmoji.value) {
        runCatching { kitteeTypography(context, use3DEmoji.value) }.getOrDefault(Typography())
    }
    val emojiFontFamily = remember(context, use3DEmoji.value) {
        runCatching { kitteeEmojiFontFamily(context, use3DEmoji.value) }.getOrDefault(androidx.compose.ui.text.font.FontFamily.Default)
    }
    val colorScheme = when {
        amoled.value -> KitteeAmoledColorScheme
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> KitteeDarkColorScheme
        else -> KitteeLightColorScheme
    }

    CompositionLocalProvider(
        LocalHideAllStrings provides hideStrings.value,
        LocalEmojiFontFamily provides emojiFontFamily
    ) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            motionScheme = MotionScheme.expressive(),
            shapes = KitteeShapes,
            typography = typography,
            content = content
        )
    }
}

/** Небольшой helper для доступа к семантическим ролям в одном месте. */
object KitteeTheme {
    val shapes: Shapes
        @Composable get() = MaterialTheme.shapes
    val colors
        @Composable get() = MaterialTheme.colorScheme
    val type
        @Composable get() = MaterialTheme.typography
}
