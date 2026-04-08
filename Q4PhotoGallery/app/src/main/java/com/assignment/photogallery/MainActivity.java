package com.assignment.photogallery;

import android.Manifest;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.net.Uri;
import android.os.Bundle;
import android.provider.MediaStore;
import android.view.View;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.documentfile.provider.DocumentFile;
import androidx.recyclerview.widget.GridLayoutManager;

import com.assignment.photogallery.databinding.ActivityMainBinding;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class MainActivity extends AppCompatActivity implements GalleryAdapter.OnImageClickListener {

    private static final String PREFS_NAME = "photo_gallery_preferences";
    private static final String KEY_FOLDER_URI = "selected_folder_uri";
    private static final String EXTRA_IMAGE_URI = "extra_image_uri";

    private ActivityMainBinding binding;
    private GalleryAdapter galleryAdapter;
    private Uri selectedFolderUri;
    private Uri pendingCaptureUri;

    private final ActivityResultLauncher<Intent> folderPickerLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() != RESULT_OK || result.getData() == null) {
                    return;
                }

                Uri treeUri = result.getData().getData();
                if (treeUri == null) {
                    return;
                }

                int persistableFlags = result.getData().getFlags()
                        & (Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);

                if (persistableFlags != 0) {
                    try {
                        getContentResolver().takePersistableUriPermission(treeUri, persistableFlags);
                    } catch (SecurityException | IllegalArgumentException exception) {
                        Toast.makeText(this, R.string.error_folder_permission, Toast.LENGTH_SHORT).show();
                        return;
                    }
                }

                DocumentFile selectedFolder;
                try {
                    selectedFolder = DocumentFile.fromTreeUri(this, treeUri);
                } catch (Exception exception) {
                    selectedFolder = null;
                }

                boolean folderReadable;
                try {
                    folderReadable = selectedFolder != null && selectedFolder.exists() && selectedFolder.canRead();
                } catch (Exception exception) {
                    folderReadable = false;
                }

                if (!folderReadable) {
                    Toast.makeText(this, R.string.error_opening_folder, Toast.LENGTH_SHORT).show();
                    return;
                }

                selectedFolderUri = treeUri;
                saveSelectedFolder(treeUri);
                refreshGallery();
            });

    private final ActivityResultLauncher<String> cameraPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) {
                    launchCamera();
                } else {
                    Toast.makeText(this, R.string.error_camera_permission_denied, Toast.LENGTH_SHORT).show();
                }
            });

    private final ActivityResultLauncher<Intent> cameraLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (pendingCaptureUri == null) {
                    return;
                }

                revokeUriPermission(
                        pendingCaptureUri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                );

                if (result.getResultCode() == RESULT_OK) {
                    Toast.makeText(this, R.string.message_photo_saved, Toast.LENGTH_SHORT).show();
                    refreshGallery();
                } else {
                    deletePendingCaptureIfNeeded();
                    Toast.makeText(this, R.string.message_capture_cancelled, Toast.LENGTH_SHORT).show();
                }

                pendingCaptureUri = null;
            });

    private final ActivityResultLauncher<Intent> imageDetailsLauncher =
            registerForActivityResult(new ActivityResultContracts.StartActivityForResult(), result -> {
                if (result.getResultCode() == RESULT_OK) {
                    refreshGallery();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        galleryAdapter = new GalleryAdapter(this);
        binding.galleryRecyclerView.setLayoutManager(new GridLayoutManager(this, 3));
        binding.galleryRecyclerView.setAdapter(galleryAdapter);

        binding.chooseFolderButton.setOnClickListener(view -> selectFolder());
        binding.takePhotoButton.setOnClickListener(view -> requestCameraAndCapture());

        restoreSelectedFolder();
        refreshGallery();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (selectedFolderUri != null) {
            refreshGallery();
        }
    }

    @Override
    public void onImageClicked(ImageItem imageItem) {
        Intent intent = new Intent(this, ImageDetailsActivity.class);
        intent.putExtra(EXTRA_IMAGE_URI, imageItem.getImageUri().toString());
        imageDetailsLauncher.launch(intent);
    }

    private void selectFolder() {
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        intent.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION);
        intent.addFlags(Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
        intent.addFlags(Intent.FLAG_GRANT_PREFIX_URI_PERMISSION);
        folderPickerLauncher.launch(intent);
    }

    private void requestCameraAndCapture() {
        if (selectedFolderUri == null) {
            Toast.makeText(this, R.string.error_select_folder_first, Toast.LENGTH_SHORT).show();
            return;
        }

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                != PackageManager.PERMISSION_GRANTED) {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA);
            return;
        }

        launchCamera();
    }

    private void launchCamera() {
        pendingCaptureUri = createImageOutputUri();
        if (pendingCaptureUri == null) {
            Toast.makeText(this, R.string.error_creating_file, Toast.LENGTH_SHORT).show();
            return;
        }

        Intent cameraIntent = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
        if (cameraIntent.resolveActivity(getPackageManager()) == null) {
            deletePendingCaptureIfNeeded();
            Toast.makeText(this, R.string.error_camera_unavailable, Toast.LENGTH_SHORT).show();
            pendingCaptureUri = null;
            return;
        }

        cameraIntent.putExtra(MediaStore.EXTRA_OUTPUT, pendingCaptureUri);
        cameraIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION);

        List<ResolveInfo> resolvers = getPackageManager().queryIntentActivities(
                cameraIntent,
                PackageManager.MATCH_DEFAULT_ONLY
        );
        for (ResolveInfo resolveInfo : resolvers) {
            grantUriPermission(
                    resolveInfo.activityInfo.packageName,
                    pendingCaptureUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            );
        }

        cameraLauncher.launch(cameraIntent);
    }

    private Uri createImageOutputUri() {
        if (selectedFolderUri == null) {
            return null;
        }

        DocumentFile selectedFolder = DocumentFile.fromTreeUri(this, selectedFolderUri);
        if (selectedFolder == null || !selectedFolder.canWrite()) {
            return null;
        }

        String timestamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(new Date());
        DocumentFile createdFile = selectedFolder.createFile("image/jpeg", "IMG_" + timestamp + ".jpg");
        return createdFile == null ? null : createdFile.getUri();
    }

    private void refreshGallery() {
        if (selectedFolderUri == null) {
            binding.currentFolderText.setText(R.string.no_folder_selected);
            galleryAdapter.submitItems(Collections.emptyList());
            showEmptyState(true);
            return;
        }

        try {
            binding.currentFolderText.setText(getString(
                    R.string.selected_folder_format,
                    StorageUtils.describeFolder(selectedFolderUri)
            ));

            List<ImageItem> imageItems = loadImagesFromFolder(selectedFolderUri);
            galleryAdapter.submitItems(imageItems);
            showEmptyState(imageItems.isEmpty());
        } catch (Exception exception) {
            Toast.makeText(this, R.string.error_opening_folder, Toast.LENGTH_SHORT).show();
            clearSelectedFolder();
        }
    }

    @NonNull
    private List<ImageItem> loadImagesFromFolder(@NonNull Uri treeUri) {
        List<ImageItem> imageItems = new ArrayList<>();
        DocumentFile selectedFolder = DocumentFile.fromTreeUri(this, treeUri);
        if (selectedFolder == null || !selectedFolder.exists()) {
            Toast.makeText(this, R.string.error_opening_folder, Toast.LENGTH_SHORT).show();
            clearSelectedFolder();
            return imageItems;
        }

        DocumentFile[] files;
        try {
            files = selectedFolder.listFiles();
        } catch (SecurityException exception) {
            Toast.makeText(this, R.string.error_opening_folder, Toast.LENGTH_SHORT).show();
            clearSelectedFolder();
            return imageItems;
        }

        for (DocumentFile file : files) {
            if (!file.isFile() || !isImageFile(file)) {
                continue;
            }

            String name = file.getName() == null ? getString(R.string.unknown_image_name) : file.getName();
            imageItems.add(new ImageItem(
                    file.getUri(),
                    name,
                    file.length(),
                    file.lastModified(),
                    StorageUtils.describePath(this, file.getUri())
            ));
        }

        imageItems.sort(Comparator.comparingLong(ImageItem::getLastModified).reversed());
        return imageItems;
    }

    private boolean isImageFile(DocumentFile file) {
        String type = file.getType();
        if (type != null && type.startsWith("image/")) {
            return true;
        }

        String name = file.getName();
        if (name == null) {
            return false;
        }

        String lowerName = name.toLowerCase(Locale.US);
        return lowerName.endsWith(".jpg")
                || lowerName.endsWith(".jpeg")
                || lowerName.endsWith(".png")
                || lowerName.endsWith(".webp");
    }

    private void showEmptyState(boolean showEmptyState) {
        binding.emptyStateText.setVisibility(showEmptyState ? View.VISIBLE : View.GONE);
    }

    private void restoreSelectedFolder() {
        SharedPreferences preferences = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
        String savedUri = preferences.getString(KEY_FOLDER_URI, null);
        if (savedUri != null && !savedUri.trim().isEmpty()) {
            try {
                selectedFolderUri = Uri.parse(savedUri);
            } catch (Exception exception) {
                selectedFolderUri = null;
            }
        }
    }

    private void saveSelectedFolder(Uri treeUri) {
        getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                .edit()
                .putString(KEY_FOLDER_URI, treeUri.toString())
                .apply();
    }

    private void clearSelectedFolder() {
        selectedFolderUri = null;
        getSharedPreferences(PREFS_NAME, MODE_PRIVATE)
                .edit()
                .remove(KEY_FOLDER_URI)
                .apply();
        binding.currentFolderText.setText(R.string.no_folder_selected);
        galleryAdapter.submitItems(Collections.emptyList());
        showEmptyState(true);
    }

    private void deletePendingCaptureIfNeeded() {
        if (pendingCaptureUri == null) {
            return;
        }

        DocumentFile pendingFile = DocumentFile.fromSingleUri(this, pendingCaptureUri);
        if (pendingFile != null) {
            pendingFile.delete();
        }
    }
}
