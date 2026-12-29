// SPDX-FileCopyrightText: (C) 2026 Thorsten Schnebeck <thorsten.schnebeck@gmx.net>
// SPDX-License-Identifier: GPL-3.0-or-later
// Producer: thorsten.schnebeck@gmx.net
// Generator: Claude Opus 5.6

package de.schnebeck.photoframe.companion

import java.io.File
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

/** The privacy policy promises that the app talks to no other server than the cloud of the frame. */
class OnlyOwnCloudTest {
    /** The source code, which the user opens in the browser. */
    private val links = setOf("github.com")

    /** Names of XML vocabularies begin with http and are no addresses. */
    @Test
    fun `the code names no other server`() {
        val files = listOf("src/main/java", "../core/src/main/java")
            .flatMap { File(it).walkTopDown().filter { file -> file.extension == "kt" } }
        val hosts = files.flatMap { file ->
            Regex("https://([a-z0-9.-]+)").findAll(file.readText()).map { it.groupValues[1] }
        }
        assertEquals(links, hosts.toSet())
    }
}
