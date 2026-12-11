package com.jaackdoe.voicedrop.data

import android.net.Uri
import android.util.Base64
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.After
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
        val uri = createFixture("greeting.mp3", "audio/mpeg", bytes)
        val repository = MediaLibraryRepository(context)
        val imported = repository.import(uri)

        assertEquals("greeting", imported.title)
        assertEquals("greeting.mp3", imported.fileName)
        assertEquals(MediaKind.AUDIO, imported.kind)
        assertTrue(imported.dateAddedMs > 0L)
        assertEquals(bytes.size.toLong(), imported.fileSizeBytes)
        assertTrue(repository.fileFor(imported).isFile)
        assertTrue(repository.fileFor(imported).readBytes().contentEquals(bytes))
        assertEquals(sha256(bytes), repository.sha256(imported))

        val reloaded = MediaLibraryRepository(context).items().single { it.id == imported.id }
        assertEquals(imported, reloaded)

        val updated = reloaded.copy(category = "Sales", isFavorite = true)
        repository.update(updated)
        val persistedUpdate = MediaLibraryRepository(context).items().single { it.id == imported.id }
        assertEquals("Sales", persistedUpdate.category)
        assertTrue(persistedUpdate.isFavorite)
        assertEquals(listOf("Sales"), repository.categories())

        repository.renameCategory("Sales", "Support")
        val renamed = repository.items().single { it.id == imported.id }
        assertEquals("Support", renamed.category)
        assertEquals(listOf("Support"), repository.categories())

        repository.deleteCategory("Support")
        val uncategorized = repository.items().single { it.id == imported.id }
        assertEquals("Uncategorized", uncategorized.category)
        assertTrue(repository.categories().isEmpty())

        repository.delete(uncategorized)
        assertFalse(repository.fileFor(persistedUpdate).exists())
        assertFalse(MediaLibraryRepository(context).items().any { it.id == imported.id })
    }

    @Test
    fun categoryAssignmentNormalizesCaseAndRejectsDuplicateRename() {
        val firstUri = createFixture("first.mp3", "audio/mpeg", byteArrayOf(1, 2, 3))
        val secondUri = createFixture("second.mp3", "audio/mpeg", byteArrayOf(4, 5, 6))
        val repository = MediaLibraryRepository(context)
        val first = repository.import(firstUri)
        val second = repository.import(secondUri)

        repository.assignCategory(first, "Sales")
        repository.assignCategory(second, "sales")
        assertEquals("Sales", repository.items().single { it.id == second.id }.category)
        assertEquals(listOf("Sales"), repository.categories())

        repository.assignCategory(second, "Archive")
        var duplicateRejected = false
        try {
            repository.renameCategory("Archive", "sales")
        } catch (_: IllegalArgumentException) {
            duplicateRejected = true
        }
        assertTrue("Case-insensitive duplicate category should be rejected", duplicateRejected)

        repository.delete(first)
        repository.delete(second)
    }

    @Test
    fun wavImportExtractsAndPersistsDurationMetadata() {
        val bytes = createPcmWave(durationMs = 500)
        val uri = createFixture("duration.wav", "audio/wav", bytes)
        val repository = MediaLibraryRepository(context)
        val imported = repository.import(uri)

        assertTrue("WAV duration should be extracted", imported.durationMs >= 400L)
        assertEquals(bytes.size.toLong(), imported.fileSizeBytes)
        val reloaded = MediaLibraryRepository(context).items().single { it.id == imported.id }
        assertEquals(imported.durationMs, reloaded.durationMs)
        repository.delete(imported)
    }

    @Test
    fun categoriesCanBeCreatedRenamedAndDeletedWithoutMediaItems() {
        val repository = MediaLibraryRepository(context)
        repository.createCategory("Follow-up")
        assertEquals(listOf("Follow-up"), repository.categories())

        val reloaded = MediaLibraryRepository(context)
        assertEquals(listOf("Follow-up"), reloaded.categories())
        reloaded.renameCategory("Follow-up", "Returning")
        assertEquals(listOf("Returning"), MediaLibraryRepository(context).categories())

        repository.deleteCategory("Returning")
        assertTrue(MediaLibraryRepository(context).categories().isEmpty())
    }

    @Test
    fun videoMimeIsImportedAsVideoWithoutChangingSourceBytes() {
        val bytes = byteArrayOf(0, 1, 2, 3, 4, 5)
        val uri = createFixture("clip.mp4", "video/mp4", bytes)
        val repository = MediaLibraryRepository(context)
        val imported = repository.import(uri)

        assertEquals(MediaKind.VIDEO, imported.kind)
        assertTrue(repository.fileFor(imported).readBytes().contentEquals(bytes))
        repository.delete(imported)
    }

    @Test
    fun emptyFileIsRejectedAndDoesNotCreateLibraryEntry() {
        val uri = createFixture("empty.wav", "audio/wav", byteArrayOf())
        val repository = MediaLibraryRepository(context)
        val before = repository.items().map { it.id }.toSet()
        var rejected = false
        try {
            repository.import(uri)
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
        val uri = createFixture("notes.pdf", "application/pdf", byteArrayOf(1, 2, 3))
        var rejected = false
        try {
            MediaLibraryRepository(context).import(uri)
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
        val repository = MediaLibraryRepository(context)

        var surfaced = false
        try {
            repository.items()
        } catch (_: IllegalStateException) {
            surfaced = true
        }

        assertTrue("Corrupt metadata must be reported to the caller", surfaced)
        assertEquals(
            "Corrupt metadata must remain untouched for recovery",
            corruptJson,
            preferences.getString("items", null)
        )
    }

    @Test
    fun invalidStoredFilenameIsRejectedWithoutDroppingTheSavedEntry() {
        val preferences = context.getSharedPreferences("media_library", 0)
        val invalidEntry = """[{"id":"00000000-0000-4000-8000-000000000001","title":"bad","fileName":"bad.wav","storedName":"../../bad.wav","mimeType":"audio/wav","kind":"AUDIO","durationMs":0,"category":"Uncategorized","isFavorite":false,"dateAddedMs":1,"fileSizeBytes":1}]"""
        preferences.edit().putString("items", invalidEntry).commit()
        val repository = MediaLibraryRepository(context)

        var surfaced = false
        try {
            repository.items()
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
        assertEquals(
            "The original library entry must be restored after the delete failure",
            imported,
            MediaLibraryRepository(context).items().single { it.id == imported.id }
        )
        repository.delete(imported)
    }

    @Test
    fun missingStoredMediaRemainsVisibleAndCanBeRemovedFromLibrary() {
        val repository = MediaLibraryRepository(context)
        val imported = repository.import(
            createFixture("missing-source.wav", "audio/wav", byteArrayOf(1, 2, 3, 4))
        )
        val storedFile = repository.fileFor(imported)
        assertTrue("Test setup must remove the imported copy", storedFile.delete())

        val reloaded = MediaLibraryRepository(context)
        assertEquals(
            "Missing media must not make its metadata disappear",
            imported,
            reloaded.items().single { it.id == imported.id }
        )
        assertFalse("Missing media must be marked unavailable", reloaded.isStoredFileAvailable(imported))

        reloaded.delete(imported)
        assertTrue("The unavailable item must be removable", reloaded.items().isEmpty())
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
