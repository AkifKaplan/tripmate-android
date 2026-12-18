package com.tripmate.app.data.local.entity;

import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;

@Entity(tableName = "cities")
public class City {

    @PrimaryKey
    private int id;

    private String name;
    private String region;
    private String category;
    private String imageUrl;
    private double lat;
    private double lon;
    private double avgHotelCost;
    private double avgFoodCost;
    private String popularPlacesJson;
    private boolean isFavorite;

    public City() {
    }

    @Ignore
    public City(int id,
                String name,
                String region,
                String category,
                String imageUrl,
                double lat,
                double lon,
                double avgHotelCost,
                double avgFoodCost,
                String popularPlacesJson,
                boolean isFavorite) {
        this.id = id;
        this.name = name;
        this.region = region;
        this.category = category;
        this.imageUrl = imageUrl;
        this.lat = lat;
        this.lon = lon;
        this.avgHotelCost = avgHotelCost;
        this.avgFoodCost = avgFoodCost;
        this.popularPlacesJson = popularPlacesJson;
        this.isFavorite = isFavorite;
    }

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

    public String getPopularPlacesJson() {
        return popularPlacesJson;
    }

    public void setPopularPlacesJson(String popularPlacesJson) {
        this.popularPlacesJson = popularPlacesJson;
    }

    public boolean isFavorite() {
        return isFavorite;
    }

    public void setFavorite(boolean favorite) {
        isFavorite = favorite;
    }
}
