package com.cau.lift

import com.cau.lift.data.repository.MockElevatorRepository
import org.junit.Assert.assertEquals
import org.junit.Test

class ElevatorBoardingTest {
    @Test
    fun recommendsOnlyRunningCarsServingBothSelectedFloors() {
        val elevators = MockElevatorRepository().getElevators()

        assertEquals(listOf("mock-elevator-1", "mock-elevator-2"), elevators
            .filter { it.canBoard(-1, 12) }.map { it.id })
        assertEquals(listOf("mock-elevator-1"), elevators
            .filter { it.canBoard(-6, null) }.map { it.id })
        assertEquals(listOf("mock-elevator-1", "mock-elevator-2", "mock-elevator-3"), elevators
            .filter { it.canBoard(1, 3) }.map { it.id })
    }
}
