package com.tripmate.app.data.local.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.tripmate.app.data.local.entity.PackingItem;

import java.util.List;

@Dao
public interface PackingDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insert(PackingItem item);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertAll(List<PackingItem> items);

    @Update
    void update(PackingItem item);

    @Delete
    void delete(PackingItem item);

    @Query("SELECT * FROM packing_items WHERE tripId = :tripId ORDER BY isWeatherSuggested DESC, id ASC")
    LiveData<List<PackingItem>> getItemsByTripId(long tripId);

    @Query("SELECT * FROM packing_items WHERE tripId = :tripId ORDER BY id ASC")
    List<PackingItem> getItemsByTripIdSync(long tripId);

    @Query("UPDATE packing_items SET isPacked = :isPacked WHERE id = :itemId")
    void updatePacked(long itemId, boolean isPacked);

    @Query("SELECT COUNT(*) FROM packing_items WHERE tripId = :tripId AND LOWER(itemName) = LOWER(:itemName)")
    int countByTripAndNameSync(long tripId, String itemName);
}
