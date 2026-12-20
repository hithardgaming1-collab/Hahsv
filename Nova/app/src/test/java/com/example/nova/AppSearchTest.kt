package com.example.nova

import com.example.nova.launcher.AppSearch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AppSearchTest {
    private val apps = listOf("Camera", "Calculator", "Chrome", "Clock", "YouTube Music", "Spotify", "WhatsApp", "Files")

    private fun find(q: String) = AppSearch.filter(apps, q) { it }

    @Test
    fun blankQueryReturnsEverything() {
        assertEquals(apps, find(""))
        assertEquals(apps, find("   "))
    }

    @Test
    fun prefixMatchesComeFirstAndSortByName() {
        assertEquals(listOf("Calculator", "Camera"), find("ca"))
    }

    @Test
    fun exactNameBeatsEverythingElse() {
        assertEquals("Clock", find("clock").first())
    }

    @Test
    fun anyWordInTheNameMatches() {
        assertEquals("YouTube Music", find("music").first())
    }

    @Test
    fun initialsMatch() {
        assertEquals("YouTube Music", find("ym").first())
    }

    @Test
    fun lettersInOrderMatch() {
        assertEquals("Spotify", find("spty").first())
    }

    @Test
    fun oneTypoIsForgiven() {
        assertEquals("Spotify", find("spotofy").first())
        assertEquals("WhatsApp", find("whatsap").first())
    }

    @Test
    fun noMatchGivesEmptyList() {
        assertTrue(find("zzzzzz").isEmpty())
    }

    @Test
    fun caseAndPunctuationDoNotMatter() {
        assertEquals("WhatsApp", find("WHATS-APP").first())
    }
}
