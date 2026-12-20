package com.tripmate.app.utils;

import com.tripmate.app.data.local.entity.TripPlace;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Her gün içindeki gezilecek yerleri koordinatlarına göre En Yakın Komşu (Nearest Neighbor)
 * yaklaşımıyla en kısa rota sırasına dizer. Tamamen çevrimdışı çalışır.
 */
public final class RouteOptimizer {

    private RouteOptimizer() {
    }

    public static class OptimizationResult {
        public final List<TripPlace> optimizedPlaces;
        public final double totalRouteKm;

        public OptimizationResult(List<TripPlace> optimizedPlaces, double totalRouteKm) {
            this.optimizedPlaces = optimizedPlaces;
            this.totalRouteKm = totalRouteKm;
        }
    }

    public static OptimizationResult optimizePlacesByDay(List<TripPlace> places,
                                                         double cityCenterLat,
                                                         double cityCenterLon) {
        List<TripPlace> output = new ArrayList<>();
        if (places == null || places.isEmpty()) {
            return new OptimizationResult(output, 0.0);
        }

        Map<Integer, List<TripPlace>> byDay = new TreeMap<>();
        for (TripPlace place : places) {
            int day = Math.max(1, place.getDayNumber());
            List<TripPlace> list = byDay.get(day);
            if (list == null) {
                list = new ArrayList<>();
                byDay.put(day, list);
            }
            list.add(place);
        }

        double totalKm = 0.0;
        for (Map.Entry<Integer, List<TripPlace>> entry : byDay.entrySet()) {
            List<TripPlace> remaining = new ArrayList<>(entry.getValue());
            double currentLat = cityCenterLat;
            double currentLon = cityCenterLon;
            int order = 0;

            while (!remaining.isEmpty()) {
                int bestIndex = 0;
                double bestDist = Double.MAX_VALUE;
                for (int i = 0; i < remaining.size(); i++) {
                    TripPlace candidate = remaining.get(i);
                    double dist = TransportHelper.haversineKm(
                            currentLat, currentLon,
                            candidate.getLat(), candidate.getLon()
                    );
                    if (dist < bestDist) {
                        bestDist = dist;
                        bestIndex = i;
                    }
                }
                TripPlace chosen = remaining.remove(bestIndex);
                if (order > 0 && bestDist < 500.0) {
                    totalKm += bestDist;
                }
                chosen.setSortOrder(order++);
                currentLat = chosen.getLat();
                currentLon = chosen.getLon();
                output.add(chosen);
            }
        }

        return new OptimizationResult(output, totalKm);
    }
}
