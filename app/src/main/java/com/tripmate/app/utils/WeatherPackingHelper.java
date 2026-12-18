package com.tripmate.app.utils;

import com.tripmate.app.data.local.entity.PackingItem;
import com.tripmate.app.data.remote.model.WeatherResponse;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Open-Meteo hava durumu verilerine göre otomatik valiz eşyası önerileri üretir
 * ve WMO hava kodlarını Türkçe açıklamalara çevirir.
 */
public final class WeatherPackingHelper {

    private WeatherPackingHelper() {
    }

    public static boolean isPrecipitationCode(int code) {
        return (code >= 51 && code <= 67)
                || (code >= 71 && code <= 77)
                || (code >= 80 && code <= 82)
                || (code >= 85 && code <= 86)
                || (code >= 95 && code <= 99);
    }

    public static List<PackingItem> generateSuggestedItems(long tripId, WeatherResponse response) {
        List<PackingItem> items = new ArrayList<>();
        if (response == null || response.getDaily() == null) {
            return items;
        }

        WeatherResponse.DailyWeather daily = response.getDaily();
        Set<String> suggestedNames = new LinkedHashSet<>();

        boolean hasRain = false;
        double minTemp = Double.MAX_VALUE;
        double maxTemp = -Double.MAX_VALUE;

        if (daily.getWeathercode() != null) {
            for (Integer code : daily.getWeathercode()) {
                if (code != null && isPrecipitationCode(code)) {
                    hasRain = true;
                    break;
                }
            }
        }

        if (daily.getTemperatureMin() != null) {
            for (Double temp : daily.getTemperatureMin()) {
                if (temp != null && temp < minTemp) {
                    minTemp = temp;
                }
            }
        }

        if (daily.getTemperatureMax() != null) {
            for (Double temp : daily.getTemperatureMax()) {
                if (temp != null && temp > maxTemp) {
                    maxTemp = temp;
                }
            }
        }

        if (hasRain) {
            suggestedNames.add("Şemsiye");
            suggestedNames.add("Yağmurluk");
        }
        if (minTemp != Double.MAX_VALUE && minTemp < 12.0) {
            suggestedNames.add("Mont");
            suggestedNames.add("Atkı");
        }
        if (maxTemp != -Double.MAX_VALUE && maxTemp > 25.0) {
            suggestedNames.add("Güneş Kremi");
            suggestedNames.add("Şapka");
        }

        for (String name : suggestedNames) {
            items.add(new PackingItem(tripId, name, false, true));
        }
        return items;
    }

    public static String getWeatherDescription(int code) {
        if (code == 0) {
            return "Açık ve Güneşli";
        } else if (code == 1 || code == 2) {
            return "Parçalı Bulutlu";
        } else if (code == 3) {
            return "Çok Bulutlu";
        } else if (code == 45 || code == 48) {
            return "Sisli";
        } else if (code >= 51 && code <= 57) {
            return "Çiseleyen Yağmur";
        } else if (code >= 61 && code <= 67) {
            return "Yağmurlu";
        } else if (code >= 71 && code <= 77) {
            return "Kar Yağışlı";
        } else if (code >= 80 && code <= 82) {
            return "Sağanak Yağışlı";
        } else if (code == 85 || code == 86) {
            return "Kar Sağanağı";
        } else if (code >= 95 && code <= 99) {
            return "Gök Gürültülü Fırtına";
        }
        return "Değişken Hava";
    }
}
