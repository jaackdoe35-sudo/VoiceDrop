package com.jaackdoe.voicedrop.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.media.MediaMetadataRetriever
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.security.MessageDigest
import java.util.UUID

class MediaLibraryRepository(context: Context) {
    private var deleteStoredFile: (File) -> Boolean = { it.delete() }

    internal constructor(
        context: Context,
        deleteStoredFile: (File) -> Boolean
    ) : this(context) {
        this.deleteStoredFile = deleteStoredFile
    }

    private val app = context.applicationContext
    private val dir = File(app.filesDir, "library").apply {
        if (!exists() && !mkdirs()) throw IOException("Cannot create the media library.")
        if (!isDirectory) throw IOException("Media library path is not a directory.")
    }
    private val prefs = app.getSharedPreferences("media_library", Context.MODE_PRIVATE)

    @Synchronized
    fun items(): List<MediaItem> {
        val raw = prefs.getString("items", "[]") ?: "[]"
        val json = try {
            JSONArray(raw)
        } catch (error: Exception) {
            throw IllegalStateException(
                "Saved library metadata is corrupt. Existing data has been preserved.",
                error
            )
        }
        return buildList {
            for (index in 0 until json.length()) {
                val item = try {
                    json.getJSONObject(index).toItem()
                } catch (error: Exception) {
                    throw IllegalStateException(
                        "Saved library entry ${index + 1} is unreadable. Existing data has been preserved.",
                        error
                    )
                }
                // Validate the stored name, but do not require the file to exist:
                // the UI keeps missing-file metadata visible for recovery.
                fileFor(item)
                add(item)
            }
        }
    }

    @Synchronized
    fun import(uri: Uri): MediaItem {
        val resolver = app.contentResolver
        var declaredSize = -1L
        val queriedName = resolver.query(
            uri,
            arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
            null,
            null,
            null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIndex = cursor.getColumnIndex(OpenableColumns.SIZE)
                declaredSize = if (sizeIndex >= 0 && !cursor.isNull(sizeIndex)) {
                    cursor.getLong(sizeIndex)
                } else -1L
                if (nameIndex >= 0) cursor.getString(nameIndex)?.takeIf { it.isNotBlank() } else null
            } else null
        }
        val mime = resolver.getType(uri)
        val name = queriedName ?: "Imported media"
        val kind = MediaTypeDetector.detect(mime, name)
            ?: throw IllegalArgumentException("Choose an audio or video file.")

        val id = UUID.randomUUID().toString()
        val ext = name.substringAfterLast('.', "")
            .lowercase()
            .takeIf { it.matches(Regex("[a-z0-9]{1,10}")) }
            ?: if (kind == MediaKind.VIDEO) "video" else "audio"
        val stored = "$id.$ext"
        val target = File(dir, stored)
        val temporary = File(dir, ".$id.importing")
        val reserveBytes = 16L * 1024L * 1024L
        if (declaredSize > 0L &&
            !canCopyBytesWithinReserve(dir.usableSpace, reserveBytes, declaredSize)
        ) {
            throw IOException("Not enough free storage to import this file.")
        }

        try {
            val input = resolver.openInputStream(uri)
                ?: throw IOException("Cannot open the selected file.")
            input.use { source ->
                temporary.outputStream().buffered(64 * 1024).use { destination ->
                    copyStreamPreservingStorageReserve(
                        source = source,
                        destination = destination,
                        reserveBytes = reserveBytes,
                        usableSpaceBytes = { dir.usableSpace }
                    )
                }
            }
            if (temporary.length() == 0L) {
                throw IllegalArgumentException("Selected file is empty.")
            }
            if (!temporary.renameTo(target)) {
                throw IOException("Could not save the imported media.")
            }
        } catch (error: Exception) {
            temporary.delete()
            target.delete()
            throw error
        }

        val durationMs = readDuration(target)
        val item = MediaItem(
            id = id,
            title = name.substringBeforeLast('.', name),
            fileName = name,
            storedName = stored,
            mimeType = mime ?: "application/octet-stream",
            kind = kind,
            durationMs = durationMs,
            dateAddedMs = System.currentTimeMillis(),
            fileSizeBytes = target.length()
        )
        try {
            save(items() + item)
        } catch (error: Exception) {
            target.delete()
            throw error
        }
        return item
    }

    @Synchronized
    fun delete(item: MediaItem) {
        val current = items()
        val existing = current.firstOrNull { it.id == item.id } ?: return
        val file = fileFor(existing)

        // Commit the index change first. If the file cannot be removed, restore
        // the previous index so a failed deletion does not silently lose the item.
        save(current.filterNot { it.id == existing.id })
        if (file.exists()) {
            val deletion = runCatching { deleteStoredFile(file) }
            if (deletion.getOrDefault(false)) return

            try {
                save(current)
            } catch (restoreError: Exception) {
                throw IOException(
                    "Could not remove the media file and could not restore its library entry.",
                    restoreError
                )
            }
            val deleteError = deletion.exceptionOrNull()
            if (deleteError != null) {
                throw IOException(
                    "Could not remove the imported media file. The library entry was restored.",
                    deleteError
                )
            }
            throw IOException("Could not remove the imported media file. The library entry was restored.")
        }
    }

    fun fileFor(item: MediaItem): File {
        validateStoredName(item.id, item.storedName)
        return File(dir, item.storedName)
    }

    fun isStoredFileAvailable(item: MediaItem): Boolean = fileFor(item).isFile

    fun sha256(item: MediaItem): String {
        val digest = MessageDigest.getInstance("SHA-256")
        fileFor(item).inputStream().use { stream ->
            val buffer = ByteArray(8192)
            while (true) {
                val n = stream.read(buffer)
                if (n < 0) break
                digest.update(buffer, 0, n)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private fun readDuration(file: File): Long {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(file.absolutePath)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
        } catch (_: Exception) {
            0L
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun save(items: List<MediaItem>) {
        val array = JSONArray()
        items.forEach { item ->
            array.put(JSONObject().apply {
                put("id", item.id)
                put("title", item.title)
                put("fileName", item.fileName)
                put("storedName", item.storedName)
                put("mimeType", item.mimeType)
                put("kind", item.kind.name)
                put("durationMs", item.durationMs)
                put("dateAddedMs", item.dateAddedMs)
                put("fileSizeBytes", item.fileSizeBytes)
            })
        }
        val editor = prefs.edit().putString("items", array.toString())
        check(editor.commit()) { "Could not save the media library." }
    }

    private fun JSONObject.toItem(): MediaItem {
        // Older installs may still have category/favourite keys in their JSON.
        // Ignore those retired fields while preserving every imported media entry.
        val item = MediaItem(
            id = getString("id"),
            title = getString("title"),
            fileName = getString("fileName"),
            storedName = getString("storedName"),
            mimeType = getString("mimeType"),
            kind = MediaKind.valueOf(getString("kind")),
            durationMs = optLong("durationMs"),
            dateAddedMs = optLong("dateAddedMs", 0L),
            fileSizeBytes = optLong("fileSizeBytes", 0L)
        )
        validateStoredName(item.id, item.storedName)
        return item
    }

    private fun validateStoredName(id: String, storedName: String) {
        val expectedPrefix = "$id."
        val extension = storedName.removePrefix(expectedPrefix)
        require(
            id.matches(Regex("[0-9a-fA-F-]{36}")) &&
                storedName.startsWith(expectedPrefix) &&
                extension.matches(Regex("[a-z0-9]{1,10}"))
        ) {
            "Saved media filename is invalid. Existing data has been preserved."
        }
    }
}
