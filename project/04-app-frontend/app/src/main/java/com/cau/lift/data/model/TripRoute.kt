package com.cau.lift.data.model

data class TripRoute(
    val departureFloor: Int? = null,
    val destinationFloor: Int? = null,
) {
    val isComplete: Boolean
        get() = departureFloor != null && destinationFloor != null &&
            departureFloor != destinationFloor &&
            departureFloor in building310Floors && destinationFloor in building310Floors
}
