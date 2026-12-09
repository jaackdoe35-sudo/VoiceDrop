package com.jaackdoe.voicedrop.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest
import java.util.UUID

class MediaLibraryRepository(context: Context) {
    private val app = context.applicationContext
    private val dir = File(app.filesDir, "library").apply { mkdirs() }
    private val prefs = app.getSharedPreferences("media_library", Context.MODE_PRIVATE)

    fun items(): List<MediaItem> {
        val json = JSONArray(prefs.getString("items", "[]") ?: "[]")
        return buildList {
            for (i in 0 until json.length()) {
                val item = runCatching { json.getJSONObject(i).toItem() }.getOrNull() ?: continue
                if (fileFor(item).isFile) add(item)
            }
        }
    }

    @Synchronized fun import(uri: Uri): MediaItem {
        val resolver = app.contentResolver
        val name = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { if (it.moveToFirst()) it.getString(0) else null } ?: "Imported media"
        val mime = resolver.getType(uri)
        val kind = MediaTypeDetector.detect(mime, name)
            ?: throw IllegalArgumentException("Choose an audio or video file.")
        val id = UUID.randomUUID().toString()
        val ext = name.substringAfterLast('.', "").lowercase()
            .takeIf { it.matches(Regex("[a-z0-9]{1,10}")) } ?: if (kind == MediaKind.VIDEO) "video" else "audio"
        val stored = "$id.$ext"
        val target = File(dir, stored)
        try {
            val input = resolver.openInputStream(uri) ?: throw IllegalArgumentException("Cannot open selected file.")
            input.use { source -> target.outputStream().use { source.copyTo(it) } }
            require(target.length() > 0L) { "Selected file is empty." }
        } catch (e: Exception) {
            target.delete()
            throw e
        }
        val item = MediaItem(id, name.substringBeforeLast('.', name), name, stored,
            mime ?: "application/octet-stream", kind)
        save(items() + item)
        return item
    }

    @Synchronized fun update(item: MediaItem) {
        save(items().map { if (it.id == item.id) item else it })
    }

    @Synchronized fun delete(item: MediaItem) {
        fileFor(item).delete()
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

    private fun save(items: List<MediaItem>) {
        val array = JSONArray()
        items.forEach { item ->
            array.put(JSONObject().apply {
                put("id", item.id); put("title", item.title); put("fileName", item.fileName)
                put("storedName", item.storedName); put("mimeType", item.mimeType)
                put("kind", item.kind.name); put("durationMs", item.durationMs)
                put("category", item.category); put("isFavorite", item.isFavorite)
            })
        }
        prefs.edit().putString("items", array.toString()).apply()
    }

    private fun JSONObject.toItem() = MediaItem(
        getString("id"), getString("title"), getString("fileName"), getString("storedName"),
        getString("mimeType"), MediaKind.valueOf(getString("kind")), optLong("durationMs"),
        optString("category", "Uncategorized"), optBoolean("isFavorite")
    )
}
