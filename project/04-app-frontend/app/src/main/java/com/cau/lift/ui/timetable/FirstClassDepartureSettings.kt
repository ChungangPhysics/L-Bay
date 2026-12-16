package com.cau.lift.ui.timetable

import android.app.AlertDialog
import android.content.Context
import android.widget.Toast
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import com.cau.lift.data.model.Course
import com.cau.lift.data.model.ClassMeeting
import com.cau.lift.ui.home.FloorSelector
import com.cau.lift.data.model.building310Floors
import com.cau.lift.data.model.firstClassStart
import com.cau.lift.data.model.floorLabel
import com.cau.lift.data.repository.FirstClassDepartureStore

@Composable
internal fun FirstClassDepartureSettings(courses: List<Course>) {
    val context = LocalContext.current
    TextButton(onClick = { showFirstClassDays(context, courses) }) {
        Text("첫 수업 출발층 설정")
    }
}

private fun showFirstClassDays(context: Context, courses: List<Course>) {
    val days = (1..7).mapNotNull { day ->
        firstClassStart(courses, day)?.let { day to it }
    }
    val dialog = AlertDialog.Builder(context).setTitle("요일별 첫 수업 출발층")
    if (days.isEmpty()) {
        dialog.setMessage("시간표에 수업을 먼저 추가해 주세요.")
    } else {
        val labels = days.map { (day, start) ->
            "${weekdayLabel(day)} ${timeLabel(start)} · " +
                (FirstClassDepartureStore.get(day)?.floorLabel() ?: "미설정")
        }.toTypedArray()
        dialog.setItems(labels) { _, index -> showFirstClassFloors(context, days[index].first) }
    }
    dialog.setNegativeButton("닫기", null).show()
}

private fun showFirstClassFloors(context: Context, day: Int) {
    val floors = building310Floors
    val labels = (listOf("선택 해제") + floors.map { it.floorLabel() }).toTypedArray()
    AlertDialog.Builder(context)
        .setTitle("${weekdayLabel(day)} 첫 수업 출발층")
        .setItems(labels) { _, index ->
            FirstClassDepartureStore.set(day, floors.getOrNull(index - 1))
            Toast.makeText(context, "첫 수업 출발층을 저장했습니다.", Toast.LENGTH_SHORT).show()
        }
        .setNegativeButton("취소", null)
        .show()
}


@Composable
internal fun FirstClassDepartureField(
    courses: List<Course>,
    editedId: String,
    draftMeetings: List<ClassMeeting>,
    meeting: ClassMeeting,
) {
    val day = meeting.day
    val first = (courses.filterNot { it.id == editedId }.flatMap { it.meetings } + draftMeetings)
        .none { it.day == day && it.startMinute < meeting.startMinute }
    if (first) {
        var departure by remember(day) { mutableStateOf(FirstClassDepartureStore.get(day)) }
        FloorSelector(
            label = "첫 수업 출발층",
            selectedFloor = departure,
            floors = building310Floors,
            onFloorSelected = { floor ->
                FirstClassDepartureStore.set(day, floor)
                departure = floor
            },
        )
    }
}
