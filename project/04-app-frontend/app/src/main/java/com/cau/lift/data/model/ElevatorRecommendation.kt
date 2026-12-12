package com.cau.lift.data.model

import kotlin.math.abs

data class ElevatorRecommendation(
    val elevator: Elevator,
    val floorSteps: Int,
    val stopsBeforePickup: Int,
    internal val pickupCost: Int,
    val pickupDirection: Direction?,
    val matchesTripDirection: Boolean?,
    val destinationScheduledAfterPickup: Boolean,
)

enum class RecommendationBlock {
    EMERGENCY_ACCESS_UNCONFIRMED,
    STOP_FLOORS_UNKNOWN,
    UNSERVED_ROUTE,
    STALE_OBSERVATION,
    MAINTENANCE,
    OUT_OF_SERVICE,
    FULL,
    SAME_FLOOR,
}

private val planElevatorsById = planElevators.values.associateBy(PlanElevator::mockId)

fun Elevator.recommendationBlock(
    departureFloor: Int?,
    destinationFloor: Int?,
    nowMillis: Long = System.currentTimeMillis(),
): RecommendationBlock? {
    val plan = planElevatorsById[id]
    return when {
        plan?.emergencyLabel != null -> RecommendationBlock.EMERGENCY_ACCESS_UNCONFIRMED
        servedFloors.isEmpty() || (plan != null && plan.stops.isNullOrEmpty()) ->
            RecommendationBlock.STOP_FLOORS_UNKNOWN
        departureFloor != null && departureFloor == destinationFloor -> RecommendationBlock.SAME_FLOOR
        !servesRoute(departureFloor, destinationFloor) -> RecommendationBlock.UNSERVED_ROUTE
        !hasFreshObservation(nowMillis) -> RecommendationBlock.STALE_OBSERVATION
        operationStatus == OperationStatus.MAINTENANCE -> RecommendationBlock.MAINTENANCE
        operationStatus == OperationStatus.OUT_OF_SERVICE -> RecommendationBlock.OUT_OF_SERVICE
        isFull -> RecommendationBlock.FULL
        else -> null
    }
}

fun Elevator.canRecommend(
    departureFloor: Int?,
    destinationFloor: Int?,
    nowMillis: Long = System.currentTimeMillis(),
): Boolean = recommendationBlock(departureFloor, destinationFloor, nowMillis) == null

fun recommendElevators(
    elevators: List<Elevator>,
    departureFloor: Int,
    destinationFloor: Int?,
    nowMillis: Long = System.currentTimeMillis(),
): List<ElevatorRecommendation> {
    return elevators.filter { it.canRecommend(departureFloor, destinationFloor, nowMillis) }
        .map { it.estimatePickup(departureFloor, destinationFloor) }
        .sortedWith(
            compareBy<ElevatorRecommendation> { it.pickupCost }
                .thenBy { it.elevator.loadPercent ?: Int.MAX_VALUE }
                .thenBy { it.elevator.id }
        )
}

internal fun Elevator.estimatePickup(departureFloor: Int, destinationFloor: Int?): ElevatorRecommendation {
    val atDeparture = currentFloor == departureFloor
    val canPickUpNow = atDeparture && direction == Direction.IDLE && doorStatus != DoorStatus.CLOSING
    val stopsAfterPickup = when {
        canPickUpNow -> destinationFloors
        departureFloor in destinationFloors -> destinationFloors.dropWhile { it != departureFloor }.drop(1)
        else -> emptyList()
    }
    val pickupDirection = stopsAfterPickup.firstOrNull { it != departureFloor }?.let { nextFloor ->
        if (nextFloor > departureFloor) Direction.UP else Direction.DOWN
    }
    val matchesDirection = if (pickupDirection != null && destinationFloor != null) {
        (pickupDirection == Direction.UP) == (destinationFloor > departureFloor)
    } else null
    val destinationScheduled = destinationFloor != null && destinationFloor in stopsAfterPickup
    val directionCost = when {
        matchesDirection == false -> 6
        matchesDirection == true && destinationScheduled -> -2
        matchesDirection == true -> -1
        else -> 0
    }

    var floor = currentFloor
    var steps = 0
    var stops = 0
    // Treat the mock stop list as ordered. Don't assume a passing car will pick up a passenger.
    if (!canPickUpNow) {
        for (stop in destinationFloors) {
            if (stop == departureFloor) break
            if (stop == floor) continue
            steps += floorDistance(floor, stop)
            floor = stop
            stops++
        }
        steps += floorDistance(floor, departureFloor)
    }

    val approaching = when (direction) {
        Direction.UP -> currentFloor < departureFloor
        Direction.DOWN -> currentFloor > departureFloor
        Direction.IDLE -> true
    }
    val unknownReturnCost = if (destinationFloors.isEmpty() && !approaching) 6 else 0
    val doorCost = when {
        atDeparture && doorStatus == DoorStatus.CLOSING -> 4
        canPickUpNow && doorStatus == DoorStatus.OPENING -> 1
        canPickUpNow && doorStatus == DoorStatus.CLOSED -> 2
        else -> 0
    }
    // shortcut: 상대 순위용 가중치이며 대기 시간 실측 및 검증된 배차 정보가 확보되면 교체
    val cost = steps * 2 + stops * 3 + unknownReturnCost + doorCost + directionCost
    return ElevatorRecommendation(this, steps, stops, cost, pickupDirection, matchesDirection, destinationScheduled)
}

internal fun floorDistance(from: Int, to: Int): Int {
    // B1과 1층 사이에는 0층이 없다.
    val fromIndex = if (from > 0) from - 1 else from
    val toIndex = if (to > 0) to - 1 else to
    return abs(fromIndex - toIndex)
}
