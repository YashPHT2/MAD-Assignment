package com.assignment.photogallery;

import android.net.Uri;
import android.os.Bundle;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.documentfile.provider.DocumentFile;

import com.assignment.photogallery.databinding.ActivityImageDetailsBinding;
import com.bumptech.glide.Glide;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;

public class ImageDetailsActivity extends AppCompatActivity {

    private static final String EXTRA_IMAGE_URI = "extra_image_uri";

    private ActivityImageDetailsBinding binding;
    private Uri imageUri;
    private DocumentFile imageFile;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityImageDetailsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        String imageUriString = getIntent().getStringExtra(EXTRA_IMAGE_URI);
        if (imageUriString == null || imageUriString.trim().isEmpty()) {
            finish();
            return;
        }

        imageUri = Uri.parse(imageUriString);
        imageFile = DocumentFile.fromSingleUri(this, imageUri);
        if (imageFile == null) {
            finish();
            return;
        }

        bindImageDetails();

        binding.backButton.setOnClickListener(view -> finish());
        binding.deleteButton.setOnClickListener(view -> showDeleteConfirmation());
    }

    private void bindImageDetails() {
        Glide.with(this)
                .load(imageUri)
                .centerInside()
                .placeholder(android.R.drawable.ic_menu_gallery)
                .into(binding.previewImageView);

        String displayName = imageFile.getName() == null
                ? getString(R.string.unknown_image_name)
                : imageFile.getName();

        binding.imageNameValue.setText(displayName);
        binding.imagePathValue.setText(StorageUtils.describePath(this, imageUri));
        binding.imageSizeValue.setText(StorageUtils.formatFileSize(imageFile.length()));
        binding.imageDateValue.setText(StorageUtils.resolveDateTaken(this, imageUri, imageFile.lastModified()));
    }

    private void showDeleteConfirmation() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.delete_dialog_title)
                .setMessage(R.string.delete_dialog_message)
                .setPositiveButton(R.string.action_delete, (dialog, which) -> deleteImage())
                .setNegativeButton(R.string.action_cancel, null)
                .show();
    }

    private void deleteImage() {
        if (imageFile != null && imageFile.delete()) {
            Toast.makeText(this, R.string.message_image_deleted, Toast.LENGTH_SHORT).show();
            setResult(RESULT_OK);
            finish();
            return;
        }

        Toast.makeText(this, R.string.error_delete_failed, Toast.LENGTH_SHORT).show();
    }
}
