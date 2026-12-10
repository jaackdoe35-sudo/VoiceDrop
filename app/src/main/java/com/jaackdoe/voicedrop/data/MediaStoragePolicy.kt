package com.jaackdoe.voicedrop.data

/** Returns whether a copy can proceed without consuming the configured free-space reserve. */
internal fun canCopyBytesWithinReserve(
    usableSpaceBytes: Long,
    reserveBytes: Long,
    requestedBytes: Long
): Boolean {
    if (usableSpaceBytes < 0L || reserveBytes < 0L || requestedBytes < 0L) return false
    val availableForCopy = (usableSpaceBytes - reserveBytes).coerceAtLeast(0L)
    return requestedBytes <= availableForCopy
}
