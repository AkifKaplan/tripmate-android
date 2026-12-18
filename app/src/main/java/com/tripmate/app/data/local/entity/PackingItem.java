package com.tripmate.app.data.local.entity;

import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Ignore;
import androidx.room.Index;
import androidx.room.PrimaryKey;

@Entity(
        tableName = "packing_items",
        foreignKeys = @ForeignKey(
                entity = Trip.class,
                parentColumns = "id",
                childColumns = "tripId",
                onDelete = ForeignKey.CASCADE
        ),
        indices = @Index("tripId")
)
public class PackingItem {

    @PrimaryKey(autoGenerate = true)
    private long id;

    private long tripId;
    private String itemName;
    private boolean isPacked;
    private boolean isWeatherSuggested;

    public PackingItem() {
    }

    @Ignore
    public PackingItem(long tripId, String itemName, boolean isPacked, boolean isWeatherSuggested) {
        this.tripId = tripId;
        this.itemName = itemName;
        this.isPacked = isPacked;
        this.isWeatherSuggested = isWeatherSuggested;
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

    public String getItemName() {
        return itemName;
    }

    public void setItemName(String itemName) {
        this.itemName = itemName;
    }

    public boolean isPacked() {
        return isPacked;
    }

    public void setPacked(boolean packed) {
        isPacked = packed;
    }

    public boolean isWeatherSuggested() {
        return isWeatherSuggested;
    }

    public void setWeatherSuggested(boolean weatherSuggested) {
        isWeatherSuggested = weatherSuggested;
    }
}
