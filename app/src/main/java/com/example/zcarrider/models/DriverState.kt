package com.example.zcarrider.models

import org.maplibre.android.geometry.LatLng

data class DriverState(
    val id: String,
    var currentPosition: LatLng,
    var targetPosition: LatLng,
    var bearing: Double,
    var initialBearing: Double,
    var startTime: Long
)
