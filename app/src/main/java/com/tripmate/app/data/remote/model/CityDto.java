package com.tripmate.app.data.remote.model;

import com.google.gson.annotations.SerializedName;

import java.util.ArrayList;
import java.util.List;

/**
 * Uzak JSON veya yerel assets/cities.json dosyasından gelen il DTO modeli.
 */
public class CityDto {

    @SerializedName("id")
    private int id;

    @SerializedName("name")
    private String name;

    @SerializedName("region")
    private String region;

    @SerializedName("category")
    private String category;

    @SerializedName("imageUrl")
    private String imageUrl;

    @SerializedName("lat")
    private double lat;

    @SerializedName("lon")
    private double lon;

    @SerializedName("avgHotelCost")
    private double avgHotelCost;

    @SerializedName("avgFoodCost")
    private double avgFoodCost;

    @SerializedName("popularPlaces")
    private List<PopularPlaceDto> popularPlaces;

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getRegion() {
        return region;
    }

    public void setRegion(String region) {
        this.region = region;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getImageUrl() {
        return imageUrl;
    }

    public void setImageUrl(String imageUrl) {
        this.imageUrl = imageUrl;
    }

    public double getLat() {
        return lat;
    }

    public void setLat(double lat) {
        this.lat = lat;
    }

    public double getLon() {
        return lon;
    }

    public void setLon(double lon) {
        this.lon = lon;
    }

    public double getAvgHotelCost() {
        return avgHotelCost;
    }

    public void setAvgHotelCost(double avgHotelCost) {
        this.avgHotelCost = avgHotelCost;
    }

    public double getAvgFoodCost() {
        return avgFoodCost;
    }

    public void setAvgFoodCost(double avgFoodCost) {
        this.avgFoodCost = avgFoodCost;
    }

    public List<PopularPlaceDto> getPopularPlaces() {
        return popularPlaces != null ? popularPlaces : new ArrayList<>();
    }

    public void setPopularPlaces(List<PopularPlaceDto> popularPlaces) {
        this.popularPlaces = popularPlaces;
    }

    public static class PopularPlaceDto {
        @SerializedName("name")
        private String name;

        @SerializedName("lat")
        private double lat;

        @SerializedName("lon")
        private double lon;

        @SerializedName("imageUrl")
        private String imageUrl;

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public double getLat() {
            return lat;
        }

        public void setLat(double lat) {
            this.lat = lat;
        }

        public double getLon() {
            return lon;
        }

        public void setLon(double lon) {
            this.lon = lon;
        }

        public String getImageUrl() {
            return imageUrl;
        }

        public void setImageUrl(String imageUrl) {
            this.imageUrl = imageUrl;
        }
    }
}
