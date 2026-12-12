package com.cau.lift.data.model

/** 정차층이 겹치는 도면 기준 후보이며, 층 안에서 두 호기 사이의 이동은 검증하지 않았다. */
data class ElevatorTransfer(
    val first: ElevatorRecommendation,
    val transferFloor: Int,
    val second: Elevator,
)

private data class TransferCandidate(
    val first: ElevatorRecommendation,
    val transferFloor: Int,
    val second: ElevatorRecommendation,
)

fun recommendTransfer(
    elevators: List<Elevator>,
    departureFloor: Int,
    destinationFloor: Int,
    nowMillis: Long = System.currentTimeMillis(),
): ElevatorTransfer? {
    if (departureFloor == destinationFloor ||
        elevators.any { it.canRecommend(departureFloor, destinationFloor, nowMillis) }
    ) return null

    val firstCars = elevators.filter { it.canRecommend(departureFloor, null, nowMillis) }
    val secondCars = elevators.filter { it.canRecommend(null, destinationFloor, nowMillis) }
    val candidates = building310Floors.asSequence()
        .filter { it != departureFloor && it != destinationFloor }
        .flatMap { floor ->
            val secondPickups = secondCars.filter { floor in it.servedFloors }
                .map { it.estimatePickup(floor, destinationFloor) }
            firstCars.asSequence().filter { floor in it.servedFloors }.flatMap { first ->
                val pickup = first.estimatePickup(departureFloor, floor)
                secondPickups.asSequence()
                    .filter { it.elevator.id != first.id }
                    .map { second -> TransferCandidate(pickup, floor, second) }
            }
        }

    return candidates.minWithOrNull(
        compareBy<TransferCandidate> {
            floorDistance(departureFloor, it.transferFloor) + floorDistance(it.transferFloor, destinationFloor)
        }.thenBy { it.first.pickupCost }
            .thenBy { floorDistance(departureFloor, it.transferFloor) }
            .thenBy { it.second.pickupCost }
            .thenBy { it.second.elevator.loadPercent ?: Int.MAX_VALUE }
            .thenBy { it.first.elevator.id }
            .thenBy { it.second.elevator.id }
            .thenBy { it.transferFloor },
    )?.let { ElevatorTransfer(it.first, it.transferFloor, it.second.elevator) }
}
