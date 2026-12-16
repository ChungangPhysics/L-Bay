package com.cau.lift.ui.timetable

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.cau.lift.data.model.ClassMeeting
import com.cau.lift.data.model.Course
import com.cau.lift.data.model.CourseTimeConflict
import com.cau.lift.data.model.findCourseTimeConflict
import com.cau.lift.data.model.internalTimeConflict
import com.cau.lift.data.model.floorFor310Room
import com.cau.lift.data.model.floorLabel
import com.cau.lift.data.model.legacy310Room
import com.cau.lift.data.model.normalized310Room

private val defaultMeeting = ClassMeeting(day = 1, startMinute = 9 * 60, endMinute = 10 * 60, place = "", floor = null)
private val editorRed = Color(0xFFBE3027)

private data class MeetingDraft(val meeting: ClassMeeting, val roomEdited: Boolean = false) {
    val roomInput: String
        get() = if (roomEdited) meeting.place else legacy310Room(meeting.place) ?: meeting.place

    fun forSave(): ClassMeeting = if (roomEdited) meeting.copy(place = normalized310Room(meeting.place)) else meeting
}

private val meetingsSaver = listSaver<List<MeetingDraft>, Any>(
    save = { drafts -> drafts.flatMap { draft ->
        with(draft.meeting) { listOf(day, startMinute, endMinute, place, floor ?: 0, draft.roomEdited) }
    } },
    restore = { values ->
        // 이전 버전의 편집 중인 행에는 호수 수정 여부가 없었다.
        values.chunked(if (values.getOrNull(5) is Boolean) 6 else 5).map {
            val meeting = ClassMeeting(it[0] as Int, it[1] as Int, it[2] as Int,
                it[3] as String, (it[4] as Int).takeUnless { floor -> floor == 0 })
            MeetingDraft(meeting, roomEdited = it.getOrNull(5) == true)
        }
    },
)

private fun roomError(number: Int) = "시간 및 장소 ${number}의 호수를 확인해 주세요."

@Composable
internal fun CourseEditor(
    id: String,
    original: Course?,
    courses: List<Course>,
    busy: Boolean,
    message: String?,
    timeConflict: CourseTimeConflict?,
    onDismissTimeConflict: () -> Unit,
    onSave: (Course) -> Unit,
    onClose: () -> Unit,
) {
    var name by rememberSaveable(id) { mutableStateOf(original?.name.orEmpty()) }
    var professor by rememberSaveable(id) { mutableStateOf(original?.professor.orEmpty()) }
    var meetings by rememberSaveable(id, stateSaver = meetingsSaver) {
        mutableStateOf((original?.meetings?.takeIf { it.isNotEmpty() } ?: listOf(defaultMeeting)).map { MeetingDraft(it) })
    }
    var localError by rememberSaveable(id) { mutableStateOf<String?>(null) }
    var conflictNotice by rememberSaveable(id) { mutableStateOf<String?>(null) }
    var submitted by remember(id) { mutableStateOf<Course?>(null) }

    // Keep the draft until the submitted content appears in the owner’s timetable.
    LaunchedEffect(courses, submitted, busy, timeConflict) {
        if (!busy && timeConflict == null && submitted?.let { request -> courses.any { it.matchesDraft(request) } } == true) onClose()
    }
    Dialog(
        onDismissRequest = { if (!busy) onClose() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false, dismissOnClickOutside = false, decorFitsSystemWindows = false,
        ),
    ) {
        Surface(Modifier.fillMaxSize()) {
            Column(Modifier.fillMaxSize().safeDrawingPadding()) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    EditorIconButton("취소", enabled = !busy, onClick = onClose)
                    Text(if (original == null) "수업 추가" else "수업 수정",
                        modifier = Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                    Button(
                        enabled = !busy,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = editorRed, contentColor = Color.White),
                        onClick = {
                            val candidate = Course(id, name.trim(), professor.trim(), meetings.map { it.forSave() })
                            val invalidRoom = meetings.indexOfFirst {
                                it.roomEdited && it.meeting.place.isNotBlank() && it.meeting.floor == null
                            }
                            localError = if (invalidRoom >= 0) roomError(invalidRoom + 1)
                                else candidate.validationError(checkTimeConflicts = false)
                            if (localError != null) return@Button
                            conflictNotice = candidate.internalTimeConflict()?.let {
                                it.notice("같은 과목의 수업 시간이 겹칩니다.")
                            } ?: findCourseTimeConflict(candidate, courses)?.notice()
                            if (conflictNotice != null) return@Button
                            if (original?.matchesDraft(candidate) == true) {
                                onClose()
                            } else {
                                submitted = candidate
                                onSave(candidate)
                            }
                        },
                    ) { Text(if (busy) "저장 중…" else "완료") }
                }
                val error = localError ?: message?.takeIf { submitted != null && !busy }
                error?.let {
                    Text(it, Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                }
                Column(
                    Modifier.weight(1f).verticalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    EditorTextField(
                        label = "수업명",
                        value = name, onValueChange = {
                            name = it
                            localError = null
                        },
                        modifier = Modifier.fillMaxWidth(), enabled = !busy,
                    )
                    EditorTextField(
                        label = "교수명 (선택)",
                        value = professor, onValueChange = {
                            professor = it
                            localError = null
                        },
                        modifier = Modifier.fillMaxWidth(), enabled = !busy,
                    )
                    meetings.forEachIndexed { index, row ->
                        if (index > 0) HorizontalDivider(Modifier.padding(top = 8.dp))
                        MeetingFields(
                            number = index + 1, draft = row, enabled = !busy, canRemove = meetings.size > 1,
                            showRoomError = localError == roomError(index + 1),
                            onChange = { updated ->
                                meetings = meetings.toMutableList().apply { this[index] = updated }
                                localError = null
                            },
                            onRemove = {
                                meetings = meetings.filterIndexed { i, _ -> i != index }
                                localError = null
                            },
                        )
                        FirstClassDepartureField(
                            courses = courses,
                            editedId = id,
                            draftMeetings = meetings.map { it.meeting },
                            meeting = row.meeting,
                        )
                    }
                    TextButton(
                        onClick = {
                            meetings = meetings + MeetingDraft(defaultMeeting)
                            localError = null
                        },
                        enabled = !busy && meetings.size < 16,
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    ) { Text("시간 및 장소 추가") }
                }
            }
        }
    }
    val notice = conflictNotice ?: timeConflict?.notice()
    if (notice != null) {
        val dismiss = {
            conflictNotice = null
            submitted = null
            if (timeConflict != null) onDismissTimeConflict()
        }
        AlertDialog(
            onDismissRequest = dismiss,
            title = { Text("수업 시간 중복") },
            text = { Text(notice) },
            confirmButton = { TextButton(onClick = dismiss) { Text("확인") } },
        )
    }
}

