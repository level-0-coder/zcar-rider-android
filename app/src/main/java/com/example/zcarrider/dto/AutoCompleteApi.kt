package com.example.zcarrider.dto

import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Query

interface AutoCompleteApi {
    @GET("autocomplete")
    suspend fun getAutoCompleteData(
        @Query("key") accessToken: String,
        @Query("q") searchString: String,
        @Query("limit") limit: Int = 20,
    ): Response<List<AutoCompleteItem>>
}