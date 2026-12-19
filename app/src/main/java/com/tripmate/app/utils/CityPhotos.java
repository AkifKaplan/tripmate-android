package com.tripmate.app.utils;

import android.graphics.drawable.Drawable;
import android.widget.ImageView;

import com.bumptech.glide.Glide;
import com.bumptech.glide.RequestBuilder;
import com.bumptech.glide.RequestManager;
import com.tripmate.app.R;
import com.tripmate.app.data.local.entity.City;

public final class CityPhotos {
    private CityPhotos() {}

    public static void show(ImageView target, City city) {
        RequestManager glide = Glide.with(target);
        RequestBuilder<Drawable> local = glide
                .load("file:///android_asset/city_photos/" + city.getId() + ".jpg")
                .centerCrop()
                .error(R.drawable.bg_city_placeholder);
        String url = city.getImageUrl();
        if (url == null || url.trim().isEmpty()) {
            local.into(target);
            return;
        }
        // Ağ isteği sürerken ve başarısız olduğunda aynı ilin fotoğrafını göster.
        glide.load(url.trim())
                .centerCrop()
                .placeholder(R.drawable.bg_city_placeholder)
                .thumbnail(local.clone())
                .error(local)
                .into(target);
    }
}
