package com.expenses.util

/**
 * Suggestions for the description field, drawn from previously used
 * descriptions so recurring entries (e.g. "Dental Hygienist") are repeated
 * consistently instead of retyped with variations.
 *
 * - matches case-insensitively anywhere in the description
 * - hides the exact text already typed (nothing to complete)
 * - de-duplicates case variants, keeping the most-used spelling first
 *   (the history arrives ordered by usage)
 * - an empty input offers the most-used entries
 */
fun filterDescriptionSuggestions(
    history: List<String>,
    input: String,
    limit: Int = 5
): List<String> {
    if (limit <= 0) return emptyList()
    val query = input.trim()
    return history
        .asSequence()
        .filter { it.isNotBlank() }
        .filter { query.isEmpty() || it.contains(query, ignoreCase = true) }
        .filter { !it.equals(query, ignoreCase = true) }
        .distinctBy { it.lowercase() }
        .take(limit)
        .toList()
}
