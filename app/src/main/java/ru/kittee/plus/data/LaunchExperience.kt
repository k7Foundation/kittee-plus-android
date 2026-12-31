/*
 * Kittee Plus Android client
 * Copyright (C) 2026 Kittee Foundation
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */

package ru.kittee.plus.data

import android.content.Context

internal enum class LaunchScreen { SETUP, UPDATED, NONE }

internal fun launchScreen(
    installed: Long,
    updated: Long,
    knownInstall: Long?,
    lastSeen: Long?
): LaunchScreen = when {
    // Migrate installations from before this preference existed.
    knownInstall == null && updated > installed -> LaunchScreen.UPDATED
    knownInstall != installed || lastSeen == null -> LaunchScreen.SETUP
    lastSeen != updated -> LaunchScreen.UPDATED
    else -> LaunchScreen.NONE
}

/** Acknowledgement belongs to the installation, not the current server or account. */
internal class LaunchExperience(context: Context) {
    private val prefs = AppSettings.prefs(context)
    private val info = context.packageManager.getPackageInfo(context.packageName, 0)
    private val installed = info.firstInstallTime
    private val updated = info.lastUpdateTime
    private val knownInstall = prefs.getLong("known_install_time", -1L).takeIf { it >= 0 }
    private val lastSeen = prefs.getLong("acknowledged_update_time", -1L).takeIf { it >= 0 }
    val screen = launchScreen(installed, updated, knownInstall, lastSeen)

    init {
        // An upgrade before the very first login must still lead to setup.
        if (screen == LaunchScreen.SETUP && installed != knownInstall) {
            prefs.edit().putLong("known_install_time", installed).remove("acknowledged_update_time").apply()
        }
    }

    fun finish() {
        prefs.edit()
            .putLong("known_install_time", installed)
            .putLong("acknowledged_update_time", updated)
            .apply()
    }
}
