package com.jaackdoe.voicedrop.data

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaStoragePolicyTest {
    @Test
    fun exactReserveBoundaryIsProtected() {
        val reserve = 16L * 1024L * 1024L
        assertFalse(canCopyBytesWithinReserve(reserve, reserve, 1L))
        assertTrue(canCopyBytesWithinReserve(reserve + 1L, reserve, 1L))
        assertFalse(canCopyBytesWithinReserve(reserve + 1L, reserve, 2L))
    }

    @Test
    fun unknownOrUnderreportedSourceCanOnlyCopyWithinCurrentFreeSpace() {
        val reserve = 16L * 1024L * 1024L
        val freeBytes = reserve + 96L * 1024L
        assertTrue(canCopyBytesWithinReserve(freeBytes, reserve, 64L * 1024L))
        assertFalse(canCopyBytesWithinReserve(freeBytes, reserve, 128L * 1024L))
    }

    @Test
    fun invalidNegativeInputsAreRejected() {
        assertFalse(canCopyBytesWithinReserve(-1L, 0L, 1L))
        assertFalse(canCopyBytesWithinReserve(10L, -1L, 1L))
        assertFalse(canCopyBytesWithinReserve(10L, 0L, -1L))
    }
}
