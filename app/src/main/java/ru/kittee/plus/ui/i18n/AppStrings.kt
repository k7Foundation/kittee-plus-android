/*
 * Kittee Plus Android client
 * Copyright (C) 2026 Kittee Foundation
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */

package ru.kittee.plus.ui.i18n

import android.content.Context
import android.content.res.Configuration
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.res.stringResource
import ru.kittee.plus.data.LabPrefs
import java.util.Locale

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
 * Доступ к локализованным строкам из ViewModel/репозитория, где нет Compose,
 * а также выбор языка интерфейса (системный, English, Русский).
 *
 * Выбранный язык хранится в SharedPreferences и применяется двумя путями:
 * Activity оборачивается локализованным контекстом в `attachBaseContext` (для Compose
 * `stringResource`), а [get] использует собственный локализованный контекст.
 */
object AppLocale {
    const val TAG_SYSTEM = "system"
    const val TAG_EN = "en"
    const val TAG_RU = "ru"

    private const val PREFS = "kittee_locale"
    private const val KEY_LANGUAGE = "language"

    @Volatile
    private var appContext: Context? = null

    @Volatile
    private var requestedTag: String = TAG_SYSTEM

    @Volatile
    private var localizedContext: Context? = null

    @Volatile
    private var initialized: Boolean = false

    fun init(context: Context) {
        val app = context.applicationContext
        appContext = app
        requestedTag = readTag(app)
        localizedContext = null
        applyDefaultLocale(app, requestedTag)
        initialized = true
    }

    /** Текущий выбранный язык: [TAG_SYSTEM], [TAG_EN] или [TAG_RU]. */
    fun currentTag(): String {
        val ctx = appContext
        if (ctx != null && !initialized) init(ctx)
        return requestedTag
    }

    /** Нормализует и сохраняет выбранный язык. Activity нужно пересоздать после вызова. */
    fun setLanguage(context: Context, tag: String) {
        val app = context.applicationContext
        val clean = normalizeTag(tag)
        requestedTag = clean
        localizedContext = null
        if (appContext == null) appContext = app
        initialized = true
        app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LANGUAGE, clean)
            .apply()
        applyDefaultLocale(app, clean)
    }

    /**
     * Оборачивает базовый контекст Activity выбранной локалью до создания ресурсов.
     * Вызывается из `attachBaseContext`, поэтому читает настройку напрямую из SharedPreferences.
     */
    fun wrapContext(base: Context): Context {
        val tag = readTag(base)
        if (tag == TAG_SYSTEM) return base
        val locale = localeForTag(tag)
        applyDefaultLocale(base, tag)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        return base.createConfigurationContext(config)
    }

    fun get(@StringRes id: Int, vararg args: Any): String {
        val context = appContext ?: return ""
        if (LabPrefs.isHideAllStringsEnabled(context)) return ""
        return localized(context).getString(id, *args)
    }

    private fun localized(context: Context): Context {
        val tag = requestedTag
        if (tag == TAG_SYSTEM) return context
        return localizedContext ?: context.createConfigurationContext(
            Configuration(context.resources.configuration).apply {
                setLocale(localeForTag(tag))
            }
        ).also { localizedContext = it }
    }

    private fun readTag(context: Context): String {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_LANGUAGE, TAG_SYSTEM)
            ?: TAG_SYSTEM
        return normalizeTag(raw)
    }

    private fun normalizeTag(tag: String): String = when (tag.trim().lowercase()) {
        TAG_EN, "en-us", "en-gb" -> TAG_EN
        TAG_RU, "ru-ru" -> TAG_RU
        else -> TAG_SYSTEM
    }

    private fun localeForTag(tag: String): Locale = when (tag) {
        TAG_EN -> Locale.ENGLISH
        TAG_RU -> Locale.forLanguageTag("ru")
        else -> Locale.getDefault()
    }

    private fun applyDefaultLocale(context: Context, tag: String) {
        val locale = if (tag == TAG_SYSTEM) systemLocale(context) else localeForTag(tag)
        Locale.setDefault(locale)
    }

    private fun systemLocale(context: Context): Locale {
        val locales = context.resources.configuration.locales
        return if (locales.isEmpty) Locale.getDefault() else locales[0]
    }
}
