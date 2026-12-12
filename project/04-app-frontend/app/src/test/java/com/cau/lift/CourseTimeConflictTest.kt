package com.cau.lift

import com.cau.lift.data.model.ClassMeeting
import com.cau.lift.data.model.Course
import com.cau.lift.data.model.CourseTimeConflict
import com.cau.lift.data.model.findCourseTimeConflict
import com.cau.lift.data.model.internalTimeConflict
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CourseTimeConflictTest {
    private val morning = ClassMeeting(1, 540, 600, "", null)
    private val existing = Course("00000000-0000-0000-0000-000000000001", "기존 역학", "", listOf(morning))
    private val candidate = existing.copy(id = "00000000-0000-0000-0000-000000000002", name = "실험")

    @Test
    fun returnsActualIntersectionForAnyMeetingAndRejectsExactDuplicateTime() {
        val second = morning.copy(startMinute = 570, endMinute = 630)
        val partial = candidate.copy(meetings = listOf(morning.copy(day = 2), second))
        assertEquals(CourseTimeConflict(existing.name, 1, 570, 600),
            findCourseTimeConflict(partial, listOf(existing)))
        assertEquals(CourseTimeConflict(existing.name, 1, 540, 600),
            findCourseTimeConflict(candidate, listOf(existing)))
        val inside = candidate.copy(meetings = listOf(morning, second))
        assertEquals(CourseTimeConflict("실험", 1, 570, 600), inside.internalTimeConflict())
    }

    @Test
    fun acceptsTouchingEndpointsDifferentDaysAndSelfEdits() {
        for (other in listOf(morning.copy(startMinute = 480, endMinute = 540),
            morning.copy(startMinute = 600, endMinute = 720), morning.copy(day = 7))) {
            assertNull(findCourseTimeConflict(candidate.copy(meetings = listOf(other)), listOf(existing)))
        }
        assertNull(findCourseTimeConflict(existing.copy(meetings = listOf(morning.copy(startMinute = 530))),
            listOf(existing)))
    }

    @Test
    fun legacyOverlapIsAllowedOnlyForUnchangedTimeSlots() {
        val unchanged = candidate.copy(name = "이름 변경", meetings = listOf(morning.copy(place = "301", floor = 3)))
        val previous = listOf(existing, candidate)
        assertNull(findCourseTimeConflict(unchanged, previous))
        val changed = unchanged.copy(meetings = listOf(morning.copy(startMinute = 555)))
        assertEquals(CourseTimeConflict(existing.name, 1, 555, 600), findCourseTimeConflict(changed, previous))
    }
}
