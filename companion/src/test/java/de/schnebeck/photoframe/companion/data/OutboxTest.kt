// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.companion.data

import android.content.Context
import io.mockk.every
import io.mockk.mockk
import java.io.File
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

class OutboxTest {
    @TempDir
    lateinit var directory: File

    private val context = mockk<Context> { every { noBackupFilesDir } answers { directory } }

    private fun prepared(name: String, time: Long) = File(directory, name).apply {
        writeText(name)
        setLastModified(time)
    }

    @Test
    fun `photos leave in the order in which they came`() {
        val outbox = Outbox(context)
        val second = outbox.add("frame", prepared("b", 20_000), isShownAtOnce = true)
        val first = outbox.add("frame", prepared("a", 10_000), isShownAtOnce = false)
        val item = requireNotNull(outbox.next("frame"))
        assertEquals(first, item.name)
        assertFalse(item.isShownAtOnce)
        assertEquals("a", item.file.readText())
        outbox.onSent(item)
        val last = requireNotNull(outbox.next("frame"))
        assertEquals(second, last.name)
        assertTrue(last.isShownAtOnce)
    }

    @Test
    fun `a video keeps its kind`() {
        val outbox = Outbox(context)
        val name = outbox.add("frame", prepared("copy.mp4", 10_000), isShownAtOnce = true)
        assertTrue(name.endsWith(".mp4"))
        val item = requireNotNull(outbox.next("frame"))
        assertEquals(name, item.name)
        assertTrue(item.isShownAtOnce)
        outbox.onSent(item)
        assertTrue(outbox.add("frame", prepared("copy.jpg", 10_000), isShownAtOnce = false).endsWith(".jpg"))
    }

    @Test
    fun `waiting photos survive the end of the app`() {
        Outbox(context).add("frame", prepared("a", 10_000), isShownAtOnce = false)
        val outbox = Outbox(context)
        assertEquals(mapOf("frame" to 1), outbox.waiting.value)
        outbox.clear("frame")
        assertEquals(emptyMap<String, Int>(), outbox.waiting.value)
        assertNull(outbox.next("frame"))
    }

    @Test
    fun `only the latest announcement waits for its reply`() {
        val outbox = Outbox(context)
        val first = Announcement("frame", "a.jpg", "1.json", time = 1)
        val second = first.copy(photo = "b.jpg", commandFile = "2.json")
        outbox.onAnnounced(first)
        outbox.onAnnounced(second)
        outbox.onAnswered(first)
        assertEquals(second, outbox.announced.value)
        outbox.onAnswered(second)
        assertNull(outbox.announced.value)
    }

    @Test
    fun `a new photo clears the problem of an earlier one`() {
        val outbox = Outbox(context)
        outbox.onProblem(SendProblem.CLOUD_FULL)
        outbox.add("frame", prepared("a", 10_000), isShownAtOnce = false)
        assertNull(outbox.problem.value)
    }
}
