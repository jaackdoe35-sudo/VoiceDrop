package com.jaackdoe.voicedrop.data

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException

class MediaStreamCopyTest {
    @Test
    fun zeroLengthBulkReadFallsBackToSingleByteAndContinues() {
        val original = byteArrayOf(0, 1, 2, 3, 4, 5)
        val source = object : ByteArrayInputStream(original) {
            private var returnZeroOnce = true

            override fun read(buffer: ByteArray, offset: Int, length: Int): Int {
                if (returnZeroOnce) {
                    returnZeroOnce = false
                    return 0
                }
                return super.read(buffer, offset, length)
            }
        }
        val destination = ByteArrayOutputStream()

        val copied = copyStreamPreservingStorageReserve(
            source = source,
            destination = destination,
            reserveBytes = 16L,
            usableSpaceBytes = { 1024L }
        )

        assertEquals(original.size.toLong(), copied)
        assertArrayEquals(original, destination.toByteArray())
    }

    @Test
    fun refusesToWriteAChunkThatWouldConsumeTheStorageReserve() {
        val destination = ByteArrayOutputStream()

        assertThrows(IOException::class.java) {
            copyStreamPreservingStorageReserve(
                source = ByteArrayInputStream(byteArrayOf(1, 2, 3)),
                destination = destination,
                reserveBytes = 100L,
                usableSpaceBytes = { 102L }
            )
        }

        assertArrayEquals(byteArrayOf(), destination.toByteArray())
    }
}
