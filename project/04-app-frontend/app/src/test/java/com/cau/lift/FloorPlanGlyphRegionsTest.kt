package com.cau.lift

import com.cau.lift.data.model.floorPlanMarkers
import com.cau.lift.ui.home.floorPlanGlyphRegions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FloorPlanGlyphRegionsTest {
    @Test
    fun everyMarkerStaysInsideItsGlyphRegion() {
        assertEquals(floorPlanMarkers.keys, floorPlanGlyphRegions.keys)
        floorPlanMarkers.forEach { (floor, markers) ->
            val regions = floorPlanGlyphRegions.getValue(floor)
            assertEquals(markers.map { it.number }.toSet(), regions.keys)
            markers.forEach { marker ->
                val rect = regions.getValue(marker.number)
                assertTrue(rect.left >= 0f && rect.right <= 1f)
                assertTrue(rect.top >= 0f && rect.bottom <= 1f)
                assertTrue(marker.xFraction > rect.left && marker.xFraction < rect.right)
                assertTrue(marker.yFraction > rect.top && marker.yFraction < rect.bottom)
            }
        }
    }
}
