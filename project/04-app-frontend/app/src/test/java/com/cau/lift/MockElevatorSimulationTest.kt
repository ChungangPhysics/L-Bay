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

class MockElevatorSimulationTest {
    private var elapsedMillis = 0L
    private val epochMillis = 1_700_000_000_000L
    private val repository = MockElevatorRepository(
        nowMillis = { epochMillis + elapsedMillis },
        elapsedNanos = { elapsedMillis * 1_000_000L },
    )

    @Test
    fun independentlyPhasedCarsMoveOnlyWithDoorsClosedAlongTheirStops() {
        val initialStates = repository.getElevators().map { it.direction to it.doorStatus }
        assertTrue(initialStates.distinct().size > 1)
        for (time in 0L..40_000L step 500L) {
            elapsedMillis = time
            for (elevator in repository.getElevators()) {
                assertTrue(elevator.currentFloor in building310Floors)
                assertTrue(elevator.destinationFloors.all { it in elevator.servedFloors })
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
        assertEquals(-5, at(1, 7_200).currentFloor)

        val leavingTop = at(4, 4_500)
        assertEquals(Direction.DOWN, leavingTop.direction)
        assertEquals(10, leavingTop.currentFloor)
        assertEquals(listOf(7, 4, 1), leavingTop.destinationFloors)
        assertEquals(10, at(4, 5_699).currentFloor)
        assertEquals(9, at(4, 5_700).currentFloor)
        assertEquals(8, at(4, 6_900).currentFloor)
        assertEquals(8, at(4, 8_099).currentFloor)
        assertEquals(7, at(4, 8_100).currentFloor)
        val leavingBottom = at(4, 33_300)
        assertEquals(1, leavingBottom.currentFloor)
        assertEquals(Direction.UP, leavingBottom.direction)
        assertEquals(listOf(4, 7, 10), leavingBottom.destinationFloors)
    }

    @Test
    fun expressCarPassesBasementsWithoutAddingStopsOrAZeroFloor() {
        assertEquals(-3, at(3, 12_200).currentFloor)
        assertEquals(-2, at(3, 13_400).currentFloor)
        val passingB1 = at(3, 14_600)
        assertEquals(-1, passingB1.currentFloor)
        assertEquals(Direction.UP, passingB1.direction)
        assertEquals(DoorStatus.CLOSED, passingB1.doorStatus)
        assertEquals(listOf(1, 3, 6), passingB1.destinationFloors)
        assertFalse(-1 in passingB1.servedFloors)
        assertEquals(-1, at(3, 15_799).currentFloor)
        val arriving = at(3, 15_800)
        assertEquals(1, arriving.currentFloor)
        assertEquals(Direction.IDLE, arriving.direction)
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
