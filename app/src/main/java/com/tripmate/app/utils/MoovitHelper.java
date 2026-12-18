package com.tripmate.app.utils;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;

import java.util.Locale;

/**
 * Moovit şehir içi toplu taşıma yönlendirme yardımcısı.
 * Moovit yüklü değilse kullanıcıyı Google Play mağaza sayfasına yönlendirir.
 */
public final class MoovitHelper {

    private static final String MOOVIT_PLAY_STORE_URL =
            "https://play.google.com/store/apps/details?id=com.tranzmate";

    private MoovitHelper() {
    }

    public static void openDirections(Context context, double destLat, double destLon, String destName) {
        if (context == null) {
            return;
        }
        String safeName = destName != null ? destName : "";
        String encodedName = Uri.encode(safeName);
        String uriString = String.format(
                Locale.US,
                "moovit://directions?dest_lat=%.6f&dest_lon=%.6f&dest_name=%s&auto_run=true",
                destLat,
                destLon,
                encodedName
        );

        Intent moovitIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(uriString));
        moovitIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);

        try {
            context.startActivity(moovitIntent);
        } catch (ActivityNotFoundException e) {
            Intent storeIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(MOOVIT_PLAY_STORE_URL));
            storeIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            try {
                context.startActivity(storeIntent);
            } catch (ActivityNotFoundException ex) {
                Toast.makeText(context, "Moovit açılamadı ve mağaza sayfasına ulaşılamadı.", Toast.LENGTH_SHORT).show();
            }
        }
    }
}
