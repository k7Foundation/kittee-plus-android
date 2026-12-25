/*
 * Kittee Plus Android client
 * Copyright (C) 2026 Kittee Foundation
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */

package ru.kittee.plus.data

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/** Хранит список инстансов и активный инстанс. */
class InstanceStore(context: Context) {
    private val prefs = context.getSharedPreferences("kittee_instances", Context.MODE_PRIVATE)
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private val officialDefault = AppInstance(
        id = OFFICIAL_INSTANCE_ID,
        name = "Kittee Plus",
        url = OFFICIAL_INSTANCE_URL,
        apiBase = "/api/v1",
        official = true
    )

    fun load(): List<AppInstance> {
        val raw = prefs.getString(KEY_LIST, null)
        val saved = if (raw != null) {
            runCatching { json.decodeFromString<List<AppInstance>>(raw) }.getOrElse { emptyList() }
        } else emptyList()
        val withoutOfficial = saved.filter { it.id != OFFICIAL_INSTANCE_ID }
        val savedOfficial = saved.firstOrNull { it.id == OFFICIAL_INSTANCE_ID }
        val official = officialDefault.copy(kvSupported = savedOfficial?.kvSupported ?: false)
        return listOf(official) + withoutOfficial
    }

    fun save(list: List<AppInstance>, activeId: String) {
        prefs.edit()
            .putString(KEY_LIST, json.encodeToString(list))
            .putString(KEY_ACTIVE, activeId)
            .apply()
    }

    fun activeId(): String = prefs.getString(KEY_ACTIVE, OFFICIAL_INSTANCE_ID) ?: OFFICIAL_INSTANCE_ID

    fun saveActive(id: String) {
        prefs.edit().putString(KEY_ACTIVE, id).apply()
    }

    private companion object {
        const val KEY_LIST = "instances_json"
        const val KEY_ACTIVE = "active_instance"
    }
}

/** Шифрует токены сессий через Android Keystore (AES-256-GCM). */
class SecureTokenStore(context: Context) {
    private val prefs = context.getSharedPreferences("kittee_tokens", Context.MODE_PRIVATE)
    private val keyStore: KeyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }

    fun save(instanceId: String, token: String) {
        runCatching {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
            val iv = cipher.iv
            val encrypted = cipher.doFinal(token.toByteArray(Charsets.UTF_8))
            val payload = Base64.encodeToString(iv, Base64.NO_WRAP) + ":" +
                Base64.encodeToString(encrypted, Base64.NO_WRAP)
            prefs.edit().putString(keyFor(instanceId), payload).apply()
        }
    }

    fun get(instanceId: String): String? {
        val payload = prefs.getString(keyFor(instanceId), null) ?: return null
        return runCatching {
            val parts = payload.split(":")
            if (parts.size != 2) return null
            val iv = Base64.decode(parts[0], Base64.NO_WRAP)
            val encrypted = Base64.decode(parts[1], Base64.NO_WRAP)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
            String(cipher.doFinal(encrypted), Charsets.UTF_8)
        }.getOrNull()
    }

    fun remove(instanceId: String) {
        prefs.edit().remove(keyFor(instanceId)).apply()
    }

    private fun keyFor(instanceId: String) = "token_$instanceId"

    private fun getOrCreateKey(): SecretKey {
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
        )
        return generator.generateKey()
    }

    private companion object {
        const val ANDROID_KEYSTORE = "AndroidKeyStore"
        const val KEY_ALIAS = "kittee_plus_session_key"
        const val TRANSFORMATION = "AES/GCM/NoPadding"
        const val GCM_TAG_BITS = 128
    }
}
