/*
 * Kittee Plus Android client
 * Copyright (C) 2026 Kittee Foundation
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */

package ru.kittee.plus

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.kittee.plus.data.LabPrefs
import ru.kittee.plus.data.LabPrefs.EmojiMode

class LabPrefsTest {
    private val fourGb = 4L * 1024 * 1024 * 1024
    private val sixGb = 6L * 1024 * 1024 * 1024
    private val eightGb = 8L * 1024 * 1024 * 1024

    @Test
    fun watchNeedsExplicitConsentEvenWithRestoredPhonePreferences() {
        assertTrue(LabPrefs.isWatchExperiment(fourGb))
        assertEquals(EmojiMode.COLOR, LabPrefs.emojiMode(fourGb, true, false))
        assertEquals(EmojiMode.WATCH, LabPrefs.emojiMode(fourGb, null, true))
        assertEquals(EmojiMode.COLOR, LabPrefs.emojiMode(0L, true, true))
    }

    @Test
    fun phoneStartsAtSixGb() {
        assertFalse(LabPrefs.isWatchExperiment(sixGb))
        assertEquals(EmojiMode.PHONE, LabPrefs.emojiMode(sixGb, null, false))
        assertEquals(EmojiMode.PHONE, LabPrefs.emojiMode(eightGb, true, false))
        assertEquals(EmojiMode.COLOR, LabPrefs.emojiMode(sixGb, false, true))
    }

    @Test
    fun reportedMemoryAccountsForHardwareReservations() {
        assertEquals(EmojiMode.COLOR, LabPrefs.emojiMode(3_700_000_000L, null, false))
        assertEquals(EmojiMode.WATCH, LabPrefs.emojiMode(3_700_000_000L, null, true))
        assertEquals(EmojiMode.PHONE, LabPrefs.emojiMode(5_600_000_000L, null, false))
        assertEquals(EmojiMode.PHONE, LabPrefs.emojiMode(7_400_000_000L, null, false))
    }
}
