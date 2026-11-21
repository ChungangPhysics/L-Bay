package com.cau.lift.data.model

data class Elevator(
    val id: String,
    val currentFloor: Int,
    val direction: Direction,
    val doorStatus: DoorStatus,
    val operationStatus: OperationStatus,
    val loadPercent: Int?,
    val destinationFloors: List<Int>,
    val servedFloors: List<Int> = emptyList(),
) {
    val isFull: Boolean get() = loadPercent != null && loadPercent >= 100

    fun servesRoute(departureFloor: Int?, destinationFloor: Int?): Boolean =
        (departureFloor == null || departureFloor in servedFloors) &&
            (destinationFloor == null || destinationFloor in servedFloors)

    fun canBoard(departureFloor: Int?, destinationFloor: Int?): Boolean =
        operationStatus == OperationStatus.NORMAL && !isFull &&
            servesRoute(departureFloor, destinationFloor)
}
