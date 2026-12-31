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

/** Kittee Lab. Watch on memory-constrained devices requires explicit opt-in. */
object LabPrefs {
    const val PREFS_NAME = "kittee_lab"
    const val KEY_THREE_D_EMOJI = "three_d_emoji_enabled"
    const val KEY_WATCH_EMOJI = "watch_emoji_experiment"
    const val KEY_FUN_HIDE_ALL_STRINGS = "fun_hide_all_strings"

    // Legacy Android reports usable RAM after hardware reservations. A 6 GB phone
    // typically reports 5.5–5.8 GB, while a 4 GB phone reports less than 4 GiB.
    private const val SIX_GB_REPORTED = 5_000_000_000L

    fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /** Всего оперативной памяти, доступной системе (в байтах). */
    fun totalRamBytes(context: Context): Long {
        val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            ?: return 0L
        val info = ActivityManager.MemoryInfo()
        manager.getMemoryInfo(info)
        // Some vendors report totalMem again when no advertised capacity is available.
        if (android.os.Build.VERSION.SDK_INT >= 34 && info.advertisedMem > info.totalMem) {
            return info.advertisedMem
        }
        return info.totalMem
    }

    fun isLowRamDevice(context: Context): Boolean {
        val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            ?: return false
        return manager.isLowRamDevice
    }

    enum class EmojiMode { COLOR, WATCH, PHONE }

    fun supportsThreeDEmoji(context: Context): Boolean = totalRamBytes(context) > 0L

    fun isWatchExperiment(totalRamBytes: Long): Boolean =
        totalRamBytes in 1L until SIX_GB_REPORTED

    fun defaultThreeDEmoji(context: Context): Boolean = totalRamBytes(context) >= SIX_GB_REPORTED

    // Keep the experimental option separate from a preference restored from a larger phone.
    private fun emojiKey(context: Context): String =
        if (isWatchExperiment(totalRamBytes(context))) KEY_WATCH_EMOJI else KEY_THREE_D_EMOJI

    fun emojiMode(totalRamBytes: Long, manual: Boolean?, watchOptIn: Boolean): EmojiMode = when {
        totalRamBytes <= 0 -> EmojiMode.COLOR
        isWatchExperiment(totalRamBytes) -> if (watchOptIn) EmojiMode.WATCH else EmojiMode.COLOR
        manual == false -> EmojiMode.COLOR
        else -> EmojiMode.PHONE
    }

    fun emojiMode(context: Context): EmojiMode {
        val prefs = prefs(context)
        val manual = if (prefs.contains(KEY_THREE_D_EMOJI)) prefs.getBoolean(KEY_THREE_D_EMOJI, false) else null
        return emojiMode(totalRamBytes(context), manual, prefs.getBoolean(KEY_WATCH_EMOJI, false))
    }

    fun isThreeDEmojiEnabled(context: Context): Boolean = emojiMode(context) != EmojiMode.COLOR

    fun setThreeDEmojiEnabled(context: Context, enabled: Boolean?) {
        val key = emojiKey(context)
        prefs(context).edit().apply {
            if (enabled == null) remove(key) else putBoolean(key, enabled)
        }.apply()
    }

    fun hasOverride(context: Context): Boolean = prefs(context).contains(emojiKey(context))

    // «Забавные настройки»: скрыть все строки интерфейса вне Lab.

    fun isHideAllStringsEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_FUN_HIDE_ALL_STRINGS, false)

    fun setHideAllStringsEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_FUN_HIDE_ALL_STRINGS, enabled).apply()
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
