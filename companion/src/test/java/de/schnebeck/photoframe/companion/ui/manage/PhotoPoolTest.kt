// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.companion.ui.manage

import de.schnebeck.photoframe.companion.data.FrameChannel
import de.schnebeck.photoframe.companion.ui.frame.RemoteControl
import de.schnebeck.photoframe.link.Catalog
import de.schnebeck.photoframe.link.CatalogPhoto
import de.schnebeck.photoframe.link.FrameCommand
import de.schnebeck.photoframe.link.LinkLayout
import de.schnebeck.photoframe.link.Outcome
import de.schnebeck.photoframe.link.Reply
import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PhotoPoolTest {
    private val channel = mockk<FrameChannel>()
    private val commands = mutableListOf<FrameCommand>()
    private val fromAccount = CatalogPhoto("1.jpg", "/Photos/a.jpg", "/Photos")
    private val fromAnna = CatalogPhoto("2.jpg", "/Stico-Photoframe/x.jpg", "/Stico-Photoframe", sender = "Anna")
    private val catalog = Catalog(listOf(fromAccount, fromAnna))

    private fun TestScope.pool(answer: Reply?): PhotoPool {
        coEvery { channel.run(capture(commands), any()) } returns answer
        coEvery { channel.catalog() } returns catalog
        return PhotoPool(this, channel, RemoteControl(this, channel)).also {
            it.load()
            runCurrent()
        }
    }

    @Test
    fun `only photos of clients can be deleted`() = runTest {
        val pool = pool(Reply(Outcome.DONE))
        val both = catalog.photos
        assertTrue(PoolAction.DELETE in PoolAction.forPhotos(PoolView.ALL, both))
        assertTrue(PoolAction.DELETE !in PoolAction.forPhotos(PoolView.ALL, listOf(fromAccount)))
        pool.perform(PoolAction.DELETE, both)
        assertEquals(listOf(fromAccount), pool.catalog.value?.photos)
        assertEquals(listOf(fromAnna), pool.catalog.value?.deleted)
        runCurrent()
        assertEquals(listOf<FrameCommand>(FrameCommand.DeletePhotos(setOf("2.jpg"))), commands)
        advanceUntilIdle()
    }

    @Test
    fun `an outdated catalogue does not undo a change`() = runTest {
        val pool = pool(Reply(Outcome.DONE))
        pool.perform(PoolAction.HIDE, listOf(fromAccount))
        runCurrent()
        pool.load()
        advanceTimeBy(1_000)
        assertEquals(listOf(fromAccount), pool.catalog.value?.hidden)
        advanceUntilIdle()
        assertEquals(catalog, pool.catalog.value)
    }

    @Test
    fun `a refused change returns to what the frame knows`() = runTest {
        val pool = pool(Reply(Outcome.NOT_ALLOWED))
        pool.perform(PoolAction.ADD_FAVORITE, catalog.photos)
        assertTrue(pool.catalog.value!!.photosOf(PoolView.FAVORITES).size == 2)
        advanceUntilIdle()
        assertEquals(catalog, pool.catalog.value)
    }

    @Test
    fun `large selections travel in parts`() = runTest {
        val pool = pool(Reply(Outcome.DONE))
        val many = List(LinkLayout.MAX_PHOTOS_AT_ONCE + 1) { CatalogPhoto("$it.jpg", "/P/$it.jpg", "/P") }
        pool.perform(PoolAction.HIDE, many)
        advanceUntilIdle()
        assertEquals(listOf(LinkLayout.MAX_PHOTOS_AT_ONCE, 1), commands.map { (it as FrameCommand.SetHidden).ids.size })
    }

    @Test
    fun `every action finds its way back`() {
        val ids = setOf("1.jpg", "2.jpg")
        val hidden = catalog.after(PoolAction.HIDE, ids)
        assertTrue(hidden.photos.isEmpty())
        assertEquals(catalog, hidden.after(PoolAction.SHOW_AGAIN, ids))
        val deleted = catalog.after(PoolAction.DELETE, ids)
        assertEquals(catalog.photos, deleted.photosOf(PoolView.DELETED))
        assertEquals(catalog, deleted.after(PoolAction.RESTORE, ids))
    }
}
