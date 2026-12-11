package com.example.zcarrider.models

data class VehicleInfo(
    val vehicleType: VehicleType,
    val vehicleModel: String,
    val vehicleNumber: String
){
    constructor(): this(VehicleType.SEDAN, "", "")
}
