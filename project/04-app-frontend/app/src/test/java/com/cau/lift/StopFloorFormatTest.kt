package com.cau.lift

import com.cau.lift.data.model.formatStopFloors
import org.junit.Assert.assertEquals
import org.junit.Test

class StopFloorFormatTest {
    @Test
    fun continuousStopsCrossFromBasementToGroundWithoutFloorZero() {
        assertEquals("B2~2층", formatStopFloors(listOf(2, -1, -2, 1, 2)))
    }

    @Test
    fun skipsSeparateContinuousRunsAndSingletons() {
        assertEquals(
            "B6~B3 · 1층 · 3층 · 6층 · 9층",
            formatStopFloors(listOf(-6, -5, -4, -3, 1, 3, 6, 9)),
        )
        assertEquals("1층 · 4층 · 7층 · 10층", formatStopFloors(listOf(1, 4, 7, 10)))
        assertEquals("", formatStopFloors(emptyList()))
    }
}
