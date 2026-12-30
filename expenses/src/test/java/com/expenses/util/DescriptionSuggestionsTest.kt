package com.expenses.util

import org.junit.Assert.assertEquals
import org.junit.Test

class DescriptionSuggestionsTest {

    private val history = listOf(
        "Dental Hygienist",
        "Coffee",
        "Kebab",
        "Mango shakes",
        "coffee", // case variant further down the history
        "Bank statement",
    )

    @Test
    fun `empty input offers the most used entries in history order`() {
        assertEquals(
            listOf("Dental Hygienist", "Coffee", "Kebab", "Mango shakes", "Bank statement"),
            filterDescriptionSuggestions(history, "")
        )
    }

    @Test
    fun `matches case-insensitively anywhere in the text`() {
        assertEquals(listOf("Coffee"), filterDescriptionSuggestions(history, "coff"))
        assertEquals(listOf("Dental Hygienist"), filterDescriptionSuggestions(history, "HYGIEN"))
    }

    @Test
    fun `hides the exact text already typed`() {
        assertEquals(emptyList<String>(), filterDescriptionSuggestions(history, "Coffee"))
    }

    @Test
    fun `deduplicates case variants keeping the first`() {
        assertEquals(listOf("Coffee"), filterDescriptionSuggestions(history, "coffee".dropLast(1)))
    }

    @Test
    fun `respects the limit`() {
        assertEquals(2, filterDescriptionSuggestions(history, "", limit = 2).size)
        assertEquals(emptyList<String>(), filterDescriptionSuggestions(history, "", limit = 0))
    }

    @Test
    fun `blank history entries are ignored`() {
        assertEquals(
            listOf("Coffee"),
            filterDescriptionSuggestions(listOf("", "  ", "Coffee"), "")
        )
    }

    @Test
    fun `no match returns empty`() {
        assertEquals(emptyList<String>(), filterDescriptionSuggestions(history, "zzz"))
    }
}
