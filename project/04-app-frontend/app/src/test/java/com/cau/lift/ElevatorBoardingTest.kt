package com.cau.lift

import com.cau.lift.data.model.Direction
import com.cau.lift.data.model.OperationStatus
import com.cau.lift.data.model.planElevators
import com.cau.lift.data.model.recommendElevators
import com.cau.lift.data.repository.MockElevatorRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ElevatorBoardingTest {
    @Test
    fun selectedFloorsFilterStopsIndependentlyOfOperatingStatus() {
        val elevators = MockElevatorRepository().getElevators().associateBy { it.id }
        val full = elevators.getValue("mock-elevator-1").copy(loadPercent = 100)
        val maintenance = elevators.getValue("mock-elevator-3")
            .copy(operationStatus = OperationStatus.MAINTENANCE)
        val upper = elevators.getValue("mock-elevator-4")
        val cars = listOf(full, maintenance, upper)

        assertEquals(cars, cars.filter { it.servesRoute(null, null) })
        assertEquals(listOf(full, maintenance), cars.filter { it.servesRoute(-6, null) })
        assertEquals(listOf(full, upper), cars.filter { it.servesRoute(null, 4) })
        assertEquals(listOf(full), cars.filter { it.servesRoute(-6, -2) })
        assertTrue(cars.none { it.servesRoute(-6, 10) })
        assertTrue(maintenance.servesRoute(-6, -3))
        assertFalse(maintenance.canBoard(-6, -3))
        assertFalse(full.canBoard(-6, -2))
    }

    @Test
    fun mockCarsUseOnlyAnnotatedStops() {
        val elevators = MockElevatorRepository(elapsedNanos = { 0L }).getElevators()
        val stopsById = planElevators.values.mapNotNull { plan ->
            plan.stops?.let { "mock-elevator-${plan.number}" to it }
        }.toMap()
        assertEquals(stopsById, elevators.associate { it.id to it.servedFloors })
        assertEquals(stopsById.size, elevators.size)
        val parked = elevators.filter { it.direction == Direction.IDLE }
        assertTrue(parked.isNotEmpty())
        assertTrue(parked.all { it.currentFloor in it.servedFloors })

        assertEquals(
            setOf("mock-elevator-5", "mock-elevator-6", "mock-elevator-7"),
            elevators.filter { it.canBoard(-1, 12) }.map { it.id }.toSet(),
        )
        assertEquals(
            setOf("mock-elevator-1", "mock-elevator-2", "mock-elevator-3"),
            elevators.filter { it.canBoard(-6, 9) }.map { it.id }.toSet(),
        )
        assertEquals(
            setOf("mock-elevator-5", "mock-elevator-7", "mock-elevator-10"),
            elevators.filter { it.canBoard(5, 11) }.map { it.id }.toSet(),
        )
    }

    @Test
    fun basementSixRecommendationExcludesExpressCarAtSkippedFloor() {
        val now = 1_000_000L
        val elevators = MockElevatorRepository().getElevators().map { it.copy(observedAtMillis = now) }

        assertEquals(
            setOf("mock-elevator-2"),
            recommendElevators(elevators, -6, -2, now).map { it.elevator.id }.toSet(),
        )
        assertEquals(
            setOf("mock-elevator-2", "mock-elevator-3"),
            recommendElevators(elevators, -6, -3, now).map { it.elevator.id }.toSet(),
        )
    }
}
