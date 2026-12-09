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

    @Test fun authoritativeMediaMimeTakesPrecedenceOverExtension() {
        assertEquals(MediaKind.AUDIO, MediaTypeDetector.detect("audio/mpeg", "misleading.mp4"))
        assertEquals(MediaKind.VIDEO, MediaTypeDetector.detect("video/mp4", "misleading.mp3"))
    }

    @Test fun unknownTypesAreRejected() {
        assertNull(MediaTypeDetector.detect("application/pdf", "document.pdf"))
        assertNull(MediaTypeDetector.detect("application/octet-stream", "archive.zip"))
        assertNull(MediaTypeDetector.detect(null, "no-extension"))
        assertNull(MediaTypeDetector.detect("", "unknown.bin"))
    }
}
