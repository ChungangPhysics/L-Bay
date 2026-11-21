package com.cau.lift

import com.cau.lift.data.model.Direction
import com.cau.lift.data.model.DoorStatus
import com.cau.lift.data.model.recommendElevators
import com.cau.lift.data.repository.MockElevatorRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ElevatorRecommendationTest {
    private val elevator = MockElevatorRepository().getElevators().first()

    @Test
    fun filtersFullUnavailableAndUnservedCars() {
        val mockElevators = MockElevatorRepository().getElevators() +
            elevator.copy(id = "full", loadPercent = 100)

        assertEquals(
            setOf("mock-elevator-1", "mock-elevator-2"),
            recommendElevators(mockElevators, -1, 12).map { it.elevator.id }.toSet(),
        )
        assertTrue(recommendElevators(mockElevators, 1, 1).isEmpty())
        assertEquals(
            listOf("mock-elevator-1"),
            recommendElevators(mockElevators, -6, null).map { it.elevator.id },
        )
    }

    @Test
    fun prefersOpenDoorThenDirectPickupOverContinuingAwayOrPassing() {
        val open = elevator.copy(id = "open", currentFloor = -1)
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
