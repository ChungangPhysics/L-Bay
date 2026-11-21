package com.cau.lift.data.model

import kotlin.math.abs

data class ElevatorRecommendation(
    val elevator: Elevator,
    val floorSteps: Int,
    val stopsBeforePickup: Int,
    internal val pickupCost: Int,
)

fun recommendElevators(
    elevators: List<Elevator>,
    departureFloor: Int,
    destinationFloor: Int?,
): List<ElevatorRecommendation> {
    if (departureFloor == destinationFloor) return emptyList()

    return elevators.filter { it.canBoard(departureFloor, destinationFloor) }
        .map { it.estimatePickup(departureFloor) }
        .sortedWith(
            compareBy<ElevatorRecommendation> { it.pickupCost }
                .thenBy { it.elevator.loadPercent ?: Int.MAX_VALUE }
                .thenBy { it.elevator.id }
        )
}

private fun Elevator.estimatePickup(departureFloor: Int): ElevatorRecommendation {
    val atDeparture = currentFloor == departureFloor
    if (atDeparture && direction == Direction.IDLE && doorStatus != DoorStatus.CLOSING) {
        val doorCost = when (doorStatus) {
            DoorStatus.OPEN -> 0
            DoorStatus.OPENING -> 1
            else -> 2
        }
        return ElevatorRecommendation(this, 0, 0, doorCost)
    }

    var floor = currentFloor
    var steps = 0
    var stops = 0
    // Treat the mock stop list as ordered. Don't assume a passing car will pick up a passenger.
    for (stop in destinationFloors) {
        if (stop == departureFloor) break
        if (stop == floor) continue
        steps += floorDistance(floor, stop)
        floor = stop
        stops++
    }
    steps += floorDistance(floor, departureFloor)

    val approaching = when (direction) {
        Direction.UP -> currentFloor < departureFloor
        Direction.DOWN -> currentFloor > departureFloor
        Direction.IDLE -> true
    }
    val unknownReturnCost = if (destinationFloors.isEmpty() && !approaching) 6 else 0
    val closingCost = if (atDeparture && doorStatus == DoorStatus.CLOSING) 4 else 0
    // shortcut: 상대 순위용 가중치이며 대기 시간 실측 및 검증된 배차 정보가 확보되면 교체
    val cost = steps * 2 + stops * 3 + unknownReturnCost + closingCost
    return ElevatorRecommendation(this, steps, stops, cost)
}

private fun floorDistance(from: Int, to: Int): Int {
    // B1과 1층 사이에는 0층이 없다.
    val fromIndex = if (from > 0) from - 1 else from
    val toIndex = if (to > 0) to - 1 else to
    return abs(fromIndex - toIndex)
}
