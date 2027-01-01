package com.lovesick44.fluidlens.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-JVM tests for the filename-first search matcher: any fragment of the raw file name must
 * match, including underscores, the extension and pieces from the middle; the old matches (title
 * words, album, month, date) must keep working; and a multi-word query needs every word.
 */
class SearchMatchTest {

    private fun hit(query: String, fileName: String = "IMG_20240101_1234.jpg", album: String = "Camera") =
        SearchMatch.matches(
            query = query,
            fileName = fileName,
            title = "IMG 20240101 1234",
            album = album,
            monthLabel = "January 2024",
            date = "2024-01-05"
        )

    @Test
    fun unfinishedAndEmptyQueriesMatchNothing() {
        assertFalse(hit(""))
        assertFalse(hit("   "))
    }

    @Test
    fun underscoresInTheRealFileNameMatch() {
        assertTrue(hit("IMG_"))
        assertTrue(hit("img_2024"))
        assertTrue(hit("_2024"))
        assertTrue(hit("_1234"))
    }

    @Test
    fun fragmentsFromTheMiddleAndTheExtensionMatch() {
        assertTrue(hit("40101"))
        assertTrue(hit("jpg"))
        assertTrue(hit(".jpg"))
        assertTrue(hit("1234.JPG"))
    }

    @Test
    fun oldMatchesKeepWorking() {
        assertTrue(hit("20240101"))
        assertTrue(hit("camera"))
        assertTrue(hit("january"))
        assertTrue(hit("2024"))
        assertTrue(hit("2024-01-05"))
    }

    @Test
    fun everyWordOfAMultiWordQueryMustAppear() {
        assertTrue(hit("holiday beach", fileName = "Holiday_beach_2024.jpg"))
        assertTrue(hit("holiday 2024", fileName = "Holiday_beach_2024.jpg"))
        assertFalse(hit("holiday mountain", fileName = "Holiday_beach_2024.jpg"))
        // One word from the file name and one from the album still counts.
        assertTrue(hit("img_ camera"))
    }

    @Test
    fun unrelatedTextDoesNotMatch() {
        assertFalse(hit("zzzznothing"))
        assertFalse(hit("png", fileName = "IMG_20240101_1234.jpg"))
    }
}