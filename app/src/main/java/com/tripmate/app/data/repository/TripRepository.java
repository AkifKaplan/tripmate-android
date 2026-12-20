package com.tripmate.app.data.repository;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.tripmate.app.data.local.AppDatabase;
import com.tripmate.app.data.local.dao.CityDao;
import com.tripmate.app.data.local.dao.ExpenseDao;
import com.tripmate.app.data.local.dao.PackingDao;
import com.tripmate.app.data.local.dao.TripDao;
import com.tripmate.app.data.local.dao.TripPlaceDao;
import com.tripmate.app.data.local.dao.TripStopDao;
import com.tripmate.app.data.local.entity.City;
import com.tripmate.app.data.local.entity.Expense;
import com.tripmate.app.data.local.entity.PackingItem;
import com.tripmate.app.data.local.entity.Trip;
import com.tripmate.app.data.local.entity.TripPlace;
import com.tripmate.app.data.local.entity.TripStop;
import com.tripmate.app.data.remote.ApiClient;
import com.tripmate.app.data.remote.CityApiService;
import com.tripmate.app.data.remote.WeatherApiService;
import com.tripmate.app.data.remote.model.CityDto;
import com.tripmate.app.data.remote.model.WeatherResponse;
import com.tripmate.app.utils.AssetJsonHelper;
import com.tripmate.app.utils.CityTravelGuideHelper;
import com.tripmate.app.utils.RouteOptimizer;
import com.tripmate.app.utils.TransportHelper;
import com.tripmate.app.utils.WeatherPackingHelper;
import com.tripmate.app.widget.TripCountdownWidgetProvider;
import com.tripmate.app.worker.TripReminderWorker;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Calendar;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import retrofit2.Response;

/**
 * Tek doğruluk kaynağı (Single Source of Truth) Repository katmanı.
 * Room yerel veritabanı, SharedPreferences, GitHub Raw JSON / Assets yedeği ve Open-Meteo API akışını yönetir.
 */
public class TripRepository {

    public static final String PREFS_NAME = "tripmate_prefs";
    public static final String KEY_IS_CITIES_LOADED = "isCitiesLoaded";
    private static final String PHOTO_VERSION_KEY = "cityPhotoVersion";
    private static final int PHOTO_VERSION = 2;
    public static final String KEY_DARK_MODE = "isDarkMode";
    public static final String KEY_DEFAULT_ORIGIN_CITY_ID = "defaultOriginCityId";
    public static final int DEFAULT_ORIGIN_CITY_ID = 34; // İstanbul

    private static final long MILLIS_PER_DAY = 86_400_000L;
    private static final long FORECAST_HORIZON_DAYS = 16L;

    private static volatile TripRepository INSTANCE;

    private final Context appContext;
    private final AppDatabase database;
    private final CityDao cityDao;
    private final TripDao tripDao;
    private final TripPlaceDao tripPlaceDao;
    private final ExpenseDao expenseDao;
    private final PackingDao packingDao;
    private final TripStopDao tripStopDao;
    private final CityApiService cityApiService;
    private final WeatherApiService weatherApiService;
    private final SharedPreferences prefs;
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private final MutableLiveData<SyncState> citySyncState = new MutableLiveData<>(SyncState.idle());

