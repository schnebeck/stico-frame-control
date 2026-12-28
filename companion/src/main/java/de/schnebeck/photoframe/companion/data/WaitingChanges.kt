// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.companion.data

import de.schnebeck.photoframe.link.FrameCommand
import de.schnebeck.photoframe.link.SettingsPatch
import kotlinx.serialization.json.JsonObject

/**
 * Changes of this device that lie in the cloud until the frame fetches them. The cloud itself is the
 * memory for them, so they are known again after a restart of the app.
 */
class WaitingChanges(private val channel: FrameChannel) {
    private var current = emptyMap<String, FrameCommand>()
    private var before = emptyMap<String, FrameCommand>()

    /** Whether the frame still has to fetch a change. Notes have a sign of their own. */
    val isEmpty: Boolean
        get() = current.values.none { it.validity == null && it !is FrameCommand.LeaveNote }

    /**
     * Settings that the state of the frame may not contain yet. Between fetching a change and writing
     * the new state the frame needs a few seconds, so a change counts for one more look.
     */
    val settings: JsonObject
        get() = (before + current).toSortedMap().values
            .filterIsInstance<FrameCommand.ChangeSettings>()
            .fold(JsonObject(emptyMap())) { sum, command -> SettingsPatch.merge(sum, command.changes) }

    /** Reads each command only once. */
    suspend fun look() {
        val known = current
        val found = LinkedHashMap<String, FrameCommand>()
        for (name in channel.waitingCommands()) {
            val command = known[name] ?: channel.command(name)
            if (command != null) {
                found[name] = command
            }
        }
        before = known
        current = found
    }
}
