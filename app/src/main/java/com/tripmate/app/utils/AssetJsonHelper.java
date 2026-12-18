package com.tripmate.app.utils;

import android.content.Context;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import com.tripmate.app.data.local.entity.City;
import com.tripmate.app.data.remote.model.CityDto;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * assets/cities.json dosyasını yerel yedek (offline fallback) olarak okur ve City listesine dönüştürür.
 */
public final class AssetJsonHelper {

    private static final String CITIES_ASSET_FILE = "cities.json";
    private static final Gson GSON = new Gson();

    private AssetJsonHelper() {
    }

    public static List<CityDto> loadCityDtosFromAssets(Context context) throws IOException {
        StringBuilder builder = new StringBuilder();
        try (InputStream is = context.getAssets().open(CITIES_ASSET_FILE);
             BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                builder.append(line);
            }
        }
        Type listType = new TypeToken<List<CityDto>>() { }.getType();
        List<CityDto> dtos = GSON.fromJson(builder.toString(), listType);
        return dtos != null ? dtos : new ArrayList<>();
    }

    public static List<City> mapDtosToEntities(List<CityDto> dtos) {
        List<City> cities = new ArrayList<>();
        if (dtos == null) {
            return cities;
        }
        for (CityDto dto : dtos) {
            String popularJson = GSON.toJson(dto.getPopularPlaces());
            City city = new City(
                    dto.getId(),
                    dto.getName() != null ? dto.getName() : "",
                    dto.getRegion() != null ? dto.getRegion() : "",
                    dto.getCategory() != null ? dto.getCategory() : "",
                    dto.getImageUrl() != null ? dto.getImageUrl() : "",
                    dto.getLat(),
                    dto.getLon(),
                    dto.getAvgHotelCost(),
                    dto.getAvgFoodCost(),
                    popularJson != null ? popularJson : "[]",
                    false
            );
            cities.add(city);
        }
        return cities;
    }

    public static List<CityDto.PopularPlaceDto> parsePopularPlaces(String popularPlacesJson) {
        if (popularPlacesJson == null || popularPlacesJson.trim().isEmpty()) {
            return new ArrayList<>();
        }
        try {
            Type listType = new TypeToken<List<CityDto.PopularPlaceDto>>() { }.getType();
            List<CityDto.PopularPlaceDto> list = GSON.fromJson(popularPlacesJson, listType);
            return list != null ? list : new ArrayList<>();
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }
}
