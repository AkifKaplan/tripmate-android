package com.tripmate.app.utils;

import android.view.View;
import android.widget.ImageView;
import androidx.appcompat.app.AlertDialog;
import com.bumptech.glide.Glide;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.tripmate.app.R;

public final class PlacePhotos {
    private PlacePhotos() {}

    public static void bind(ImageView photo, View action, String name, String url) {
        boolean hasImage = url != null && !url.trim().isEmpty();
        Glide.with(photo).load(hasImage ? url : null)
                .centerCrop().placeholder(R.drawable.bg_city_placeholder)
                .fallback(R.drawable.ic_map_pin).error(R.drawable.ic_map_pin).into(photo);
        action.setContentDescription(hasImage ? name + ", fotoğrafı büyüt" : name);
        action.setOnClickListener(hasImage ? v -> preview(v, name, url) : null);
        action.setClickable(hasImage);
    }

    private static void preview(View source, String name, String url) {
        ImageView image = new ImageView(source.getContext());
        image.setAdjustViewBounds(true);
        image.setScaleType(ImageView.ScaleType.FIT_CENTER);
        image.setMaxHeight((int) (source.getResources().getDisplayMetrics().heightPixels * 0.55f));
        image.setContentDescription(name);
        AlertDialog dialog = new MaterialAlertDialogBuilder(source.getContext())
                .setTitle(name).setView(image).setPositiveButton("Kapat", null).show();
        com.bumptech.glide.RequestManager requests = Glide.with(source);
        requests.load(url).fitCenter().error(R.drawable.ic_map_pin).into(image);
        dialog.setOnDismissListener(d -> requests.clear(image));
    }
}
