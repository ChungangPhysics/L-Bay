package com.cau.lift

import com.cau.lift.data.model.ClassMeeting
import com.cau.lift.data.model.Course
import com.cau.lift.data.model.floorFor310Room
import com.cau.lift.data.model.legacy310Room
import com.cau.lift.data.model.nextClassRoute
import com.cau.lift.data.model.nextClassRouteWithFirstDeparture
import com.cau.lift.data.model.routeFloor
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class TimetableTest {
    private val monday = LocalDate.of(2026, 11, 30)
    private val earlier = course(1, start = 540, end = 630, floor = -1)
    private val next = course(2, start = 660, end = 720, floor = 3)

    @Test
    fun firstClassUsesConfiguredDepartureAndLaterClassUsesPreviousRoom() {
        val courses = listOf(earlier, next)
        val configured = { day: Int -> if (day == 1) -6 else null }
        val first = requireNotNull(nextClassRouteWithFirstDeparture(courses, monday.atTime(8, 30), configured))
        assertEquals(-6, first.departureFloor)
        assertEquals(true, first.usesConfiguredFirstDeparture)
        val later = requireNotNull(nextClassRouteWithFirstDeparture(courses, monday.atTime(10, 30), configured))
        assertEquals(-1, later.departureFloor)
        assertEquals(false, later.usesConfiguredFirstDeparture)
        assertNull(nextClassRouteWithFirstDeparture(courses, monday.atTime(12, 0), configured))
        assertNull(nextClassRouteWithFirstDeparture(courses, monday.atTime(7, 59), configured))
        assertNull(nextClassRouteWithFirstDeparture(courses, monday.plusDays(1).atTime(8, 0), configured))
        val morning = requireNotNull(nextClassRouteWithFirstDeparture(courses, monday.atTime(8, 0), configured))
        assertEquals(-6, morning.departureFloor)
        val missing = requireNotNull(nextClassRouteWithFirstDeparture(courses, monday.atTime(8, 30)) { null })
        assertNull(missing.departureFloor)
        val invalid = requireNotNull(nextClassRouteWithFirstDeparture(courses, monday.atTime(8, 30)) { 99 })
        assertNull(invalid.departureFloor)
    }

    @Test
    fun dailyRecommendationIsVisibleFromEightUntilLastClassEnds() {
        val tuesday = next.copy(meetings = listOf(next.meetings.single().copy(day = 2)))
        val courses = listOf(earlier, next, tuesday)
        fun route(day: LocalDate, hour: Int, minute: Int) =
            nextClassRouteWithFirstDeparture(courses, day.atTime(hour, minute)) { -6 }
        assertNull(route(monday, 7, 59))
        assertEquals(earlier, route(monday, 8, 0)?.course)
        assertEquals(next, route(monday, 10, 30)?.course)
        assertEquals(next, route(monday, 11, 59)?.course)
        assertNull(route(monday, 12, 0))
        assertNull(route(monday.plusDays(1), 7, 59))
        assertEquals(tuesday, route(monday.plusDays(1), 8, 0)?.course)
        assertNull(route(monday.plusDays(2), 8, 0))
    }

    @Test
    fun consecutiveClassesReusePreviousFloorOnlyForGapsOfAtMostFortyMinutes() {
        for (gap in listOf(0, 1, 30, 40, 41, 120)) {
            val following = course(4, 630 + gap, 690 + gap, 7)
            val candidate = requireNotNull(nextClassRouteWithFirstDeparture(
                listOf(earlier, following), monday.atTime(10, 30)
            ) { -6 })
            assertEquals(following, candidate.course)
            assertEquals("gap=$gap", if (gap <= 40) -1 else null, candidate.departureFloor)
            assertEquals(false, candidate.usesConfiguredFirstDeparture)
        }
    }

    @Test
    fun roomPrefixDeterminesSupportedFloorAndKeepsSubroomNumbers() {
        val examples = mapOf("101" to 1, "421" to 4, "1002" to 10, "1203" to 12,
            "B101" to -1, "b601" to -6, "B502-1" to -5, "307-4호" to 3)
        examples.forEach { (room, floor) -> assertEquals(room, floor, floorFor310Room(room)) }
        listOf("", "B", "00", "001", "0000", "B001", "1301", "B701", "B1203", "421A", "307-").forEach {
            assertNull(it, floorFor310Room(it))
        }
        assertEquals("B502-1", legacy310Room(" 310관 b502-1 호실 "))
        assertNull(legacy310Room("101관 421호"))
        assertNull(legacy310Room("온라인"))
    }

    @Test
    fun restoresRoomOnlyRoutesAndHonorsExistingManualFloorsUntilRoomIsEdited() {
        val previous = earlier.copy(meetings = listOf(earlier.meetings.single().copy(place = "B301호", floor = null)))
        val upcoming = next.copy(meetings = listOf(next.meetings.single().copy(place = "310관 1203호", floor = null)))
        val route = requireNotNull(nextClassRoute(listOf(previous, upcoming), monday.atTime(10, 30)))
        assertEquals(-3, route.departureFloor)
        assertEquals(12, route.meeting.routeFloor)
        assertEquals(2, route.meeting.copy(floor = 2).routeFloor)
    }

    @Test
    fun choosesOngoingOrUpcomingClassAndUsesLastSameDayStop() {
        val endOfEarlier = monday.atTime(10, 30)
        val before = requireNotNull(nextClassRoute(listOf(next, earlier), endOfEarlier))
        assertEquals(next, before.course)
        assertEquals(monday, before.date)
        assertEquals(-1, before.departureFloor)

        val during = requireNotNull(nextClassRoute(listOf(next, earlier), monday.atTime(11, 5)))
        assertEquals(next.meetings.single(), during.meeting)
        assertEquals(-1, during.departureFloor)
    }

    @Test
    fun doesNotReuseOlderKnownFloorWhenLatestEndedClassHasUnknownFloor() {
        val offCampus = course(3, start = 600, end = 650, floor = null)
        val route = requireNotNull(nextClassRoute(listOf(earlier, next, offCampus), monday.atTime(10, 55)))
        assertEquals(next, route.course)
        assertNull(route.departureFloor)
    }

    @Test
    fun doesNotGuessWhichOfTwoConflictingLatestClassesWasAttended() {
        val other = course(3, start = 550, end = 630, floor = 2)
        val route = requireNotNull(nextClassRoute(listOf(earlier, other, next), monday.atTime(10, 30)))
        assertEquals(next, route.course)
        assertNull(route.departureFloor)
    }

    @Test
    fun looksAheadThroughNextWeekWithoutInferringNextDaysDepartureFloor() {
        val now = monday.atTime(12, 1)
        val route = requireNotNull(nextClassRoute(listOf(next, earlier), now))
        assertEquals(monday.plusWeeks(1), route.date)
        assertEquals(earlier, route.course)
        assertNull(route.departureFloor)
        assertNull(nextClassRoute(emptyList(), now))
    }

    @Test
    fun validatesCourseTransportFieldsAndAllowsMidnightEnd() {
        val evening = course(3, start = 1439, end = 1440, floor = -6)
        assertNull(evening.validationError())
        assertNull(evening.copy(name = "😀".repeat(80)).validationError())
        assertNotNull(evening.copy(name = "😀".repeat(81)).validationError())
        assertNotNull(evening.copy(id = "invalid").validationError())
        val meeting = evening.meetings.single()
        assertNotNull(evening.copy(meetings = listOf(meeting.copy(endMinute = 1441))).validationError())
        assertNotNull(evening.copy(meetings = listOf(meeting.copy(floor = 0))).validationError())
        assertNotNull(evening.copy(meetings = listOf(meeting, meeting)).validationError())
        assertNull(evening.copy(meetings = listOf(meeting.copy(startMinute = 1400, endMinute = 1439), meeting))
            .validationError())
    }

    private fun course(number: Int, start: Int, end: Int, floor: Int?) = Course(
        "00000000-0000-0000-0000-00000000000$number",
        "과목 $number",
        "",
        listOf(ClassMeeting(1, start, end, "", floor)),
    )
}
