package com.tripmate.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.google.gson.Gson;
import com.tripmate.app.data.local.entity.City;
import com.tripmate.app.data.local.entity.PackingItem;
import com.tripmate.app.data.remote.model.WeatherResponse;
import com.tripmate.app.data.repository.TripRepository;
import com.tripmate.app.utils.WeatherPackingHelper;

import org.junit.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class TripBusinessLogicTest {

    @Test
    public void calculateEstimatedBudget_usesDaysAndDailyCostsPlusTransport() {
        City istanbul = new City(34, "İstanbul", "Marmara", "Kültür", "",
                41.0, 28.9, 2500.0, 900.0, "[]", false);

        long start = 1_700_000_000_000L;
        long threeDaysLater = start + (3L * 86_400_000L);

        assertEquals(3L, TripRepository.calculateTripDays(start, threeDaysLater));
        double budget = TripRepository.calculateEstimatedBudget(istanbul, start, threeDaysLater, 1500.0);
        // 3 * (2500 + 900) + 1500 = 10200 + 1500 = 11700
        assertEquals(11700.0, budget, 0.01);
    }

    @Test
    public void calculateTripDays_sameDayMinimumOneDay() {
        long sameDay = 1_700_000_000_000L;
        assertEquals(1L, TripRepository.calculateTripDays(sameDay, sameDay));
    }

    @Test
    public void weatherPackingHelper_suggestsRainColdAndHotItems() {
        String json = "{"
                + "\"daily\":{"
                + "\"time\":[\"2026-12-15\",\"2026-12-16\"],"
                + "\"weathercode\":[61,0],"
                + "\"temperature_2m_min\":[8.5,14.0],"
                + "\"temperature_2m_max\":[18.0,27.5]"
                + "}}";
        WeatherResponse response = new Gson().fromJson(json, WeatherResponse.class);
        List<PackingItem> items = WeatherPackingHelper.generateSuggestedItems(1L, response);

        Set<String> names = new HashSet<>();
        for (PackingItem item : items) {
            assertTrue(item.isWeatherSuggested());
            names.add(item.getItemName());
        }

        assertTrue(names.contains("Şemsiye"));
        assertTrue(names.contains("Yağmurluk"));
        assertTrue(names.contains("Mont"));
        assertTrue(names.contains("Atkı"));
        assertTrue(names.contains("Güneş Kremi"));
        assertTrue(names.contains("Şapka"));
        assertEquals(6, items.size());
    }

    @Test
    public void weatherPackingHelper_mildDryWeatherGeneratesNoExtraItems() {
        String json = "{"
                + "\"daily\":{"
                + "\"time\":[\"2026-05-10\"],"
                + "\"weathercode\":[1],"
                + "\"temperature_2m_min\":[15.0],"
                + "\"temperature_2m_max\":[22.0]"
                + "}}";
        WeatherResponse response = new Gson().fromJson(json, WeatherResponse.class);
        List<PackingItem> items = WeatherPackingHelper.generateSuggestedItems(1L, response);
        assertTrue(items.isEmpty());
    }
}
