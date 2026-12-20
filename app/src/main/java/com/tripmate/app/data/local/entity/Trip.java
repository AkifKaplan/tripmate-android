package com.tripmate.app.data.local.entity;

import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;

@Entity(tableName = "trips")
public class Trip {

    @PrimaryKey(autoGenerate = true)
    private long id;

    private String cityName;
    private long startDateMillis;
    private long endDateMillis;
    private double estimatedBudget;
    private double lat;
    private double lon;

    // v2: Kalkış şehri, ulaşım, mesafe ve kişi sayısı
    private String originCityName;
    private double originLat;
    private double originLon;
    private String transportType;
    private int distanceKm;
    private int travelerCount = 1;

    // v3: Grup harcama bölüşümü katılımcı adları (virgülle ayrılmış)
    private String participantsCsv = "";

    public Trip() {
    }

    @Ignore
    public Trip(String cityName,
                long startDateMillis,
                long endDateMillis,
                double estimatedBudget,
                double lat,
                double lon) {
        this(cityName, startDateMillis, endDateMillis, estimatedBudget, lat, lon,
                "", 0.0, 0.0, "", 0, 1);
    }

    @Ignore
    public Trip(String cityName,
                long startDateMillis,
                long endDateMillis,
                double estimatedBudget,
                double lat,
                double lon,
                String originCityName,
                double originLat,
                double originLon,
                String transportType,
                int distanceKm,
                int travelerCount) {
        this.cityName = cityName;
        this.startDateMillis = startDateMillis;
        this.endDateMillis = endDateMillis;
        this.estimatedBudget = estimatedBudget;
        this.lat = lat;
        this.lon = lon;
        this.originCityName = originCityName != null ? originCityName : "";
        this.originLat = originLat;
        this.originLon = originLon;
        this.transportType = transportType != null ? transportType : "";
        this.distanceKm = Math.max(0, distanceKm);
        this.travelerCount = Math.max(1, travelerCount);
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getCityName() {
        return cityName;
    }

    public void setCityName(String cityName) {
        this.cityName = cityName;
    }

    public long getStartDateMillis() {
        return startDateMillis;
    }

    public void setStartDateMillis(long startDateMillis) {
        this.startDateMillis = startDateMillis;
    }

    public long getEndDateMillis() {
        return endDateMillis;
    }

    public void setEndDateMillis(long endDateMillis) {
        this.endDateMillis = endDateMillis;
    }

    public double getEstimatedBudget() {
        return estimatedBudget;
    }

    public void setEstimatedBudget(double estimatedBudget) {
        this.estimatedBudget = estimatedBudget;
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

    public String getOriginCityName() {
        return originCityName;
    }

    public void setOriginCityName(String originCityName) {
        this.originCityName = originCityName;
    }

    public double getOriginLat() {
        return originLat;
    }

    public void setOriginLat(double originLat) {
        this.originLat = originLat;
    }

    public double getOriginLon() {
        return originLon;
    }

    public void setOriginLon(double originLon) {
        this.originLon = originLon;
    }

    public String getTransportType() {
        return transportType;
    }

    public void setTransportType(String transportType) {
        this.transportType = transportType;
    }

    public int getDistanceKm() {
        return distanceKm;
    }

    public void setDistanceKm(int distanceKm) {
        this.distanceKm = distanceKm;
    }

    public int getTravelerCount() {
        return Math.max(1, travelerCount);
    }

    public void setTravelerCount(int travelerCount) {
        this.travelerCount = Math.max(1, travelerCount);
    }

    public String getParticipantsCsv() {
        return participantsCsv != null ? participantsCsv : "";
    }

    public void setParticipantsCsv(String participantsCsv) {
        this.participantsCsv = participantsCsv != null ? participantsCsv : "";
    }
}
