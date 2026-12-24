package org.fossify.home.models

import org.fossify.home.helpers.sectionLetter
import org.fossify.home.helpers.sectionStarts
import org.junit.Assert.assertEquals
import org.junit.Test

class AlphabetTest {
    @Test
    fun indexUsesFirstOccurrenceAfterGroupingSymbolsAndNumbers() {
        val letters = listOf("Zebra", "2FA", " Notes", "news", "!", "apple", "ß", "").map(::sectionLetter).sorted()
        assertEquals(mapOf('#' to 0, 'A' to 4, 'N' to 5, 'Z' to 7), sectionStarts(letters))
    }
}
