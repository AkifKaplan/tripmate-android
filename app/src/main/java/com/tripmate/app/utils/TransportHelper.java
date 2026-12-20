package com.tripmate.app.utils;

import android.content.ActivityNotFoundException;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * Şehirlerarası mesafe (Haversine + karayolu katsayısı), ulaşım süresi,
 * gerçekçi ulaşım maliyeti, YHT hattı kontrolü ve harita navigasyon yönlendirmesi.
 */
public final class TransportHelper {

    public static final String TYPE_FLIGHT = "Uçak";
    public static final String TYPE_BUS = "Otobüs";
    public static final String TYPE_TRAIN = "Tren";
    public static final String TYPE_CAR = "Özel Araç";

    private static final double EARTH_RADIUS_KM = 6371.0;
    private static final double ROAD_FACTOR = 1.22;

    // Türkiye Yüksek Hızlı Tren (YHT) koridorundaki illerin plaka kodları
    private static final Set<Integer> YHT_CITY_IDS = new HashSet<>(Arrays.asList(
            6,  // Ankara
            11, // Bilecik
            26, // Eskişehir
            34, // İstanbul
            41, // Kocaeli
            42, // Konya
            54, // Sakarya
            58, // Sivas
            66, // Yozgat
            70, // Karaman
            71  // Kırıkkale
    ));

    private TransportHelper() {
    }

    public static double haversineKm(double lat1, double lon1, double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2.0) * Math.sin(dLat / 2.0)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLon / 2.0) * Math.sin(dLon / 2.0);
        double c = 2.0 * Math.atan2(Math.sqrt(a), Math.sqrt(1.0 - a));
        return EARTH_RADIUS_KM * c;
    }

    public static int calculateRoadDistanceKm(double lat1, double lon1, double lat2, double lon2) {
        double airKm = haversineKm(lat1, lon1, lat2, lon2);
        if (airKm < 1.0) {
            return 0;
        }
        return (int) Math.round(airKm * ROAD_FACTOR);
    }

    public static boolean isYhtCorridor(int originCityId, int destCityId) {
        return originCityId != destCityId
                && YHT_CITY_IDS.contains(originCityId)
                && YHT_CITY_IDS.contains(destCityId);
    }

    public static double estimateRoundTripCost(int distanceKm, String transportType, int travelerCount) {
        if (distanceKm <= 0) {
            return 0.0;
        }
        int people = Math.max(1, travelerCount);
        double raw;
        if (TYPE_CAR.equals(transportType)) {
            // Araç maliyeti paylaşımlı (her 5 kişi için 1 araç varsayımı)
            int cars = (int) Math.ceil(people / 5.0);
            double roundTripKm = distanceKm * 2.0;
            // ~7.2 L / 100 km * 45 TL/L yakıt + otoyol/köprü payı
            raw = cars * ((roundTripKm * 0.072 * 45.0) + (distanceKm > 250 ? 350.0 : 0.0));
        } else if (TYPE_FLIGHT.equals(transportType)) {
            double perPerson = Math.max(2200.0, 1700.0 + (distanceKm * 1.9));
            raw = perPerson * people;
        } else if (TYPE_TRAIN.equals(transportType)) {
            double perPerson = Math.max(350.0, distanceKm * 1.55 * 2.0);
            raw = perPerson * people;
        } else {
            // Otobüs varsayılan
            double perPerson = Math.max(400.0, distanceKm * 1.95 * 2.0);
            raw = perPerson * people;
        }
        // En yakın 50 TL'ye yuvarla
        return Math.round(raw / 50.0) * 50.0;
    }

    public static String estimateDurationText(int distanceKm, String transportType, boolean isYht) {
        if (distanceKm <= 0) {
            return "Şehir içi";
        }
        double hours;
        if (TYPE_FLIGHT.equals(transportType)) {
            hours = (distanceKm / 680.0) + 1.5; // Havalimanı transfer & bekleme dahil
        } else if (TYPE_TRAIN.equals(transportType)) {
            hours = distanceKm / (isYht ? 155.0 : 68.0);
        } else if (TYPE_CAR.equals(transportType)) {
            hours = distanceKm / 85.0;
        } else {
            hours = distanceKm / 72.0;
        }
        int totalMinutes = Math.max(15, (int) Math.round(hours * 60.0));
        int h = totalMinutes / 60;
        int m = totalMinutes % 60;
        if (h == 0) {
            return "~" + m + " dk";
        }
        return m == 0 ? ("~" + h + " sa") : ("~" + h + " sa " + m + " dk");
    }

    public static String buildSmartAdvice(int originId, int destId, int distanceKm, String transportType) {
        if (distanceKm <= 0 || originId == destId) {
            return "Aynı şehir seçildi – Şehir içi / hafta sonu kaçamağı planı.";
        }
        boolean yht = isYhtCorridor(originId, destId);
        if (yht && !TYPE_TRAIN.equals(transportType)) {
            return "İpucu: Bu rota Yüksek Hızlı Tren (YHT) hattında, Tren seçeneğini değerlendirebilirsin!";
        }
        if (yht) {
            return "YHT (Yüksek Hızlı Tren) koridoru uygun — konforlu ve hızlı ulaşım!";
        }
        if (distanceKm < 250 && TYPE_FLIGHT.equals(transportType)) {
            return "İpucu: " + distanceKm + " km için Özel Araç veya Otobüs daha hızlı ve ekonomik olabilir.";
        }
        if (distanceKm > 750 && !TYPE_FLIGHT.equals(transportType)) {
            return "İpucu: " + distanceKm + " km uzun bir rota — Uçak ile ciddi zaman kazanabilirsin.";
        }
        return "Tahmini tek yön " + distanceKm + " km • "
                + estimateDurationText(distanceKm, transportType, false);
    }

    public static void openIntercityNavigation(Context context,
                                               double originLat,
                                               double originLon,
                                               double destLat,
                                               double destLon,
                                               String destName) {
        if (context == null) {
            return;
        }
        String url;
        if (originLat != 0.0 && originLon != 0.0) {
            url = String.format(
                    Locale.US,
                    "https://www.google.com/maps/dir/?api=1&origin=%.5f,%.5f&destination=%.5f,%.5f&travelmode=driving",
                    originLat, originLon, destLat, destLon
            );
        } else {
            url = String.format(
                    Locale.US,
                    "geo:%.5f,%.5f?q=%.5f,%.5f(%s)",
                    destLat, destLon, destLat, destLon, Uri.encode(destName != null ? destName : "")
            );
        }
        Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            context.startActivity(intent);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(context, "Harita uygulaması açılamadı.", Toast.LENGTH_SHORT).show();
        }
    }
}
