package com.tripmate.app.data.remote;

import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

/**
 * Retrofit 2 istemci sağlayıcısı (Open-Meteo ve GitHub Raw 81 il JSON).
 */
public final class ApiClient {

    private static final String WEATHER_BASE_URL = "https://api.open-meteo.com/";
    private static final String CITIES_BASE_URL = "https://raw.githubusercontent.com/";

    /**
     * 81 il verisi için uzak GitHub Raw JSON adresi.
     * Ağ hatası veya çevrimdışı durumda TripRepository otomatik olarak
     * yerel assets/cities.json yedeğini (Offline-First fallback) kullanır.
     */
    public static final String REMOTE_CITIES_JSON_URL =
            "https://raw.githubusercontent.com/AkifKaplan/tripmate-android/main/app/src/main/assets/cities.json";

    private static volatile WeatherApiService weatherApiService;
    private static volatile CityApiService cityApiService;
    private static volatile OkHttpClient okHttpClient;

    private ApiClient() {
    }

    private static OkHttpClient getHttpClient() {
        if (okHttpClient == null) {
            synchronized (ApiClient.class) {
                if (okHttpClient == null) {
                    okHttpClient = new OkHttpClient.Builder()
                            .connectTimeout(10, TimeUnit.SECONDS)
                            .readTimeout(10, TimeUnit.SECONDS)
                            .writeTimeout(10, TimeUnit.SECONDS)
                            .build();
                }
            }
        }
        return okHttpClient;
    }

    public static WeatherApiService getWeatherApiService() {
        if (weatherApiService == null) {
            synchronized (ApiClient.class) {
                if (weatherApiService == null) {
                    Retrofit retrofit = new Retrofit.Builder()
                            .baseUrl(WEATHER_BASE_URL)
                            .client(getHttpClient())
                            .addConverterFactory(GsonConverterFactory.create())
                            .build();
                    weatherApiService = retrofit.create(WeatherApiService.class);
                }
            }
        }
        return weatherApiService;
    }

    public static CityApiService getCityApiService() {
        if (cityApiService == null) {
            synchronized (ApiClient.class) {
                if (cityApiService == null) {
                    Retrofit retrofit = new Retrofit.Builder()
                            .baseUrl(CITIES_BASE_URL)
                            .client(getHttpClient())
                            .addConverterFactory(GsonConverterFactory.create())
                            .build();
                    cityApiService = retrofit.create(CityApiService.class);
                }
            }
        }
        return cityApiService;
    }
}
