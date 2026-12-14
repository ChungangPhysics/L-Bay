package com.cau.lift

import com.cau.lift.ui.home.previewSampleSize
import org.junit.Assert.assertEquals
import org.junit.Test

class FloorPlanPreviewTest {
    @Test
    fun previewKeepsSmallPlansAndDownsamplesLargePlansByPowersOfTwo() {
        assertEquals(1, previewSampleSize(480))
        assertEquals(1, previewSampleSize(1023))
        assertEquals(2, previewSampleSize(1024))
        assertEquals(2, previewSampleSize(1122))
        assertEquals(4, previewSampleSize(2244))
    }
}
