package com.jaackdoe.voicedrop.data

enum class MediaKind { AUDIO, VIDEO }

data class MediaItem(
    val id: String,
    val title: String,
    val fileName: String,
    val storedName: String,
    val mimeType: String,
    val kind: MediaKind,
    val durationMs: Long = 0L,
    val category: String = "Uncategorized",
    val isFavorite: Boolean = false
)
