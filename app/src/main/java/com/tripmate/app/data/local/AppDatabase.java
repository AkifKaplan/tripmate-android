package com.tripmate.app.data.local;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

import com.tripmate.app.data.local.dao.CityDao;
import com.tripmate.app.data.local.dao.ExpenseDao;
import com.tripmate.app.data.local.dao.PackingDao;
import com.tripmate.app.data.local.dao.TripDao;
import com.tripmate.app.data.local.dao.TripPlaceDao;
import com.tripmate.app.data.local.entity.City;
import com.tripmate.app.data.local.entity.Expense;
import com.tripmate.app.data.local.entity.PackingItem;
import com.tripmate.app.data.local.entity.Trip;
import com.tripmate.app.data.local.entity.TripPlace;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Database(
        entities = {
                City.class,
                Trip.class,
                TripPlace.class,
                Expense.class,
                PackingItem.class
        },
        version = 1,
        exportSchema = false
)
public abstract class AppDatabase extends RoomDatabase {

    private static final String DATABASE_NAME = "tripmate_db";
    private static volatile AppDatabase INSTANCE;

    public static final ExecutorService DATABASE_EXECUTOR = Executors.newFixedThreadPool(4);

    public abstract CityDao cityDao();

    public abstract TripDao tripDao();

    public abstract TripPlaceDao tripPlaceDao();

    public abstract ExpenseDao expenseDao();

    public abstract PackingDao packingDao();

    public static AppDatabase getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (AppDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(
                                    context.getApplicationContext(),
                                    AppDatabase.class,
                                    DATABASE_NAME
                            )
                            .fallbackToDestructiveMigration(true)
                            .build();
                }
            }
        }
        return INSTANCE;
    }
}
