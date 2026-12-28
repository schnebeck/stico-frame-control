// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.companion.data

import de.schnebeck.photoframe.link.FrameCommand
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.JsonObject
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class WaitingChangesTest {
    private val channel = mockk<FrameChannel>()
    private val waiting = WaitingChanges(channel)

    private fun leave(vararg commands: Pair<String, FrameCommand>) {
        coEvery { channel.waitingCommands() } returns commands.map { it.first }
        for ((name, command) in commands) {
            coEvery { channel.command(name) } returns command
        }
    }

    @Test
    fun `only what takes effect later counts as a waiting change`() = runTest {
        leave("1" to FrameCommand.ShowPhoto("a"), "2" to FrameCommand.LeaveNote("b", "Text"))
        waiting.look()
        assertTrue(waiting.isEmpty)
        leave("3" to FrameCommand.SetHidden(setOf("a"), true))
        waiting.look()
        assertFalse(waiting.isEmpty)
        assertEquals(JsonObject(emptyMap()), waiting.settings)
    }

    @Test
    fun `a waiting command is read only once`() = runTest {
        leave("1" to FrameCommand.SetHidden(setOf("a"), true))
        repeat(3) { waiting.look() }
        coVerify(exactly = 1) { channel.command("1") }
    }

    @Test
    fun `a command that disappears during the look does not wait`() = runTest {
        coEvery { channel.waitingCommands() } returns listOf("1")
        coEvery { channel.command("1") } returns null
        waiting.look()
        assertTrue(waiting.isEmpty)
    }
}
