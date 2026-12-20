package com.tripmate.app.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.tripmate.app.data.local.entity.City;
import com.tripmate.app.data.local.entity.Expense;
import com.tripmate.app.data.local.entity.PackingItem;
import com.tripmate.app.data.local.entity.Trip;
import com.tripmate.app.data.local.entity.TripPlace;
import com.tripmate.app.data.local.entity.TripStop;
import com.tripmate.app.data.repository.TripRepository;

import java.util.List;

/**
 * Ana Ekran (Geri sayım, aktif & geçmiş seyahatler) ve Seyahat Detay modülleri
 * (Plan, Bütçe, Valiz, Hava Durumu) için ortak ViewModel.
 */
public class TripViewModel extends AndroidViewModel {

    private final TripRepository repository;
    private final LiveData<List<Trip>> allTrips;
    private final MutableLiveData<TripRepository.WeatherResult> homeWeather = new MutableLiveData<>();
    private final MutableLiveData<TripRepository.WeatherResult> detailWeather = new MutableLiveData<>();

    private long lastHomeWeatherTripId = -1L;
    private long lastDetailWeatherTripId = -1L;

    public TripViewModel(@NonNull Application application) {
        super(application);
        this.repository = TripRepository.getInstance(application);
        this.allTrips = repository.getAllTrips();
    }

    // --- Cities & Trips ---

    public LiveData<List<City>> getAllCities() {
        return repository.getAllCities();
    }

    public LiveData<List<Trip>> getAllTrips() {
        return allTrips;
    }

    public LiveData<Trip> getTripById(long tripId) {
        return repository.getTripById(tripId);
    }

    public void updateTrip(Trip trip) {
        repository.updateTrip(trip);
    }

    public void deleteTrip(Trip trip) {
        repository.deleteTrip(trip);
    }

    public void updateTripParticipants(long tripId, String participantsCsv) {
        repository.updateTripParticipants(tripId, participantsCsv);
    }

    public LiveData<List<TripStop>> getStopsByTripId(long tripId) {
        return repository.getStopsByTripId(tripId);
    }

    public LiveData<List<TripStop>> getAllStops() {
        return repository.getAllStops();
    }

    public void createRoadTrip(City originCity,
                               List<TripRepository.RoadTripStopDraft> stops,
                               long startDateMillis,
                               String transportType,
                               int travelerCount,
                               double transportCost,
                               TripRepository.TripCreatedCallback callback) {
        repository.createRoadTrip(originCity, stops, startDateMillis, transportType,
                travelerCount, transportCost, callback);
    }

    public int getDefaultOriginCityId() {
        return repository.getDefaultOriginCityId();
    }

    // --- Trip Places ---

    public LiveData<List<TripPlace>> getPlacesByTripId(long tripId) {
        return repository.getPlacesByTripId(tripId);
    }

    public void addTripPlace(TripPlace place) {
        repository.addTripPlace(place);
    }

    public void updatePlaceVisited(long placeId, boolean isVisited) {
        repository.updatePlaceVisited(placeId, isVisited);
    }

    public void updatePlaceNote(long placeId, String note) {
        repository.updatePlaceNote(placeId, note);
    }

    public void updatePlaceSchedule(long placeId, int dayNumber, String timeSlot) {
        repository.updatePlaceSchedule(placeId, dayNumber, timeSlot);
    }

    public void updatePlaceMemoryPhoto(long placeId, String memoryPhotoPath) {
        repository.updatePlaceMemoryPhoto(placeId, memoryPhotoPath);
    }

    public void optimizeTripRoute(long tripId, double cityLat, double cityLon, TripRepository.RouteOptimizedCallback callback) {
        repository.optimizeTripRoute(tripId, cityLat, cityLon, callback);
    }

    public void deleteTripPlace(TripPlace place) {
        repository.deleteTripPlace(place);
    }

    // --- Expenses ---

    public LiveData<List<Expense>> getExpensesByTripId(long tripId) {
        return repository.getExpensesByTripId(tripId);
    }

    public LiveData<Double> getTotalExpenseByTripId(long tripId) {
        return repository.getTotalExpenseByTripId(tripId);
    }

    public void addExpense(Expense expense) {
        repository.addExpense(expense);
    }

    public void deleteExpense(Expense expense) {
        repository.deleteExpense(expense);
    }

    // --- Packing Items ---

    public LiveData<List<PackingItem>> getPackingItemsByTripId(long tripId) {
        return repository.getPackingItemsByTripId(tripId);
    }

    public void addPackingItem(PackingItem item) {
        repository.addPackingItem(item);
    }

    public void updatePackingItemPacked(long itemId, boolean isPacked) {
        repository.updatePackingItemPacked(itemId, isPacked);
    }

    public void deletePackingItem(PackingItem item) {
        repository.deletePackingItem(item);
    }

    public void applyPackingTemplate(long tripId, String templateType, TripRepository.PackingTemplateCallback callback) {
        repository.applyPackingTemplate(tripId, templateType, callback);
    }

    // --- Weather ---

    public LiveData<TripRepository.WeatherResult> getHomeWeather() {
        return homeWeather;
    }

    public LiveData<TripRepository.WeatherResult> getDetailWeather() {
        return detailWeather;
    }

    public void loadHomeWeatherIfNeeded(Trip trip, boolean forceRefresh) {
        if (trip == null) {
            return;
        }
        if (!forceRefresh && lastHomeWeatherTripId == trip.getId()
                && homeWeather.getValue() != null
                && homeWeather.getValue().status == TripRepository.WeatherResult.Status.SUCCESS) {
            return;
        }
        lastHomeWeatherTripId = trip.getId();
        repository.fetchWeatherForTrip(trip, homeWeather);
    }

    public void loadDetailWeatherIfNeeded(Trip trip, boolean forceRefresh) {
        if (trip == null) {
            return;
        }
        if (!forceRefresh && lastDetailWeatherTripId == trip.getId()
                && detailWeather.getValue() != null
                && detailWeather.getValue().status == TripRepository.WeatherResult.Status.SUCCESS) {
            return;
        }
        lastDetailWeatherTripId = trip.getId();
        repository.fetchWeatherForTrip(trip, detailWeather);
    }

    // --- Theme ---

    public boolean isDarkModeEnabled() {
        return repository.isDarkModeEnabled();
    }

    public void setDarkModeEnabled(boolean enabled) {
        repository.setDarkModeEnabled(enabled);
    }
}
