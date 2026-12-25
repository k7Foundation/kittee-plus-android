/*
 * Kittee Plus Android client
 * Copyright (C) 2026 Kittee Foundation
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */

package ru.kittee.plus.ui.i18n

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.res.stringResource
import ru.kittee.plus.data.LabPrefs

/**
 * «Забавные настройки» из Lab: когда пользователь включает «Выключить все стринги»,
 * весь текст вне Lab скрывается. Lab использует обычный stringResource,
 * поэтому переключатель всегда остаётся доступным.
 */
val LocalHideAllStrings = compositionLocalOf { false }

/** Строка из ресурсов для Compose с учётом «Выключить все стринги». */
@Composable
fun tr(@StringRes id: Int, vararg args: Any): String {
    val text = stringResource(id, *args)
    return if (LocalHideAllStrings.current) "" else text
}

/**
 * Доступ к локализованным строкам из ViewModel/репозитория, где нет Compose.
 * Контекст приложения устанавливается один раз в [ru.kittee.plus.KitteeApp].
 */
object AppLocale {
    @Volatile
    private var appContext: Context? = null

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    fun get(@StringRes id: Int, vararg args: Any): String {
        val context = appContext ?: return ""
        if (LabPrefs.isHideAllStringsEnabled(context)) return ""
        return context.getString(id, *args)
    }
}
