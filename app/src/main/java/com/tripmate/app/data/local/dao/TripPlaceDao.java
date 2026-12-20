package com.tripmate.app.data.local.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.tripmate.app.data.local.entity.TripPlace;

import java.util.List;

@Dao
public interface TripPlaceDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insert(TripPlace place);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertAll(List<TripPlace> places);

    @Update
    void update(TripPlace place);

    @Update
    void updateAll(List<TripPlace> places);

    @Query("UPDATE trip_places SET imageUrl = :url WHERE name = :name AND lat = :lat AND lon = :lon")
    void updatePhoto(String name, double lat, double lon, String url);

    @Delete
    void delete(TripPlace place);

    @Query("SELECT * FROM trip_places WHERE tripId = :tripId ORDER BY dayNumber ASC, sortOrder ASC, id ASC")
    LiveData<List<TripPlace>> getPlacesByTripId(long tripId);

    @Query("SELECT * FROM trip_places WHERE tripId = :tripId ORDER BY dayNumber ASC, sortOrder ASC, id ASC")
    List<TripPlace> getPlacesByTripIdSync(long tripId);

    @Query("UPDATE trip_places SET isVisited = :isVisited WHERE id = :placeId")
    void updateVisited(long placeId, boolean isVisited);

    @Query("UPDATE trip_places SET note = :note WHERE id = :placeId")
    void updateNote(long placeId, String note);

    @Query("UPDATE trip_places SET dayNumber = :dayNumber, timeSlot = :timeSlot WHERE id = :placeId")
    void updateSchedule(long placeId, int dayNumber, String timeSlot);

    @Query("UPDATE trip_places SET memoryPhotoPath = :memoryPhotoPath WHERE id = :placeId")
    void updateMemoryPhotoPath(long placeId, String memoryPhotoPath);
}
