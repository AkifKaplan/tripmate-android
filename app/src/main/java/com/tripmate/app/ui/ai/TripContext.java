package com.tripmate.app.ui.ai;

import com.tripmate.app.data.local.entity.*;
import com.tripmate.app.data.repository.TripRepository.*;
import com.tripmate.app.viewmodel.TripViewModel;
import androidx.lifecycle.LifecycleOwner;
import java.util.*;
import java.text.SimpleDateFormat;

final class TripContext {
    Trip trip;
    List<TripPlace> places;
    List<PackingItem> bag;
    List<TripStop> stops;
    List<Expense> expenses;
    WeatherResult weather;
    final TripViewModel vm;
    final long id;
    TripContext(TripViewModel vm, long id, LifecycleOwner owner, Runnable refresh) {
        this.vm = vm;
        this.id = id;
        vm.getTripById(id).observe(owner, t -> {
            trip = t;
            if (t != null) vm.loadDetailWeatherIfNeeded(t, false);
            refresh.run();
        });
        vm.getPlacesByTripId(id).observe(owner, x -> places = x);
        vm.getPackingItemsByTripId(id).observe(owner, x -> bag = x);
        vm.getStopsByTripId(id).observe(owner, x -> stops = x);
        vm.getExpensesByTripId(id).observe(owner, x -> expenses = x);
        vm.getDetailWeather().observe(owner, x -> {
            if (x != null && x.tripId == id) weather = x;
        });
    }
    boolean ready() {
        return trip != null && places != null && bag != null && stops != null && expenses != null;
    }
    int days() {
        return (int) com.tripmate.app.data.repository.TripRepository.calculateTripDays(trip.getStartDateMillis(),trip.getEndDateMillis());
    }
    String summary(int mode) {
        SimpleDateFormat fmt = new SimpleDateFormat("dd.MM.yyyy", Suggestions.TR);
        StringBuilder b = new StringBuilder("Bugün " + fmt.format(new Date()) + ". Seyahat: " + trip.getCityName()
                + ", " + fmt.format(new Date(trip.getStartDateMillis())) + " – "
                + fmt.format(new Date(trip.getEndDateMillis())) + ", " + days() + " gün, "
                + trip.getTravelerCount() + " kişi, " + trip.getTransportType());
        for (TripStop s : stops) b.append("\nDurak: ").append(s.getCityName()).append(" / ").append(s.getNights()).append(" gece");
        if (mode == 0 || mode == 1 || mode == 2) {
            Map<String,Double> sums = new LinkedHashMap<>();
            double total = 0;
            for (Expense e : expenses) {
                total += e.getAmount();
                sums.put(e.getCategory(), sums.getOrDefault(e.getCategory(),0d) + e.getAmount());
            }
            b.append(String.format(Suggestions.TR, "\nBütçe %.2f TL, harcanan %.2f TL, kalan %.2f TL. ", trip.getEstimatedBudget(), total, trip.getEstimatedBudget()-total)).append(sums);
        }
        if (mode == 0 || mode == 1 || mode == 4) {
            for (TripPlace p : places) b.append("\n").append(p.isVisited() ? "Gezildi: " : "Planda: ")
                    .append(p.getName()).append(" / ").append(p.getDayNumber()).append(" ").append(p.getTimeSlot());
        }
        if (mode == 0 || mode == 3) {
            for (PackingItem p : bag) b.append(p.isPacked() ? "\nHazır: " : "\nListede: ").append(p.getItemName());
        }
        if (mode != 2) {
            if (weather == null || weather.status != WeatherResult.Status.SUCCESS || weather.isPastTrip) b.append("\nHava tahmini yok.");
            else if (weather.isCurrentWeatherOnly || weather.isFarFuture) b.append("\nSadece anlık hava, seyahat tahmini yok: ").append(weather.description).append(" ").append(weather.displayTemp).append(" °C");
            else {
                b.append("\nVarış tahmini: ").append(weather.description).append(" ").append(weather.displayTemp).append(" °C");
                if (weather.dailyItems != null) for (DailyForecastItem d : weather.dailyItems)
                    b.append("\n").append(d.dateLabel).append(" ").append(d.description).append(" ").append(d.minTemp).append("–").append(d.maxTemp).append(" °C");
            }
        }
        return b.substring(0, Math.min(8000, b.length()));
    }
    TripPlace find(String name) {
        for (TripPlace p : places) if (Suggestions.key(p.getName()).equals(Suggestions.key(name))) return p;
        return null;
    }
    boolean packedOrListed(String name) {
        for (PackingItem p : bag) if (Suggestions.key(p.getItemName()).equals(Suggestions.key(name))) return true;
        return false;
    }
}
