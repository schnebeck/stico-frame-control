// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.companion.data

import de.schnebeck.photoframe.data.net.HttpStatusException
import de.schnebeck.photoframe.link.DavFolder
import de.schnebeck.photoframe.link.DavItem
import de.schnebeck.photoframe.link.DavListing
import de.schnebeck.photoframe.link.FrameCommand
import de.schnebeck.photoframe.link.LinkJson
import de.schnebeck.photoframe.link.LinkLayout
import de.schnebeck.photoframe.link.Outcome
import de.schnebeck.photoframe.link.Reply
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import io.mockk.slot
import java.time.Instant
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertThrows
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FrameChannelTest {
    private val folder = mockk<DavFolder>(relaxed = true)
    private val channel = FrameChannel(folder) { error("No catalogue in this test") }

    @Test
    fun `the reply belongs to the command and disappears after reading`() = runTest {
        val posted = slot<String>()
        coEvery { folder.writeText(capture(posted), any()) } returns Unit
        val done = LinkJson.encode(Reply.serializer(), Reply(Outcome.DONE))
        coEvery { folder.readText(any(), any()) } throws HttpStatusException(404) andThen done
        val reply = channel.run(FrameCommand.ListFolders(""))
        assertEquals(Outcome.DONE, reply?.outcome)
        val path = posted.captured.replace("commands/", "replies/")
        coVerify(exactly = 2) { folder.readText(path, any()) }
        coVerify(exactly = 1) { folder.discard(path) }
    }

    @Test
    fun `only a command that loses its meaning is taken back`() = runTest {
        coEvery { folder.readText(any(), any()) } throws HttpStatusException(404)
        assertNull(channel.run(FrameCommand.SetFavorites(setOf("a"), true), 5.seconds))
        coVerify(exactly = 0) { folder.discard(any()) }
        assertNull(channel.run(FrameCommand.ShowPhoto("a"), 5.seconds))
        coVerify(exactly = 1) { folder.discard(match { it.startsWith("commands/") }) }
    }

    @Test
    fun `any answer to a greeting is a sign of life`() = runTest {
        val failed = LinkJson.encode(Reply.serializer(), Reply(Outcome.FAILED))
        coEvery { folder.readText(any(), any()) } returns failed
        assertTrue(channel.greet())
        coVerify(exactly = 0) { folder.discard(match { it.startsWith("commands/") }) }
    }

    @Test
    fun `a greeting without an answer does not stay in the cloud`() = runTest {
        coEvery { folder.readText(any(), any()) } throws HttpStatusException(404)
        assertFalse(channel.greet(5.seconds))
        coVerify(exactly = 1) { folder.discard(match { it.startsWith("commands/") }) }
        val greeting = launch { channel.greet() }
        runCurrent()
        greeting.cancelAndJoin()
        coVerify(exactly = 2) { folder.discard(match { it.startsWith("commands/") }) }
    }

    @Test
    fun `commands wait in the order in which they were left`() = runTest {
        val names = List(2) { LinkLayout.newCommandFile(it.toLong()) }
        val items = (names.reversed() + "other.txt").map { DavItem(it, null, isFolder = false, modified = null) }
        coEvery { folder.list("commands") } returns DavListing(items, Instant.EPOCH)
        assertEquals(names, channel.waitingCommands())
        val command = FrameCommand.SetHidden(setOf("a"), true)
        val text = LinkJson.encode(FrameCommand.serializer(), command)
        coEvery { folder.readText("commands/${names[0]}", any()) } returns text
        coEvery { folder.readText("commands/${names[1]}", any()) } throws HttpStatusException(404)
        assertEquals(command, channel.command(names[0]))
        assertNull(channel.command(names[1]))
    }

    @Test
    fun `a refusal ends the waiting`() {
        coEvery { folder.readText(any(), any()) } throws HttpStatusException(401)
        assertThrows(HttpStatusException::class.java) {
            runBlocking { channel.run(FrameCommand.ListFolders("")) }
        }
    }
}
