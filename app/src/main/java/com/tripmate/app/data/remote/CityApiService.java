package com.tripmate.app.data.remote;

import com.tripmate.app.data.remote.model.CityDto;

import java.util.List;

import retrofit2.Call;
import retrofit2.http.GET;
import retrofit2.http.Url;

/**
 * GitHub Raw JSON üzerinden 81 il verisini çeken Retrofit arayüzü.
 */
public interface CityApiService {

    @GET
    Call<List<CityDto>> fetchCities(@Url String jsonUrl);
}
