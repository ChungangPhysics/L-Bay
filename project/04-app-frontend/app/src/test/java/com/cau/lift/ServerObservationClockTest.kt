package com.cau.lift

import com.cau.lift.data.model.Direction
import com.cau.lift.data.model.DoorStatus
import com.cau.lift.data.model.Elevator
import com.cau.lift.data.model.OperationStatus
import com.cau.lift.data.model.ServerObservationClock
import com.cau.lift.data.model.recommendElevators
import org.junit.Assert.*
import org.junit.Test

class ServerObservationClockTest {
    private var elapsed = 0L
    private val clock = ServerObservationClock { elapsed }
    private val serverDate = 1_700_000_000_000L
    private fun elevator(observed: Long) = Elevator(
        "mock-elevator-2", -6, Direction.IDLE, DoorStatus.OPEN, OperationStatus.NORMAL,
        20, listOf(-2), listOf(-6, -2, 9), observed,
    )

    @Test
    fun recommendationsRemainAvailableBetweenResponsesAcrossMultipleCycles() {
        assertNull(clock.nowMillis())
        repeat(8) { cycle ->
            elapsed = cycle * 1_000L
            val date = serverDate + elapsed
            val car = elevator(date + 950L)
            clock.synchronize(date, 40)
            for (delta in listOf(0L, 250L, 750L, 999L)) {
                elapsed = cycle * 1_000L + delta
                assertEquals(listOf(car), recommendElevators(listOf(car), -6, -2,
                    clock.nowMillis()!!).map { it.elevator })
                assertEquals(date + 950L, car.observedAtMillis)
            }
        }
    }

    @Test
    fun outageExpiresLastDataAndNewServerObservationRecovers() {
        clock.synchronize(serverDate, 0)
        val car = elevator(serverDate + 500L)
        elapsed = 10_000
        assertTrue(car.hasFreshObservation(clock.nowMillis()!!))
        elapsed = 10_001
        assertFalse(car.hasFreshObservation(clock.nowMillis()!!))
        // 동일 Date를 재수신해도 오래된 응답의 신선도가 초기화되지 않는다.
        clock.synchronize(serverDate, 0)
        assertFalse(car.hasFreshObservation(clock.nowMillis()!!))
        elapsed = 12_000
        clock.synchronize(serverDate + 12_000, 0)
        assertTrue(elevator(serverDate + 12_500).hasFreshObservation(clock.nowMillis()!!))
        assertFalse(car.hasFreshObservation(clock.nowMillis()!!))
    }
}
