package com.example.zcarrider.models

data class DriverInfo(
    val firstName: String,
    val lastName: String,
    val gender: String,
    val dob: Long,
    // date of joining
    var doj: Long,
    val phoneNumber: String,
    val rating: Float,
    val trips: Int,
    var profileUrl: String?,
    var vehicle: VehicleInfo?
){
    constructor(): this("", "","", 0,0,"", 0f,0, null ,null)
}