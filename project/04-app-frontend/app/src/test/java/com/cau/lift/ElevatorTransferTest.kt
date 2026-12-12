package com.cau.lift

import com.cau.lift.data.model.Direction
import com.cau.lift.data.model.DoorStatus
import com.cau.lift.data.model.OperationStatus
import com.cau.lift.data.model.recommendTransfer
import com.cau.lift.data.repository.MockElevatorRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ElevatorTransferTest {
    private val now = 1_000_000L
    private val elevators = MockElevatorRepository().getElevators().map { elevator ->
        elevator.copy(
            currentFloor = when (elevator.id) {
                "mock-elevator-2" -> -6
                "mock-elevator-3" -> 9
                "mock-elevator-5", "mock-elevator-6" -> -3
                else -> elevator.currentFloor
            },
            operationStatus = OperationStatus.NORMAL,
            loadPercent = 20,
            direction = Direction.IDLE,
            doorStatus = DoorStatus.CLOSED,
            destinationFloors = emptyList(),
            observedAtMillis = now,
        )
    }

    @Test
    fun suggestsCommonStopOnlyWhenNoDirectEligibleCarExists() {
        val transfer = requireNotNull(recommendTransfer(elevators, -6, 12, now))
        assertEquals("mock-elevator-2", transfer.first.elevator.id)
        assertEquals(-3, transfer.transferFloor)
        assertEquals("mock-elevator-5", transfer.second.id)
        assertNotEquals(transfer.first.elevator.id, transfer.second.id)
        assertTrue(transfer.transferFloor in transfer.first.elevator.servedFloors)
        assertTrue(transfer.transferFloor in transfer.second.servedFloors)
        assertNull(recommendTransfer(elevators, 1, 12, now))
        assertNull(recommendTransfer(elevators, -6, -6, now))
    }

    @Test
    fun prefersSecondCarWaitingAtTransferFloorOverOneWithPlannedStopsAwayFromIt() {
        val first = elevators.first { it.id == "mock-elevator-2" }
        val queued = elevators.first { it.id == "mock-elevator-5" }.copy(
            currentFloor = -2,
            direction = Direction.UP,
            destinationFloors = listOf(-1, 1, 12),
        )
        val waiting = elevators.first { it.id == "mock-elevator-6" }.copy(
            doorStatus = DoorStatus.OPEN,
            loadPercent = 80,
        )

        val transfer = requireNotNull(recommendTransfer(listOf(first, queued, waiting), -6, 12, now))
        assertEquals(first.id, transfer.first.elevator.id)
        assertEquals(-3, transfer.transferFloor)
        assertEquals(waiting.id, transfer.second.id)
    }

    @Test
    fun rejectsTransferWhenSecondLegIsStaleOrFull() {
        val unavailable = elevators.map {
            when (it.id) {
                "mock-elevator-5" -> it.copy(observedAtMillis = now - 60_000L)
                "mock-elevator-6" -> it.copy(loadPercent = 100)
                else -> it
            }
        }
        assertNull(recommendTransfer(unavailable, -6, 12, now))
    }
}
