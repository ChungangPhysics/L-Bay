package com.cau.lift

import com.cau.lift.data.model.building310Floors
import com.cau.lift.data.model.mockZoneOn
import com.cau.lift.data.repository.MockElevatorRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MockElevatorZoneTest {
    @Test
    fun everyRecommendedCarHasAnInBoundsPinForItsDepartureFloor() {
        val elevators = MockElevatorRepository().getElevators()

        for (floor in building310Floors) {
            for (elevator in elevators.filter { it.canBoard(floor, null) }) {
                val zone = checkNotNull(elevator.mockZoneOn(floor))
                assertTrue(zone.xFraction in 0f..1f && zone.yFraction in 0f..1f)
            }
        }

        val first = elevators[0]
        val second = elevators[1]
        assertEquals("A구역", first.mockZoneOn(1)?.name)
        assertEquals("B구역", second.mockZoneOn(1)?.name)
        assertNotEquals(first.mockZoneOn(-6), first.mockZoneOn(1))
        assertNull(second.mockZoneOn(-6))
        assertNull(first.copy(id = "unknown").mockZoneOn(1))
    }
}
