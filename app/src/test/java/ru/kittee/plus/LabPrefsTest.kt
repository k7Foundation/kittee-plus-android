/*
 * Kittee Plus Android client
 * Copyright (C) 2026 Kittee Foundation
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */

package ru.kittee.plus

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.kittee.plus.data.LabPrefs

class LabPrefsTest {
    private val fourGb = 4L * 1024 * 1024 * 1024 // 4 ГБ ОЗУ: 3D-эмодзи недоступны
    private val sixGb = 6L * 1024 * 1024 * 1024 // 6 ГБ: доступны вручную, по умолчанию выключены
    private val eightGb = 8L * 1024 * 1024 * 1024 // 8 ГБ: включены по умолчанию

    @Test
    fun fourGbDevice_neverGets3DEmoji() {
        assertFalse(LabPrefs.canUseThreeDEmoji(fourGb, lowRam = false))
        assertFalse(LabPrefs.resolveThreeDEmoji(fourGb, lowRam = false, override = null))
        // Даже если в настройках осталось true от другого устройства/сборки.
        assertFalse(LabPrefs.resolveThreeDEmoji(fourGb, lowRam = false, override = true))
    }

    @Test
    fun lowRamDevice_neverGets3DEmoji() {
        assertFalse(LabPrefs.canUseThreeDEmoji(eightGb, lowRam = true))
        assertFalse(LabPrefs.resolveThreeDEmoji(eightGb, lowRam = true, override = true))
    }

    @Test
    fun sixGbDevice_defaultOff_butCanBeEnabledInLab() {
        assertTrue(LabPrefs.canUseThreeDEmoji(sixGb, lowRam = false))
        assertFalse(LabPrefs.isEightGbPlus(sixGb))
        assertFalse(LabPrefs.resolveThreeDEmoji(sixGb, lowRam = false, override = null))
        assertTrue(LabPrefs.resolveThreeDEmoji(sixGb, lowRam = false, override = true))
        assertFalse(LabPrefs.resolveThreeDEmoji(sixGb, lowRam = false, override = false))
    }

    @Test
    fun eightGbDevice_defaultOn_andCanBeDisabledInLab() {
        assertTrue(LabPrefs.canUseThreeDEmoji(eightGb, lowRam = false))
        assertTrue(LabPrefs.isEightGbPlus(eightGb))
        assertTrue(LabPrefs.resolveThreeDEmoji(eightGb, lowRam = false, override = null))
        assertFalse(LabPrefs.resolveThreeDEmoji(eightGb, lowRam = false, override = false))
    }

    @Test
    fun realWorldReportedRamValues() {
        // 8-гигабайтный телефон сообщает меньше 8 GiB из-за резерва ядра.
        val eightGbReported = 7_400_000_000L
        val sixGbReported = 5_600_000_000L
        val fourGbReported = 3_700_000_000L
        assertTrue(LabPrefs.resolveThreeDEmoji(eightGbReported, lowRam = false, override = null))
        assertFalse(LabPrefs.resolveThreeDEmoji(sixGbReported, lowRam = false, override = null))
        assertTrue(LabPrefs.resolveThreeDEmoji(sixGbReported, lowRam = false, override = true))
        assertFalse(LabPrefs.resolveThreeDEmoji(fourGbReported, lowRam = false, override = true))
    }
}
