package com.tripmate.app.data.local;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;

import com.tripmate.app.data.local.dao.CityDao;
import com.tripmate.app.data.local.dao.ExpenseDao;
import com.tripmate.app.data.local.dao.PackingDao;
import com.tripmate.app.data.local.dao.TripDao;
import com.tripmate.app.data.local.dao.TripPlaceDao;
import com.tripmate.app.data.local.dao.TripStopDao;
import com.tripmate.app.data.local.entity.City;
import com.tripmate.app.data.local.entity.Expense;
import com.tripmate.app.data.local.entity.PackingItem;
import com.tripmate.app.data.local.entity.Trip;
import com.tripmate.app.data.local.entity.TripPlace;
import com.tripmate.app.data.local.entity.TripStop;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@Database(
        entities = {
                City.class,
                Trip.class,
                TripPlace.class,
                Expense.class,
                PackingItem.class,
                TripStop.class
        },
        version = 3,
        exportSchema = false
)
public abstract class AppDatabase extends RoomDatabase {

    private static final String DATABASE_NAME = "tripmate_db";
    private static volatile AppDatabase INSTANCE;

    public static final ExecutorService DATABASE_EXECUTOR = Executors.newFixedThreadPool(4);

    public static final Migration MIGRATION_1_2 = new Migration(1, 2) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("ALTER TABLE trips ADD COLUMN originCityName TEXT");
            db.execSQL("ALTER TABLE trips ADD COLUMN originLat REAL NOT NULL DEFAULT 0.0");
            db.execSQL("ALTER TABLE trips ADD COLUMN originLon REAL NOT NULL DEFAULT 0.0");
            db.execSQL("ALTER TABLE trips ADD COLUMN transportType TEXT");
            db.execSQL("ALTER TABLE trips ADD COLUMN distanceKm INTEGER NOT NULL DEFAULT 0");
            db.execSQL("ALTER TABLE trips ADD COLUMN travelerCount INTEGER NOT NULL DEFAULT 1");

            db.execSQL("ALTER TABLE trip_places ADD COLUMN dayNumber INTEGER NOT NULL DEFAULT 1");
            db.execSQL("ALTER TABLE trip_places ADD COLUMN timeSlot TEXT");
            db.execSQL("ALTER TABLE trip_places ADD COLUMN sortOrder INTEGER NOT NULL DEFAULT 0");
            db.execSQL("ALTER TABLE trip_places ADD COLUMN memoryPhotoPath TEXT");
        }
    };

    public static final Migration MIGRATION_2_3 = new Migration(2, 3) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("ALTER TABLE trips ADD COLUMN participantsCsv TEXT");
            db.execSQL("ALTER TABLE expenses ADD COLUMN paidBy TEXT");
            db.execSQL("CREATE TABLE IF NOT EXISTS `trip_stops` ("
                    + "`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, "
                    + "`tripId` INTEGER NOT NULL, "
                    + "`stopOrder` INTEGER NOT NULL, "
                    + "`cityId` INTEGER NOT NULL, "
                    + "`cityName` TEXT, "
                    + "`lat` REAL NOT NULL, "
                    + "`lon` REAL NOT NULL, "
                    + "`nights` INTEGER NOT NULL, "
                    + "`distanceFromPrevKm` INTEGER NOT NULL, "
                    + "FOREIGN KEY(`tripId`) REFERENCES `trips`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)");
            db.execSQL("CREATE INDEX IF NOT EXISTS `index_trip_stops_tripId` ON `trip_stops` (`tripId`)");
        }
    };

    public abstract CityDao cityDao();

    public abstract TripDao tripDao();

    public abstract TripPlaceDao tripPlaceDao();

    public abstract ExpenseDao expenseDao();

    public abstract PackingDao packingDao();

    public abstract TripStopDao tripStopDao();

    public static AppDatabase getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (AppDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(
                                    context.getApplicationContext(),
                                    AppDatabase.class,
                                    DATABASE_NAME
                            )
                            .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                            .fallbackToDestructiveMigration(true)
                            .build();
                }
            }
        }
        return INSTANCE;
    }
}
