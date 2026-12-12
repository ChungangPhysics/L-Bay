package com.cau.lift

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.cau.lift.data.model.ClassMeeting
import com.cau.lift.data.model.Course
import com.cau.lift.ui.timetable.TimetableScreen
import com.cau.lift.ui.timetable.WeeklyTimetable
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WeeklyTimetableTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun firstScreenFitsFiveWeekdaysAndTheWholeWorkdayWithoutDragging() {
        compose.setContent {
            MaterialTheme {
                Box(Modifier.size(360.dp, 500.dp).testTag("phone-viewport")) {
                    TimetableScreen(
                        courses = emptyList(), busy = false, message = null, canImport = false,
                        onImport = {}, onRefresh = {}, onSave = {}, onDelete = {}, guest = true, onSignIn = {},
                    )
                }
            }
        }
        val viewport = compose.onNodeWithTag("phone-viewport").getUnclippedBoundsInRoot()
        listOf("월요일", "화요일", "수요일", "목요일", "금요일").forEach { day ->
            val heading = compose.onNodeWithContentDescription(day).assertIsDisplayed().getUnclippedBoundsInRoot()
            assertTrue(heading.left >= viewport.left && heading.right <= viewport.right + 1.dp)
        }
        compose.onNodeWithContentDescription("토요일").assertDoesNotExist()
        compose.onNodeWithContentDescription("일요일").assertDoesNotExist()
        for (hour in 9..18) {
            val time = hour.toString().padStart(2, '0') + ":00"
            val label = compose.onNodeWithText(time).assertIsDisplayed().getUnclippedBoundsInRoot()
            assertTrue("$time 전체가 화면 안에 있어야 합니다.", label.top >= viewport.top && label.bottom <= viewport.bottom + 1.dp)
        }
        val grid = hasTestTag("weekly-timetable-grid")
        compose.onAllNodes(hasScrollAction() and (grid or hasAnyAncestor(grid))).assertCountEquals(0)
    }

    @Test
    fun meetingsCrossingTheGridBoundariesAreClippedWhileKeepingTheirFullTimes() {
        val id = "00000000-0000-0000-0000-000000000001"
        val course = Course(id, "역학", "", listOf(
            ClassMeeting(1, 510, 570, "", 4), ClassMeeting(2, 540, 570, "", 4),
            ClassMeeting(4, 1050, 1080, "", 4), ClassMeeting(5, 1050, 1110, "", 4),
        ))
        compose.setContent { MaterialTheme { WeeklyTimetable(listOf(course), true) {} } }
        fun bounds(day: Int, start: Int) =
            compose.onNodeWithTag("weekly-timetable-meeting-$id-$day-$start").assertIsDisplayed().getUnclippedBoundsInRoot()
        val early = bounds(1, 510)
        val morning = bounds(2, 540)
        val afternoon = bounds(4, 1050)
        val late = bounds(5, 1050)
        assertEquals(morning.top.value, early.top.value, 1f)
        assertEquals(morning.bottom.value, early.bottom.value, 1f)
        assertEquals(afternoon.top.value, late.top.value, 1f)
        assertEquals(afternoon.bottom.value, late.bottom.value, 1f)
        compose.onNodeWithContentDescription("역학, 월요일 08:30–09:30, 310관 4층").assertExists()
        compose.onNodeWithContentDescription("역학, 금요일 17:30–18:30, 310관 4층").assertExists()
    }

    @Test
    fun movingStartTimeRepositionsAndResizesBlockOnSameWeekday() {
        val id = "00000000-0000-0000-0000-000000000002"
        val tuesday = ClassMeeting(2, 540, 600, "421호", 4)
        val course = Course(id, "전자기학", "", listOf(tuesday))
        var courses by mutableStateOf(listOf(course))
        compose.setContent { MaterialTheme { WeeklyTimetable(courses, true) {} } }

        val oldBlock = compose.onNodeWithTag("weekly-timetable-meeting-$id-2-540")
        val before = oldBlock.getUnclippedBoundsInRoot()
        val originalHeight = (before.bottom - before.top).value
        assertTrue(originalHeight > 0f)
        compose.runOnIdle {
            courses = listOf(course.copy(meetings = listOf(tuesday.copy(startMinute = 570))))
        }
        oldBlock.assertDoesNotExist()
        val after = compose.onNodeWithTag("weekly-timetable-meeting-$id-2-570").getUnclippedBoundsInRoot()
        assertEquals(before.left.value, after.left.value, 1f)
        assertEquals(before.bottom.value, after.bottom.value, 1f)
        assertEquals(originalHeight / 2, (after.top - before.top).value, 1f)
        assertEquals(originalHeight / 2, (after.bottom - after.top).value, 1f)
        compose.onNodeWithContentDescription("전자기학, 화요일 09:30–10:00, 310관 421호 · 4층").assertExists()
    }
}
