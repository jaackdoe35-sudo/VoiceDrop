package com.jaackdoe.voicedrop.data

import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.security.MessageDigest
import java.util.UUID

@RunWith(AndroidJUnit4::class)
class MediaLibraryRepositoryTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val testContext get() = InstrumentationRegistry.getInstrumentation().context

    @Test
    fun importPersistsPrivateCopyMetadataAndExactBytes() {
        val bytes = "VoiceDrop deterministic import fixture".toByteArray()
        val fixture = createFixture("greeting.mp3", "audio/mpeg", bytes)
        try {
            val repository = MediaLibraryRepository(context)
            val imported = repository.import(fixture.second)

            assertEquals("greeting", imported.title)
            assertEquals("greeting.mp3", imported.fileName)
            assertEquals(MediaKind.AUDIO, imported.kind)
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

            repository.delete(persistedUpdate)
            assertFalse(repository.fileFor(persistedUpdate).exists())
            assertFalse(MediaLibraryRepository(context).items().any { it.id == imported.id })
        } finally {
            fixture.third.delete()
        }
    }

    @Test
    fun videoMimeIsImportedAsVideoWithoutChangingSourceBytes() {
        val bytes = byteArrayOf(0, 1, 2, 3, 4, 5)
        val fixture = createFixture("clip.mp4", "video/mp4", bytes)
        try {
            val repository = MediaLibraryRepository(context)
            val imported = repository.import(fixture.second)
            assertEquals(MediaKind.VIDEO, imported.kind)
            assertTrue(repository.fileFor(imported).readBytes().contentEquals(bytes))
            repository.delete(imported)
        } finally {
            fixture.third.delete()
        }
    }

    @Test
    fun emptyFileIsRejectedAndDoesNotCreateLibraryEntry() {
        val fixture = createFixture("empty.wav", "audio/wav", byteArrayOf())
        try {
            val repository = MediaLibraryRepository(context)
            val before = repository.items().map { it.id }.toSet()
            var rejected = false
            try {
                repository.import(fixture.second)
            } catch (_: IllegalArgumentException) {
                rejected = true
            }
            assertTrue("Empty media must be rejected", rejected)
            assertEquals(before, MediaLibraryRepository(context).items().map { it.id }.toSet())
            assertTrue(File(context.filesDir, "library").listFiles().orEmpty().none {
                it.name.endsWith(".wav") && it.length() == 0L
            })
        } finally {
            fixture.third.delete()
        }
    }

    @Test
    fun unsupportedDocumentIsRejectedBeforeCopy() {
        val fixture = createFixture("notes.pdf", "application/pdf", byteArrayOf(1, 2, 3))
        try {
            var rejected = false
            try {
                MediaLibraryRepository(context).import(fixture.second)
            } catch (_: IllegalArgumentException) {
                rejected = true
            }
            assertTrue("Non-media document must be rejected", rejected)
        } finally {
            fixture.third.delete()
        }
    }

    private fun createFixture(name: String, mime: String, bytes: ByteArray): Triple<String, Uri, File> {
        val id = UUID.randomUUID().toString()
        val fixtureDirectory = testContext.cacheDir
        check(fixtureDirectory.exists() || fixtureDirectory.mkdirs()) { "Cannot create instrumentation cache directory: $fixtureDirectory" }
        val file = File(fixtureDirectory, "fixture-$id").apply { writeBytes(bytes) }
        val uri = Uri.Builder()
            .scheme("content")
            .authority(TestMediaProvider.AUTHORITY)
            .appendPath(file.name)
            .appendQueryParameter("name", name)
            .appendQueryParameter("mime", mime)
            .build()
        return Triple(id, uri, file)
    }

    private fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
}
