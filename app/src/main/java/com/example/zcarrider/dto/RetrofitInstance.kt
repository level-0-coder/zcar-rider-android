package com.example.zcarrider.dto

import com.example.zcarrider.utils.Constants
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

object RetrofitInstance {
    val locationIQApi: LocationIQApi by lazy {
        Retrofit.Builder()
            .baseUrl(Constants.LOCATIONIQ_BASEURL)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(LocationIQApi::class.java)
    }
    val autoCompleteApi: AutoCompleteApi by lazy {
        Retrofit.Builder()
            .baseUrl(Constants.LOCATIONIQ_BASEURL_AUTOCOMPLETE)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(AutoCompleteApi::class.java)
    }
}