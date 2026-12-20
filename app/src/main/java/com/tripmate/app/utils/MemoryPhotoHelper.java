package com.tripmate.app.utils;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;

/**
 * Kullanıcının galeriden seçtiği kişisel anı fotoğrafını uygulama içi güvenli klasöre
 * optimize edilmiş JPEG olarak kopyalar (URI izin kaybı yaşanmaz).
 */
public final class MemoryPhotoHelper {

    private static final String MEMORY_DIR = "memory_photos";
    private static final int MAX_DIMENSION = 1280;

    private MemoryPhotoHelper() {
    }

    public static String saveMemoryPhoto(Context context, long placeId, Uri sourceUri) throws IOException {
        if (context == null || sourceUri == null) {
            return "";
        }

        Bitmap bitmap;
        try (InputStream is = context.getContentResolver().openInputStream(sourceUri)) {
            if (is == null) {
                throw new IOException("Fotoğraf okunamadı.");
            }
            bitmap = BitmapFactory.decodeStream(is);
        }
        if (bitmap == null) {
            throw new IOException("Geçersiz görsel formatı.");
        }

        Bitmap scaled = scaleDownIfNeeded(bitmap);
        File dir = new File(context.getFilesDir(), MEMORY_DIR);
        if (!dir.exists()) {
            //noinspection ResultOfMethodCallIgnored
            dir.mkdirs();
        }
        File outFile = new File(dir, "place_" + placeId + "_" + System.currentTimeMillis() + ".jpg");
        try (FileOutputStream fos = new FileOutputStream(outFile)) {
            scaled.compress(Bitmap.CompressFormat.JPEG, 85, fos);
        } finally {
            if (scaled != bitmap) {
                scaled.recycle();
            }
            bitmap.recycle();
        }
        return outFile.getAbsolutePath();
    }

    public static void deletePhotoIfExists(String path) {
        if (path == null || path.trim().isEmpty()) {
            return;
        }
        File f = new File(path);
        if (f.exists()) {
            //noinspection ResultOfMethodCallIgnored
            f.delete();
        }
    }

    private static Bitmap scaleDownIfNeeded(Bitmap original) {
        int width = original.getWidth();
        int height = original.getHeight();
        int maxSide = Math.max(width, height);
        if (maxSide <= MAX_DIMENSION) {
            return original;
        }
        float ratio = (float) MAX_DIMENSION / (float) maxSide;
        int newWidth = Math.max(1, Math.round(width * ratio));
        int newHeight = Math.max(1, Math.round(height * ratio));
        return Bitmap.createScaledBitmap(original, newWidth, newHeight, true);
    }
}
