/*
 * Kittee Plus Android client
 * Copyright (C) 2026 Kittee Foundation
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */

package ru.kittee.plus.data

import android.app.ActivityManager
import android.content.Context
import android.content.SharedPreferences
import ru.kittee.plus.R
import ru.kittee.plus.ui.i18n.AppLocale
import kotlin.math.roundToInt

/**
 * Настройки Kittee Lab и определение возможностей устройства для 3D-эмодзи.
 *
 * Правила:
 *  - по умолчанию везде используется системный Noto Color Emoji;
 *  - на устройствах с 8 ГБ ОЗУ и больше 3D-эмодзи (Noto 3D Emoji) включены автоматически;
 *  - на устройствах с больше чем 4 ГБ ОЗУ 3D-эмодзи можно включить вручную в Lab;
 *  - на устройствах с 4 ГБ ОЗУ и меньше 3D-эмодзи недоступны.
 */
object LabPrefs {
    const val PREFS_NAME = "kittee_lab"
    const val KEY_THREE_D_EMOJI = "three_d_emoji_enabled"
    const val KEY_FUN_HIDE_ALL_STRINGS = "fun_hide_all_strings"
    const val KEY_TAB_LAYOUT = "tab_layout"

    const val TAB_LAYOUT_REGULAR = "regular"
    const val TAB_LAYOUT_FLOATING = "floating"

    private const val FOUR_GB = 4L * 1024L * 1024L * 1024L
    // 8-гигабайтные устройства сообщают totalMem около 7.3–7.8 ГБ,
    // 6-гигабайтные — около 5.5–5.8 ГБ, поэтому порог 7 ГБ их надёжно разделяет.
    private const val EIGHT_GB_THRESHOLD = 7_000_000_000L

    fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /** Всего оперативной памяти, доступной системе (в байтах). */
    fun totalRamBytes(context: Context): Long {
        val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            ?: return 0L
        val info = ActivityManager.MemoryInfo()
        manager.getMemoryInfo(info)
        return info.totalMem
    }

    fun isLowRamDevice(context: Context): Boolean {
        val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            ?: return false
        return manager.isLowRamDevice
    }

    /** 3D-эмодзи доступны только на устройствах с ОЗУ больше 4 ГБ (и не low-RAM). */
    fun supportsThreeDEmoji(context: Context): Boolean =
        canUseThreeDEmoji(totalRamBytes(context), isLowRamDevice(context))

    /** На устройствах с 8 ГБ ОЗУ и больше 3D-эмодзи включены по умолчанию. */
    fun defaultThreeDEmoji(context: Context): Boolean =
        supportsThreeDEmoji(context) && isEightGbPlus(totalRamBytes(context))

    /**
     * Итоговое состояние 3D-эмодзи:
     * явный выбор пользователя в Lab, иначе значение по умолчанию (8 ГБ+ — включено,
     * больше 4 ГБ — выключено, 4 ГБ и меньше — всегда выключено).
     */
    fun isThreeDEmojiEnabled(context: Context): Boolean {
        val prefs = prefs(context)
        val override = if (prefs.contains(KEY_THREE_D_EMOJI)) {
            prefs.getBoolean(KEY_THREE_D_EMOJI, false)
        } else {
            null
        }
        return resolveThreeDEmoji(totalRamBytes(context), isLowRamDevice(context), override)
    }

    // Чистые функции без Android-зависимостей — покрыты юнит-тестами.

    fun canUseThreeDEmoji(totalRamBytes: Long, lowRam: Boolean): Boolean =
        !lowRam && totalRamBytes > FOUR_GB

    fun isEightGbPlus(totalRamBytes: Long): Boolean =
        totalRamBytes >= EIGHT_GB_THRESHOLD

    fun resolveThreeDEmoji(totalRamBytes: Long, lowRam: Boolean, override: Boolean?): Boolean {
        if (!canUseThreeDEmoji(totalRamBytes, lowRam)) return false
        return override ?: isEightGbPlus(totalRamBytes)
    }

    /** Явный выбор пользователя в Lab; `null` сбрасывает к значению по умолчанию. */
    fun setThreeDEmojiEnabled(context: Context, enabled: Boolean?) {
        val editor = prefs(context).edit()
        if (enabled == null) {
            editor.remove(KEY_THREE_D_EMOJI)
        } else {
            editor.putBoolean(KEY_THREE_D_EMOJI, enabled)
        }
        editor.apply()
    }

    fun hasOverride(context: Context): Boolean = prefs(context).contains(KEY_THREE_D_EMOJI)

    // «Забавные настройки»: скрыть все строки интерфейса вне Lab.

    fun isHideAllStringsEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_FUN_HIDE_ALL_STRINGS, false)

    fun setHideAllStringsEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_FUN_HIDE_ALL_STRINGS, enabled).apply()
    }

    fun tabLayout(context: Context): String {
        val value = prefs(context).getString(KEY_TAB_LAYOUT, TAB_LAYOUT_REGULAR)
        return if (value == TAB_LAYOUT_FLOATING) TAB_LAYOUT_FLOATING else TAB_LAYOUT_REGULAR
    }

    fun setTabLayout(context: Context, layout: String) {
        val normalized = if (layout == TAB_LAYOUT_FLOATING) TAB_LAYOUT_FLOATING else TAB_LAYOUT_REGULAR
        prefs(context).edit().putString(KEY_TAB_LAYOUT, normalized).apply()
    }

    fun formatRam(bytes: Long): String {
        if (bytes <= 0L) return AppLocale.get(R.string.lab_ram_unknown)
        val gb = bytes / (1024.0 * 1024.0 * 1024.0)
        return if (gb >= 10.0) {
            AppLocale.get(R.string.lab_ram_gb_int, gb.roundToInt())
        } else {
            AppLocale.get(R.string.lab_ram_gb_decimal, gb)
        }
    }
}
