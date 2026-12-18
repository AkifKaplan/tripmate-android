package com.tripmate.app.data.remote.model;

import com.google.gson.annotations.SerializedName;

import java.util.List;

/**
 * Open-Meteo API günlük tahmin ve anlık hava durumu yanıt modeli.
 */
public class WeatherResponse {

    @SerializedName("latitude")
    private double latitude;

    @SerializedName("longitude")
    private double longitude;

    @SerializedName("timezone")
    private String timezone;

    @SerializedName("current_weather")
    private CurrentWeather currentWeather;

    @SerializedName("daily")
    private DailyWeather daily;

    public double getLatitude() {
        return latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    public String getTimezone() {
        return timezone;
    }

    public CurrentWeather getCurrentWeather() {
        return currentWeather;
    }

    public DailyWeather getDaily() {
        return daily;
    }

    public static class CurrentWeather {
        @SerializedName("temperature")
        private double temperature;

        @SerializedName("windspeed")
        private double windspeed;

        @SerializedName("weathercode")
        private int weathercode;

        @SerializedName("time")
        private String time;

        public double getTemperature() {
            return temperature;
        }

        public double getWindspeed() {
            return windspeed;
        }

        public int getWeathercode() {
            return weathercode;
        }

        public String getTime() {
            return time;
        }
    }

    public static class DailyWeather {
        @SerializedName("time")
        private List<String> time;

        @SerializedName("weathercode")
        private List<Integer> weathercode;

        @SerializedName("temperature_2m_max")
        private List<Double> temperatureMax;

        @SerializedName("temperature_2m_min")
        private List<Double> temperatureMin;

        public List<String> getTime() {
            return time;
        }

        public List<Integer> getWeathercode() {
            return weathercode;
        }

        public List<Double> getTemperatureMax() {
            return temperatureMax;
        }

        public List<Double> getTemperatureMin() {
            return temperatureMin;
        }
    }
}
