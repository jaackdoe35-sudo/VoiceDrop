package com.jaackdoe.voicedrop.data

object MediaTypeDetector {
    private val audio = setOf(
        "3ga", "aac", "aif", "aiff", "alac", "amr", "flac", "m4a", "m4b",
        "mka", "mp3", "mpga", "oga", "ogg", "opus", "wav", "weba"
    )
    private val video = setOf(
        "3g2", "3gp", "avi", "f4v", "flv", "m2ts", "m4v", "mkv", "mov",
        "mp4", "mpeg", "mpg", "mts", "ogv", "ts", "webm", "wmv"
    )
    private val audioApplicationMimes = setOf(
        "application/x-aac",
        "application/x-flac",
        "application/x-wav"
    )
    private val extensionResolvedContainerMimes = setOf(
        "application/mp4",
        "application/ogg",
        "application/x-matroska"
    )
    private val genericMimes = setOf(
        "application/octet-stream",
        "binary/octet-stream"
    )

    fun detect(mimeType: String?, name: String): MediaKind? {
        val mime = mimeType?.substringBefore(';')?.trim()?.lowercase()?.takeIf { it.isNotBlank() }
        if (mime?.startsWith("audio/") == true || mime in audioApplicationMimes) {
            return MediaKind.AUDIO
        }
        if (mime?.startsWith("video/") == true) return MediaKind.VIDEO
        if (
            mime != null &&
            mime !in genericMimes &&
            mime !in extensionResolvedContainerMimes
        ) {
            // An explicit non-media MIME type is authoritative. Do not trust a
            // misleading .mp3/.mp4 suffix for documents, archives, or images.
            return null
        }

        return when (name.substringAfterLast('.', "").lowercase()) {
            in audio -> MediaKind.AUDIO
            in video -> MediaKind.VIDEO
            else -> null
        }
    }
}