    private TripRepository(Context context) {
        this.appContext = context.getApplicationContext();
        this.database = AppDatabase.getInstance(appContext);
        this.cityDao = database.cityDao();
        this.tripDao = database.tripDao();
        this.tripPlaceDao = database.tripPlaceDao();
        this.expenseDao = database.expenseDao();
        this.packingDao = database.packingDao();
        this.tripStopDao = database.tripStopDao();
        this.cityApiService = ApiClient.getCityApiService();
        this.weatherApiService = ApiClient.getWeatherApiService();
        this.prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public static TripRepository getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (TripRepository.class) {
                if (INSTANCE == null) {
                    INSTANCE = new TripRepository(context);
                }
            }
        }
        return INSTANCE;
    }

    // --- Business Logic Formulas ---

    public static long calculateTripDays(long startDateMillis, long endDateMillis) {
        long diff = endDateMillis - startDateMillis;
        return Math.max(1L, diff / MILLIS_PER_DAY);
    }

    public static double calculateEstimatedBudget(City city,
                                                  long startDateMillis,
                                                  long endDateMillis,
                                                  double transportCost) {
        return calculateEstimatedBudget(city, startDateMillis, endDateMillis, transportCost, 1);
    }

    public static double calculateEstimatedBudget(City city,
                                                  long startDateMillis,
                                                  long endDateMillis,
                                                  double transportCost,
                                                  int travelerCount) {
        long days = calculateTripDays(startDateMillis, endDateMillis);
        int people = Math.max(1, travelerCount);
        int rooms = (int) Math.ceil(people / 2.0);
        double hotelDaily = city != null ? city.getAvgHotelCost() * rooms : 0.0;
        double foodDaily = city != null ? city.getAvgFoodCost() * people : 0.0;
        return (days * (hotelDaily + foodDaily)) + Math.max(0.0, transportCost);
    }

    // --- SharedPreferences Helpers ---

    public boolean isDarkModeEnabled() {
        return prefs.getBoolean(KEY_DARK_MODE, false);
    }

    public void setDarkModeEnabled(boolean enabled) {
        prefs.edit().putBoolean(KEY_DARK_MODE, enabled).apply();
    }

    public int getDefaultOriginCityId() {
        return prefs.getInt(KEY_DEFAULT_ORIGIN_CITY_ID, DEFAULT_ORIGIN_CITY_ID);
    }

    public void setDefaultOriginCityId(int cityId) {
        prefs.edit().putInt(KEY_DEFAULT_ORIGIN_CITY_ID, cityId).apply();
    }

    public boolean isCitiesLoaded() {
        return prefs.getBoolean(KEY_IS_CITIES_LOADED, false);
    }

    // --- Cities & Offline-First Sync ---

    public LiveData<List<City>> getAllCities() {
        return cityDao.getAllCities();
    }

    public LiveData<City> getCityById(int cityId) {
        return cityDao.getCityById(cityId);
    }

    public LiveData<Integer> getCityCount() {
        return cityDao.getCityCount();
    }

    public LiveData<SyncState> getCitySyncState() {
        return citySyncState;
    }

    public void ensureCitiesLoaded() {
        AppDatabase.DATABASE_EXECUTOR.execute(this::loadOrRefreshPhotos);
    }

    private synchronized void loadOrRefreshPhotos() {
        if (!isCitiesLoaded() || cityDao.getCityCountSync() == 0) {
            syncCitiesInternal(false);
            return;
        }
        if (prefs.getInt(PHOTO_VERSION_KEY, 0) >= PHOTO_VERSION) return;
        try {
            List<City> cities = AssetJsonHelper.mapDtosToEntities(
                    AssetJsonHelper.loadCityDtosFromAssets(appContext));
            // Yalnızca fotoğraf adreslerini değiştir, kullanıcı kayıtlarını koru.
            database.runInTransaction(() -> {
                for (City city : cities) {
                    cityDao.updatePhoto(city.getId(), city.getImageUrl(), city.getPopularPlacesJson());
                    for (CityDto.PopularPlaceDto place : AssetJsonHelper.parsePopularPlaces(city.getPopularPlacesJson())) {
                        tripPlaceDao.updatePhoto(place.getName(), place.getLat(), place.getLon(), place.getImageUrl());
                    }
                }
            });
            prefs.edit().putInt(PHOTO_VERSION_KEY, PHOTO_VERSION).apply();
        } catch (java.io.IOException | RuntimeException ex) {
            android.util.Log.w("TripMate", "Şehir fotoğrafları güncellenemedi", ex);
        }
    }

    public void forceSyncCities() {
        AppDatabase.DATABASE_EXECUTOR.execute(() -> syncCitiesInternal(true));
    }

    private synchronized void syncCitiesInternal(boolean isManualRefresh) {
        citySyncState.postValue(SyncState.loading());
        try {
            List<CityDto> dtos = null;
            boolean loadedFromRemote = false;

            if (ApiClient.REMOTE_CITIES_JSON_URL != null && !ApiClient.REMOTE_CITIES_JSON_URL.trim().isEmpty()) {
                try {
                    Response<List<CityDto>> response = cityApiService.fetchCities(ApiClient.REMOTE_CITIES_JSON_URL).execute();
                    if (response.isSuccessful() && response.body() != null && !response.body().isEmpty()) {
                        dtos = response.body();
                        loadedFromRemote = true;
                    }
                } catch (Exception ignored) {
                    // Ağ hatasında yerel assets/cities.json yedeğine düşülür
                }
            }

            if (dtos == null || dtos.isEmpty()) {
                dtos = AssetJsonHelper.loadCityDtosFromAssets(appContext);
            }

            if (dtos == null || dtos.isEmpty()) {
                citySyncState.postValue(SyncState.error("81 il verisi yüklenemedi. Lütfen tekrar deneyin."));
                return;
            }

            // Mevcut favori şehirleri koru
            List<Integer> favoriteIds = cityDao.getFavoriteCityIdsSync();
            Set<Integer> favoriteSet = new HashSet<>();
            if (favoriteIds != null) {
                favoriteSet.addAll(favoriteIds);
            }

            List<City> entities = AssetJsonHelper.mapDtosToEntities(dtos);
            for (City city : entities) {
                if (favoriteSet.contains(city.getId())) {
                    city.setFavorite(true);
                }
            }

            cityDao.insertAll(entities);
            prefs.edit().putBoolean(KEY_IS_CITIES_LOADED, true)
                    .putInt(PHOTO_VERSION_KEY, PHOTO_VERSION).apply();

            String sourceText = loadedFromRemote
                    ? entities.size() + " il uzak sunucudan güncellendi."
                    : (isManualRefresh
                    ? entities.size() + " il yerel veri paketinden senkronize edildi."
                    : entities.size() + " il başarıyla yüklendi.");
            citySyncState.postValue(SyncState.success(sourceText, entities.size()));
        } catch (Exception e) {
            citySyncState.postValue(SyncState.error("Şehir verileri senkronize edilirken hata oluştu: " + e.getMessage()));
        }
    }

    public void toggleCityFavorite(int cityId, boolean newFavoriteState) {
        AppDatabase.DATABASE_EXECUTOR.execute(() -> cityDao.updateFavorite(cityId, newFavoriteState));
    }

    // --- Trips CRUD ---

    public LiveData<List<Trip>> getAllTrips() {
        return tripDao.getAllTrips();
    }

    public LiveData<Trip> getTripById(long tripId) {
        return tripDao.getTripById(tripId);
    }

    public void createTripFromCity(City city,
                                   long startDateMillis,
                                   long endDateMillis,
                                   double transportCost,
                                   String transportType,
                                   TripCreatedCallback callback) {
        createTripFromCity(city, null, startDateMillis, endDateMillis,
                transportCost, transportType, 0, 1, callback);
    }

    public void createTripFromCity(City city,
                                   City originCity,
                                   long startDateMillis,
                                   long endDateMillis,
                                   double transportCost,
                                   String transportType,
                                   int distanceKm,
                                   int travelerCount,
                                   TripCreatedCallback callback) {
        AppDatabase.DATABASE_EXECUTOR.execute(() -> {
            int safeTravelers = Math.max(1, travelerCount);
            double estimatedBudget = calculateEstimatedBudget(
                    city, startDateMillis, endDateMillis, transportCost, safeTravelers
            );
            String originName = originCity != null ? originCity.getName() : "";
            double originLat = originCity != null ? originCity.getLat() : 0.0;
            double originLon = originCity != null ? originCity.getLon() : 0.0;

            Trip trip = new Trip(
                    city.getName(),
                    startDateMillis,
                    endDateMillis,
                    estimatedBudget,
                    city.getLat(),
                    city.getLon(),
                    originName,
                    originLat,
                    originLon,
                    transportType != null ? transportType : "",
                    Math.max(0, distanceKm),
                    safeTravelers
            );
            long tripId = tripDao.insert(trip);
            trip.setId(tripId);

            // Popüler mekanları günlere ve zaman dilimlerine dengeli dağıt
            long tripDays = calculateTripDays(startDateMillis, endDateMillis);
            String[] slots = {"Sabah", "Öğle", "Akşam"};
            List<CityDto.PopularPlaceDto> popularPlaces = AssetJsonHelper.parsePopularPlaces(city.getPopularPlacesJson());
            List<TripPlace> tripPlaces = new ArrayList<>();
            int maxDaySpread = (int) Math.min(Math.max(1L, tripDays), Math.max(1, popularPlaces.size()));
            for (int i = 0; i < popularPlaces.size(); i++) {
                CityDto.PopularPlaceDto p = popularPlaces.get(i);
                int dayNum = (i % maxDaySpread) + 1;
                String slot = slots[i % slots.length];
                tripPlaces.add(new TripPlace(
                        tripId,
                        p.getName(),
                        p.getImageUrl() != null ? p.getImageUrl() : city.getImageUrl(),
                        p.getLat(),
                        p.getLon(),
                        false,
                        "",
                        dayNum,
                        slot,
                        i,
                        ""
                ));
            }
            if (!tripPlaces.isEmpty()) {
                tripPlaceDao.insertAll(tripPlaces);
            }

            // Ulaşım gideri girildiyse ilk harcama kaydı olarak ekle
            if (transportCost > 0) {
                String routePrefix = !originName.isEmpty() ? (originName + " → " + city.getName() + " ") : "";
                String expenseTitle = (transportType != null && !transportType.isEmpty())
                        ? routePrefix + transportType + " / Ulaşım"
                        : routePrefix + "Şehirlerarası Ulaşım";
                expenseDao.insert(new Expense(tripId, expenseTitle, "Ulaşım", transportCost));
            }

            // Standart valiz eşyalarını otomatik ekle
            List<String> defaults = Arrays.asList(
                    "Kimlik / Ehliyet",
                    "Telefon Şarj Aleti ve Powerbank",
                    "Kişisel Bakım Çantası",
                    "Yedek Kıyafetler",
                    "Rahat Yürüyüş Ayakkabısı"
            );
            List<PackingItem> defaultItems = new ArrayList<>();
            for (String itemName : defaults) {
                defaultItems.add(new PackingItem(tripId, itemName, false, false));
            }
            packingDao.insertAll(defaultItems);

            // 24 saat önce hatırlatıcı bildirimi planla
            TripReminderWorker.scheduleReminder(appContext, trip);

            // Varış hava durumunu çek ve valiz önerilerini oluştur (arka planda)
            fetchWeatherAndApplyPackingSync(trip);
            TripCountdownWidgetProvider.refreshAllWidgets(appContext);

            if (callback != null) {
                mainHandler.post(() -> callback.onTripCreated(tripId));
            }
        });
    }

    public void createRoadTrip(City originCity,
                               List<RoadTripStopDraft> stopDrafts,
                               long startDateMillis,
                               String transportType,
                               int travelerCount,
                               double transportCost,
                               TripCreatedCallback callback) {
        if (stopDrafts == null || stopDrafts.isEmpty()) {
            return;
        }
        AppDatabase.DATABASE_EXECUTOR.execute(() -> {
            int safeTravelers = Math.max(1, travelerCount);
            int rooms = (int) Math.ceil(safeTravelers / 2.0);
            int totalNights = 0;
            int totalKm = 0;
            double hotelAndFoodTotal = 0.0;

            double prevLat = originCity != null ? originCity.getLat() : stopDrafts.get(0).city.getLat();
            double prevLon = originCity != null ? originCity.getLon() : stopDrafts.get(0).city.getLon();

            StringBuilder titleBuilder = new StringBuilder();
            List<Integer> legDistances = new ArrayList<>();

            for (int i = 0; i < stopDrafts.size(); i++) {
                RoadTripStopDraft draft = stopDrafts.get(i);
                int nights = Math.max(1, draft.nights);
                totalNights += nights;

                int legKm = TransportHelper.calculateRoadDistanceKm(
                        prevLat, prevLon, draft.city.getLat(), draft.city.getLon()
                );
                legDistances.add(legKm);
                totalKm += legKm;
                prevLat = draft.city.getLat();
                prevLon = draft.city.getLon();

                hotelAndFoodTotal += nights * ((draft.city.getAvgHotelCost() * rooms)
                        + (draft.city.getAvgFoodCost() * safeTravelers));

                if (i > 0) {
                    titleBuilder.append(" → ");
                }
                titleBuilder.append(draft.city.getName());
            }

            String tripTitle = stopDrafts.size() > 1
                    ? titleBuilder.toString() + " Turu"
                    : stopDrafts.get(0).city.getName();

            long endDateMillis = startDateMillis + (Math.max(1, totalNights) * MILLIS_PER_DAY);
            double totalEstimatedBudget = hotelAndFoodTotal + Math.max(0.0, transportCost);

            City firstStopCity = stopDrafts.get(0).city;
            Trip trip = new Trip(
                    tripTitle,
                    startDateMillis,
                    endDateMillis,
                    totalEstimatedBudget,
                    firstStopCity.getLat(),
                    firstStopCity.getLon(),
                    originCity != null ? originCity.getName() : "",
                    originCity != null ? originCity.getLat() : 0.0,
                    originCity != null ? originCity.getLon() : 0.0,
                    transportType != null ? transportType : TransportHelper.TYPE_CAR,
                    totalKm,
                    safeTravelers
            );
            long tripId = tripDao.insert(trip);
            trip.setId(tripId);

            // Durakları ve her durağın popüler mekanlarını gün gün kaydet
            List<TripStop> stopEntities = new ArrayList<>();
            List<TripPlace> allPlaces = new ArrayList<>();
            String[] slots = {"Sabah", "Öğle", "Akşam"};
            int dayCursor = 1;
            int sortCounter = 0;

            for (int i = 0; i < stopDrafts.size(); i++) {
                RoadTripStopDraft draft = stopDrafts.get(i);
                int nights = Math.max(1, draft.nights);
                stopEntities.add(new TripStop(
                        tripId, i + 1, draft.city.getId(), draft.city.getName(),
                        draft.city.getLat(), draft.city.getLon(), nights, legDistances.get(i)
                ));

                List<CityDto.PopularPlaceDto> cityPlaces = AssetJsonHelper.parsePopularPlaces(
                        draft.city.getPopularPlacesJson()
                );
                for (int pIdx = 0; pIdx < cityPlaces.size(); pIdx++) {
                    CityDto.PopularPlaceDto p = cityPlaces.get(pIdx);
                    int assignedDay = dayCursor + (pIdx % nights);
                    String label = stopDrafts.size() > 1
                            ? p.getName() + " (" + draft.city.getName() + ")"
                            : p.getName();
                    allPlaces.add(new TripPlace(
                            tripId,
                            label,
                            p.getImageUrl() != null ? p.getImageUrl() : draft.city.getImageUrl(),
                            p.getLat(),
                            p.getLon(),
                            false,
                            "",
                            assignedDay,
                            slots[pIdx % slots.length],
                            sortCounter++,
                            ""
                    ));
                }
                dayCursor += nights;
            }

            if (!stopEntities.isEmpty()) {
                tripStopDao.insertAll(stopEntities);
            }
            if (!allPlaces.isEmpty()) {
                tripPlaceDao.insertAll(allPlaces);
            }

            if (transportCost > 0) {
                expenseDao.insert(new Expense(
                        tripId,
                        (transportType != null ? transportType : "Ulaşım") + " • Tur Güzergahı (" + totalKm + " km)",
                        "Ulaşım",
                        transportCost,
                        "Ben"
                ));
            }

            List<String> defaults = Arrays.asList(
                    "Kimlik / Ehliyet",
                    "Telefon Şarj Aleti ve Powerbank",
                    "Kişisel Bakım Çantası",
                    "Yedek Kıyafetler",
                    "Rahat Yürüyüş Ayakkabısı"
            );
            List<PackingItem> defaultItems = new ArrayList<>();
            for (String itemName : defaults) {
                defaultItems.add(new PackingItem(tripId, itemName, false, false));
            }
            packingDao.insertAll(defaultItems);

            TripReminderWorker.scheduleReminder(appContext, trip);
            fetchWeatherAndApplyPackingSync(trip);
            TripCountdownWidgetProvider.refreshAllWidgets(appContext);

            if (callback != null) {
                mainHandler.post(() -> callback.onTripCreated(tripId));
            }
        });
    }

    public LiveData<List<TripStop>> getStopsByTripId(long tripId) {
        return tripStopDao.getStopsByTripId(tripId);
    }

    public LiveData<List<TripStop>> getAllStops() {
        return tripStopDao.getAllStops();
    }

    /**
     * Tek şehirli seyahatlerde hedef ili, çok duraklı turlarda (Road Trip) ise
     * tüm durak şehirlerini normalize edilmiş (tr_TR küçük harf) olarak döndürür.
     */
    public static List<String> extractNormalizedCityNames(Trip trip, List<TripStop> allStops) {
        Locale tr = new Locale("tr", "TR");
        List<String> result = new ArrayList<>();
        if (trip == null) {
            return result;
        }
        if (allStops != null) {
            for (TripStop stop : allStops) {
                if (stop.getTripId() == trip.getId()
                        && stop.getCityName() != null
                        && !stop.getCityName().trim().isEmpty()) {
                    result.add(stop.getCityName().trim().toLowerCase(tr));
                }
            }
        }
        if (!result.isEmpty()) {
            return result;
        }
        String raw = trip.getCityName();
        if (raw == null || raw.trim().isEmpty()) {
            return result;
        }
        String cleaned = raw.trim();
        if (cleaned.endsWith(" Turu")) {
            cleaned = cleaned.substring(0, cleaned.length() - " Turu".length()).trim();
        }
        if (cleaned.contains("→")) {
            for (String part : cleaned.split("→")) {
                String p = part.trim();
                if (!p.isEmpty()) {
                    result.add(p.toLowerCase(tr));
                }
            }
        } else {
            result.add(cleaned.toLowerCase(tr));
        }
        return result;
    }

    public void updateTripParticipants(long tripId, String participantsCsv) {
        AppDatabase.DATABASE_EXECUTOR.execute(() -> tripDao.updateParticipants(tripId, participantsCsv));
    }

    public void updateTrip(Trip trip) {
        AppDatabase.DATABASE_EXECUTOR.execute(() -> {
            tripDao.update(trip);
            TripReminderWorker.scheduleReminder(appContext, trip);
            TripCountdownWidgetProvider.refreshAllWidgets(appContext);
        });
    }

    public void deleteTrip(Trip trip) {
        AppDatabase.DATABASE_EXECUTOR.execute(() -> {
            TripReminderWorker.cancelReminder(appContext, trip.getId());
            tripDao.delete(trip);
            new java.io.File(appContext.getNoBackupFilesDir(), "trip-ai-" + trip.getId() + ".json").delete();
            TripCountdownWidgetProvider.refreshAllWidgets(appContext);
        });
    }

    // --- TripPlaces ---

    public LiveData<List<TripPlace>> getPlacesByTripId(long tripId) {
        return tripPlaceDao.getPlacesByTripId(tripId);
    }

    public void addTripPlace(TripPlace place) {
        AppDatabase.DATABASE_EXECUTOR.execute(() -> tripPlaceDao.insert(place));
    }

    public void updatePlaceVisited(long placeId, boolean isVisited) {
        AppDatabase.DATABASE_EXECUTOR.execute(() -> tripPlaceDao.updateVisited(placeId, isVisited));
    }

    public void updatePlaceNote(long placeId, String note) {
        AppDatabase.DATABASE_EXECUTOR.execute(() -> tripPlaceDao.updateNote(placeId, note));
    }

    public void updatePlaceSchedule(long placeId, int dayNumber, String timeSlot) {
        AppDatabase.DATABASE_EXECUTOR.execute(() -> tripPlaceDao.updateSchedule(placeId, Math.max(1, dayNumber), timeSlot));
    }

    public void updatePlaceMemoryPhoto(long placeId, String memoryPhotoPath) {
        AppDatabase.DATABASE_EXECUTOR.execute(() -> tripPlaceDao.updateMemoryPhotoPath(placeId, memoryPhotoPath));
    }

    public void optimizeTripRoute(long tripId, double cityLat, double cityLon, RouteOptimizedCallback callback) {
        AppDatabase.DATABASE_EXECUTOR.execute(() -> {
            List<TripPlace> current = tripPlaceDao.getPlacesByTripIdSync(tripId);
            RouteOptimizer.OptimizationResult result = RouteOptimizer.optimizePlacesByDay(current, cityLat, cityLon);
            if (!result.optimizedPlaces.isEmpty()) {
                tripPlaceDao.updateAll(result.optimizedPlaces);
            }
            if (callback != null) {
                mainHandler.post(() -> callback.onRouteOptimized(result.optimizedPlaces.size(), result.totalRouteKm));
            }
        });
    }

    public void deleteTripPlace(TripPlace place) {
        AppDatabase.DATABASE_EXECUTOR.execute(() -> tripPlaceDao.delete(place));
    }

    // --- Expenses ---

    public LiveData<List<Expense>> getExpensesByTripId(long tripId) {
        return expenseDao.getExpensesByTripId(tripId);
    }

    public LiveData<Double> getTotalExpenseByTripId(long tripId) {
        return expenseDao.getTotalExpenseByTripId(tripId);
    }

    public void addExpense(Expense expense) {
        AppDatabase.DATABASE_EXECUTOR.execute(() -> expenseDao.insert(expense));
    }

    public void deleteExpense(Expense expense) {
        AppDatabase.DATABASE_EXECUTOR.execute(() -> expenseDao.delete(expense));
    }

    // --- Packing Items ---

    public LiveData<List<PackingItem>> getPackingItemsByTripId(long tripId) {
        return packingDao.getItemsByTripId(tripId);
    }

    public void addPackingItem(PackingItem item) {
        AppDatabase.DATABASE_EXECUTOR.execute(() -> {
            packingDao.insert(item);
            TripCountdownWidgetProvider.refreshAllWidgets(appContext);
        });
    }

    public void updatePackingItemPacked(long itemId, boolean isPacked) {
        AppDatabase.DATABASE_EXECUTOR.execute(() -> {
            packingDao.updatePacked(itemId, isPacked);
            TripCountdownWidgetProvider.refreshAllWidgets(appContext);
        });
    }

    public void deletePackingItem(PackingItem item) {
        AppDatabase.DATABASE_EXECUTOR.execute(() -> {
            packingDao.delete(item);
            TripCountdownWidgetProvider.refreshAllWidgets(appContext);
        });
    }

    public void applyPackingTemplate(long tripId, String templateType, PackingTemplateCallback callback) {
        AppDatabase.DATABASE_EXECUTOR.execute(() -> {
            List<String> templateNames = CityTravelGuideHelper.getPackingTemplateItems(templateType);
            List<PackingItem> toInsert = new ArrayList<>();
            for (String name : templateNames) {
                if (packingDao.countByTripAndNameSync(tripId, name) == 0) {
                    toInsert.add(new PackingItem(tripId, name, false, false));
                }
            }
            if (!toInsert.isEmpty()) {
                packingDao.insertAll(toInsert);
                TripCountdownWidgetProvider.refreshAllWidgets(appContext);
            }
            final int added = toInsert.size();
            if (callback != null) {
                mainHandler.post(() -> callback.onTemplateApplied(added));
            }
        });
    }

    // --- Open-Meteo Weather & Smart Packing ---

    public void fetchWeatherForTrip(Trip trip, MutableLiveData<WeatherResult> targetLiveData) {
        if (trip == null) {
            return;
        }
        targetLiveData.postValue(WeatherResult.loading(trip.getId()));
        AppDatabase.DATABASE_EXECUTOR.execute(() -> {
            WeatherResult result = fetchWeatherAndApplyPackingSync(trip);
            targetLiveData.postValue(result);
        });
    }

    private WeatherResult fetchWeatherAndApplyPackingSync(Trip trip) {
        long todayMidnight = toStartOfDayMillis(System.currentTimeMillis());
        long startMidnight = toStartOfDayMillis(trip.getStartDateMillis());
        long endMidnight = toStartOfDayMillis(trip.getEndDateMillis());
        long daysUntilStart = (startMidnight - todayMidnight) / MILLIS_PER_DAY;

        SimpleDateFormat apiDateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.US);

        try {
            if (daysUntilStart > FORECAST_HORIZON_DAYS) {
                // Edge Case: 16 günden uzak seyahat -> API hatasını önlemek için anlık hava durumu çek
                Response<WeatherResponse> response = weatherApiService.getCurrentWeather(
                        trip.getLat(),
                        trip.getLon(),
                        true,
                        WeatherApiService.DAILY_PARAMS,
                        1,
                        "auto"
                ).execute();

                if (response.isSuccessful() && response.body() != null) {
                    return buildCurrentWeatherResult(
                            trip.getId(),
                            response.body(),
                            true,
                            false,
                            "Varış tahmini seyahate 16 gün kala aktifleşecektir"
                    );
                }
                return WeatherResult.error(trip.getId(), "Hava durumu bilgisi alınamadı (Sunucu kodu: " + response.code() + ").");
            } else if (endMidnight < todayMidnight) {
                // Geçmiş seyahat -> şehrin anlık hava durumu
                Response<WeatherResponse> response = weatherApiService.getCurrentWeather(
                        trip.getLat(),
                        trip.getLon(),
                        true,
                        WeatherApiService.DAILY_PARAMS,
                        1,
                        "auto"
                ).execute();

                if (response.isSuccessful() && response.body() != null) {
                    return buildCurrentWeatherResult(
                            trip.getId(),
                            response.body(),
                            false,
                            true,
                            "Geçmiş seyahat – Şehrin anlık hava durumu gösteriliyor"
                    );
                }
                return WeatherResult.error(trip.getId(), "Anlık hava durumu alınamadı.");
            } else {
                // 0..16 gün aralığında: Varış zamanı günlük tahmini
                long clampedStart = Math.max(todayMidnight, startMidnight);
                long maxForecastDay = todayMidnight + (15L * MILLIS_PER_DAY);
                long clampedEnd = Math.min(maxForecastDay, Math.max(clampedStart, endMidnight));

                String startDateStr = apiDateFormat.format(new Date(clampedStart));
                String endDateStr = apiDateFormat.format(new Date(clampedEnd));

                Response<WeatherResponse> response = weatherApiService.getArrivalForecast(
                        trip.getLat(),
                        trip.getLon(),
                        WeatherApiService.DAILY_PARAMS,
                        startDateStr,
                        endDateStr,
                        "auto"
                ).execute();

                if (response.isSuccessful() && response.body() != null && response.body().getDaily() != null) {
                    WeatherResponse body = response.body();
                    applyWeatherPackingSuggestions(trip.getId(), body);
                    return buildForecastWeatherResult(trip.getId(), body);
                }
                return WeatherResult.error(trip.getId(), "Varış hava durumu tahmini alınamadı (Kod: " + response.code() + ").");
            }
        } catch (Exception e) {
            return WeatherResult.error(trip.getId(), "İnternet bağlantısı sağlanamadı. Hava durumu için tekrar deneyin.");
        }
    }

    private void applyWeatherPackingSuggestions(long tripId, WeatherResponse response) {
        List<PackingItem> suggestions = WeatherPackingHelper.generateSuggestedItems(tripId, response);
        if (suggestions.isEmpty()) {
            return;
        }
        List<PackingItem> toInsert = new ArrayList<>();
        for (PackingItem item : suggestions) {
            int exists = packingDao.countByTripAndNameSync(tripId, item.getItemName());
            if (exists == 0) {
                toInsert.add(item);
            }
        }
        if (!toInsert.isEmpty()) {
            packingDao.insertAll(toInsert);
        }
    }

    private WeatherResult buildCurrentWeatherResult(long tripId,
                                                    WeatherResponse body,
                                                    boolean isFarFuture,
                                                    boolean isPastTrip,
                                                    String infoNote) {
        int code = 0;
        double currentTemp = 0.0;
        double minTemp = 0.0;
        double maxTemp = 0.0;

        if (body.getCurrentWeather() != null) {
            code = body.getCurrentWeather().getWeathercode();
            currentTemp = body.getCurrentWeather().getTemperature();
            minTemp = currentTemp;
            maxTemp = currentTemp;
        }
        if (body.getDaily() != null) {
            List<Double> mins = body.getDaily().getTemperatureMin();
            List<Double> maxs = body.getDaily().getTemperatureMax();
            if (mins != null && !mins.isEmpty() && mins.get(0) != null) {
                minTemp = mins.get(0);
            }
            if (maxs != null && !maxs.isEmpty() && maxs.get(0) != null) {
                maxTemp = maxs.get(0);
            }
        }
        String description = WeatherPackingHelper.getWeatherDescription(code);
        List<DailyForecastItem> dailyItems = parseDailyForecastItems(body.getDaily());
        return WeatherResult.success(tripId, isFarFuture, isPastTrip, infoNote, description,
                currentTemp, minTemp, maxTemp, code, true, dailyItems);
    }

    private WeatherResult buildForecastWeatherResult(long tripId, WeatherResponse body) {
        WeatherResponse.DailyWeather daily = body.getDaily();
        double minTemp = Double.MAX_VALUE;
        double maxTemp = -Double.MAX_VALUE;
        int primaryCode = 0;

        if (daily.getWeathercode() != null && !daily.getWeathercode().isEmpty() && daily.getWeathercode().get(0) != null) {
            primaryCode = daily.getWeathercode().get(0);
            for (Integer c : daily.getWeathercode()) {
                if (c != null && WeatherPackingHelper.isPrecipitationCode(c)) {
                    primaryCode = c;
                    break;
                }
            }
        }
        if (daily.getTemperatureMin() != null) {
            for (Double t : daily.getTemperatureMin()) {
                if (t != null && t < minTemp) {
                    minTemp = t;
                }
            }
        }
        if (daily.getTemperatureMax() != null) {
            for (Double t : daily.getTemperatureMax()) {
                if (t != null && t > maxTemp) {
                    maxTemp = t;
                }
            }
        }
        if (minTemp == Double.MAX_VALUE) {
            minTemp = 0.0;
        }
        if (maxTemp == -Double.MAX_VALUE) {
            maxTemp = 0.0;
        }
        double avgTemp = (minTemp + maxTemp) / 2.0;
        String description = WeatherPackingHelper.getWeatherDescription(primaryCode);
        List<DailyForecastItem> dailyItems = parseDailyForecastItems(daily);
        return WeatherResult.success(tripId, false, false, "Varış Tarihleri Hava Tahmini",
                description, avgTemp, minTemp, maxTemp, primaryCode, false, dailyItems);
    }

    private List<DailyForecastItem> parseDailyForecastItems(WeatherResponse.DailyWeather daily) {
        List<DailyForecastItem> list = new ArrayList<>();
        if (daily == null || daily.getTime() == null) {
            return list;
        }
        SimpleDateFormat inFmt = new SimpleDateFormat("yyyy-MM-dd", Locale.US);
        SimpleDateFormat outFmt = new SimpleDateFormat("dd MMM", new Locale("tr", "TR"));
        int size = daily.getTime().size();
        for (int i = 0; i < size; i++) {
            String rawDate = daily.getTime().get(i);
            String label = rawDate;
            try {
                Date parsed = inFmt.parse(rawDate);
                if (parsed != null) {
                    label = outFmt.format(parsed);
                }
            } catch (Exception ignored) {
            }
            int code = (daily.getWeathercode() != null && i < daily.getWeathercode().size() && daily.getWeathercode().get(i) != null)
                    ? daily.getWeathercode().get(i) : 0;
            double minT = (daily.getTemperatureMin() != null && i < daily.getTemperatureMin().size() && daily.getTemperatureMin().get(i) != null)
                    ? daily.getTemperatureMin().get(i) : 0.0;
            double maxT = (daily.getTemperatureMax() != null && i < daily.getTemperatureMax().size() && daily.getTemperatureMax().get(i) != null)
                    ? daily.getTemperatureMax().get(i) : 0.0;
            list.add(new DailyForecastItem(label, minT, maxT, code, WeatherPackingHelper.getWeatherDescription(code)));
        }
        return list;
    }

    public static long toStartOfDayMillis(long millis) {
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(millis);
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        return cal.getTimeInMillis();
    }

    // --- Callback & State Models ---

    public interface TripCreatedCallback {
        void onTripCreated(long tripId);
    }

    public interface RouteOptimizedCallback {
        void onRouteOptimized(int placeCount, double totalKm);
    }

    public interface PackingTemplateCallback {
        void onTemplateApplied(int addedCount);
    }

    public static class RoadTripStopDraft {
        public final City city;
        public int nights;

        public RoadTripStopDraft(City city, int nights) {
            this.city = city;
            this.nights = Math.max(1, nights);
        }
    }

    public static class DailyForecastItem {
        public final String dateLabel;
        public final double minTemp;
        public final double maxTemp;
        public final int weatherCode;
        public final String description;

        public DailyForecastItem(String dateLabel, double minTemp, double maxTemp, int weatherCode, String description) {
            this.dateLabel = dateLabel;
            this.minTemp = minTemp;
            this.maxTemp = maxTemp;
            this.weatherCode = weatherCode;
            this.description = description;
        }
    }

    public static class SyncState {
        public enum Status { IDLE, LOADING, SUCCESS, ERROR }

        public final Status status;
        public final String message;
        public final int count;

        private SyncState(Status status, String message, int count) {
            this.status = status;
            this.message = message;
            this.count = count;
        }

        public static SyncState idle() {
            return new SyncState(Status.IDLE, "", 0);
        }

        public static SyncState loading() {
            return new SyncState(Status.LOADING, "81 il verisi yükleniyor...", 0);
        }

        public static SyncState success(String message, int count) {
            return new SyncState(Status.SUCCESS, message, count);
        }

        public static SyncState error(String message) {
            return new SyncState(Status.ERROR, message, 0);
        }
    }

    public static class WeatherResult {
        public enum Status { LOADING, SUCCESS, ERROR }

        public final long tripId;
        public final Status status;
        public final boolean isFarFuture;
        public final boolean isPastTrip;
        public final boolean isCurrentWeatherOnly;
        public final String infoNote;
        public final String description;
        public final double displayTemp;
        public final double minTemp;
        public final double maxTemp;
        public final int weatherCode;
        public final String errorMessage;
        public final List<DailyForecastItem> dailyItems;

        private WeatherResult(long tripId,
                              Status status,
                              boolean isFarFuture,
                              boolean isPastTrip,
                              boolean isCurrentWeatherOnly,
                              String infoNote,
                              String description,
                              double displayTemp,
                              double minTemp,
                              double maxTemp,
                              int weatherCode,
                              String errorMessage,
                              List<DailyForecastItem> dailyItems) {
            this.tripId = tripId;
            this.status = status;
            this.isFarFuture = isFarFuture;
            this.isPastTrip = isPastTrip;
            this.isCurrentWeatherOnly = isCurrentWeatherOnly;
            this.infoNote = infoNote;
            this.description = description;
            this.displayTemp = displayTemp;
            this.minTemp = minTemp;
            this.maxTemp = maxTemp;
            this.weatherCode = weatherCode;
            this.errorMessage = errorMessage;
            this.dailyItems = dailyItems != null ? dailyItems : new ArrayList<>();
        }

        public static WeatherResult loading(long tripId) {
            return new WeatherResult(tripId, Status.LOADING, false, false, false, "", "", 0, 0, 0, 0, "", new ArrayList<>());
        }

        public static WeatherResult success(long tripId,
                                            boolean isFarFuture,
                                            boolean isPastTrip,
                                            String infoNote,
                                            String description,
                                            double displayTemp,
                                            double minTemp,
                                            double maxTemp,
                                            int weatherCode,
                                            boolean isCurrentWeatherOnly,
                                            List<DailyForecastItem> dailyItems) {
            return new WeatherResult(tripId, Status.SUCCESS, isFarFuture, isPastTrip, isCurrentWeatherOnly,
                    infoNote, description, displayTemp, minTemp, maxTemp, weatherCode, "", dailyItems);
        }

        public static WeatherResult error(long tripId, String errorMessage) {
            return new WeatherResult(tripId, Status.ERROR, false, false, false, "", "", 0, 0, 0, 0, errorMessage, new ArrayList<>());
        }
    }
}
