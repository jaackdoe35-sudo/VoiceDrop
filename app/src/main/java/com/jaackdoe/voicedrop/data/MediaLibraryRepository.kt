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
    private val app = context.applicationContext
    private val dir = File(app.filesDir, "library").apply {
        if (!exists() && !mkdirs()) throw IOException("Cannot create the media library.")
        if (!isDirectory) throw IOException("Media library path is not a directory.")
    }
    private val prefs = app.getSharedPreferences("media_library", Context.MODE_PRIVATE)

    fun items(): List<MediaItem> {
        val json = runCatching { JSONArray(prefs.getString("items", "[]") ?: "[]") }
            .getOrElse { JSONArray() }
        return buildList {
            for (i in 0 until json.length()) {
                val item = runCatching { json.getJSONObject(i).toItem() }.getOrNull() ?: continue
                if (fileFor(item).isFile) add(item)
            }
        }
    }

    @Synchronized
    fun import(uri: Uri): MediaItem {
        val resolver = app.contentResolver
        val queriedName = resolver.query(
            uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null
        )?.use { cursor ->
            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) cursor.getString(index)?.takeIf { it.isNotBlank() } else null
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

        try {
            val input = resolver.openInputStream(uri)
                ?: throw IOException("Cannot open the selected file.")
            input.use { source ->
                temporary.outputStream().buffered().use { destination ->
                    source.copyTo(destination)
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
    fun update(item: MediaItem) {
        val current = items()
        if (current.none { it.id == item.id }) return
        save(current.map { if (it.id == item.id) item else it })
    }

    @Synchronized
    fun delete(item: MediaItem) {
        val file = fileFor(item)
        if (file.exists() && !file.delete()) {
            throw IOException("Could not remove the imported media file.")
        }
        save(items().filterNot { it.id == item.id })
    }

    fun fileFor(item: MediaItem) = File(dir, item.storedName)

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
                put("category", item.category)
                put("isFavorite", item.isFavorite)
                put("dateAddedMs", item.dateAddedMs)
                put("fileSizeBytes", item.fileSizeBytes)
            })
        }
        check(prefs.edit().putString("items", array.toString()).commit()) {
            "Could not save the media library."
        }
    }

    private fun JSONObject.toItem() = MediaItem(
        getString("id"), getString("title"), getString("fileName"), getString("storedName"),
        getString("mimeType"), MediaKind.valueOf(getString("kind")), optLong("durationMs"),
        optString("category", "Uncategorized"), optBoolean("isFavorite"),
        optLong("dateAddedMs", 0L), optLong("fileSizeBytes", 0L)
    )
}
