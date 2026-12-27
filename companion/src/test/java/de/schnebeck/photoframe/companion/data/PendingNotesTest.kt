// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.companion.data

import java.io.File
import java.time.Instant
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

class PendingNotesTest {
    @TempDir
    lateinit var directory: File

    private fun open() = PendingNotes(File(directory, "notes.json"))

    @Test
    fun `notes on their way survive the end of the app`() = runTest {
        assertTrue(open().of("a").first().isEmpty())
        open().add(PendingNote("a", "1", "First\nline"))
        open().add(PendingNote("b", "2", "Other frame"))
        open().add(PendingNote("a", "3", "Third"))
        assertEquals(listOf("Third", "First\nline"), open().of("a").first().map { it.text })
    }

    @Test
    fun `only the notes of one frame are removed`() = runTest {
        val notes = open()
        listOf("a" to "1", "a" to "2", "b" to "1").forEach { (frame, id) -> notes.add(PendingNote(frame, id, id)) }
        notes.remove("a", setOf("1"))
        assertEquals(listOf("2"), notes.of("a").first().map { it.id })
        notes.clear("a")
        assertTrue(notes.of("a").first().isEmpty())
        assertEquals(listOf("1"), open().of("b").first().map { it.id })
    }

    @Test
    fun `an arrived note stays with its time`() = runTest {
        open().add(PendingNote("a", "1", "First"))
        open().add(PendingNote("b", "1", "Other frame"))
        open().arrive("a", "1", Instant.ofEpochSecond(10))
        assertEquals(10L, open().of("a").first().single().arrivedAt)
        assertEquals(null, open().of("b").first().single().arrivedAt)
    }

    @Test
    fun `an unreadable file does not stop the app`() = runTest {
        File(directory, "notes.json").writeText("rubbish")
        assertTrue(open().of("a").first().isEmpty())
    }
}
