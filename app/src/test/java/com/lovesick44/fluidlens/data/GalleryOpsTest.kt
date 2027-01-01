package com.lovesick44.fluidlens.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pure-JVM tests for the folder-name sanitiser used by New folder / Move / Copy. */
class GalleryOpsTest {

    @Test
    fun plainNamesAreKept() {
        assertEquals("Holiday", GalleryOps.cleanFolderName("Holiday"))
        assertEquals("Trip 2024", GalleryOps.cleanFolderName("  Trip 2024  "))
        assertEquals("Café 旅行", GalleryOps.cleanFolderName("Café 旅行"))
    }

    @Test
    fun emptyAndDotOnlyNamesAreRejected() {
        assertEquals("", GalleryOps.cleanFolderName(""))
        assertEquals("", GalleryOps.cleanFolderName("   "))
        assertEquals("", GalleryOps.cleanFolderName("."))
        assertEquals("", GalleryOps.cleanFolderName(".."))
        assertEquals("", GalleryOps.cleanFolderName("..."))
        assertEquals("", GalleryOps.cleanFolderName(" . . "))
    }

    @Test
    fun reservedCharactersBecomeUnderscores() {
        assertEquals("a_b_c_d_e_f_g_h_i_j", GalleryOps.cleanFolderName("a/b\\c:d*e?f\"g<h>i|j"))
        assertEquals(".._.._etc", GalleryOps.cleanFolderName("../../etc"))
    }

    @Test
    fun separatorsCanNeverSurvive() {
        for (raw in listOf("../evil", "..\\evil", "a/b/c", "/absolute/path", "C:\\Windows", "x/../..")) {
            val out = GalleryOps.cleanFolderName(raw)
            assertFalse("separator survived in \"" + raw + "\" -> \"" + out + "\"", out.contains('/') || out.contains('\\'))
            assertFalse(out == "..")
        }
    }

    @Test
    fun controlCharactersAreDropped() {
        assertEquals("abc", GalleryOps.cleanFolderName("a\u0001b\nc\u007F"))
    }

    @Test
    fun trailingDotsAndSpacesAreStripped() {
        assertEquals("name", GalleryOps.cleanFolderName("name..."))
        assertEquals("name", GalleryOps.cleanFolderName("name. . ."))
        assertEquals("name", GalleryOps.cleanFolderName("name   "))
    }

    @Test
    fun lengthIsCappedAtEightyCharacters() {
        assertEquals("x".repeat(80), GalleryOps.cleanFolderName("x".repeat(100)))
        // Cut at 80 leaves a trailing dot after 79 y's: the dot is stripped too.
        assertEquals("y".repeat(79), GalleryOps.cleanFolderName("y".repeat(79) + "...."))
        for (raw in listOf("z".repeat(200), "w".repeat(90) + ". . .")) {
            val out = GalleryOps.cleanFolderName(raw)
            assertTrue(out.length <= 80)
            assertFalse(out.endsWith("."))
            assertFalse(out.endsWith(" "))
        }
    }
}
