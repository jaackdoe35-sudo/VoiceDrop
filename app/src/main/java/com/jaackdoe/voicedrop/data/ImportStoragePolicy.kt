package com.jaackdoe.voicedrop.data

/**
 * Checks an incremental copy against a fixed free-space budget without risking
 * overflow from adding copied and incoming byte counts.
 */
internal fun isWithinImportBudget(
    copiedBytes: Long,
    nextChunkBytes: Long,
    budgetBytes: Long
): Boolean {
    if (copiedBytes < 0L || nextChunkBytes < 0L || budgetBytes < 0L) return false
    if (copiedBytes > budgetBytes) return false
    return nextChunkBytes <= budgetBytes - copiedBytes
}
