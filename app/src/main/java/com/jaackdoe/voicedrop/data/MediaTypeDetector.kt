package com.jaackdoe.voicedrop.data

enum class MediaKind { AUDIO, VIDEO }

object MediaTypeDetector {
    private val audio = setOf("aac", "aiff", "alac", "amr", "flac", "m4a", "mp3", "oga", "ogg", "opus", "wav", "weba")
    private val video = setOf("3gp", "m4v", "mkv", "mov", "mp4", "mpeg", "mpg", "webm", "wmv")
    fun detect(mimeType: String?, name: String): MediaKind? {
        val mime = mimeType?.substringBefore(';')?.trim()?.lowercase()
        if (mime?.startsWith("audio/") == true) return MediaKind.AUDIO
        if (mime?.startsWith("video/") == true) return MediaKind.VIDEO
        return when (name.substringAfterLast('.', "").lowercase()) {
            in audio -> MediaKind.AUDIO
            in video -> MediaKind.VIDEO
            else -> null
        }
    }
}
