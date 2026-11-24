package com.cau.lift

import com.cau.lift.data.model.PlanElevator
import com.cau.lift.data.model.planElevators
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlanElevatorTest {
    @Test
    fun tripRequiresTwoDistinctKnownStops() {
        val elevator = PlanElevator(number = 1, stops = listOf(-3, -1, 1, 9))

        assertTrue(elevator.servesTrip(-1, 9))
        assertTrue(elevator.servesTrip(9, -1))
        assertFalse(elevator.servesTrip(-2, 9))
        assertFalse(elevator.servesTrip(-1, 10))
        assertFalse(elevator.servesTrip(-1, -1))
        assertFalse(elevator.servesTrip(null, 9))
        assertFalse(elevator.servesTrip(-1, null))
        assertFalse(PlanElevator(number = 13, stops = null).servesTrip(-1, 9))
    }

    @Test
    fun annotatedStopsKeepSkippedFloorsAndUnknownIndependentCar() {
        assertEquals((1..13).toList(), planElevators.keys.toList())
        assertEquals(listOf(1, 5, 8, 11), planElevators.getValue(10).stops)
        assertEquals(listOf(1, 4, 7, 10), planElevators.getValue(4).stops)
        assertTrue(planElevators.getValue(1).servesTrip(-6, 9))
        assertFalse(planElevators.getValue(1).servesTrip(0, 9))
        assertFalse(planElevators.getValue(3).servesTrip(-6, -2))
        assertTrue(planElevators.getValue(3).servesTrip(-6, -3))
        assertNull(planElevators.getValue(13).stops)
    }
}
