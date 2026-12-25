/*
 * Kittee Plus Android client
 * Copyright (C) 2026 Kittee Foundation
 * SPDX-License-Identifier: AGPL-3.0-or-later
 */

package ru.kittee.plus

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import ru.kittee.plus.data.LegalMeta
import ru.kittee.plus.data.LegalPrefs
import ru.kittee.plus.data.parseLegalMetas

class LegalUpdatesTest {
    private fun privacy(date: String?) = LegalMeta(
        id = "privacy",
        title = "Политика конфиденциальности",
        updatedAt = date
    )

    private fun terms(date: String?) = LegalMeta(
        id = "terms",
        title = "Условия использования",
        updatedAt = date
    )

    @Test
    fun firstRun_remembersDates_butDoesNotShowNotice() {
        val docs = listOf(privacy("2026-12-25"), terms("2026-12-25"))
        val seen = emptyMap<String, String>()

        assertTrue(LegalPrefs.findUpdates(docs, seen).isEmpty())

        val merged = LegalPrefs.mergeBaseline(seen, docs)
        assertEquals(mapOf("privacy" to "2026-12-25", "terms" to "2026-12-25"), merged)
    }

    @Test
    fun sameDates_doNotShowNotice() {
        val docs = listOf(privacy("2026-12-25"), terms("2026-12-25"))
        val seen = mapOf("privacy" to "2026-12-25", "terms" to "2026-12-25")

        assertTrue(LegalPrefs.findUpdates(docs, seen).isEmpty())
        assertEquals(seen, LegalPrefs.mergeBaseline(seen, docs))
    }

    @Test
    fun changedDate_showsOnlyChangedDocument() {
        val docs = listOf(privacy("2027-01-10"), terms("2026-12-25"))
        val seen = mapOf("privacy" to "2026-12-25", "terms" to "2026-12-25")

        val updates = LegalPrefs.findUpdates(docs, seen)
        assertEquals(listOf("privacy"), updates.map { it.id })
        // До подтверждения старая дата остаётся, чтобы оповещение не пропало.
        assertEquals(seen, LegalPrefs.mergeBaseline(seen, docs))
    }

    @Test
    fun bothDocumentsChanged_bothAreReported() {
        val docs = listOf(privacy("2027-01-10"), terms("2027-02-01"))
        val seen = mapOf("privacy" to "2026-12-25", "terms" to "2026-12-25")

        assertEquals(listOf("privacy", "terms"), LegalPrefs.findUpdates(docs, seen).map { it.id })
    }

    @Test
    fun newDocument_isRememberedSilently() {
        val docs = listOf(privacy("2026-12-25"), terms("2026-12-25"))
        val seen = mapOf("privacy" to "2026-12-25")

        assertTrue(LegalPrefs.findUpdates(docs, seen).isEmpty())
        val merged = LegalPrefs.mergeBaseline(seen, docs)
        assertEquals(mapOf("privacy" to "2026-12-25", "terms" to "2026-12-25"), merged)
    }

    @Test
    fun documentWithoutDate_isIgnored() {
        val docs = listOf(privacy(null), terms(" "))
        val seen = mapOf("privacy" to "2026-12-25", "terms" to "2026-12-25")

        assertTrue(LegalPrefs.findUpdates(docs, seen).isEmpty())
        assertTrue(LegalPrefs.currentDates(docs).isEmpty())
    }

    @Test
    fun parseLegalMetas_readsMapResponse() {
        val root = Json.parseToJsonElement(
            """
            {
              "privacy": {
                "title": "Политика конфиденциальности",
                "updated_at": "2026-12-25",
                "url": "/api/v1/legal/privacy"
              },
              "terms": {
                "title": "Условия использования",
                "updated_at": "2026-12-25",
                "url": "/api/v1/legal/terms"
              }
            }
            """.trimIndent()
        )

        val docs = parseLegalMetas(root)
        assertEquals(listOf("privacy", "terms"), docs.map { it.id })
        assertEquals("2026-12-25", docs.first { it.id == "privacy" }.updatedAt)
        assertEquals("Условия использования", docs.first { it.id == "terms" }.title)
    }

    @Test
    fun parseLegalMetas_readsDocumentsArray() {
        val root = Json.parseToJsonElement(
            """
            {
              "documents": [
                {
                  "id": "privacy",
                  "title": "Политика конфиденциальности",
                  "format": "markdown",
                  "updated_at": "2027-01-01",
                  "url": "/api/v1/legal/privacy"
                }
              ]
            }
            """.trimIndent()
        )

        val docs = parseLegalMetas(root)
        assertEquals(1, docs.size)
        assertEquals("privacy", docs.first().id)
        assertEquals("2027-01-01", docs.first().updatedAt)
        assertFalse(docs.first().title.isBlank())
    }
}
