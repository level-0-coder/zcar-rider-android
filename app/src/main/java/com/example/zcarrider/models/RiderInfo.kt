package com.example.zcarrider.models

import com.example.zcarrider.models.DriverInfo

data class RiderInfo(
    val firstName: String,
    val lastName: String,
    val gender: String,
    val dob: Long,
    // date of joining
    var doj: Long,
    val phoneNumber: String,
    val trips: Int,
){
    constructor(): this("", "","", 0,0,"",0)
}
