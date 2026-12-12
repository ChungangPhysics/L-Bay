package com.cau.lift

import com.cau.lift.data.model.assignCourseColorSlots
import org.junit.Assert.assertEquals
import org.junit.Test

class CourseColorSlotsTest {
    @Test
    fun restoresUniqueSlotsAndReusesOnlyVacantSlots() {
        val colors = assignCourseColorSlots(listOf("c", "b"))
        assertEquals(mapOf("b" to 0, "c" to 1), colors)
        val more = assignCourseColorSlots(listOf("a", "c", "b"), colors)
        assertEquals(mapOf("a" to 2, "b" to 0, "c" to 1), more)
        assertEquals(mapOf("c" to 1, "d" to 0), assignCourseColorSlots(listOf("d", "c"), more))
    }

    @Test
    fun repairsInvalidOrDuplicateSlotsDeterministically() {
        val ids = listOf("a", "b", "c", "d")
        val broken = mapOf("a" to 2, "b" to 2, "c" to -1, "d" to 0, "removed" to 4)
        val expected = mapOf("a" to 2, "b" to 1, "c" to 3, "d" to 0)
        assertEquals(expected, assignCourseColorSlots(ids.reversed(), broken))
        assertEquals(expected, assignCourseColorSlots(ids, broken))
    }
}
