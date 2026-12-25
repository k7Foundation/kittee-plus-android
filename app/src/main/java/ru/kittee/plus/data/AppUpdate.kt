/*
 * Kittee Plus Android client
 * Copyright (C) 2026 Kittee Foundation
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */

package ru.kittee.plus.data

/** Публичный релиз клиента на GitHub, полученный из GitHub Releases API. */
data class AppRelease(
    val tag: String,
    val htmlUrl: String,
    val apkUrl: String? = null,
    val publishedAt: String? = null
)
