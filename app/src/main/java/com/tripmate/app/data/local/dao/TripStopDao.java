package com.tripmate.app.data.local.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.tripmate.app.data.local.entity.TripStop;

import java.util.List;

@Dao
public interface TripStopDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insert(TripStop stop);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertAll(List<TripStop> stops);

    @Delete
    void delete(TripStop stop);

    @Query("SELECT * FROM trip_stops WHERE tripId = :tripId ORDER BY stopOrder ASC, id ASC")
    LiveData<List<TripStop>> getStopsByTripId(long tripId);

    @Query("SELECT * FROM trip_stops WHERE tripId = :tripId ORDER BY stopOrder ASC, id ASC")
    List<TripStop> getStopsByTripIdSync(long tripId);

    @Query("SELECT * FROM trip_stops ORDER BY tripId ASC, stopOrder ASC, id ASC")
    LiveData<List<TripStop>> getAllStops();
}
