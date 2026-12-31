/*
 * Kittee Plus Android client
 * Copyright (C) 2026 Kittee Foundation
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */

package ru.kittee.plus

import org.junit.Assert.assertEquals
import org.junit.Test
import ru.kittee.plus.data.LaunchScreen
import ru.kittee.plus.data.launchScreen

class LaunchExperienceTest {
    @Test
    fun freshInstallAndDeferredLoginShowSetup() {
        assertEquals(LaunchScreen.SETUP, launchScreen(1, 1, null, null))
        assertEquals(LaunchScreen.SETUP, launchScreen(1, 2, 1, null))
    }

    @Test
    fun reinstallWithRestoredPreferencesShowsSetup() {
        assertEquals(LaunchScreen.SETUP, launchScreen(100, 100, 5, 6))
    }

    @Test
    fun existingUserSeesEachUpdateOnce() {
        assertEquals(LaunchScreen.UPDATED, launchScreen(1, 2, null, null))
        assertEquals(LaunchScreen.NONE, launchScreen(1, 2, 1, 2))
        assertEquals(LaunchScreen.UPDATED, launchScreen(1, 3, 1, 2))
        assertEquals(LaunchScreen.NONE, launchScreen(1, 3, 1, 3))
    }
}
