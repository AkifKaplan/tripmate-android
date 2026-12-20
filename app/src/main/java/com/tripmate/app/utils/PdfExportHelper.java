package com.tripmate.app.utils;

import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.pdf.PdfDocument;
import android.net.Uri;
import android.widget.Toast;

import androidx.core.content.FileProvider;

import com.tripmate.app.data.local.entity.Expense;
import com.tripmate.app.data.local.entity.PackingItem;
import com.tripmate.app.data.local.entity.Trip;
import com.tripmate.app.data.local.entity.TripPlace;

import java.io.File;
import java.io.FileOutputStream;
import java.text.NumberFormat;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Android'in yerleşik PdfDocument API'si ile harici kütüphane gerektirmeden
 * şık, çok sayfalı PDF seyahat planı oluşturup paylaşır.
 */
public final class PdfExportHelper {

    private static final int PAGE_WIDTH = 595;
    private static final int PAGE_HEIGHT = 842;
    private static final int MARGIN = 40;
    private static final Locale TR_LOCALE = new Locale("tr", "TR");

    private PdfExportHelper() {
    }

    public static void exportAndShareTripPdf(Context context,
                                             Trip trip,
                                             List<TripPlace> places,
                                             List<Expense> expenses,
                                             List<PackingItem> packingItems) {
        if (context == null || trip == null) {
            return;
        }

        SimpleDateFormat dateFormat = new SimpleDateFormat("dd MMMM yyyy", TR_LOCALE);
        NumberFormat currencyFormat = NumberFormat.getNumberInstance(TR_LOCALE);
        currencyFormat.setMaximumFractionDigits(0);

        PdfDocument document = new PdfDocument();
        Paint titlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        titlePaint.setColor(Color.WHITE);
        titlePaint.setTextSize(22f);
        titlePaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));

        Paint subtitlePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        subtitlePaint.setColor(Color.parseColor("#CCFBF1"));
        subtitlePaint.setTextSize(11.5f);

        Paint sectionPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        sectionPaint.setColor(Color.parseColor("#0F766E"));
        sectionPaint.setTextSize(14f);
        sectionPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));

        Paint bodyPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        bodyPaint.setColor(Color.parseColor("#1E293B"));
        bodyPaint.setTextSize(11.5f);

        Paint mutedPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        mutedPaint.setColor(Color.parseColor("#64748B"));
        mutedPaint.setTextSize(10f);

        Paint headerBgPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        headerBgPaint.setColor(Color.parseColor("#0F766E"));

        Paint dividerPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
        dividerPaint.setColor(Color.parseColor("#CBD5E1"));
        dividerPaint.setStrokeWidth(1f);

        int pageNum = 1;
        PdfDocument.Page page = document.startPage(new PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create());
        Canvas canvas = page.getCanvas();

        // Hero Header Box
        canvas.drawRoundRect(new RectF(MARGIN, MARGIN, PAGE_WIDTH - MARGIN, MARGIN + 92), 14, 14, headerBgPaint);
        String routeHeader = (trip.getOriginCityName() != null && !trip.getOriginCityName().isEmpty())
                ? trip.getOriginCityName() + " → " + trip.getCityName()
                : trip.getCityName() + " Seyahat Planı";
        canvas.drawText(routeHeader, MARGIN + 18, MARGIN + 34, titlePaint);

        String dateLine = dateFormat.format(new Date(trip.getStartDateMillis()))
                + " - " + dateFormat.format(new Date(trip.getEndDateMillis()))
                + "  •  " + trip.getTravelerCount() + " Kişi";
        canvas.drawText(dateLine, MARGIN + 18, MARGIN + 56, subtitlePaint);

        String transportLine = "";
        if (trip.getDistanceKm() > 0) {
            transportLine += "Mesafe: ~" + trip.getDistanceKm() + " km  •  ";
        }
        if (trip.getTransportType() != null && !trip.getTransportType().isEmpty()) {
            transportLine += "Ulaşım: " + trip.getTransportType() + "  •  ";
        }
        transportLine += "TripMate – Akıllı Seyahat Asistanı";
        canvas.drawText(transportLine, MARGIN + 18, MARGIN + 76, subtitlePaint);

        int y = MARGIN + 120;

        // 1. Bütçe Özeti
        double totalSpent = 0.0;
        if (expenses != null) {
            for (Expense e : expenses) {
                totalSpent += e.getAmount();
            }
        }
        double remaining = trip.getEstimatedBudget() - totalSpent;
        double perPerson = trip.getEstimatedBudget() / Math.max(1, trip.getTravelerCount());

        canvas.drawText("1. Bütçe Özeti", MARGIN, y, sectionPaint);
        y += 20;
        canvas.drawText("Tahmini Bütçe: " + currencyFormat.format(trip.getEstimatedBudget()) + " TL"
                + "   |   Kişi Başı: " + currencyFormat.format(perPerson) + " TL", MARGIN, y, bodyPaint);
        y += 18;
        canvas.drawText("Yapılan Harcama: " + currencyFormat.format(totalSpent) + " TL"
                + "   |   Kalan: " + currencyFormat.format(remaining) + " TL", MARGIN, y, bodyPaint);
        y += 14;
        canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, dividerPaint);
        y += 24;

        // 2. Gün Bazlı Gezi Programı
        canvas.drawText("2. Gün Bazlı Gezi Programı", MARGIN, y, sectionPaint);
        y += 20;

        if (places == null || places.isEmpty()) {
            canvas.drawText("- Henüz mekan eklenmedi.", MARGIN, y, bodyPaint);
            y += 20;
        } else {
            int lastDay = -1;
            for (TripPlace place : places) {
                if (y > PAGE_HEIGHT - 70) {
                    document.finishPage(page);
                    pageNum++;
                    page = document.startPage(new PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create());
                    canvas = page.getCanvas();
                    y = MARGIN + 20;
                }
                if (place.getDayNumber() != lastDay) {
                    lastDay = place.getDayNumber();
                    canvas.drawText(lastDay + ". Gün", MARGIN, y, sectionPaint);
                    y += 17;
                }
                String check = place.isVisited() ? "[x] " : "[ ] ";
                String line = check + "[" + place.getTimeSlot() + "] " + place.getName();
                canvas.drawText(truncate(line, 78), MARGIN + 10, y, bodyPaint);
                y += 16;
                if (place.getNote() != null && !place.getNote().trim().isEmpty()) {
                    canvas.drawText("Not: " + truncate(place.getNote().trim(), 80), MARGIN + 24, y, mutedPaint);
                    y += 15;
                }
            }
        }

        y += 10;
        if (y > PAGE_HEIGHT - 110) {
            document.finishPage(page);
            pageNum++;
            page = document.startPage(new PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create());
            canvas = page.getCanvas();
            y = MARGIN + 20;
        }
        canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, dividerPaint);
        y += 24;

        // 3. Valiz Listesi
        canvas.drawText("3. Valiz ve Hazırlık Listesi", MARGIN, y, sectionPaint);
        y += 20;

        if (packingItems == null || packingItems.isEmpty()) {
            canvas.drawText("- Valiz listesi boş.", MARGIN, y, bodyPaint);
            y += 18;
        } else {
            for (PackingItem item : packingItems) {
                if (y > PAGE_HEIGHT - 60) {
                    document.finishPage(page);
                    pageNum++;
                    page = document.startPage(new PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNum).create());
                    canvas = page.getCanvas();
                    y = MARGIN + 20;
                }
                String mark = item.isPacked() ? "[x] " : "[ ] ";
                String tag = item.isWeatherSuggested() ? " (Hava Durumu Önerisi)" : "";
                canvas.drawText(truncate(mark + item.getItemName() + tag, 80), MARGIN + 10, y, bodyPaint);
                y += 16;
            }
        }

        // Footer
        canvas.drawText("TripMate – Akıllı Seyahat Asistanı ile oluşturuldu • Sayfa " + pageNum,
                MARGIN, PAGE_HEIGHT - 24, mutedPaint);
        document.finishPage(page);

        try {
            File pdfDir = new File(context.getCacheDir(), "pdfs");
            if (!pdfDir.exists()) {
                //noinspection ResultOfMethodCallIgnored
                pdfDir.mkdirs();
            }
            String safeCity = trip.getCityName().replaceAll("[^a-zA-Z0-9]", "_");
            File pdfFile = new File(pdfDir, "TripMate_" + safeCity + "_" + trip.getId() + ".pdf");
            try (FileOutputStream fos = new FileOutputStream(pdfFile)) {
                document.writeTo(fos);
            }
            document.close();

            Uri contentUri = FileProvider.getUriForFile(
                    context,
                    context.getPackageName() + ".fileprovider",
                    pdfFile
            );

            Intent shareIntent = new Intent(Intent.ACTION_SEND);
            shareIntent.setType("application/pdf");
            shareIntent.putExtra(Intent.EXTRA_SUBJECT, trip.getCityName() + " Seyahat Planı (PDF)");
            shareIntent.putExtra(Intent.EXTRA_STREAM, contentUri);
            shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);

            context.startActivity(Intent.createChooser(shareIntent, "PDF Seyahat Planını Paylaş"));
        } catch (Exception e) {
            document.close();
            Toast.makeText(context, "PDF oluşturulamadı: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private static String truncate(String text, int maxLen) {
        if (text == null) {
            return "";
        }
        return text.length() <= maxLen ? text : text.substring(0, maxLen - 3) + "...";
    }
}
