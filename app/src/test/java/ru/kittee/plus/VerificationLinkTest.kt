/*
 * Kittee Plus Android client
 * Copyright (C) 2026 Kittee Foundation
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */

package ru.kittee.plus

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import ru.kittee.plus.data.AppInstance
import ru.kittee.plus.data.OFFICIAL_INSTANCE_URL
import ru.kittee.plus.data.verificationTokenFor

class VerificationLinkTest {
    private val official = AppInstance()
    private val custom = AppInstance(id = "custom", url = "https://example.org:8443", official = false)

    @Test
    fun acceptsOnlyTheSelectedServer() {
        val link = "$OFFICIAL_INSTANCE_URL/verify?token=a%2Bb"
        assertEquals("a+b", official.verificationTokenFor(link))
        assertNull(custom.verificationTokenFor(link))
        assertEquals("abc", custom.verificationTokenFor("https://example.org:8443/verify?token=abc"))
    }

    @Test
    fun rejectsAmbiguousOrMismatchedLinks() {
        listOf(
            "http://example.org:8443/verify?token=x",
            "https://example.org/verify?token=x",
            "https://example.org.evil.test:8443/verify?token=x",
            "https://example.org:8443/verify-extra?token=x",
            "https://example.org:8443/verify?token=",
            "https://example.org:8443/verify?token=x&token=y"
        ).forEach { assertNull(custom.verificationTokenFor(it)) }
    }

    @Test
    fun legacyLinksAreBoundToTheOfficialServer() {
        val link = "kitteeplus://verify?token=abc"
        assertEquals("abc", official.verificationTokenFor(link))
        assertNull(custom.copy(official = true).verificationTokenFor(link))
        assertNull(official.copy(url = "https://example.org").verificationTokenFor(link))
    }
}
