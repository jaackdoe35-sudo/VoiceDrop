package com.jaackdoe.voicedrop.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MediaTypeDetectorTest {
    @Test fun mimeTypesAreRecognized() {
        assertEquals(MediaKind.AUDIO, MediaTypeDetector.detect("audio/mpeg", "x.bin"))
        assertEquals(MediaKind.VIDEO, MediaTypeDetector.detect("video/mp4", "x.bin"))
    }

    @Test fun mimeTypeParametersAndCaseAreNormalized() {
        assertEquals(MediaKind.AUDIO, MediaTypeDetector.detect(" AUDIO/OGG ; codecs=opus ", "x.bin"))
        assertEquals(MediaKind.VIDEO, MediaTypeDetector.detect("Video/MP4; codecs=avc1", "x.bin"))
    }

    @Test fun knownExtensionsAreRecognizedWithGenericOrMissingMime() {
        assertEquals(MediaKind.AUDIO, MediaTypeDetector.detect("application/octet-stream", "hello.mp3"))
        assertEquals(MediaKind.VIDEO, MediaTypeDetector.detect(null, "hello.mp4"))
        assertEquals(MediaKind.AUDIO, MediaTypeDetector.detect(null, "VOICE.WAV"))
        assertEquals(MediaKind.VIDEO, MediaTypeDetector.detect("application/octet-stream", "clip.MKV"))
    }

    @Test fun extensionResolvedMediaContainersUseTheFileSuffix() {
        assertEquals(MediaKind.AUDIO, MediaTypeDetector.detect("application/ogg", "voice.oga"))
        assertEquals(MediaKind.VIDEO, MediaTypeDetector.detect("application/ogg", "clip.ogv"))
        assertEquals(MediaKind.AUDIO, MediaTypeDetector.detect("application/x-matroska", "voice.mka"))
        assertEquals(MediaKind.VIDEO, MediaTypeDetector.detect("application/x-matroska", "clip.mkv"))
        assertEquals(MediaKind.AUDIO, MediaTypeDetector.detect("application/mp4", "voice.m4a"))
        assertEquals(MediaKind.VIDEO, MediaTypeDetector.detect("application/mp4", "clip.mp4"))
    }

    @Test fun additionalCommonExtensionsAreClassified() {
        listOf("aif", "m4b", "mpga", "3ga", "mka").forEach { extension ->
            assertEquals(MediaKind.AUDIO, MediaTypeDetector.detect(null, "sample.$extension"))
        }
        listOf("avi", "flv", "m2ts", "mts", "ogv", "ts", "3g2").forEach { extension ->
            assertEquals(MediaKind.VIDEO, MediaTypeDetector.detect(null, "sample.$extension"))
        }
    }

    @Test fun authoritativeMediaMimeTakesPrecedenceOverExtension() {
        assertEquals(MediaKind.AUDIO, MediaTypeDetector.detect("audio/mpeg", "misleading.mp4"))
        assertEquals(MediaKind.VIDEO, MediaTypeDetector.detect("video/mp4", "misleading.mp3"))
        assertEquals(MediaKind.AUDIO, MediaTypeDetector.detect("application/x-flac", "unknown.bin"))
    }

    @Test fun explicitNonMediaMimeOverridesMediaLikeExtension() {
        assertNull(MediaTypeDetector.detect("text/plain", "voice.mp3"))
        assertNull(MediaTypeDetector.detect("image/jpeg", "clip.mp4"))
        assertNull(MediaTypeDetector.detect("application/pdf", "recording.wav"))
        assertNull(MediaTypeDetector.detect("application/json", "voice.mp3"))
        assertNull(MediaTypeDetector.detect("application/zip", "clip.mp4"))
    }

    @Test fun unknownTypesAreRejected() {
        assertNull(MediaTypeDetector.detect("application/pdf", "document.pdf"))
        assertNull(MediaTypeDetector.detect("application/octet-stream", "archive.zip"))
        assertNull(MediaTypeDetector.detect(null, "no-extension"))
        assertNull(MediaTypeDetector.detect("", "unknown.bin"))
    }
}
