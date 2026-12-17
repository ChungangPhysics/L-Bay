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
    val observedAtMillis: Long? = null,
    val loadKg: Int? = null,
    val ratedLoadKg: Int? = null,
) {
    val isFull: Boolean get() = loadPercent != null && loadPercent >= 100

    fun hasFreshObservation(nowMillis: Long): Boolean {
        val observedAt = observedAtMillis ?: return false
        // 서버와 단말의 작은 시계 차이만 허용한다. 관측 시각 자체와 10초 만료는 유지한다.
        // 에뮬레이터가 서버보다 약 0.7초 늦으면 응답 사이에 미래 시각으로 제외되던 문제를 방지한다.
        val ageMillis = nowMillis - observedAt
        return observedAt >= 0L && ageMillis in -1_000L..10_000L
    }

    fun servesRoute(departureFloor: Int?, destinationFloor: Int?): Boolean =
        (departureFloor == null || departureFloor in servedFloors) &&
            (destinationFloor == null || destinationFloor in servedFloors)

    fun canBoard(departureFloor: Int?, destinationFloor: Int?): Boolean =
        operationStatus == OperationStatus.NORMAL && !isFull &&
            servesRoute(departureFloor, destinationFloor)
}
