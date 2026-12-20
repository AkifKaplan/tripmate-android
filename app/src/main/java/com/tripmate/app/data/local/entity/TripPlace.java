package com.tripmate.app.data.local.entity;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Ignore;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
        tableName = "trip_places",
        foreignKeys = @ForeignKey(
                entity = Trip.class,
                parentColumns = "id",
                childColumns = "tripId",
                onDelete = ForeignKey.CASCADE
        ),
        indices = @Index("tripId")
)
public class TripPlace {

    @PrimaryKey(autoGenerate = true)
    private long id;

    private long tripId;
    private String name;
    private String imageUrl;
    private double lat;
    private double lon;
    private boolean isVisited;
    private String note;

    // v2: Gün bazlı program, zaman dilimi, rota sırası ve kişisel anı fotoğrafı
    private int dayNumber = 1;
    private String timeSlot = "Sabah";
    private int sortOrder = 0;
    private String memoryPhotoPath = "";

    public TripPlace() {
    }

    @Ignore
    public TripPlace(long tripId,
                     String name,
                     String imageUrl,
                     double lat,
                     double lon,
                     boolean isVisited,
                     String note) {
        this(tripId, name, imageUrl, lat, lon, isVisited, note, 1, "Sabah", 0, "");
    }

    @Ignore
    public TripPlace(long tripId,
                     String name,
                     String imageUrl,
                     double lat,
                     double lon,
                     boolean isVisited,
                     String note,
                     int dayNumber,
                     String timeSlot,
                     int sortOrder,
                     String memoryPhotoPath) {
        this.tripId = tripId;
        this.name = name;
        this.imageUrl = imageUrl;
        this.lat = lat;
        this.lon = lon;
        this.isVisited = isVisited;
        this.note = note;
        this.dayNumber = Math.max(1, dayNumber);
        this.timeSlot = timeSlot != null && !timeSlot.isEmpty() ? timeSlot : "Sabah";
        this.sortOrder = sortOrder;
        this.memoryPhotoPath = memoryPhotoPath != null ? memoryPhotoPath : "";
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

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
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

    public boolean isVisited() {
        return isVisited;
    }

    public void setVisited(boolean visited) {
        isVisited = visited;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public int getDayNumber() {
        return Math.max(1, dayNumber);
    }

    public void setDayNumber(int dayNumber) {
        this.dayNumber = Math.max(1, dayNumber);
    }

    public String getTimeSlot() {
        return timeSlot != null && !timeSlot.isEmpty() ? timeSlot : "Sabah";
    }

    public void setTimeSlot(String timeSlot) {
        this.timeSlot = timeSlot != null && !timeSlot.isEmpty() ? timeSlot : "Sabah";
    }

    public int getSortOrder() {
        return sortOrder;
    }

    public void setSortOrder(int sortOrder) {
        this.sortOrder = sortOrder;
    }

    public String getMemoryPhotoPath() {
        return memoryPhotoPath != null ? memoryPhotoPath : "";
    }

    public void setMemoryPhotoPath(String memoryPhotoPath) {
        this.memoryPhotoPath = memoryPhotoPath != null ? memoryPhotoPath : "";
    }
}
