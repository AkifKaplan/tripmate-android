package com.tripmate.app.utils;

import android.content.Context;
import android.content.Intent;

import com.tripmate.app.data.local.entity.Trip;
import com.tripmate.app.data.local.entity.TripPlace;

import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Seyahat tarihlerini, gezilecek yerler listesini ve tahmini bütçe özetini metin olarak paylaşır.
 */
public final class ShareHelper {

    private static final Locale TR_LOCALE = new Locale("tr", "TR");

    private ShareHelper() {
    }

    public static void shareTripPlan(Context context, Trip trip, List<TripPlace> places) {
        if (context == null || trip == null) {
            return;
        }

        SimpleDateFormat dateFormat = new SimpleDateFormat("dd MMMM yyyy", TR_LOCALE);
        NumberFormat currencyFormat = NumberFormat.getNumberInstance(TR_LOCALE);
        currencyFormat.setMaximumFractionDigits(0);

        String startStr = dateFormat.format(new Date(trip.getStartDateMillis()));
        String endStr = dateFormat.format(new Date(trip.getEndDateMillis()));

        StringBuilder sb = new StringBuilder();
        sb.append("TripMate Seyahat Planım: ").append(trip.getCityName()).append("\n");
        sb.append("Tarihler: ").append(startStr).append(" - ").append(endStr).append("\n");
        sb.append("Tahmini Bütçe: ").append(currencyFormat.format(trip.getEstimatedBudget())).append(" TL\n\n");
        sb.append("Gezilecek Yerler:\n");

        if (places == null || places.isEmpty()) {
            sb.append("- Henüz mekan eklenmedi.\n");
        } else {
            for (TripPlace place : places) {
                sb.append(place.isVisited() ? "[x] " : "[ ] ")
                        .append(place.getName());
                if (place.getNote() != null && !place.getNote().trim().isEmpty()) {
                    sb.append(" (Not: ").append(place.getNote().trim()).append(")");
                }
                sb.append("\n");
            }
        }
        sb.append("\nTripMate – Akıllı Seyahat Asistanı ile hazırlandı.");

        Intent sendIntent = new Intent(Intent.ACTION_SEND);
        sendIntent.setType("text/plain");
        sendIntent.putExtra(Intent.EXTRA_SUBJECT, trip.getCityName() + " Seyahat Planı");
        sendIntent.putExtra(Intent.EXTRA_TEXT, sb.toString());

        Intent chooser = Intent.createChooser(sendIntent, "Seyahat Planını Paylaş");
        context.startActivity(chooser);
    }
}
