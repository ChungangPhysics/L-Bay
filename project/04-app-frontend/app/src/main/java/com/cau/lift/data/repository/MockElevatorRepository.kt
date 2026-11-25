package com.cau.lift.data.repository

import com.cau.lift.data.model.Direction
import com.cau.lift.data.model.DoorStatus
import com.cau.lift.data.model.Elevator
import com.cau.lift.data.model.OperationStatus
import com.cau.lift.data.model.PlanElevator
import com.cau.lift.data.model.building310Floors
import com.cau.lift.data.model.planElevators
import kotlin.math.abs
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

private const val PARKED_MILLIS = 6_000L
private const val FLOOR_TRAVEL_MILLIS = 1_200L
private const val OBSERVATION_INTERVAL_MILLIS = 500L

/** 안내 도면의 정차층을 따라 움직이는 모의 운행 데이터. */
class MockElevatorRepository(
    private val nowMillis: () -> Long = System::currentTimeMillis,
    private val elapsedNanos: () -> Long = System::nanoTime,
) : ElevatorRepository {
    private val startedAt = elapsedNanos()
    private val cycles = planElevators.values.mapNotNull { plan ->
        val stops = plan.stops?.takeIf { it.isNotEmpty() } ?: return@mapNotNull null
        ElevatorCycle(plan, stops)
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

private class ElevatorCycle(private val plan: PlanElevator, private val stops: List<Int>) {
    // 끝 층에서 건물 반대편으로 건너뛰지 않도록 중간 정차층을 역순으로 이어 붙인다.
    private val route = stops + stops.drop(1).dropLast(1).asReversed()
    private val legStarts = route.indices.runningFold(0L) { start, index ->
        val from = building310Floors.indexOf(route[index])
        val to = building310Floors.indexOf(route[(index + 1) % route.size])
        start + PARKED_MILLIS + abs(to - from) * FLOOR_TRAVEL_MILLIS
    }
    private val offset = legStarts[(plan.number - 1) % stops.size] + (plan.number - 1) * 500L

    fun snapshot(elapsedMillis: Long, observedAtMillis: Long): Elevator {
        val phase = (elapsedMillis + offset) % legStarts.last()
        val leg = legStarts.indexOfLast { it <= phase }
        val timeIntoLeg = phase - legStarts[leg]
        val floor = route[leg]
        val upcoming = (1..minOf(3, route.size - 1)).map { route[(leg + it) % route.size] }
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
        val loadVariation = plan.number * 17 + leg * 7
        return Elevator(
            id = plan.mockId,
            currentFloor = currentFloor,
            direction = direction,
            doorStatus = doorStatus,
            operationStatus = OperationStatus.NORMAL,
            loadPercent = 10 + loadVariation % 76,
            destinationFloors = upcoming,
            servedFloors = stops,
            observedAtMillis = observedAtMillis,
        )
    }
}
