package com.example.zcarrider.dto

import com.google.gson.annotations.SerializedName

data class ReverseGeocodingResult(
    @SerializedName("place_id") val placeId: String,
    val licence: String,
    @SerializedName("osm_type") val osmType: String,
    @SerializedName("osm_id") val osmId: String,
    val lat: Double,
    val lon: Double,
    @SerializedName("display_name") val displayName: String,
    val address: AddressDto,
    val boundingbox: List<Float>
    )