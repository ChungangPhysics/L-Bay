package com.cau.lift

import com.cau.lift.data.model.Direction
import com.cau.lift.data.model.DoorStatus
import com.cau.lift.data.model.Elevator
import com.cau.lift.data.model.OperationStatus
import com.cau.lift.data.model.recommendElevators
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ElevatorRecommendationTest {
    private val elevator = Elevator(
        id = "candidate",
        currentFloor = 1,
        direction = Direction.IDLE,
        doorStatus = DoorStatus.CLOSED,
        operationStatus = OperationStatus.NORMAL,
        loadPercent = 0,
        destinationFloors = emptyList(),
        servedFloors = listOf(-6, -2, -1, 1, 12),
    )

    @Test
    fun filtersFullUnavailableAndUnservedCars() {
        val mockElevators = listOf(
            elevator,
            elevator.copy(id = "full", loadPercent = 100),
            elevator.copy(id = "maintenance", operationStatus = OperationStatus.MAINTENANCE),
            elevator.copy(id = "out-of-service", operationStatus = OperationStatus.OUT_OF_SERVICE),
            elevator.copy(id = "departure-only", servedFloors = listOf(-1, 1)),
            elevator.copy(id = "destination-only", servedFloors = listOf(1, 12)),
        )

        assertEquals(
            listOf("candidate"),
            recommendElevators(mockElevators, -1, 12).map { it.elevator.id },
        )
        assertTrue(recommendElevators(mockElevators, 1, 1).isEmpty())
        assertEquals(
            listOf("candidate"),
            recommendElevators(mockElevators, -6, null).map { it.elevator.id },
        )
    }

    @Test
    fun prefersOpenDoorThenDirectPickupOverContinuingAwayOrPassing() {
        val open = elevator.copy(id = "open", currentFloor = -1, doorStatus = DoorStatus.OPEN)
        val direct = elevator.copy(
            id = "direct", currentFloor = -2, direction = Direction.UP,
            doorStatus = DoorStatus.CLOSED, destinationFloors = listOf(-1, 12), loadPercent = 20,
        )
        val idle = elevator.copy(id = "idle", doorStatus = DoorStatus.CLOSED, loadPercent = 40)
        val away = idle.copy(id = "away", direction = Direction.UP)
        val passing = direct.copy(id = "passing", destinationFloors = listOf(1))

        val ranked = recommendElevators(listOf(passing, away, idle, direct, open), -1, 12)
        assertEquals(listOf("open", "direct", "idle", "away", "passing"), ranked.map { it.elevator.id })
        assertEquals(1, ranked.first { it.elevator.id == "idle" }.floorSteps)
        assertEquals(1, ranked.last().stopsBeforePickup)
    }
}
