package com.example.zcarrider.dto


data class RouteResult(
    val routes: List<Route>
)

data class Route (
    val geometry: Geometry,
    val duration: Double,
    val distance: Double
)

data class Geometry (
    val coordinates: List<List<Double>>
)