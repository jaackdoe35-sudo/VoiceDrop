package com.jaackdoe.voicedrop.data;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.ParcelFileDescriptor;
import android.provider.OpenableColumns;
import android.util.Base64;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.OutputStream;

/** Test-only provider serving small deterministic fixtures encoded in their content URI. */
public final class TestMediaProvider extends ContentProvider {
    public static final String AUTHORITY = "com.jaackdoe.voicedrop.testmedia";

    @Override public boolean onCreate() { return true; }

    private byte[] fixtureBytes(Uri uri) throws FileNotFoundException {
        String encoded = uri.getQueryParameter("data");
        if (encoded == null || encoded.length() > 65536) {
            throw new FileNotFoundException("Missing or oversized fixture payload");
        }
        try {
            return Base64.decode(encoded, Base64.DEFAULT);
        } catch (IllegalArgumentException e) {
            throw new FileNotFoundException("Invalid fixture payload");
        }
    }

    @Override public Cursor query(Uri uri, String[] projection, String selection,
                                  String[] selectionArgs, String sortOrder) {
        try {
            byte[] bytes = fixtureBytes(uri);
            String displayName = uri.getQueryParameter("name");
            String[] columns = projection != null ? projection :
                    new String[]{OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE};
            MatrixCursor cursor = new MatrixCursor(columns);
            Object[] row = new Object[columns.length];
            for (int i = 0; i < columns.length; i++) {
                if (OpenableColumns.DISPLAY_NAME.equals(columns[i])) row[i] = displayName;
                else if (OpenableColumns.SIZE.equals(columns[i])) {
                    String sizeMode = uri.getQueryParameter("sizeMode");
                    if ("unknown".equals(sizeMode)) row[i] = null;
                    else if ("underreported".equals(sizeMode)) row[i] = Math.min(1, bytes.length);
                    else row[i] = bytes.length;
                }
            }
            cursor.addRow(row);
            return cursor;
        } catch (FileNotFoundException e) {
            throw new IllegalArgumentException(e);
        }
    }

    @Override public String getType(Uri uri) { return uri.getQueryParameter("mime"); }

    @Override public ParcelFileDescriptor openFile(Uri uri, String mode) throws FileNotFoundException {
        final byte[] bytes = fixtureBytes(uri);
        try {
            ParcelFileDescriptor[] pipe = ParcelFileDescriptor.createPipe();
            Thread writer = new Thread(() -> {
                try (OutputStream output = new ParcelFileDescriptor.AutoCloseOutputStream(pipe[1])) {
                    output.write(bytes);
                } catch (IOException ignored) { }
            }, "voicedrop-test-fixture");
            writer.start();
            return pipe[0];
        } catch (IOException e) {
            throw new FileNotFoundException("Unable to open fixture pipe: " + e.getMessage());
        }
    }

    @Override public Uri insert(Uri uri, ContentValues values) { return null; }
    @Override public int delete(Uri uri, String selection, String[] selectionArgs) { return 0; }
    @Override public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) { return 0; }
}
