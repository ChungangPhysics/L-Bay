package com.cau.lift

import com.cau.lift.data.model.building310Floors
import com.cau.lift.data.model.fitFloorPlan
import com.cau.lift.data.model.floorPlanPageSize
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FloorPlanScaleTest {
    @Test
    fun allEighteenPlansFillAThreeByFourFrameWithoutCropping() {
        assertEquals(18, building310Floors.size)
        checkPlansFitFrame(360f, 480f, 360f, 480f)
    }

    @Test
    fun landscapeAndTallViewportsKeepTheSameFrameAspect() {
        checkPlansFitFrame(800f, 320f, 240f, 320f)
        checkPlansFitFrame(360f, 900f, 360f, 480f)
    }

    @Test
    fun doublingImagePixelsDoesNotChangeDisplaySize() {
        for (floor in building310Floors) {
            val (width, height) = imageSize(floor)
            val original = fitFloorPlan(width, height, 360f, 480f)
            val doubled = fitFloorPlan(width * 2, height * 2, 360f, 480f)
            assertEquals("$floor width", original.width, doubled.width, 0.001f)
            assertEquals("$floor height", original.height, doubled.height, 0.001f)
        }
    }

    private fun checkPlansFitFrame(
        availableWidth: Float,
        availableHeight: Float,
        frameWidth: Float,
        frameHeight: Float,
    ) {
        val page = floorPlanPageSize(availableWidth, availableHeight)
        assertEquals(frameWidth, page.width, 0.001f)
        assertEquals(frameHeight, page.height, 0.001f)
        for (floor in building310Floors) {
            val (width, height) = imageSize(floor)
            val fitted = fitFloorPlan(width, height, availableWidth, availableHeight)
            assertEquals("$floor aspect ratio", width / height, fitted.width / fitted.height, 0.001f)
            assertTrue("$floor width", fitted.width > 0f && fitted.width <= frameWidth + 0.001f)
            assertTrue("$floor height", fitted.height > 0f && fitted.height <= frameHeight + 0.001f)
            assertTrue(
                "$floor reaches a frame edge",
                abs(frameWidth - fitted.width) < 0.001f || abs(frameHeight - fitted.height) < 0.001f,
            )
        }
    }

    private fun imageSize(floor: Int): Pair<Float, Float> = when (floor) {
        in -6..-4 -> 1122f to 1402f
        in -3..-1 -> 2244f to 2804f
        1 -> 831f to 1891f
        2, 9 -> 1088f to 1446f
        3 -> 1254f to 1254f
        4 -> 1086f to 1448f
        5 -> 1087f to 1447f
        6, 7, 8 -> 1087f to 1446f
        in 10..12 -> 2240f to 2900f
        else -> error("Unexpected floor $floor")
    }
}
