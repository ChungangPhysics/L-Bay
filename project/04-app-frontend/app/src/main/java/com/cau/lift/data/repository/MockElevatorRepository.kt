package com.cau.lift.data.repository

import com.cau.lift.data.model.Direction
import com.cau.lift.data.model.DoorStatus
import com.cau.lift.data.model.Elevator
import com.cau.lift.data.model.OperationStatus
import com.cau.lift.data.model.PlanElevator
import com.cau.lift.data.model.building310Floors
import com.cau.lift.data.model.planElevators
import kotlin.math.abs
import kotlin.random.Random
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

private const val PARKED_MILLIS = 6_000L
private const val FLOOR_TRAVEL_MILLIS = 1_200L
private const val OBSERVATION_INTERVAL_MILLIS = 500L
// Python 시뮬레이터와 같은 가정값. 실제 설비 제원이 아니다.
private const val RATED_LOAD_KG = 1500

/** 안내 도면의 정차층을 따라 움직이는 모의 운행 데이터. */
class MockElevatorRepository(
    private val nowMillis: () -> Long = System::currentTimeMillis,
    private val elapsedNanos: () -> Long = System::nanoTime,
    private val random: Random = Random.Default,
) : ElevatorRepository {
    private val startedAt = elapsedNanos()
    private val cycles = planElevators.values.mapNotNull { plan ->
        val stops = plan.stops?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
        ElevatorCycle(plan, stops, random)
    }
    override fun getElevators(): List<Elevator> {
        val elapsedMillis = (elapsedNanos() - startedAt).coerceAtLeast(0L) / 1_000_000L
        val observationTime = nowMillis()
        return cycles.map { it.snapshot(elapsedMillis, observationTime) }
    }

    override fun observeElevators(): Flow<List<Elevator>> = flow {
        while (true) {
            emit(getElevators())
            delay(OBSERVATION_INTERVAL_MILLIS)
        }
    }
}

private class ElevatorCycle(
    private val plan: PlanElevator,
    private val stops: List<Int>,
    random: Random,
) {
    // 전체 정차 가능 층은 유지하고, 한 운행에 필요한 중간 정차층만 무작위로 선택한다.
    // 양 끝 층은 포함하여 한쪽 방향에만 운행이 몰리지 않게 한다.
    private val selectedStops = if (stops.size <= 2) stops else {
        val count = random.nextInt(3, minOf(5, stops.size) + 1)
        (listOf(stops.first(), stops.last()) +
            stops.drop(1).dropLast(1).shuffled(random).take(count - 2)).sorted()
    }
    // 끝 층에서 반대편으로 건너뛰지 않고 선택된 정차층을 따라 왕복한다.
    private val route = selectedStops + selectedStops.drop(1).dropLast(1).asReversed()
    private val legStarts = route.indices.runningFold(0L) { start, index ->
        val from = building310Floors.indexOf(route[index])
        val to = building310Floors.indexOf(route[(index + 1) % route.size])
        start + PARKED_MILLIS + abs(to - from) * FLOOR_TRAVEL_MILLIS
    }
    private val offset = legStarts[(plan.number - 1) % route.size] + (plan.number - 1) * 500L

    fun snapshot(elapsedMillis: Long, observedAtMillis: Long): Elevator {
        val phase = (elapsedMillis + offset) % legStarts.last()
        val leg = legStarts.indexOfLast { it <= phase }
        val timeIntoLeg = phase - legStarts[leg]
        val floor = route[leg]
        // 무작위로 선택된 예정 정차층을 왕복 운행 순서대로 빠짐없이 제공한다.
        val upcoming = (1..route.size).map { route[(leg + it) % route.size] }
        val direction = if (timeIntoLeg < PARKED_MILLIS || upcoming.isEmpty()) {
            Direction.IDLE
        } else if (upcoming.first() > floor) {
            Direction.UP
        } else {
            Direction.DOWN
        }
        val currentFloor = if (direction == Direction.IDLE) floor else {
            val passedFloors = ((timeIntoLeg - PARKED_MILLIS) / FLOOR_TRAVEL_MILLIS).toInt()
            val floorIndex = building310Floors.indexOf(floor)
            val step = if (direction == Direction.UP) passedFloors else -passedFloors
            building310Floors[floorIndex + step]
        }
        val doorStatus = when {
            timeIntoLeg < 1_000L -> DoorStatus.CLOSED
            timeIntoLeg < 2_000L -> DoorStatus.OPENING
            timeIntoLeg < 4_500L -> DoorStatus.OPEN
            timeIntoLeg < 5_500L -> DoorStatus.CLOSING
            else -> DoorStatus.CLOSED
        }
        val loadPercent = 10 + (plan.number * 17 + leg * 7) % 76
        return Elevator(
            id = plan.mockId,
            currentFloor = currentFloor,
            direction = direction,
            doorStatus = doorStatus,
            operationStatus = OperationStatus.NORMAL,
            loadPercent = loadPercent,
            loadKg = loadPercent * RATED_LOAD_KG / 100,
            ratedLoadKg = RATED_LOAD_KG,
            destinationFloors = upcoming,
            servedFloors = stops,
            observedAtMillis = observedAtMillis,
        )
    }
}
