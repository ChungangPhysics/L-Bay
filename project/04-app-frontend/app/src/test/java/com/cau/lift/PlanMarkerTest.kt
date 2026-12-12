package com.cau.lift

import com.cau.lift.data.model.building310Floors
import com.cau.lift.data.model.floorPlanMarkers
import com.cau.lift.data.model.planElevators
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlanMarkerTest {
    @Test
    fun basementSixNumbersStartWithSingleMarkerThenPairLeftToRight() {
        val markers = floorPlanMarkers.getValue(-6).sortedBy { it.number }
        assertEquals(listOf(1, 2, 3), markers.map { it.number })
        val (single, left, right) = markers
        assertTrue(single.yFraction < left.yFraction)
        assertEquals(left.yFraction, right.yFraction, 0.001f)
        assertTrue(left.xFraction < right.xFraction)
    }

    @Test
    fun everyFloorUsesUniqueKnownNumbersAndEachListedStopHasAMarker() {
        assertEquals(building310Floors.toSet(), floorPlanMarkers.keys)
        floorPlanMarkers.forEach { (floor, markers) ->
            val numbers = markers.map { it.number }
            val stopsOnFloor = planElevators.values.filter { it.stops?.contains(floor) == true }
            assertEquals(numbers.size, numbers.distinct().size)
            assertTrue(numbers.all { it in planElevators })
            assertTrue(stopsOnFloor.all { it.number in numbers })
            assertTrue(markers.all {
                it.xFraction in 0f..1f && it.yFraction in 0f..1f && it.sizeFraction > 0f
            })
        }
    }
}
