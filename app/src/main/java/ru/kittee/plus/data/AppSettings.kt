/*
 * Kittee Plus Android client
 * Copyright (C) 2026 Kittee Foundation
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */

package ru.kittee.plus.data

import android.content.Context
import android.content.SharedPreferences

/** Обычные пользовательские настройки оформления (не Lab). */
object AppSettings {
    const val PREFS_NAME = "kittee_settings"
    const val KEY_AMOLED = "amoled_enabled"

    fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isAmoledEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_AMOLED, false)

    fun setAmoledEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_AMOLED, enabled).apply()
    }
}
