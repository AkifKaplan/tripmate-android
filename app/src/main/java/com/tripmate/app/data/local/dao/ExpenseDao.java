package com.tripmate.app.data.local.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.tripmate.app.data.local.entity.Expense;

import java.util.List;

@Dao
public interface ExpenseDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insert(Expense expense);

    @Update
    void update(Expense expense);

    @Delete
    void delete(Expense expense);

    @Query("SELECT * FROM expenses WHERE tripId = :tripId ORDER BY id DESC")
    LiveData<List<Expense>> getExpensesByTripId(long tripId);

    @Query("SELECT COALESCE(SUM(amount), 0.0) FROM expenses WHERE tripId = :tripId")
    LiveData<Double> getTotalExpenseByTripId(long tripId);
}
