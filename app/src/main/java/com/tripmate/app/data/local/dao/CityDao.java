package com.tripmate.app.data.local.dao;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;

import com.tripmate.app.data.local.entity.City;

import java.util.List;

@Dao
public interface CityDao {

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertAll(List<City> cities);

    @Query("SELECT * FROM cities ORDER BY name COLLATE UNICODE ASC")
    LiveData<List<City>> getAllCities();

    @Query("SELECT * FROM cities WHERE region = :region ORDER BY name COLLATE UNICODE ASC")
    LiveData<List<City>> getCitiesByRegion(String region);

    @Query("SELECT * FROM cities WHERE isFavorite = 1 ORDER BY name COLLATE UNICODE ASC")
    LiveData<List<City>> getFavoriteCities();

    @Query("SELECT id FROM cities WHERE isFavorite = 1")
    List<Integer> getFavoriteCityIdsSync();

    @Query("SELECT * FROM cities WHERE id = :cityId LIMIT 1")
    LiveData<City> getCityById(int cityId);

    @Query("SELECT * FROM cities WHERE id = :cityId LIMIT 1")
    City getCityByIdSync(int cityId);

    @Query("SELECT COUNT(*) FROM cities")
    LiveData<Integer> getCityCount();

    @Query("SELECT COUNT(*) FROM cities")
    int getCityCountSync();

    @Query("UPDATE cities SET isFavorite = :isFavorite WHERE id = :cityId")
    void updateFavorite(int cityId, boolean isFavorite);

    @Query("UPDATE cities SET imageUrl = :url, popularPlacesJson = :places WHERE id = :id")
    void updatePhoto(int id, String url, String places);
}
