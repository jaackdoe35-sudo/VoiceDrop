package com.jaackdoe.voicedrop.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MediaTypeDetectorTest {
    @Test fun mimeTypesAreRecognized() {
        assertEquals(MediaKind.AUDIO, MediaTypeDetector.detect("audio/mpeg", "x.bin"))
        assertEquals(MediaKind.VIDEO, MediaTypeDetector.detect("video/mp4", "x.bin"))
    }

    @Test fun knownExtensionsAreRecognizedWithGenericMime() {
        assertEquals(MediaKind.AUDIO, MediaTypeDetector.detect("application/octet-stream", "hello.mp3"))
        assertEquals(MediaKind.VIDEO, MediaTypeDetector.detect(null, "hello.mp4"))
    }

    @Test fun unknownTypesAreRejected() {
        assertNull(MediaTypeDetector.detect("application/pdf", "document.pdf"))
    }
}
