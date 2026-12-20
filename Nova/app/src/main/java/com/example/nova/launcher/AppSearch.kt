package com.example.nova.launcher

import com.example.nova.levenshtein

/** Pure app-name matching (no Android), so it is covered by unit tests. */
object AppSearch {
    fun norm(s: String) = s.lowercase().filter { it.isLetterOrDigit() }

    private fun isSubsequence(small: String, big: String): Boolean {
        var i = 0
        for (ch in big) {
            if (i < small.length && small[i] == ch) i++
        }
        return i == small.length
    }

    /** 0 means no match. Higher is a better match. */
    fun score(label: String, query: String): Int {
        val q = norm(query)
        if (q.isEmpty()) return 1
        val l = norm(label)
        if (l == q) return 100
        if (l.startsWith(q)) return 90
        val words = label.lowercase().split(' ', '-', '_', '.').filter { it.isNotEmpty() }
        if (words.any { norm(it).startsWith(q) }) return 75
        if (l.contains(q)) return 55
        if (q.length >= 2 && words.size >= 2 && words.map { it.first() }.joinToString("").startsWith(q)) return 45
        if (q.length >= 3 && isSubsequence(q, l)) return 30
        if (q.length >= 4 && l.length >= q.length && levenshtein(l.take(q.length), q) <= 1) return 25
        return 0
    }

    /** Best matches first; ties sorted by name. A blank query returns the list unchanged. */
    fun <T> filter(items: List<T>, query: String, label: (T) -> String): List<T> {
        if (query.isBlank()) return items
        return items
            .map { it to score(label(it), query) }
            .filter { it.second > 0 }
            .sortedWith(compareByDescending<Pair<T, Int>> { it.second }.thenBy { label(it.first).lowercase() })
            .map { it.first }
    }
}
