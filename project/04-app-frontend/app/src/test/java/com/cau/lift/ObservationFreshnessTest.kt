package com.cau.lift

import com.cau.lift.data.model.Direction
import com.cau.lift.data.model.DoorStatus
import com.cau.lift.data.model.Elevator
import com.cau.lift.data.model.OperationStatus
import com.cau.lift.data.model.recommendElevators
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ObservationFreshnessTest {
    private val observed = 1_000_000L
    private val elevator = Elevator(
        id = "mock-elevator-2", currentFloor = -6,
        direction = Direction.IDLE, doorStatus = DoorStatus.CLOSED,
        operationStatus = OperationStatus.NORMAL, loadPercent = 20,
        destinationFloors = listOf(-2), servedFloors = listOf(-6, -2, 9),
        observedAtMillis = observed,
    )

    @Test
    fun recommendationsSurviveSeveralTicksWithEmulatorClockSkew() {
        for (elapsed in listOf(-666L, -300L, 0L, 300L, 1_000L, 5_000L, 10_000L)) {
            assertEquals(listOf(elevator),
                recommendElevators(listOf(elevator), -6, -2, observed + elapsed).map { it.elevator })
        }
        assertTrue(recommendElevators(listOf(elevator), -6, 12, observed).isEmpty())
        assertTrue(recommendElevators(listOf(elevator), -6, -2, observed + 10_001).isEmpty())
        assertEquals(observed, elevator.observedAtMillis)
    }

    @Test
    fun freshnessBoundsDoNotAcceptMissingOldOrFarFutureObservations() {
        assertTrue(elevator.hasFreshObservation(observed - 1_000))
        assertFalse(elevator.hasFreshObservation(observed - 1_001))
        assertFalse(elevator.hasFreshObservation(observed + 10_001))
        assertFalse(elevator.copy(observedAtMillis = null).hasFreshObservation(observed))
        assertFalse(elevator.copy(observedAtMillis = -1).hasFreshObservation(observed))
    }
}
