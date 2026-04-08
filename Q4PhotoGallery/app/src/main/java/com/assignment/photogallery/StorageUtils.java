package com.assignment.photogallery;

import android.content.Context;
import android.net.Uri;
import android.provider.DocumentsContract;

import androidx.annotation.NonNull;
import androidx.exifinterface.media.ExifInterface;

import java.io.IOException;
import java.io.InputStream;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public final class StorageUtils {

    private StorageUtils() {
    }

    public static String describeFolder(@NonNull Uri treeUri) {
        try {
            String documentId = DocumentsContract.getTreeDocumentId(treeUri);
            int separatorIndex = documentId.indexOf(':');
            if (separatorIndex >= 0 && separatorIndex < documentId.length() - 1) {
                return documentId.substring(separatorIndex + 1);
            }
            return documentId;
        } catch (IllegalArgumentException exception) {
            return treeUri.toString();
        }
    }

    public static String describePath(@NonNull Context context, @NonNull Uri fileUri) {
        try {
            if (DocumentsContract.isDocumentUri(context, fileUri)) {
                String documentId = DocumentsContract.getDocumentId(fileUri);
                int separatorIndex = documentId.indexOf(':');
                if (separatorIndex >= 0 && separatorIndex < documentId.length() - 1) {
                    return documentId.substring(separatorIndex + 1);
                }
                return documentId;
            }
        } catch (IllegalArgumentException ignored) {
        }

        String rawPath = fileUri.getPath();
        return rawPath == null ? fileUri.toString() : rawPath;
    }

    public static String formatFileSize(long sizeInBytes) {
        if (sizeInBytes < 1024) {
            return sizeInBytes + " B";
        }
        double sizeInKb = sizeInBytes / 1024d;
        if (sizeInKb < 1024) {
            return String.format(Locale.US, "%.2f KB", sizeInKb);
        }
        double sizeInMb = sizeInKb / 1024d;
        if (sizeInMb < 1024) {
            return String.format(Locale.US, "%.2f MB", sizeInMb);
        }
        return String.format(Locale.US, "%.2f GB", sizeInMb / 1024d);
    }

    public static String formatTimestamp(long timeInMillis) {
        if (timeInMillis <= 0) {
            return "Not available";
        }
        SimpleDateFormat displayFormat = new SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault());
        return displayFormat.format(new Date(timeInMillis));
    }

    public static String resolveDateTaken(@NonNull Context context, @NonNull Uri imageUri, long fallbackTimeInMillis) {
        try (InputStream inputStream = context.getContentResolver().openInputStream(imageUri)) {
            if (inputStream != null) {
                ExifInterface exifInterface = new ExifInterface(inputStream);
                String rawExifDate = exifInterface.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL);
                if (rawExifDate == null || rawExifDate.trim().isEmpty()) {
                    rawExifDate = exifInterface.getAttribute(ExifInterface.TAG_DATETIME);
                }

                if (rawExifDate != null && !rawExifDate.trim().isEmpty()) {
                    return parseExifDate(rawExifDate);
                }
            }
        } catch (IOException ignored) {
        }

        return formatTimestamp(fallbackTimeInMillis);
    }

    private static String parseExifDate(String rawExifDate) {
        SimpleDateFormat exifFormat = new SimpleDateFormat("yyyy:MM:dd HH:mm:ss", Locale.US);
        try {
            Date date = exifFormat.parse(rawExifDate);
            if (date != null) {
                return formatTimestamp(date.getTime());
            }
        } catch (ParseException ignored) {
        }
        return rawExifDate;
    }
}
