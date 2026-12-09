package com.jaackdoe.voicedrop.data

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import java.io.File
import java.io.FileNotFoundException
import java.util.concurrent.ConcurrentHashMap

/** Test-only provider exposing deterministic files to the app's SAF import code. */
class TestMediaProvider : ContentProvider() {
    override fun onCreate() = true

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?
    ): Cursor {
        val fixture = fixtures[uri.lastPathSegment] ?: throw FileNotFoundException(uri.toString())
        val columns = projection ?: arrayOf(OpenableColumns.DISPLAY_NAME)
        return MatrixCursor(columns).apply {
            addRow(columns.map { column ->
                when (column) {
                    OpenableColumns.DISPLAY_NAME -> fixture.displayName
                    OpenableColumns.SIZE -> fixture.file.length()
                    else -> null
                }
            }.toTypedArray())
        }
    }

    override fun getType(uri: Uri): String? =
        fixtures[uri.lastPathSegment]?.mimeType

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
        val file = fixtures[uri.lastPathSegment]?.file
            ?: throw FileNotFoundException(uri.toString())
        return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
    }

    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int = 0

    data class Fixture(val file: File, val displayName: String, val mimeType: String)

    companion object {
        val fixtures = ConcurrentHashMap<String, Fixture>()
        const val AUTHORITY = "com.jaackdoe.voicedrop.testmedia"
    }
}
