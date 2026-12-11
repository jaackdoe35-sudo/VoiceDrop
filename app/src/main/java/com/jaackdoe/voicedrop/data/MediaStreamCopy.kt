package com.jaackdoe.voicedrop.data

import java.io.IOException
import java.io.InputStream
import java.io.OutputStream

/**
 * Copies an import stream without allowing a temporary read of zero bytes to stall
 * the import loop. Storage is checked before every write, including single-byte
 * recovery reads, so the configured free-space reserve is preserved.
 */
internal fun copyStreamPreservingStorageReserve(
    source: InputStream,
    destination: OutputStream,
    reserveBytes: Long,
    usableSpaceBytes: () -> Long
): Long {
    val buffer = ByteArray(64 * 1024)
    var copiedBytes = 0L

    while (true) {
        val count = source.read(buffer)
        when {
            count < 0 -> break
            count == 0 -> {
                val singleByte = source.read()
                if (singleByte < 0) break
                if (!canCopyBytesWithinReserve(usableSpaceBytes(), reserveBytes, 1L)) {
                    throw IOException("Import stopped to preserve free device storage.")
                }
                destination.write(singleByte)
                copiedBytes += 1L
            }
            else -> {
                if (!canCopyBytesWithinReserve(usableSpaceBytes(), reserveBytes, count.toLong())) {
                    throw IOException("Import stopped to preserve free device storage.")
                }
                destination.write(buffer, 0, count)
                copiedBytes += count.toLong()
            }
        }
    }

    destination.flush()
    return copiedBytes
}
