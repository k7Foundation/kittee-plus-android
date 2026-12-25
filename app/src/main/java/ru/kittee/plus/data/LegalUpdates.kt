/*
 * Kittee Plus Android client
 * Copyright (C) 2026 Kittee Foundation
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */

package ru.kittee.plus.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

/**
 * Разбор ответа `GET /api/v1/legal`.
 *
 * Сервер отдаёт либо объект-карту `{ "privacy": {...}, "terms": {...} }`,
 * либо массив/объект со списком документов (`documents`, `items`, ...).
 * Поддерживаем оба варианта, чтобы экран документов и проверка обновлений
 * работали с любыми версиями инстанса.
 */
fun parseLegalMetas(root: JsonElement): List<LegalMeta> {
    val json = Json { ignoreUnknownKeys = true; explicitNulls = false; isLenient = true }

    if (root is JsonObject) {
        val fromMap = root.mapNotNull { (key, value) ->
            val obj = value as? JsonObject ?: return@mapNotNull null
            val looksLikeDocument = obj.containsKey("title") ||
                obj.containsKey("updated_at") ||
                obj.containsKey("url")
            if (!looksLikeDocument) return@mapNotNull null
            val meta = runCatching { json.decodeFromJsonElement(LegalMeta.serializer(), obj) }.getOrNull()
                ?: return@mapNotNull null
            if (meta.id.isBlank()) meta.copy(id = key) else meta
        }
        if (fromMap.isNotEmpty()) return fromMap
    }

    val list: List<JsonElement> = when (root) {
        is JsonArray -> root
        is JsonObject -> {
            val preferred = listOf("documents", "items", "legal", "docs")
                .firstNotNullOfOrNull { key -> root[key] as? JsonArray }
            preferred ?: JsonArray(emptyList())
        }
        else -> JsonArray(emptyList())
    }
    return list.mapNotNull { element ->
        val obj = element as? JsonObject ?: return@mapNotNull null
        runCatching { json.decodeFromJsonElement(LegalMeta.serializer(), obj) }.getOrNull()
    }.filter { it.id.isNotBlank() }
}

/**
 * Локальные отметки об ознакомлении с правовыми документами инстанса.
 *
 * Для каждого инстанса и документа хранится дата `updated_at`, которую
 * пользователь уже видел. Если сервер вернул другую дату — показываем
 * оповещение; отметка обновляется только после того, как пользователь
 * закрыл оповещение или открыл документы.
 */
object LegalPrefs {
    const val PREFS_NAME = "kittee_legal_updates"

    private fun prefs(context: Context): SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun key(instanceId: String, docId: String): String = "seen_${instanceId}_$docId"

    fun loadSeen(context: Context, instanceId: String, docs: List<LegalMeta>): Map<String, String> {
        val p = prefs(context)
        val result = linkedMapOf<String, String>()
        docs.forEach { doc ->
            if (doc.id.isBlank()) return@forEach
            val value = p.getString(key(instanceId, doc.id), null)
            if (!value.isNullOrBlank()) result[doc.id] = value
        }
        return result
    }

    fun saveSeen(context: Context, instanceId: String, dates: Map<String, String>) {
        if (dates.isEmpty()) return
        val editor = prefs(context).edit()
        dates.forEach { (docId, date) ->
            if (docId.isNotBlank() && date.isNotBlank()) {
                editor.putString(key(instanceId, docId), date)
            }
        }
        editor.apply()
    }

    // Чистые функции без Android-зависимостей — покрыты юнит-тестами.

    /** Актуальные даты обновления документов: `id -> updated_at`. */
    fun currentDates(docs: List<LegalMeta>): Map<String, String> {
        val result = linkedMapOf<String, String>()
        docs.forEach { doc ->
            val date = doc.updatedAt?.takeIf { it.isNotBlank() } ?: return@forEach
            if (doc.id.isNotBlank()) result[doc.id] = date
        }
        return result
    }

    /**
     * Документы, которые изменились после сохранённой отметки.
     * Новый документ без сохранённой даты не считается изменением:
     * для него просто запоминается текущая дата.
     */
    fun findUpdates(docs: List<LegalMeta>, seen: Map<String, String>): List<LegalMeta> =
        docs.filter { doc ->
            val date = doc.updatedAt?.takeIf { it.isNotBlank() } ?: return@filter false
            val old = seen[doc.id]?.takeIf { it.isNotBlank() } ?: return@filter false
            old != date
        }

    /** Добавляет в сохранённые отметки даты документов, которых там ещё нет. */
    fun mergeBaseline(seen: Map<String, String>, docs: List<LegalMeta>): Map<String, String> {
        val result = seen.toMutableMap()
        currentDates(docs).forEach { (docId, date) -> result.putIfAbsent(docId, date) }
        return result
    }
}
