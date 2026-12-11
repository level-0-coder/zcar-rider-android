package com.example.zcarrider.dto

import com.google.gson.annotations.SerializedName

data class AddressDto(
    val name: String?,
    @SerializedName("house_number") val houseNumber: String?,
    val road: String?,
    val suburb: String?,
    val city: String?,
    val state: String?,
    val postcode: String?,
    val country: String?,
    @SerializedName("country_code") val countryCode: String?
)