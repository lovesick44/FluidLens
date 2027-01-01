package com.lovesick44.fluidlens.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-JVM tests for the trash-index recovery parser. [TrashStore.list] falls back to the .bak
 * file and finally to a disk rebuild when this parser returns null, so "malformed -> null" is
 * the contract that keeps trashed files from ever going invisible.
 */
class TrashIndexTest {

    private val validJson = """
        [
          {"id":"a1","name":"IMG_1.jpg","originalPath":"/storage/emulated/0/Pictures/Camera/IMG_1.jpg","trashedPath":"/data/trash/a1_IMG_1.jpg","album":"Camera","isVideo":false,"deletedAt":1700000000123},
          {"id":"b2","name":"clip.mp4","originalPath":"/storage/emulated/0/Movies/clip.mp4","trashedPath":"/data/trash/b2_clip.mp4","album":"Movies","isVideo":true,"deletedAt":1700000000456}
        ]
    """.trimIndent()

    @Test
    fun parsesEveryField() {
        val items = TrashStore.parseIndex(validJson)!!
        assertEquals(2, items.size)

        val first = items[0]
        assertEquals("a1", first.id)
        assertEquals("IMG_1.jpg", first.name)
        assertEquals("/storage/emulated/0/Pictures/Camera/IMG_1.jpg", first.originalPath)
        assertEquals("/data/trash/a1_IMG_1.jpg", first.trashedPath)
        assertEquals("Camera", first.album)
        assertFalse(first.isVideo)
        assertEquals(1700000000123L, first.deletedAt)

        val second = items[1]
        assertEquals("b2", second.id)
        assertEquals("clip.mp4", second.name)
        assertTrue(second.isVideo)
        assertEquals(1700000000456L, second.deletedAt)
    }

    @Test
    fun emptyArrayIsAnEmptyListNotNull() {
        val items = TrashStore.parseIndex("[]")
        assertNotNull(items)
        assertTrue(items!!.isEmpty())
    }

    @Test
    fun entriesWithoutTrashedPathAreSkipped() {
        val json = """[{"id":"x","name":"n"},{"id":"y","name":"m","trashedPath":"/t/y_m"},{"id":"z","name":"o","trashedPath":""}]"""
        val items = TrashStore.parseIndex(json)!!
        assertEquals(1, items.size)
        assertEquals("y", items[0].id)
        assertEquals("/t/y_m", items[0].trashedPath)
    }

    @Test
    fun nonObjectEntriesAreSkipped() {
        val json = """[1,"text",null,{"id":"z","name":"z.png","trashedPath":"/t/z_z.png"}]"""
        val items = TrashStore.parseIndex(json)!!
        assertEquals(1, items.size)
        assertEquals("z", items[0].id)
    }

    @Test
    fun missingOptionalFieldsFallBackToDefaults() {
        val items = TrashStore.parseIndex("""[{"trashedPath":"/t/only_path"}]""")!!
        val t = items.single()
        assertEquals("", t.id)
        assertEquals("", t.name)
        assertEquals("", t.originalPath)
        assertEquals("/t/only_path", t.trashedPath)
        assertEquals("", t.album)
        assertFalse(t.isVideo)
        assertEquals(0L, t.deletedAt)
    }

    @Test
    fun malformedOrTruncatedTextReturnsNull() {
        assertNull(TrashStore.parseIndex(""))
        assertNull(TrashStore.parseIndex("   "))
        assertNull(TrashStore.parseIndex("{not json"))
        assertNull(TrashStore.parseIndex("{\"id\":\"a1\"}"))
        assertNull(TrashStore.parseIndex("null"))
        // Half-written array (the crash / torn-write case the .bak fallback exists for).
        assertNull(TrashStore.parseIndex(validJson.substring(0, validJson.length / 2)))
        assertNull(TrashStore.parseIndex(validJson.dropLast(1).dropLast(1)))
    }
}
