package com.lovesick44.fluidlens.data

/**
 * Search matching for the gallery. It works on the RAW file name first, so any piece of the real
 * name finds the item: underscores (`IMG_2024`), the extension (`jpg`), digits (`40101`) and
 * fragments from the middle all match, in any case. A query with spaces is split into words and
 * every word has to appear somewhere in the file name, the shown title, the album, the month
 * label or the date text (`2027-01-05`).
 */
object SearchMatch {
    private val spaces = Regex("\\s+")

    fun matches(
        query: String,
        fileName: String,
        title: String,
        album: String,
        monthLabel: String,
        date: String
    ): Boolean {
        val words = query.trim().split(spaces).filter { it.isNotEmpty() }
        if (words.isEmpty()) return false
        val haystack = (fileName + "\n" + title + "\n" + album + "\n" + monthLabel + "\n" + date).lowercase()
        return words.all { haystack.contains(it.lowercase()) }
    }
}