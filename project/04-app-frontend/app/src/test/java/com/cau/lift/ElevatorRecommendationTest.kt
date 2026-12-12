package com.cau.lift

import com.cau.lift.data.model.Direction
import com.cau.lift.data.model.DoorStatus
import com.cau.lift.data.model.Elevator
import com.cau.lift.data.model.OperationStatus
import com.cau.lift.data.model.RecommendationBlock
import com.cau.lift.data.model.recommendElevators
import com.cau.lift.data.model.recommendationBlock
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ElevatorRecommendationTest {
    private val now = 1_000_000L
    private val elevator = Elevator(
        id = "candidate",
        currentFloor = 1,
        direction = Direction.IDLE,
        doorStatus = DoorStatus.CLOSED,
        operationStatus = OperationStatus.NORMAL,
        loadPercent = 0,
        destinationFloors = emptyList(),
        servedFloors = listOf(-6, -2, -1, 1, 12),
        observedAtMillis = now,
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
            elevator.copy(id = "stale", observedAtMillis = now - 60_000L),
            elevator.copy(id = "unknown-age", observedAtMillis = null),
            elevator.copy(id = "mock-elevator-1"),
            elevator.copy(id = "mock-elevator-7"),
            elevator.copy(id = "mock-elevator-13"),
        )

        assertEquals(
            listOf("candidate"),
            recommendElevators(mockElevators, -1, 12, now).map { it.elevator.id },
        )
        assertTrue(recommendElevators(mockElevators, 1, 1, now).isEmpty())
        assertEquals(
            listOf("candidate"),
            recommendElevators(mockElevators, -6, null, now).map { it.elevator.id },
        )
        assertEquals(
            RecommendationBlock.STALE_OBSERVATION,
            mockElevators.first { it.id == "stale" }.recommendationBlock(-1, 12, now),
        )
        assertEquals(
            RecommendationBlock.EMERGENCY_ACCESS_UNCONFIRMED,
            mockElevators.first { it.id == "mock-elevator-1" }.recommendationBlock(-1, 12, now),
        )
        assertEquals(
            RecommendationBlock.STOP_FLOORS_UNKNOWN,
            mockElevators.first { it.id == "mock-elevator-13" }.recommendationBlock(-1, 12, now),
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

        val ranked = recommendElevators(listOf(passing, away, idle, direct, open), -1, 12, now)
        assertEquals(listOf("open", "direct", "idle", "away", "passing"), ranked.map { it.elevator.id })
        assertEquals(1, ranked.first { it.elevator.id == "idle" }.floorSteps)
        assertEquals(1, ranked.last().stopsBeforePickup)
    }

    @Test
    fun prefersMatchingDirectionAndOnlyCountsDestinationAfterScheduledPickup() {
        val sameWay = elevator.copy(
            id = "same-way", currentFloor = -2, direction = Direction.UP,
            destinationFloors = listOf(-1, 12),
        )
        val opposite = elevator.copy(
            id = "opposite", currentFloor = 1, direction = Direction.DOWN,
            destinationFloors = listOf(-1, -2),
        )
        val destinationFirst = elevator.copy(
            id = "destination-first", currentFloor = 1, direction = Direction.UP,
            destinationFloors = listOf(12, -1),
        )
        val ranked = recommendElevators(listOf(opposite, destinationFirst, sameWay), -1, 12, now)

        assertEquals("same-way", ranked.first().elevator.id)
        val direct = ranked.first()
        assertEquals(Direction.UP, direct.pickupDirection)
        assertEquals(true, direct.matchesTripDirection)
        assertTrue(direct.destinationScheduledAfterPickup)
        val wrongWay = ranked.first { it.elevator.id == "opposite" }
        assertEquals(Direction.DOWN, wrongWay.pickupDirection)
        assertEquals(false, wrongWay.matchesTripDirection)
        val earlierStop = ranked.first { it.elevator.id == "destination-first" }
        assertNull(earlierStop.pickupDirection)
        assertFalse(earlierStop.destinationScheduledAfterPickup)
    }
}
