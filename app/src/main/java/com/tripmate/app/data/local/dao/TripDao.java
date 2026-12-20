package com.tripmate.app.data.local.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.tripmate.app.data.local.entity.Trip;

import java.util.List;

@Dao
public interface TripDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insert(Trip trip);

    @Update
    void update(Trip trip);

    @Delete
    void delete(Trip trip);

    @Query("DELETE FROM trips WHERE id = :tripId")
    void deleteById(long tripId);

    @Query("SELECT * FROM trips ORDER BY startDateMillis ASC")
    LiveData<List<Trip>> getAllTrips();

    @Query("SELECT * FROM trips ORDER BY startDateMillis ASC")
    List<Trip> getAllTripsSync();

    @Query("UPDATE trips SET participantsCsv = :participantsCsv WHERE id = :tripId")
    void updateParticipants(long tripId, String participantsCsv);

    @Query("SELECT * FROM trips WHERE id = :tripId LIMIT 1")
    LiveData<Trip> getTripById(long tripId);

    @Query("SELECT * FROM trips WHERE id = :tripId LIMIT 1")
    Trip getTripByIdSync(long tripId);
}
