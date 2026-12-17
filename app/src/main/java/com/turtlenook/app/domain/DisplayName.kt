package com.turtlenook.app.domain

/**
 * Formats a nickname for display: trims it, collapses repeated spaces and capitalises the first
 * letter of each word ("rius" -> "Rius", "  mary  ann " -> "Mary Ann"). The stored value is untouched.
 */
fun displayName(raw: String): String =
    raw.trim()
        .split(Regex("\\s+"))
        .filter { it.isNotEmpty() }
        .joinToString(" ") { word -> word.replaceFirstChar { it.titlecase() } }