private fun CourseTimeConflict.notice(reason: String = "이미 등록된 수업과 시간이 겹칩니다."): String =
    "$reason\n$courseName · ${weekdayLabel(day)} ${timeLabel(startMinute)}–${timeLabel(endMinute)}"

@Composable
private fun MeetingFields(
    number: Int,
    draft: MeetingDraft,
    enabled: Boolean,
    canRemove: Boolean,
    showRoomError: Boolean,
    onChange: (MeetingDraft) -> Unit,
    onRemove: () -> Unit,
) {
    val meeting = draft.meeting
    fun updateMeeting(value: ClassMeeting) = onChange(draft.copy(meeting = value))
    var editingEnd by rememberSaveable(enabled) { mutableStateOf<Boolean?>(null) }
    if (canRemove) {
        Text("시간 및 장소 $number", Modifier.padding(start = 12.dp, top = 8.dp),
            style = MaterialTheme.typography.titleSmall)
    }
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val day = weekdayLabel(meeting.day)
        val fields: @Composable (Modifier) -> Unit = { fieldModifier ->
            ChoiceField(
                value = day, options = (1..7).filter { it <= 5 || it == meeting.day },
                label = ::weekdayLabel, enabled = enabled,
                modifier = fieldModifier, accessibilityLabel = "요일 · $day",
                onSelect = { updateMeeting(meeting.copy(day = it)) },
            )
            TimeField("시작", meeting.startMinute, enabled, fieldModifier) { editingEnd = false }
            TimeField("종료", meeting.endMinute, enabled, fieldModifier) { editingEnd = true }
        }
        if (maxWidth / LocalDensity.current.fontScale >= 312.dp) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                fields(Modifier.weight(1f))
            }
        } else {
            Column { fields(Modifier) }
        }
    }
    val legacyPlace = !draft.roomEdited && meeting.place.isNotBlank() && legacy310Room(meeting.place) == null
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(if (legacyPlace) "기존 장소" else "310관",
            Modifier.padding(horizontal = 12.dp), style = MaterialTheme.typography.bodyMedium)
        EditorTextField(
            label = "호수 (선택)", value = draft.roomInput,
            onValueChange = { input ->
                onChange(MeetingDraft(meeting.copy(place = input, floor = floorFor310Room(input)), roomEdited = true))
            },
            isError = showRoomError,
            modifier = Modifier.weight(1f), enabled = enabled,
        )
        if (canRemove) EditorIconButton("시간 $number 삭제", enabled, onRemove)
    }
    val inferredFloor = floorFor310Room(draft.roomInput)
    val roomHint = when {
        !draft.roomEdited && meeting.floor != null && meeting.floor != inferredFloor -> "기존 층 · ${meeting.floor.floorLabel()}"
        inferredFloor != null -> "자동 층 · ${inferredFloor.floorLabel()}"
        else -> "예: 421, 1203, B301"
    }
    Text(
        roomHint, modifier = Modifier.padding(start = 12.dp),
        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    editingEnd?.takeIf { enabled }?.let { isEnd ->
        TimeWheelDialog(
            title = if (isEnd) "종료 시간" else "시작 시간",
            initialMinute = if (isEnd) meeting.endMinute else meeting.startMinute,
            allowEndOfDay = isEnd,
            onConfirm = {
                editingEnd = null
                updateMeeting(if (isEnd) meeting.copy(endMinute = it) else meeting.copy(startMinute = it))
            },
            onDismiss = { editingEnd = null },
        )
    }
}

