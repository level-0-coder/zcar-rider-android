package com.example.zcarrider.models

import com.example.zcarrider.dto.AutoCompleteItem

data class RiderRequest(
    val fromUid: String,
    val startLocation: AutoCompleteItem,
    val endLocation: AutoCompleteItem,
    val processState: ProcessState,
    val timestamp: Long,
)

enum class ProcessState {
    REQUEST,
    PENDING,
}