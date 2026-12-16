package com.cau.lift

import com.cau.lift.data.model.Direction
import com.cau.lift.data.model.DoorStatus
import com.cau.lift.data.model.Elevator
import com.cau.lift.data.model.OperationStatus
import com.cau.lift.data.model.building310Floors
import com.cau.lift.data.repository.MockElevatorRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class MockElevatorSimulationTest {
    private var elapsedMillis = 0L
    private val epochMillis = 1_700_000_000_000L
    private val repository = MockElevatorRepository(
        nowMillis = { epochMillis + elapsedMillis },
        elapsedNanos = { elapsedMillis * 1_000_000L },
        random = Random(107),
    )

    @Test
    fun independentlyPhasedCarsMoveOnlyWithDoorsClosedAlongTheirStops() {
        val initialStates = repository.getElevators().map { it.direction to it.doorStatus }
        assertTrue(initialStates.distinct().size > 1)
        for (time in 0L..40_000L step 500L) {
            elapsedMillis = time
            for (elevator in repository.getElevators()) {
                assertTrue(elevator.currentFloor in building310Floors)
                val selectedStops = elevator.destinationFloors.distinct()
                assertTrue(selectedStops.size in 3..minOf(5, elevator.servedFloors.size))
                assertTrue(selectedStops.all { it in elevator.servedFloors })
                assertTrue(elevator.servedFloors.first() in selectedStops)
                assertTrue(elevator.servedFloors.last() in selectedStops)
                assertEquals(2 * selectedStops.size - 2, elevator.destinationFloors.size)
                if (elevator.direction == Direction.IDLE) {
                    assertTrue(elevator.currentFloor in elevator.servedFloors)
                } else {
                    assertEquals(DoorStatus.CLOSED, elevator.doorStatus)
                    val nextFloor = elevator.destinationFloors.first()
                    assertTrue(if (elevator.direction == Direction.UP) {
                        nextFloor > elevator.currentFloor
                    } else {
                        nextFloor < elevator.currentFloor
                    })
                }
            }
        }
    }

    @Test
    fun doorPhasesPrecedeMovementAndLongerLegsTakeMoreTime() {
        assertEquals(DoorStatus.OPENING, at(1, 1_000).doorStatus)
        assertEquals(DoorStatus.OPEN, at(1, 2_000).doorStatus)
        assertEquals(DoorStatus.CLOSING, at(1, 4_500).doorStatus)
        assertEquals(DoorStatus.CLOSED, at(1, 5_500).doorStatus)
        assertEquals(Direction.UP, at(1, 6_000).direction)
        assertEquals(-6, at(1, 7_199).currentFloor)
        val nextStop = at(1, 7_199).destinationFloors.first()
        assertEquals(-5, at(1, 7_200).currentFloor)
        val travel = (building310Floors.indexOf(nextStop) - building310Floors.indexOf(-6)) * 1_200L
        assertEquals(nextStop, at(1, 6_000 + travel).currentFloor)
        assertEquals(Direction.IDLE, at(1, 6_000 + travel).direction)
    }

    @Test
    fun differentSeedsChooseDifferentStopsButPreserveServedFloors() {
        val routes = (1..20).map { seed ->
            MockElevatorRepository(nowMillis = { 0L }, elapsedNanos = { 0L }, random = Random(seed))
                .getElevators().single { it.id == "mock-elevator-2" }
        }
        assertTrue(routes.map { it.destinationFloors }.distinct().size > 1)
        assertTrue(routes.all { it.servedFloors == repository.getElevators().single { car ->
            car.id == "mock-elevator-2"
        }.servedFloors })
        assertTrue(routes.all { it.destinationFloors.size == 2 * it.destinationFloors.distinct().size - 2 })
    }

    @Test
    fun snapshotsRefreshObservationTimeForEveryCar() {
        val first = repository.getElevators()
        assertTrue(first.all { it.observedAtMillis == epochMillis })

        elapsedMillis = 12_000
        val later = repository.getElevators()
        val nowMillis = epochMillis + elapsedMillis
        assertEquals(first.map { it.id }, later.map { it.id })
        assertTrue(later.all { it.operationStatus == OperationStatus.NORMAL && !it.isFull })
        assertTrue(later.all { it.observedAtMillis == nowMillis && it.hasFreshObservation(nowMillis) })
        assertTrue(first.none { it.hasFreshObservation(nowMillis) })
        assertTrue(later.first().hasFreshObservation(nowMillis - 1))
        assertTrue(later.first().hasFreshObservation(nowMillis - 1_000))
        assertFalse(later.first().hasFreshObservation(nowMillis - 1_001))
        assertTrue(later.first().hasFreshObservation(nowMillis + 10_000))
        assertFalse(later.first().hasFreshObservation(nowMillis + 10_001))
        assertFalse(later.first().copy(observedAtMillis = null).hasFreshObservation(nowMillis))
    }

    private fun at(number: Int, timeMillis: Long): Elevator {
        elapsedMillis = timeMillis
        return repository.getElevators().single { it.id == "mock-elevator-$number" }
    }
}
