package com.cau.lift

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.cau.lift.data.model.ClassMeeting
import com.cau.lift.data.model.Course
import com.cau.lift.ui.timetable.WeeklyTimetable
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TimetableColorTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun coursesHaveDistinctFillsAndBackToBackClassesHaveAVisibleBoundary() {
        // 끝자리가 1과 4인 두 ID는 기존 세 가지 색 배정에서 충돌한다.
        val courses = listOf(
            course(1, "전자기학", 540, 660, "421", 1, 3),
            course(4, "선형대수", 660, 780, "508", 1, 4),
            course(2, "자료구조", 570, 660, "615", 2, 5),
            course(3, "양자역학", 840, 960, "802", 2, 4),
            course(5, "실험물리", 870, 990, "303", 3, 5),
            course(6, "열역학", 670, 745, "412", 3, 5),
            course(7, "전산물리", 780, 860, "501", 1, 5),
            course(8, "광학", 970, 1060, "604", 2, 4),
            course(9, "해석학", 990, 1080, "716", 1, 3),
            course(10, "통계학", 780, 840, "805", 2, 4),
        )
        compose.setContent {
            MaterialTheme { Box(Modifier.size(360.dp, 510.dp)) { WeeklyTimetable(courses, true) {} } }
        }
        val grid = compose.onNodeWithTag("weekly-timetable-grid")
        val gridOrigin = grid.fetchSemanticsNode().boundsInRoot.topLeft
        val image = grid.captureToImage()
        val pixels = image.toPixelMap()

        fun bounds(course: Course, meeting: ClassMeeting): Rect {
            val tag = "weekly-timetable-meeting-${course.id}-${meeting.day}-${meeting.startMinute}"
            return compose.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot.translate(-gridOrigin)
        }
        fun fill(rect: Rect): Color {
            // 글자나 테두리 한 픽셀이 결과를 좌우하지 않도록 내부 여러 지점의 최빈색을 읽는다.
            val samples = (2..8).flatMap { column ->
                (2..8).map { row ->
                    pixels[(rect.left + rect.width * column / 10).toInt(), (rect.top + rect.height * row / 10).toInt()]
                }
            }
            return samples.groupingBy { it }.eachCount().maxBy { it.value }.key
        }

        val courseColors = courses.map { course ->
            val fills = course.meetings.map { fill(bounds(course, it)) }
            assertEquals("같은 과목은 요일이 달라도 같은 색이어야 합니다.", 1, fills.distinct().size)
            fills.first()
        }
        assertEquals("서로 다른 과목에는 서로 다른 색을 사용해야 합니다.", courses.size, courseColors.distinct().size)

        val first = bounds(courses[0], courses[0].meetings.first())
        val second = bounds(courses[1], courses[1].meetings.first())
        val x = (first.left + first.width * .7f).toInt()
        val boundary = (first.bottom.toInt() - 1)..(second.top.toInt() + 1)
        assertTrue("연속 수업 사이에 경계가 보여야 합니다.", boundary.any { y ->
            val pixel = pixels[x, y]
            pixel != courseColors[0] && pixel != courseColors[1]
        })

        if (InstrumentationRegistry.getArguments().getString("timetablePreview") == "true") {
            val cache = InstrumentationRegistry.getInstrumentation().targetContext.cacheDir
            File(cache, "weekly-course-colors.png").outputStream().use {
                assertTrue(image.asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it))
            }
        }
    }

    private fun course(number: Int, name: String, start: Int, end: Int, room: String, vararg days: Int): Course =
        Course("00000000-0000-0000-0000-${number.toString().padStart(12, '0')}", name, "",
            days.map { ClassMeeting(it, start, end, room, null) })
}