@Composable
private fun EditorTextField(
    label: String,
    value: String,
    modifier: Modifier,
    enabled: Boolean,
    isError: Boolean = false,
    onValueChange: (String) -> Unit,
) {
    TextField(
        value = value, onValueChange = onValueChange, label = { Text(label) },
        modifier = modifier, singleLine = true, enabled = enabled, isError = isError,
        colors = TextFieldDefaults.colors(
            focusedContainerColor = Color.Transparent,
            unfocusedContainerColor = Color.Transparent,
            disabledContainerColor = Color.Transparent,
            errorContainerColor = Color.Transparent,
            focusedIndicatorColor = MaterialTheme.colorScheme.error,
            unfocusedIndicatorColor = MaterialTheme.colorScheme.outlineVariant,
        ),
    )
}

@Composable
private fun EditorIconButton(label: String, enabled: Boolean, onClick: () -> Unit) {
    IconButton(onClick = onClick, enabled = enabled,
        modifier = Modifier.semantics { contentDescription = label }) {
        Text("×", Modifier.clearAndSetSemantics {}, style = MaterialTheme.typography.headlineSmall)
    }
}

@Composable
private fun <T> ChoiceField(
    value: String,
    options: List<T>,
    label: (T) -> String,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    accessibilityLabel: String = value,
    onSelect: (T) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    val focusManager = LocalFocusManager.current
    Box(modifier) {
        TextButton(
            onClick = {
                focusManager.clearFocus()
                expanded = true
            },
            enabled = enabled,
            modifier = Modifier.heightIn(min = 48.dp).semantics { contentDescription = accessibilityLabel },
            contentPadding = PaddingValues(horizontal = 8.dp),
        ) {
            SelectorLabel(value, enabled)
        }
        DropdownMenu(
            expanded = expanded && enabled,
            onDismissRequest = { expanded = false },
            modifier = Modifier.heightIn(max = 320.dp),
        ) {
            options.forEach { option ->
                DropdownMenuItem(text = { Text(label(option)) }, onClick = {
                    expanded = false
                    onSelect(option)
                })
            }
        }
    }
}

@Composable
private fun TimeField(
    label: String,
    minute: Int,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onOpen: () -> Unit,
) {
    val focusManager = LocalFocusManager.current
    TextButton(
        onClick = {
            focusManager.clearFocus()
            onOpen()
        },
        enabled = enabled,
        modifier = modifier.heightIn(min = 48.dp),
        contentPadding = PaddingValues(horizontal = 8.dp),
    ) { SelectorLabel("$label ${timeLabel(minute)}", enabled) }
}

@Composable
private fun SelectorLabel(value: String, enabled: Boolean) {
    val arrowColor = if (enabled) MaterialTheme.colorScheme.error else Color.Unspecified
    Text(buildAnnotatedString {
        append("$value ")
        withStyle(SpanStyle(color = arrowColor)) { append("▾") }
    })
}

private fun Course.matchesDraft(other: Course): Boolean =
    id == other.id && name == other.name && professor == other.professor &&
        meetings.size == other.meetings.size && meetings.toSet() == other.meetings.toSet()
