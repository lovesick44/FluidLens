package com.lovesick44.fluidlens.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-JVM tests for the tone-sampling planner. The contract that matters: sampling is only
 * *reordered*, never skipped, so every photo still gets a tone.
 */
class ToneSamplingTest {

    @Test
    fun smallLibrariesAreSampledImmediatelyAndCompletely() {
        val all = (1..ToneSampling.PRIORITY).toList()
        val (priority, bulk) = ToneSampling.split(all)
        assertEquals(all, priority)
        assertTrue("nothing left for the bulk pass", bulk.isEmpty())
    }

    @Test
    fun emptyLibraryProducesTwoEmptyLists() {
        val (priority, bulk) = ToneSampling.split(emptyList<Int>())
        assertTrue(priority.isEmpty())
        assertTrue(bulk.isEmpty())
    }

    @Test
    fun largeLibrariesAreSplitAtThePriorityWindow() {
        val all = (1..100).toList()
        val (priority, bulk) = ToneSampling.split(all)
        assertEquals(ToneSampling.PRIORITY, priority.size)
        assertEquals(100 - ToneSampling.PRIORITY, bulk.size)
        // The newest photos lead (gallery order is preserved) and the split is a clean cut.
        assertEquals((1..ToneSampling.PRIORITY).toList(), priority)
        assertEquals((ToneSampling.PRIORITY + 1..100).toList(), bulk)
    }

    @Test
    fun splitKeepsOrderAndCoversEveryItemWithoutDuplicates() {
        val all = (1..97).toList()
        val (priority, bulk) = ToneSampling.split(all)
        val recombined = priority + bulk
        // Order preserved, nothing lost, nothing sampled twice.
        assertEquals(all, recombined)
        assertEquals(all.size, recombined.toSet().size)
        assertTrue(priority.size <= ToneSampling.PRIORITY)
    }

    @Test
    fun onePhotoBeyondTheWindowStartsTheBulkPass() {
        val all = (1..ToneSampling.PRIORITY + 1).toList()
        val (priority, bulk) = ToneSampling.split(all)
        assertEquals(ToneSampling.PRIORITY, priority.size)
        assertEquals(listOf(all.last()), bulk)
    }

    @Test
    fun bulkConcurrencyIsNoHigherThanPriorityConcurrency() {
        // The first screenful may use the full parallelism; the deferred pass must be gentler.
        assertTrue(ToneSampling.PRIORITY_CONCURRENCY >= 1)
        assertTrue(ToneSampling.BULK_CONCURRENCY >= 1)
        assertTrue(ToneSampling.BULK_CONCURRENCY <= ToneSampling.PRIORITY_CONCURRENCY)
        assertTrue("the bulk pass should pause before starting", ToneSampling.SETTLE_DELAY_MS > 0)
    }
}
