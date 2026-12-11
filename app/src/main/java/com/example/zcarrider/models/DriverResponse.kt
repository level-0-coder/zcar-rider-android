package com.example.zcarrider.models

data class DriverResponse(
    val fromUid: String,
    val responseState: ResponseState,
    val driverInfo: DriverInfo?
){
    constructor(): this("", ResponseState.REJECTED, null)
}

enum class ResponseState {
    ACCEPTED,
    REJECTED
}