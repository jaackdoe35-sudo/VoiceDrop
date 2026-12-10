package com.jaackdoe.voicedrop.data

import android.net.Uri
import android.util.Base64
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.IOException
import java.security.MessageDigest

@RunWith(AndroidJUnit4::class)
class MediaLibraryRepositoryTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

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

        var reservedNameRejected = false
        try {
            repository.renameCategory("Sales", "uncategorized")
        } catch (_: IllegalArgumentException) {
            reservedNameRejected = true
        }
        assertTrue("Uncategorized must remain a reserved category name", reservedNameRejected)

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
    fun unknownAndUnderreportedProviderSizesStillCopyAllBytes() {
        val bytes = ByteArray(48 * 1024) { index -> (index % 251).toByte() }
        val repository = MediaLibraryRepository(context)
        val unknownUri = createFixture("unknown-size.mp3", "audio/mpeg", bytes, "unknown")
        val underreportedUri = createFixture("underreported-size.mp3", "audio/mpeg", bytes, "underreported")

        val unknown = repository.import(unknownUri)
        val underreported = repository.import(underreportedUri)
        try {
            assertEquals(bytes.size.toLong(), unknown.fileSizeBytes)
            assertEquals(bytes.size.toLong(), underreported.fileSizeBytes)
            assertTrue(repository.fileFor(unknown).readBytes().contentEquals(bytes))
            assertTrue(repository.fileFor(underreported).readBytes().contentEquals(bytes))
            assertEquals(sha256(bytes), repository.sha256(unknown))
            assertEquals(sha256(bytes), repository.sha256(underreported))
        } finally {
            repository.delete(unknown)
            repository.delete(underreported)
        }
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
    fun privateMediaPathRejectsTraversalAndNonUuidNames() {
        val repository = MediaLibraryRepository(context)
        val invalid = MediaItem(
            id = "not-a-uuid",
            title = "invalid",
            fileName = "invalid.mp3",
            storedName = "../../shared_prefs/media_library.xml",
            mimeType = "audio/mpeg",
            kind = MediaKind.AUDIO
        )

        var rejected = false
        try {
            repository.fileFor(invalid)
        } catch (_: IllegalArgumentException) {
            rejected = true
        }
        assertTrue("Private media path must reject traversal and non-generated names", rejected)
    }

    @Test
    fun corruptLibraryIndexIsNotSilentlyOverwrittenByImport() {
        val preferences = context.getSharedPreferences("media_library", 0)
        val original = preferences.getString("items", null)
        val corrupt = "{not-valid-json"
        preferences.edit().putString("items", corrupt).commit()
        val repository = MediaLibraryRepository(context)
        try {
            var readRejected = false
            try {
                repository.items()
            } catch (_: IOException) {
                readRejected = true
            }
            assertTrue("Corrupt index should be surfaced instead of treated as an empty library", readRejected)

            val uri = createFixture("preserve-index.mp3", "audio/mpeg", byteArrayOf(1, 2, 3))
            var importRejected = false
            try {
                repository.import(uri)
            } catch (_: IOException) {
                importRejected = true
            }
            assertTrue("Import must not overwrite an unreadable index", importRejected)
            assertEquals(corrupt, preferences.getString("items", null))
        } finally {
            val editor = preferences.edit()
            if (original == null) editor.remove("items") else editor.putString("items", original)
            editor.commit()
        }
    }

    @Test
    fun explicitNonMediaMimeIsRejectedEvenWhenNameLooksLikeAudio() {
        val uri = createFixture("disguised.mp3", "text/plain", "not audio".toByteArray())
        val repository = MediaLibraryRepository(context)
        val before = repository.items().map { it.id }.toSet()

        var rejected = false
        try {
            repository.import(uri)
        } catch (_: IllegalArgumentException) {
            rejected = true
        }

        assertTrue("Explicit text MIME must override a misleading audio extension", rejected)
        assertEquals(before, repository.items().map { it.id }.toSet())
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

    private fun createFixture(name: String, mime: String, bytes: ByteArray, sizeMode: String? = null): Uri =
        Uri.Builder()
            .scheme("content")
            .authority(TestMediaProvider.AUTHORITY)
            .appendPath("fixture")
            .appendQueryParameter("name", name)
            .appendQueryParameter("mime", mime)
            .apply { sizeMode?.let { appendQueryParameter("sizeMode", it) } }
            .appendQueryParameter("data", Base64.encodeToString(bytes, Base64.NO_WRAP))
            .build()

    private fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    @Test
    fun failedFileDeletionRestoresLibraryEntryAndPrivateFile() {
        val repositoryWithFailingDelete = MediaLibraryRepository(context) { false }
        val uri = createFixture(
            "delete-rollback.mp3",
            "audio/mpeg",
            "rollback fixture".toByteArray()
        )
        val imported = MediaLibraryRepository(context).import(uri)
        val storedFile = repositoryWithFailingDelete.fileFor(imported)

        var rejected = false
        try {
            repositoryWithFailingDelete.delete(imported)
        } catch (_: IOException) {
            rejected = true
        }

        assertTrue("A failed file deletion must be reported", rejected)
        assertTrue("The private file must remain after a failed deletion", storedFile.isFile)
        assertTrue(
            "The library entry must be restored after a failed deletion",
            repositoryWithFailingDelete.items().any { it.id == imported.id }
        )
        MediaLibraryRepository(context).delete(imported)
    }
}