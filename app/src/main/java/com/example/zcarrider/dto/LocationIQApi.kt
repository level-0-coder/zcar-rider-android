package com.example.zcarrider.dto

import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface LocationIQApi {

    @GET("reverse")
    suspend fun reverseGeocode(
        @Query("key") accessToken: String,
        @Query("lat") lat: Double,
        @Query("lon") lon: Double,
        @Query("normalizeaddress") normalizeaddress: Int = 1,
        @Query("normalizecity") normalizecity: Int = 1,
        @Query("format") format: String = "json"
    ): Response<ReverseGeocodingResult>

    @GET("directions/driving/{coordinates}")
    suspend fun getRoute(
        @Path("coordinates") coordinates: String,
        @Query("key") accessToken: String,
        @Query("geometries") geometries: String = "geojson"
    ): Response<RouteResult>

}