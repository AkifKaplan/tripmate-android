package com.tripmate.app;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.google.gson.Gson;
import com.tripmate.app.data.local.entity.City;
import com.tripmate.app.data.local.entity.Expense;
import com.tripmate.app.data.local.entity.PackingItem;
import com.tripmate.app.data.local.entity.Trip;
import com.tripmate.app.data.local.entity.TripPlace;
import com.tripmate.app.data.local.entity.TripStop;
import com.tripmate.app.data.remote.model.WeatherResponse;
import com.tripmate.app.data.repository.TripRepository;
import com.tripmate.app.utils.CityTravelGuideHelper;
import com.tripmate.app.utils.ExpenseSplitHelper;
import com.tripmate.app.utils.RouteOptimizer;
import com.tripmate.app.utils.TransportHelper;
import com.tripmate.app.utils.WeatherPackingHelper;

import org.junit.Test;

import java.util.Arrays;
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
    public void calculateEstimatedBudget_scalesRoomsAndFoodForMultipleTravelers() {
        City antalya = new City(7, "Antalya", "Akdeniz", "Deniz", "",
                36.89, 30.71, 2000.0, 800.0, "[]", false);
        long start = 1_700_000_000_000L;
        long twoDaysLater = start + (2L * 86_400_000L);

        // 3 travelers -> 2 rooms (2 * 2000 = 4000/day hotel) + 3 * 800 = 2400/day food => 6400/day * 2 = 12800 + 3000 = 15800
        double budget = TripRepository.calculateEstimatedBudget(antalya, start, twoDaysLater, 3000.0, 3);
        assertEquals(15800.0, budget, 0.01);
    }

    @Test
    public void calculateTripDays_sameDayMinimumOneDay() {
        long sameDay = 1_700_000_000_000L;
        assertEquals(1L, TripRepository.calculateTripDays(sameDay, sameDay));
    }

    @Test
    public void transportHelper_computesDistanceYhtAndCosts() {
        // İstanbul (41.0082, 28.9784) -> Ankara (39.9334, 32.8597)
        int km = TransportHelper.calculateRoadDistanceKm(41.0082, 28.9784, 39.9334, 32.8597);
        assertTrue("Expected ~420-460 km road distance, got " + km, km >= 380 && km <= 480);

        assertTrue(TransportHelper.isYhtCorridor(34, 6));
        assertFalse(TransportHelper.isYhtCorridor(34, 7));

        // Private car is shared for 1 vs 3 people; bus scales linearly
        double car1 = TransportHelper.estimateRoundTripCost(430, TransportHelper.TYPE_CAR, 1);
        double car3 = TransportHelper.estimateRoundTripCost(430, TransportHelper.TYPE_CAR, 3);
        assertEquals(car1, car3, 0.01);

        double bus1 = TransportHelper.estimateRoundTripCost(430, TransportHelper.TYPE_BUS, 1);
        double bus3 = TransportHelper.estimateRoundTripCost(430, TransportHelper.TYPE_BUS, 3);
        assertTrue(bus3 > bus1 * 2.5);
    }

    @Test
    public void routeOptimizer_ordersPlacesNearestNeighborWithinEachDay() {
        // City center at (41.00, 28.97)
        TripPlace far = new TripPlace(1L, "Uzak Mekan", "", 41.20, 29.20, false, "", 1, "Sabah", 0, "");
        TripPlace near = new TripPlace(1L, "Yakın Mekan", "", 41.01, 28.98, false, "", 1, "Öğle", 1, "");
        TripPlace mid = new TripPlace(1L, "Orta Mekan", "", 41.06, 29.04, false, "", 1, "Akşam", 2, "");

        RouteOptimizer.OptimizationResult result = RouteOptimizer.optimizePlacesByDay(
                Arrays.asList(far, near, mid), 41.00, 28.97
        );

        assertEquals(3, result.optimizedPlaces.size());
        assertEquals("Yakın Mekan", result.optimizedPlaces.get(0).getName());
        assertEquals("Orta Mekan", result.optimizedPlaces.get(1).getName());
        assertEquals("Uzak Mekan", result.optimizedPlaces.get(2).getName());
        assertEquals(0, result.optimizedPlaces.get(0).getSortOrder());
        assertEquals(2, result.optimizedPlaces.get(2).getSortOrder());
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

    @Test
    public void expenseSplitHelper_computesMinimalSettlementTransfers() {
        List<Expense> expenses = Arrays.asList(
                new Expense(1L, "Otel", "Konaklama", 3000.0, "Akif"),
                new Expense(1L, "Yemek", "Yemek", 600.0, "Mehmet")
        );
        // Total = 3600 / 3 = 1200 per person
        // Akif paid 3000 (+1800), Mehmet paid 600 (-600), Ali paid 0 (-1200)
        ExpenseSplitHelper.SplitSummary summary = ExpenseSplitHelper.calculateSplit(
                expenses, "Akif, Mehmet, Ali", 3
        );
        assertEquals(3, summary.participants.size());
        assertEquals(3600.0, summary.totalSpent, 0.01);
        assertEquals(1200.0, summary.perPersonShare, 0.01);
        assertEquals(2, summary.transfers.size());
        assertEquals("Ali", summary.transfers.get(0).fromPerson);
        assertEquals("Akif", summary.transfers.get(0).toPerson);
        assertEquals(1200.0, summary.transfers.get(0).amount, 0.01);
        assertEquals("Mehmet", summary.transfers.get(1).fromPerson);
        assertEquals("Akif", summary.transfers.get(1).toPerson);
        assertEquals(600.0, summary.transfers.get(1).amount, 0.01);
    }

    @Test
    public void cityTravelGuideHelper_returnsTransitCardAndTemplates() {
        CityTravelGuideHelper.TransitGuide ist = CityTravelGuideHelper.getGuideForCity("İstanbul");
        assertEquals("İstanbulkart", ist.cardName);

        CityTravelGuideHelper.TransitGuide tour = CityTravelGuideHelper.getGuideForCity("Eskişehir → Antalya Turu");
        assertEquals("EsKart", tour.cardName);

        assertTrue(CityTravelGuideHelper.getPackingTemplateItems(CityTravelGuideHelper.TEMPLATE_SEA).size() >= 4);
        assertTrue(CityTravelGuideHelper.getPackingTemplateItems(CityTravelGuideHelper.TEMPLATE_WINTER).size() >= 4);
    }

    @Test
    public void extractNormalizedCityNames_resolvesRoadTripStopsAndTitleFallback() {
        Trip tour = new Trip("İzmir → Muğla Turu", 1000L, 2000L, 29050.0, 38.4, 27.1);
        tour.setId(5L);

        List<String> fromTitle = TripRepository.extractNormalizedCityNames(tour, null);
        assertEquals(2, fromTitle.size());
        assertEquals("izmir", fromTitle.get(0));
        assertEquals("muğla", fromTitle.get(1));

        List<TripStop> stops = Arrays.asList(
                new TripStop(5L, 1, 35, "İzmir", 38.4, 27.1, 2, 480),
                new TripStop(5L, 2, 48, "Muğla", 37.2, 28.3, 4, 210)
        );
        List<String> fromStops = TripRepository.extractNormalizedCityNames(tour, stops);
        assertEquals(2, fromStops.size());
        assertEquals("izmir", fromStops.get(0));
        assertEquals("muğla", fromStops.get(1));
    }
}
