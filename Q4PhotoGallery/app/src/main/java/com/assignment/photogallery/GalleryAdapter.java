package com.assignment.photogallery;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.assignment.photogallery.databinding.ItemImageBinding;
import com.bumptech.glide.Glide;

import java.util.ArrayList;
import java.util.List;

public class GalleryAdapter extends RecyclerView.Adapter<GalleryAdapter.ImageViewHolder> {

    public interface OnImageClickListener {
        void onImageClicked(ImageItem imageItem);
    }

    private final List<ImageItem> imageItems = new ArrayList<>();
    private final OnImageClickListener onImageClickListener;

    public GalleryAdapter(OnImageClickListener onImageClickListener) {
        this.onImageClickListener = onImageClickListener;
    }

    public void submitItems(List<ImageItem> newItems) {
        imageItems.clear();
        imageItems.addAll(newItems);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ImageViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        LayoutInflater layoutInflater = LayoutInflater.from(parent.getContext());
        ItemImageBinding binding = ItemImageBinding.inflate(layoutInflater, parent, false);
        return new ImageViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull ImageViewHolder holder, int position) {
        holder.bind(imageItems.get(position));
    }

    @Override
    public int getItemCount() {
        return imageItems.size();
    }

    class ImageViewHolder extends RecyclerView.ViewHolder {

        private final ItemImageBinding binding;

        ImageViewHolder(ItemImageBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(ImageItem imageItem) {
            binding.imageNameText.setText(imageItem.getDisplayName());
            Glide.with(binding.galleryImageView.getContext())
                    .load(imageItem.getImageUri())
                    .centerCrop()
                    .placeholder(android.R.drawable.ic_menu_gallery)
                    .into(binding.galleryImageView);

            binding.getRoot().setOnClickListener(view -> onImageClickListener.onImageClicked(imageItem));
        }
    }
}
