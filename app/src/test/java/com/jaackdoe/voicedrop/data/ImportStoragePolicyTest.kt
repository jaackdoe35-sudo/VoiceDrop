package com.jaackdoe.voicedrop.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ImportStoragePolicyTest {
    @Test
    fun allowsCopyUpToExactBudget() {
        assertTrue(isWithinImportBudget(copiedBytes = 900L, nextChunkBytes = 100L, budgetBytes = 1000L))
    }

    @Test
    fun rejectsChunkThatWouldExceedBudget() {
        assertFalse(isWithinImportBudget(copiedBytes = 900L, nextChunkBytes = 101L, budgetBytes = 1000L))
    }

    @Test
    fun rejectsNegativeOrAlreadyExceededCounts() {
        assertFalse(isWithinImportBudget(copiedBytes = -1L, nextChunkBytes = 1L, budgetBytes = 1000L))
        assertFalse(isWithinImportBudget(copiedBytes = 1001L, nextChunkBytes = 0L, budgetBytes = 1000L))
        assertFalse(isWithinImportBudget(copiedBytes = 0L, nextChunkBytes = 1L, budgetBytes = -1L))
    }

    @Test
    fun currentFreeSpaceMustRemainAboveReserveForEveryChunk() {
        assertTrue(
            canWriteChunkWhilePreservingReserve(
                usableSpaceBytes = 1_100L,
                reserveBytes = 1_000L,
                nextChunkBytes = 100L
            )
        )
        assertFalse(
            canWriteChunkWhilePreservingReserve(
                usableSpaceBytes = 1_099L,
                reserveBytes = 1_000L,
                nextChunkBytes = 100L
            )
        )
    }

    @Test
    fun currentFreeSpacePolicyRejectsInsufficientReserveAndNegativeValues() {
        assertFalse(canWriteChunkWhilePreservingReserve(999L, 1_000L, 0L))
        assertFalse(canWriteChunkWhilePreservingReserve(1_000L, 1_000L, 1L))
        assertFalse(canWriteChunkWhilePreservingReserve(-1L, 0L, 1L))
        assertFalse(canWriteChunkWhilePreservingReserve(1L, -1L, 1L))
        assertFalse(canWriteChunkWhilePreservingReserve(1L, 0L, -1L))
    }
}