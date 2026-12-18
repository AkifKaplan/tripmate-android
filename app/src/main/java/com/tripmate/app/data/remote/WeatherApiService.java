package com.tripmate.app.data.remote;

import com.tripmate.app.data.remote.model.WeatherResponse;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Query;

/**
 * Open-Meteo hava durumu API arayüzü.
 */
public interface WeatherApiService {

    String DAILY_PARAMS = "weathercode,temperature_2m_max,temperature_2m_min";

    @GET("v1/forecast")
    Call<WeatherResponse> getArrivalForecast(
            @Query("latitude") double latitude,
            @Query("longitude") double longitude,
            @Query("daily") String daily,
            @Query("start_date") String startDate,
            @Query("end_date") String endDate,
            @Query("timezone") String timezone
    );

    @GET("v1/forecast")
    Call<WeatherResponse> getCurrentWeather(
            @Query("latitude") double latitude,
            @Query("longitude") double longitude,
            @Query("current_weather") boolean currentWeather,
            @Query("daily") String daily,
            @Query("forecast_days") int forecastDays,
            @Query("timezone") String timezone
    );
}
