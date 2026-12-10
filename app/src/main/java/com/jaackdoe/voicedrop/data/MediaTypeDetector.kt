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
    fun detect(mimeType: String?, name: String): MediaKind? {
        val mime = mimeType?.substringBefore(';')?.trim()?.lowercase()
        if (mime?.startsWith("audio/") == true) return MediaKind.AUDIO
        if (mime?.startsWith("video/") == true) return MediaKind.VIDEO
        if (
            mime?.startsWith("text/") == true ||
            mime?.startsWith("image/") == true ||
            mime == "application/pdf"
        ) return null
        return when (name.substringAfterLast('.', "").lowercase()) {
            in audio -> MediaKind.AUDIO
            in video -> MediaKind.VIDEO
            else -> null
        }
    }
}
