package com.cau.lift.ui.timetable

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.cau.lift.data.model.ClassMeeting
import com.cau.lift.data.model.Course
import com.cau.lift.data.model.CourseTimeConflict
import com.cau.lift.data.model.assignCourseColorSlots
import com.cau.lift.data.model.floorLabel
import com.cau.lift.data.model.legacy310Room
import com.cau.lift.data.model.routeFloor
import java.util.UUID

@Composable
fun TimetableScreen(
    courses: List<Course>,
    busy: Boolean,
    message: String?,
    canImport: Boolean,
    onImport: () -> Unit,
    onSave: (Course) -> Unit,
    onDelete: (String) -> Unit,
    onRefresh: () -> Unit,
    guest: Boolean,
    onSignIn: () -> Unit,
    loaded: Boolean = true,
    timeConflict: CourseTimeConflict? = null,
    onDismissTimeConflict: () -> Unit = {},
    colorSlots: Map<String, Int> = remember(courses) { assignCourseColorSlots(courses.map { it.id }) },
) {
    var editingId by rememberSaveable(loaded) { mutableStateOf<String?>(null) }
    var deletingId by rememberSaveable(loaded) { mutableStateOf<String?>(null) }
    val canEdit = loaded && !busy
    LazyColumn(
        modifier = Modifier.fillMaxSize().testTag("timetable-course-list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "weekly-timetable") {
            Column(
                modifier = if (loaded) Modifier.fillParentMaxHeight(.88f) else Modifier,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("시간표", Modifier.weight(1f), style = MaterialTheme.typography.headlineSmall)
                    TextButton(onClick = onRefresh, enabled = !busy) { Text("새로고침") }
                    FilledTonalButton(
                        onClick = { editingId = UUID.randomUUID().toString() },
                        enabled = canEdit,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        ),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    ) {
                        Text("＋", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.width(8.dp))
                        Text("수업 추가", style = MaterialTheme.typography.labelLarge)
                    }
                }
                if (loaded) {
                    FirstClassDepartureSettings(courses)
                    WeeklyTimetable(courses, canEdit, Modifier.weight(1f), colorSlots) { editingId = it }
                }
            }
        }
        if (guest || canImport) item {
            if (guest) {
                Text("이 기기에 수업을 저장합니다.", style = MaterialTheme.typography.bodyMedium)
                TextButton(onClick = onSignIn, enabled = !busy) { Text("계정으로 로그인") }
            }
            if (canImport) {
                OutlinedButton(onClick = onImport, enabled = canEdit) {
                    Text("기기 시간표 가져오기")
                }
            }
        }
        message?.let { item { Text(it, style = MaterialTheme.typography.bodyMedium) } }
        if (courses.isEmpty()) {
            when {
                busy -> item { Text("시간표를 불러오는 중…") }
                loaded -> item { Text("등록된 수업이 없습니다.") }
                message == null -> item { Text("새로고침을 눌러 시간표를 불러오세요.") }
            }
        }
        items(courses, key = Course::id) { course ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val colors = courseColors(colorSlots.getValue(course.id))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Spacer(Modifier.size(12.dp).background(colors.fill, CircleShape).border(1.dp, colors.outline, CircleShape))
                        Text(course.name, style = MaterialTheme.typography.titleMedium)
                    }
                    if (course.professor.isNotBlank()) {
                        Text(
                            course.professor,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    course.meetings.forEach { MeetingSummary(it) }
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = { editingId = course.id }, enabled = canEdit) { Text("수정") }
                        TextButton(onClick = { deletingId = course.id }, enabled = canEdit) { Text("삭제") }
                    }
                }
            }
        }
    }
    editingId?.takeIf { loaded }?.let { id ->
        CourseEditor(
            id = id,
            original = courses.firstOrNull { it.id == id },
            courses = courses,
            busy = busy,
            message = message,
            timeConflict = timeConflict,
            onDismissTimeConflict = onDismissTimeConflict,
            onSave = onSave,
            onClose = { editingId = null },
        )
    }
    courses.firstOrNull { loaded && it.id == deletingId }?.let { course ->
        AlertDialog(
            onDismissRequest = { deletingId = null },
            title = { Text("수업을 삭제하시겠어요?") },
            text = { Text(course.name) },
            confirmButton = {
                TextButton(
                    onClick = {
                        deletingId = null
                        onDelete(course.id)
                    },
                    enabled = canEdit,
                ) { Text("삭제") }
            },
            dismissButton = { TextButton(onClick = { deletingId = null }) { Text("취소") } },
        )
    }
}

@Composable
private fun MeetingSummary(meeting: ClassMeeting) {
    Text(
        "${weekdayLabel(meeting.day)} ${timeLabel(meeting.startMinute)}–${timeLabel(meeting.endMinute)}",
        style = MaterialTheme.typography.bodyMedium,
    )
    Text(
        meetingPlaceLabel(meeting),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

internal fun meetingPlaceLabel(meeting: ClassMeeting): String {
    val room = legacy310Room(meeting.place)
    val floorLabel = meeting.routeFloor?.floorLabel()
    if (room != null && floorLabel != null) return "310관 ${room}호 · $floorLabel"
    val floor = floorLabel?.let { "310관 $it" }
    return listOfNotNull(meeting.place.takeIf(String::isNotBlank), floor).joinToString(" · ")
        .ifEmpty { "310관 · 호수 미입력" }
}

private val weekdays = listOf("월요일", "화요일", "수요일", "목요일", "금요일", "토요일", "일요일")

internal fun weekdayLabel(day: Int): String = weekdays.getOrElse(day - 1) { "요일 미지정" }

internal fun timeLabel(minute: Int): String =
    (minute / 60).toString().padStart(2, '0') + ":" + (minute % 60).toString().padStart(2, '0')
