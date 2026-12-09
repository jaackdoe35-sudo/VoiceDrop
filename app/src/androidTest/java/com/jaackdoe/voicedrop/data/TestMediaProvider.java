package com.jaackdoe.voicedrop.data;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;

import java.io.File;
import java.io.FileNotFoundException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Java implementation keeps the fixture provider independent of Kotlin runtime in the target process. */
public final class TestMediaProvider extends ContentProvider {
    public static final String AUTHORITY = "com.jaackdoe.voicedrop.testmedia";
    public static final Map<String, Fixture> FIXTURES = new ConcurrentHashMap<>();

    public static final class Fixture {
        public final File file;
        public final String displayName;
        public final String mimeType;

        public Fixture(File file, String displayName, String mimeType) {
            this.file = file;
            this.displayName = displayName;
            this.mimeType = mimeType;
        }
    }

    @Override public boolean onCreate() { return true; }

    @Override public Cursor query(Uri uri, String[] projection, String selection,
                                  String[] selectionArgs, String sortOrder) {
        Fixture fixture = FIXTURES.get(uri.getLastPathSegment());
        if (fixture == null) throw new IllegalArgumentException("Unknown fixture: " + uri);
        String[] columns = projection != null ? projection : new String[]{OpenableColumns.DISPLAY_NAME};
        MatrixCursor cursor = new MatrixCursor(columns);
        Object[] row = new Object[columns.length];
        for (int i = 0; i < columns.length; i++) {
            if (OpenableColumns.DISPLAY_NAME.equals(columns[i])) row[i] = fixture.displayName;
            else if (OpenableColumns.SIZE.equals(columns[i])) row[i] = fixture.file.length();
        }
        cursor.addRow(row);
        return cursor;
    }

    @Override public String getType(Uri uri) {
        Fixture fixture = FIXTURES.get(uri.getLastPathSegment());
        return fixture == null ? null : fixture.mimeType;
    }

    @Override public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        Fixture fixture = FIXTURES.get(uri.getLastPathSegment());
        if (fixture == null) throw new FileNotFoundException(uri.toString());
        return ParcelFileDescriptor.open(fixture.file, ParcelFileDescriptor.MODE_READ_ONLY);
    }

    @Override public Uri insert(Uri uri, ContentValues values) { return null; }
    @Override public int delete(Uri uri, String selection, String[] selectionArgs) { return 0; }
    @Override public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) { return 0; }
}
