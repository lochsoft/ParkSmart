package com.lochana.parkingassistant;

import android.content.Context;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;

import java.util.ArrayList;
import java.util.List;

public class ImageAdapter extends RecyclerView.Adapter<ImageAdapter.ImageViewHolder> {
    private final Context context;
    private final List<Object> imageItems; // Supports String (URL) or Uri (local image)

    public ImageAdapter(Context context, List<Object> imageItems) {
        this.context = context;
        this.imageItems = imageItems != null ? imageItems : new ArrayList<>();
    }

    // Set a single image (Uri or String)
    public void setImage(Object imageItem) {
        imageItems.clear();
        if (imageItem != null) {
            imageItems.add(imageItem);
        }
        notifyDataSetChanged();
    }

    // Clear all images
    public void clearImages() {
        imageItems.clear();
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public ImageViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_image, parent, false);
        return new ImageViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ImageViewHolder holder, int position) {
        Object item = imageItems.get(position);
        if (item instanceof String) {
            Glide.with(context).load((String) item).into(holder.imageView);
        } else if (item instanceof Uri) {
            Glide.with(context).load((Uri) item).into(holder.imageView);
        }
    }

    @Override
    public int getItemCount() {
        return imageItems.size();
    }

    public static class ImageViewHolder extends RecyclerView.ViewHolder {
        ImageView imageView;

        public ImageViewHolder(View view) {
            super(view);
            imageView = view.findViewById(R.id.imageView);
        }
    }
}

//package com.lochana.parkingassistant;
//
//import android.content.Context;
//import android.view.LayoutInflater;
//import android.view.View;
//import android.view.ViewGroup;
//import android.widget.ImageView;
//
//import androidx.annotation.NonNull;
//import androidx.recyclerview.widget.RecyclerView;
//
//import com.bumptech.glide.Glide;
//import java.util.List;
//
//public class ImageAdapter extends RecyclerView.Adapter<ImageAdapter.ImageViewHolder> {
//
//    private final List<String> imageUrls;
//    private final Context context;
//
//    public ImageAdapter(Context context, List<String> imageUrls) {
//        this.context = context;
//        this.imageUrls = imageUrls;
//    }
//
//    public static class ImageViewHolder extends RecyclerView.ViewHolder {
//        ImageView imageView;
//
//        public ImageViewHolder(View view) {
//            super(view);
//            imageView = view.findViewById(R.id.imageView);
//        }
//    }
//
//    @NonNull
//    @Override
//    public ImageViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
//        View view = LayoutInflater.from(context).inflate(R.layout.item_image, parent, false);
//        return new ImageViewHolder(view);
//    }
//
//    @Override
//    public void onBindViewHolder(@NonNull ImageViewHolder holder, int position) {
//        String url = imageUrls.get(position);
//        Glide.with(context).load(url).into(holder.imageView);
//    }
//
//    @Override
//    public int getItemCount() {
//        return imageUrls.size();
//    }
//}
