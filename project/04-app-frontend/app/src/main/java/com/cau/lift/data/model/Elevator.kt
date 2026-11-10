package com.cau.lift.data.model

data class Elevator(
    val id: String,
    val currentFloor: Int,
    val direction: Direction,
    val doorStatus: DoorStatus,
    val operationStatus: OperationStatus,
    val loadPercent: Int?,
    val destinationFloors: List<Int>,
)
