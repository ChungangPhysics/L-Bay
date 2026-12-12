package com.cau.lift

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.cau.lift.data.model.ClassMeeting
import com.cau.lift.data.model.Course
import com.cau.lift.data.model.CourseTimeConflict
import com.cau.lift.ui.timetable.TimetableScreen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TimetableEditorTest {
    @get:Rule val compose = createComposeRule()

    private var courses by mutableStateOf(emptyList<Course>())
    private var timeConflict by mutableStateOf<CourseTimeConflict?>(null)

    private fun openTimetable(
        guest: Boolean = true,
        save: (Course) -> Unit = { updated -> courses = courses.filterNot { it.id == updated.id } + updated },
    ) {
        compose.setContent {
            MaterialTheme {
                TimetableScreen(
                    courses = courses, busy = false, message = null, canImport = false,
                    onImport = {}, onRefresh = {}, guest = guest, onSignIn = {},
                    onSave = save, timeConflict = timeConflict, onDismissTimeConflict = { timeConflict = null },
                    onDelete = { id -> courses = courses.filterNot { it.id == id } },
                )
            }
        }
    }

    private fun openForm() {
        openTimetable()
        compose.onNodeWithText("수업 추가").performClick()
    }

    private fun fillField(label: String, value: String, index: Int = 0) {
        compose.onAllNodes(hasSetTextAction() and hasText(label))[index]
            .performScrollTo().performTextReplacement(value)
    }

    private fun showCourseListText(text: String) {
        compose.onNodeWithTag("timetable-course-list").performScrollToNode(hasText(text))
        compose.onNodeWithText(text).assertIsDisplayed()
    }

    private fun showGrid() {
        compose.onNodeWithTag("timetable-course-list").performScrollToNode(hasTestTag("weekly-timetable-grid"))
    }

    private fun meeting(id: String, day: Int) =
        compose.onNodeWithTag("weekly-timetable-meeting-$id-$day-540")

    @Test
    fun keepsDraftAndRejectsMissingNameAndOverlappingMeetings() {
        openForm()
        compose.onNodeWithText("완료").performClick()
        compose.onNodeWithText("과목명은 1~80자로 입력해 주세요.").assertIsDisplayed()

        fillField("수업명", "자료구조")
        compose.onNodeWithText("시간 및 장소 추가").performScrollTo().performClick()
        compose.onNodeWithText("완료").performClick()
        compose.onNodeWithText("수업 시간 중복").assertIsDisplayed()
        compose.onNodeWithText("같은 과목의 수업 시간이 겹칩니다.\n자료구조 · 월요일 09:00–10:00").assertIsDisplayed()
        compose.runOnIdle { assertTrue(courses.isEmpty()) }
        compose.onNodeWithText("확인").performClick()

        compose.onNodeWithContentDescription("시간 2 삭제").performScrollTo().performClick()
        compose.onNodeWithText("완료").performClick()
        showCourseListText("자료구조")
        compose.runOnIdle { assertEquals(1, courses.single().meetings.size) }
        showCourseListText("수정")
        compose.onNodeWithText("수정").performClick()
        compose.onNodeWithText("수업 수정").assertIsDisplayed()
        compose.onNodeWithContentDescription("취소").performClick()
    }

    @Test
    fun guestConflictingCourseIsNamedAndMovingToAnAdjacentSlotPreservesTheDraft() {
        val existing = Course("00000000-0000-0000-0000-000000000010", "실험물리", "",
            listOf(ClassMeeting(1, 570, 630, "", null), ClassMeeting(2, 600, 660, "", null)))
        courses = listOf(existing)
        openForm()
        fillField("수업명", "열역학")
        fillField("호수 (선택)", "421")
        compose.onNodeWithText("수업 시간 중복").assertDoesNotExist()
        compose.onNodeWithText("완료").performClick()
        compose.onNodeWithText("수업 시간 중복").assertIsDisplayed()
        compose.onNodeWithText("이미 등록된 수업과 시간이 겹칩니다.\n실험물리 · 월요일 09:30–10:00").assertIsDisplayed()
        compose.runOnIdle { assertEquals(listOf(existing), courses) }
        compose.onNodeWithText("확인").performClick()

        compose.onNodeWithContentDescription("요일 · 월요일").performScrollTo().performClick()
        compose.onNodeWithText("화요일").performClick()
        compose.onNodeWithText("완료").performClick()
        showCourseListText("열역학")
        compose.runOnIdle {
            val saved = courses.single { it.name == "열역학" }
            assertEquals(ClassMeeting(2, 540, 600, "421", 4), saved.meetings.single())
            assertTrue(existing in courses)
        }
    }

    @Test
    fun accountConflictReceivedAfterSubmittingKeepsDraftForRetry() {
        var attempts = 0
        openTimetable(guest = false) { candidate ->
            attempts++
            if (attempts == 1) timeConflict = CourseTimeConflict("계정에 저장된 수업", 1, 540, 600)
            else courses = listOf(candidate)
        }
        compose.onNodeWithText("수업 추가").performClick()
        fillField("수업명", "프로그래밍")
        compose.onNodeWithText("완료").performClick()
        compose.onNodeWithText("이미 등록된 수업과 시간이 겹칩니다.\n계정에 저장된 수업 · 월요일 09:00–10:00").assertIsDisplayed()
        compose.onNodeWithText("확인").performClick()
        compose.runOnIdle {
            assertEquals(null, timeConflict)
            assertTrue(courses.isEmpty())
        }
        compose.onNodeWithContentDescription("요일 · 월요일").performScrollTo().performClick()
        compose.onNodeWithText("수요일").performClick()
        compose.onNodeWithText("완료").performClick()
        showCourseListText("프로그래밍")
        compose.runOnIdle {
            assertEquals(2, attempts)
            assertEquals(3, courses.single().meetings.single().day)
        }
    }

    @Test
    fun addsTwoMeetingsEditsSameCourseAndConfirmsDeletion() {
        openForm()
        fillField("수업명", " 전자기학 ")
        fillField("교수명 (선택)", "김교수")
        fillField("호수 (선택)", "421")
        compose.onNodeWithText("310관").assertExists()
        compose.onNodeWithText("자동 층 · 4층").performScrollTo().assertIsDisplayed()
        compose.onNodeWithContentDescription("310관 층 미지정").assertDoesNotExist()

        compose.onNodeWithText("시간 및 장소 추가").performScrollTo().performClick()
        compose.onAllNodesWithContentDescription("요일 · 월요일")[1].performScrollTo().performClick()
        compose.onNodeWithText("토요일").assertDoesNotExist()
        compose.onNodeWithText("일요일").assertDoesNotExist()
        compose.onNodeWithText("수요일").performClick()
        fillField("호수 (선택)", "B301", index = 1)
        compose.onNodeWithText("자동 층 · B3").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("완료").performClick()

        showCourseListText("전자기학")
        val savedId = compose.runOnIdle {
            val saved = courses.single()
            assertEquals("김교수", saved.professor)
            assertEquals(
                listOf(ClassMeeting(1, 540, 600, "421", 4), ClassMeeting(3, 540, 600, "B301", -3)),
                saved.meetings,
            )
            saved.id
        }
        showGrid()
        meeting(savedId, 1).assertExists()
        meeting(savedId, 3).assertExists()
        meeting(savedId, 1).performScrollTo().performClick()
        compose.onNodeWithText("수업 수정").assertIsDisplayed()
        fillField("수업명", "전자기학 실습")
        fillField("호수 (선택)", "1203")
        compose.onNodeWithText("자동 층 · 12층").performScrollTo().assertIsDisplayed()
        compose.onNodeWithContentDescription("요일 · 월요일").performScrollTo().performClick()
        compose.onNodeWithText("화요일").performClick()
        compose.onNodeWithText("완료").performClick()
        showCourseListText("전자기학 실습")
        compose.runOnIdle {
            assertEquals(savedId, courses.single().id)
            assertEquals(ClassMeeting(2, 540, 600, "1203", 12), courses.single().meetings.first())
            assertEquals(ClassMeeting(3, 540, 600, "B301", -3), courses.single().meetings.last())
        }
        showGrid()
        meeting(savedId, 1).assertDoesNotExist()
        meeting(savedId, 2).assertExists()
        meeting(savedId, 3).assertExists()

        showCourseListText("삭제")
        compose.onNodeWithText("삭제").performClick()
        compose.onNodeWithText("수업을 삭제하시겠어요?").assertIsDisplayed()
        compose.runOnIdle { assertEquals(savedId, courses.single().id) }
        compose.onNode(hasText("삭제") and hasAnyAncestor(isDialog())).performClick()
        showCourseListText("등록된 수업이 없습니다.")
        showGrid()
        meeting(savedId, 2).assertDoesNotExist()
        meeting(savedId, 3).assertDoesNotExist()
        compose.runOnIdle { assertTrue(courses.isEmpty()) }
    }

    @Test
    fun invalidRoomCannotReplaceASavedRoomAndAnEmptyRoomClearsItsFloor() {
        val original = ClassMeeting(1, 540, 600, "421", 4)
        val id = "00000000-0000-0000-0000-000000000004"
        courses = listOf(Course(id, "역학", "", listOf(original)))
        openTimetable()
        meeting(id, 1).performScrollTo().performClick()
        fillField("호수 (선택)", "9901")
        compose.onNodeWithText("완료").performClick()
        compose.onNodeWithText("시간 및 장소 1의 호수를 확인해 주세요.").assertIsDisplayed()
        compose.runOnIdle { assertEquals(original, courses.single().meetings.single()) }

        fillField("호수 (선택)", "")
        compose.onNodeWithText("완료").performClick()
        showCourseListText("역학")
        compose.runOnIdle { assertEquals(original.copy(place = "", floor = null), courses.single().meetings.single()) }
    }

    @Test
    fun outsideGridAndWeekendMeetingsRemainEditableWithTheirOriginalTimes() {
        val id = "00000000-0000-0000-0000-000000000003"
        val meetings = listOf(
            ClassMeeting(1, 480, 540, "", null),
            ClassMeeting(5, 1080, 1140, "", 4),
            ClassMeeting(6, 540, 600, "기존 강의실", 2),
        )
        courses = listOf(Course(id, "세미나", "", meetings))
        openTimetable()
        showGrid()
        meetings.forEach { meeting ->
            compose.onNodeWithTag("weekly-timetable-meeting-$id-${meeting.day}-${meeting.startMinute}").assertDoesNotExist()
        }
        showCourseListText("월요일 08:00–09:00")
        showCourseListText("금요일 18:00–19:00")
        showCourseListText("토요일 09:00–10:00")
        showCourseListText("수정")
        compose.onNodeWithText("수정").performClick()
        compose.onNodeWithContentDescription("요일 · 토요일").performScrollTo().assertIsDisplayed()
        fillField("수업명", "학과 세미나")
        compose.onNodeWithText("완료").performClick()
        showCourseListText("학과 세미나")
        compose.runOnIdle { assertEquals(meetings, courses.single().meetings) }
    }
}
