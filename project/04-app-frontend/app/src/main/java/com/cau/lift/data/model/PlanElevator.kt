package com.cau.lift.data.model

/** 번호는 앱 도면용이며 시설 관리 호기 ID와 연결되지 않는다. */
data class PlanElevator(val number: Int, val stops: List<Int>?, val emergencyLabel: String? = null) {
    val mockId: String get() = "mock-elevator-$number"
    val displayLabel: String get() = emergencyLabel ?: number.toString()
    val displayName: String get() = emergencyLabel?.let { "$it 비상용 엘리베이터" } ?: "${number}번 엘리베이터"

    fun servesTrip(departureFloor: Int?, destinationFloor: Int?): Boolean {
        val knownStops = stops ?: return false
        return departureFloor != null && destinationFloor != null &&
            departureFloor != destinationFloor &&
            departureFloor in knownStops && destinationFloor in knownStops
    }
}

// 첨부한 3층 도면의 손글씨를 옮겼다. 실제 시설 운행이나 임시 운휴는 확인하지 않았다.
val planElevators: Map<Int, PlanElevator> = listOf(
    PlanElevator(1, building310Floors.filter { it in -6..9 }, emergencyLabel = "A"),
    PlanElevator(2, building310Floors.filter { it in -6..9 }),
    PlanElevator(3, listOf(-6, -5, -4, -3, 1, 3, 6, 9)),
    PlanElevator(4, listOf(1, 4, 7, 10)), // 손글씨의 굽은 숫자를 7로 읽었으며 현장 확인이 필요하다.
    PlanElevator(5, building310Floors.filter { it in -3..12 }),
    PlanElevator(6, listOf(-3, -2, -1, 1, 3, 6, 9, 12)),
    PlanElevator(7, building310Floors.filter { it in -3..12 }, emergencyLabel = "B"),
    PlanElevator(8, building310Floors.filter { it in -3..9 }),
    PlanElevator(9, listOf(-3, -2, -1, 1, 3, 6, 9)),
    PlanElevator(10, listOf(1, 5, 8, 11)),
    PlanElevator(11, listOf(1, 2, 4, 6, 8)),
    PlanElevator(12, listOf(1, 3, 5, 7, 9)),
    PlanElevator(13, null), // B5 독립 기호는 첨부 손글씨 도면에 없다.
).associateBy(PlanElevator::number)
