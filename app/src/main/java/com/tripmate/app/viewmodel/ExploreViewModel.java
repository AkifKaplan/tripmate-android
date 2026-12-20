package com.tripmate.app.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;

import com.tripmate.app.data.local.entity.City;
import com.tripmate.app.data.repository.TripRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Keşfet (81 il, bölge & favori filtreleme, arama) ve Şehir Detay ekranları için ViewModel.
 */
public class ExploreViewModel extends AndroidViewModel {

    public static final String FILTER_ALL = "Tümü";
    public static final String FILTER_FAVORITES = "Favoriler";

    private static final Locale TR_LOCALE = new Locale("tr", "TR");

    private final TripRepository repository;
    private final LiveData<List<City>> allCities;
    private final MutableLiveData<String> selectedFilter = new MutableLiveData<>(FILTER_ALL);
    private final MutableLiveData<String> searchQuery = new MutableLiveData<>("");
    private final MediatorLiveData<List<City>> filteredCities = new MediatorLiveData<>();

    public ExploreViewModel(@NonNull Application application) {
        super(application);
        this.repository = TripRepository.getInstance(application);
        this.allCities = repository.getAllCities();

        filteredCities.addSource(allCities, cities -> applyFilters());
        filteredCities.addSource(selectedFilter, filter -> applyFilters());
        filteredCities.addSource(searchQuery, query -> applyFilters());

        repository.ensureCitiesLoaded();
    }

    private void applyFilters() {
        List<City> source = allCities.getValue();
        if (source == null) {
            filteredCities.setValue(new ArrayList<>());
            return;
        }

        String filter = selectedFilter.getValue();
        if (filter == null || filter.isEmpty()) {
            filter = FILTER_ALL;
        }

        String query = searchQuery.getValue();
        String normalizedQuery = query != null ? query.trim().toLowerCase(TR_LOCALE) : "";

        List<City> result = new ArrayList<>();
        for (City city : source) {
            boolean matchesFilter;
            if (FILTER_ALL.equals(filter)) {
                matchesFilter = true;
            } else if (FILTER_FAVORITES.equals(filter)) {
                matchesFilter = city.isFavorite();
            } else {
                matchesFilter = filter.equalsIgnoreCase(city.getRegion());
            }

            if (!matchesFilter) {
                continue;
            }

            if (!normalizedQuery.isEmpty()) {
                String nameLower = city.getName() != null ? city.getName().toLowerCase(TR_LOCALE) : "";
                String regionLower = city.getRegion() != null ? city.getRegion().toLowerCase(TR_LOCALE) : "";
                String categoryLower = city.getCategory() != null ? city.getCategory().toLowerCase(TR_LOCALE) : "";
                if (!nameLower.contains(normalizedQuery)
                        && !regionLower.contains(normalizedQuery)
                        && !categoryLower.contains(normalizedQuery)) {
                    continue;
                }
            }
            result.add(city);
        }
        filteredCities.setValue(result);
    }

    public LiveData<List<City>> getAllCities() {
        return allCities;
    }

    public LiveData<List<City>> getFilteredCities() {
        return filteredCities;
    }

    public int getDefaultOriginCityId() {
        return repository.getDefaultOriginCityId();
    }

    public void setDefaultOriginCityId(int cityId) {
        repository.setDefaultOriginCityId(cityId);
    }

    public LiveData<City> getCityById(int cityId) {
        return repository.getCityById(cityId);
    }

    public LiveData<Integer> getCityCount() {
        return repository.getCityCount();
    }

    public LiveData<TripRepository.SyncState> getSyncState() {
        return repository.getCitySyncState();
    }

    public String getSelectedFilterValue() {
        String val = selectedFilter.getValue();
        return val != null ? val : FILTER_ALL;
    }

    public void setRegionFilter(String filter) {
        selectedFilter.setValue(filter != null ? filter : FILTER_ALL);
    }

    public void setSearchQuery(String query) {
        searchQuery.setValue(query != null ? query : "");
    }

    public void toggleFavorite(City city) {
        if (city != null) {
            repository.toggleCityFavorite(city.getId(), !city.isFavorite());
        }
    }

    public void ensureCitiesLoaded() {
        repository.ensureCitiesLoaded();
    }

    public void forceSyncCities() {
        repository.forceSyncCities();
    }

    public void createTripFromCity(City city,
                                   City originCity,
                                   long startDateMillis,
                                   long endDateMillis,
                                   double transportCost,
                                   String transportType,
                                   int distanceKm,
                                   int travelerCount,
                                   TripRepository.TripCreatedCallback callback) {
        repository.createTripFromCity(city, originCity, startDateMillis, endDateMillis,
                transportCost, transportType, distanceKm, travelerCount, callback);
    }
}
