package com.assignment.photogallery;

import android.net.Uri;

public class ImageItem {

    private final Uri imageUri;
    private final String displayName;
    private final long sizeInBytes;
    private final long lastModified;
    private final String pathDescription;

    public ImageItem(Uri imageUri, String displayName, long sizeInBytes, long lastModified, String pathDescription) {
        this.imageUri = imageUri;
        this.displayName = displayName;
        this.sizeInBytes = sizeInBytes;
        this.lastModified = lastModified;
        this.pathDescription = pathDescription;
    }

    public Uri getImageUri() {
        return imageUri;
    }

    public String getDisplayName() {
        return displayName;
    }

    public long getSizeInBytes() {
        return sizeInBytes;
    }

    public long getLastModified() {
        return lastModified;
    }

    public String getPathDescription() {
        return pathDescription;
    }
}
