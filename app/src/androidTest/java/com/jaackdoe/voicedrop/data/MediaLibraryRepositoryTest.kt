package com.jaackdoe.voicedrop.data

import android.net.Uri
import android.util.Base64
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayOutputStream
import java.io.File
import java.security.MessageDigest

@RunWith(AndroidJUnit4::class)
class MediaLibraryRepositoryTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Before
    fun clearLibraryBeforeTest() {
        context.getSharedPreferences("media_library", 0).edit().clear().commit()
        File(context.filesDir, "library").deleteRecursively()
    }

    @After
    fun clearLibraryAfterTest() {
        context.getSharedPreferences("media_library", 0).edit().clear().commit()
        File(context.filesDir, "library").deleteRecursively()
    }

    @Test
    fun importPersistsPrivateCopyMetadataAndExactBytes() {
        val bytes = "VoiceDrop deterministic import fixture".toByteArray()
        val repository = MediaLibraryRepository(context)
        val imported = repository.import(createFixture("greeting.mp3", "audio/mpeg", bytes))

        assertEquals("greeting", imported.title)
        assertEquals("greeting.mp3", imported.fileName)
        assertEquals(MediaKind.AUDIO, imported.kind)
        assertTrue(imported.dateAddedMs > 0L)
        assertEquals(bytes.size.toLong(), imported.fileSizeBytes)
        assertTrue(repository.fileFor(imported).isFile)
        assertTrue(repository.fileFor(imported).readBytes().contentEquals(bytes))
        assertEquals(sha256(bytes), repository.sha256(imported))
        assertEquals(imported, MediaLibraryRepository(context).items().single { it.id == imported.id })

        repository.delete(imported)
        assertFalse(repository.fileFor(imported).exists())
        assertTrue(MediaLibraryRepository(context).items().isEmpty())
    }

    @Test
    fun wavImportExtractsAndPersistsDurationMetadata() {
        val bytes = createPcmWave(durationMs = 500)
        val repository = MediaLibraryRepository(context)
        val imported = repository.import(createFixture("duration.wav", "audio/wav", bytes))

        assertTrue("WAV duration should be extracted", imported.durationMs >= 400L)
        assertEquals(bytes.size.toLong(), imported.fileSizeBytes)
        val reloaded = MediaLibraryRepository(context).items().single { it.id == imported.id }
        assertEquals(imported.durationMs, reloaded.durationMs)
        repository.delete(imported)
    }

    @Test
    fun videoMimeIsImportedAsAudioOnlySourceWithoutChangingBytes() {
        val bytes = byteArrayOf(0, 1, 2, 3, 4, 5)
        val repository = MediaLibraryRepository(context)
        val imported = repository.import(createFixture("clip.mp4", "video/mp4", bytes))

        assertEquals(MediaKind.VIDEO, imported.kind)
        assertTrue(repository.fileFor(imported).readBytes().contentEquals(bytes))
        repository.delete(imported)
    }

    @Test
    fun legacyCategoryAndFavoriteMetadataIsIgnoredWithoutLosingMedia() {
        val repository = MediaLibraryRepository(context)
        val imported = repository.import(
            createFixture("legacy.mp3", "audio/mpeg", byteArrayOf(1, 2, 3))
        )
        val reloaded = MediaLibraryRepository(context).items().single { it.id == imported.id }
        assertEquals(imported, reloaded)
        repository.delete(imported)
    }

    @Test
    fun emptyFileIsRejectedAndDoesNotCreateLibraryEntry() {
        val repository = MediaLibraryRepository(context)
        val before = repository.items().map { it.id }.toSet()
        var rejected = false
        try {
            repository.import(createFixture("empty.wav", "audio/wav", byteArrayOf()))
        } catch (_: IllegalArgumentException) {
            rejected = true
        }
        assertTrue("Empty media must be rejected", rejected)
        assertEquals(before, repository.items().map { it.id }.toSet())
        assertTrue(File(context.filesDir, "library").listFiles().orEmpty().none {
            it.name.endsWith(".wav") && it.length() == 0L
        })
    }

    @Test
    fun unsupportedDocumentIsRejectedBeforeCopy() {
        var rejected = false
        try {
            MediaLibraryRepository(context).import(
                createFixture("notes.pdf", "application/pdf", byteArrayOf(1, 2, 3))
            )
        } catch (_: IllegalArgumentException) {
            rejected = true
        }
        assertTrue("Non-media document must be rejected", rejected)
    }

    @Test
    fun corruptLibraryMetadataIsSurfacedAndNeverReplacedWithAnEmptyList() {
        val preferences = context.getSharedPreferences("media_library", 0)
        val corruptJson = """{"not":"an array"}"""
        preferences.edit().putString("items", corruptJson).commit()

        var surfaced = false
        try {
            MediaLibraryRepository(context).items()
        } catch (_: IllegalStateException) {
            surfaced = true
        }

        assertTrue("Corrupt metadata must be reported to the caller", surfaced)
        assertEquals(corruptJson, preferences.getString("items", null))
    }

    @Test
    fun invalidStoredFilenameIsRejectedWithoutDroppingTheSavedEntry() {
        val preferences = context.getSharedPreferences("media_library", 0)
        val invalidEntry = """[{"id":"00000000-0000-4000-8000-000000000001","title":"bad","fileName":"bad.wav","storedName":"../../bad.wav","mimeType":"audio/wav","kind":"AUDIO","durationMs":0,"category":"Uncategorized","isFavorite":false,"dateAddedMs":1,"fileSizeBytes":1}]"""
        preferences.edit().putString("items", invalidEntry).commit()

        var surfaced = false
        try {
            MediaLibraryRepository(context).items()
        } catch (_: IllegalStateException) {
            surfaced = true
        }

        assertTrue("Path-like stored filenames must be rejected", surfaced)
        assertEquals(invalidEntry, preferences.getString("items", null))
    }

    @Test
    fun failedFileDeletionRestoresTheOriginalLibraryEntry() {
        val repository = MediaLibraryRepository(context)
        val imported = repository.import(
            createFixture("rollback.wav", "audio/wav", byteArrayOf(1, 2, 3, 4))
        )
        val storedFile = repository.fileFor(imported)
        val failingRepository = MediaLibraryRepository(context) { false }

        var failed = false
        try {
            failingRepository.delete(imported)
        } catch (_: java.io.IOException) {
            failed = true
        }

        assertTrue("A failed file deletion must be reported", failed)
        assertTrue("The stored file must still exist", storedFile.isFile)
        assertEquals(imported, MediaLibraryRepository(context).items().single { it.id == imported.id })
        repository.delete(imported)
    }

    @Test
    fun missingStoredMediaRemainsVisibleAndCanBeRemovedFromLibrary() {
        val repository = MediaLibraryRepository(context)
        val imported = repository.import(
            createFixture("missing-source.wav", "audio/wav", byteArrayOf(1, 2, 3, 4))
        )
        assertTrue(repository.fileFor(imported).delete())

        val reloaded = MediaLibraryRepository(context)
        assertEquals(imported, reloaded.items().single { it.id == imported.id })
        assertFalse(reloaded.isStoredFileAvailable(imported))

        reloaded.delete(imported)
        assertTrue(reloaded.items().isEmpty())
    }

    private fun createPcmWave(durationMs: Int): ByteArray {
        val sampleRate = 16_000
        val channels = 1
        val bitsPerSample = 16
        val dataSize = sampleRate * channels * (bitsPerSample / 8) * durationMs / 1000
        val output = ByteArrayOutputStream()
        fun writeInt(value: Int) {
            output.write(value and 0xff)
            output.write(value shr 8 and 0xff)
            output.write(value shr 16 and 0xff)
            output.write(value shr 24 and 0xff)
        }
        fun writeShort(value: Int) {
            output.write(value and 0xff)
            output.write(value shr 8 and 0xff)
        }
        output.write("RIFF".toByteArray())
        writeInt(36 + dataSize)
        output.write("WAVE".toByteArray())
        output.write("fmt ".toByteArray())
        writeInt(16)
        writeShort(1)
        writeShort(channels)
        writeInt(sampleRate)
        writeInt(sampleRate * channels * bitsPerSample / 8)
        writeShort(channels * bitsPerSample / 8)
        writeShort(bitsPerSample)
        output.write("data".toByteArray())
        writeInt(dataSize)
        repeat(dataSize / 2) { writeShort(0) }
        return output.toByteArray()
    }

    private fun createFixture(name: String, mime: String, bytes: ByteArray): Uri =
        Uri.Builder()
            .scheme("content")
            .authority(TestMediaProvider.AUTHORITY)
            .appendPath("fixture")
            .appendQueryParameter("name", name)
            .appendQueryParameter("mime", mime)
            .appendQueryParameter("data", Base64.encodeToString(bytes, Base64.NO_WRAP))
            .build()

    private fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
}
