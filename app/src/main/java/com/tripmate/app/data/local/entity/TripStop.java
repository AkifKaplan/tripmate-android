package com.tripmate.app.data.local.entity;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Ignore;
import androidx.room.Index;
import androidx.room.PrimaryKey;

/**
 * Çok duraklı tur planı (Road Trip) için durak kaydı.
 */
@Entity(
        tableName = "trip_stops",
        foreignKeys = @ForeignKey(
                entity = Trip.class,
                parentColumns = "id",
                childColumns = "tripId",
                onDelete = ForeignKey.CASCADE
        ),
        indices = @Index("tripId")
)
public class TripStop {

    @PrimaryKey(autoGenerate = true)
    private long id;

    private long tripId;
    private int stopOrder;
    private int cityId;
    private String cityName;
    private double lat;
    private double lon;
    private int nights;
    private int distanceFromPrevKm;

    public TripStop() {
    }

    @Ignore
    public TripStop(long tripId,
                    int stopOrder,
                    int cityId,
                    String cityName,
                    double lat,
                    double lon,
                    int nights,
                    int distanceFromPrevKm) {
        this.tripId = tripId;
        this.stopOrder = stopOrder;
        this.cityId = cityId;
        this.cityName = cityName != null ? cityName : "";
        this.lat = lat;
        this.lon = lon;
        this.nights = Math.max(1, nights);
        this.distanceFromPrevKm = Math.max(0, distanceFromPrevKm);
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getTripId() {
        return tripId;
    }

    public void setTripId(long tripId) {
        this.tripId = tripId;
    }

    public int getStopOrder() {
        return stopOrder;
    }

    public void setStopOrder(int stopOrder) {
        this.stopOrder = stopOrder;
    }

    public int getCityId() {
        return cityId;
    }

    public void setCityId(int cityId) {
        this.cityId = cityId;
    }

    public String getCityName() {
        return cityName;
    }

    public void setCityName(String cityName) {
        this.cityName = cityName;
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

    public int getNights() {
        return Math.max(1, nights);
    }

    public void setNights(int nights) {
        this.nights = Math.max(1, nights);
    }

    public int getDistanceFromPrevKm() {
        return distanceFromPrevKm;
    }

    public void setDistanceFromPrevKm(int distanceFromPrevKm) {
        this.distanceFromPrevKm = distanceFromPrevKm;
    }
}
