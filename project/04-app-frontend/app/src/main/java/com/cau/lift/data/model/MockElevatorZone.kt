package com.cau.lift.data.model

data class MockElevatorZone(
    val name: String,
    val xFraction: Float,
    val yFraction: Float,
)

// shortcut: 도면에 보이는 구역 주변의 시연 좌표, 실제 호기 번호와 위치가 확인되면 교체
fun Elevator.mockZoneOn(floor: Int): MockElevatorZone? {
    if (floor !in servedFloors || floor !in building310Floors) return null

    return when (id) {
        "mock-elevator-1" -> when (floor) {
            -6, -5 -> MockElevatorZone("A구역", 0.78f, 0.28f)
            -4 -> MockElevatorZone("A구역", 0.57f, 0.73f)
            in -3..-1 -> MockElevatorZone("A구역", 0.71f, 0.44f)
            1 -> MockElevatorZone("A구역", 0.66f, 0.22f)
            3 -> MockElevatorZone("A구역", 0.61f, 0.48f)
            in 10..12 -> MockElevatorZone("A구역", 0.67f, 0.43f)
            else -> MockElevatorZone("A구역", 0.66f, 0.47f)
        }
        "mock-elevator-2" -> when (floor) {
            in -3..-1 -> MockElevatorZone("B구역", 0.54f, 0.60f)
            1 -> MockElevatorZone("B구역", 0.55f, 0.85f)
            3 -> MockElevatorZone("B구역", 0.61f, 0.60f)
            12 -> MockElevatorZone("B구역", 0.67f, 0.53f)
            else -> MockElevatorZone("B구역", 0.66f, 0.61f)
        }
        "mock-elevator-3" -> when (floor) {
            1 -> MockElevatorZone("C구역", 0.19f, 0.39f)
            3 -> MockElevatorZone("C구역", 0.31f, 0.35f)
            else -> MockElevatorZone("C구역", 0.30f, 0.38f)
        }
        "mock-elevator-4" -> when (floor) {
            1 -> MockElevatorZone("D구역", 0.28f, 0.41f)
            else -> MockElevatorZone("D구역", 0.37f, 0.68f)
        }
        else -> null
    }
}
