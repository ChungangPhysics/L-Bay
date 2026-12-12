package com.cau.lift.ui.timetable

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.cau.lift.data.model.ClassMeeting
import com.cau.lift.data.model.Course
import com.cau.lift.data.model.assignCourseColorSlots

private val timetableHours = 9..18
private val weekdaysInGrid = 1..5
private val firstMinute = timetableHours.first * 60
private val lastMinute = timetableHours.last * 60

private data class TimetableDay(val day: Int, val laneCount: Int, val meetings: List<WeeklyTimetableMeeting>)
private data class WeeklyTimetableMeeting(val course: Course, val meeting: ClassMeeting, val lane: Int)

private fun layoutWeeklyTimetable(courses: List<Course>): List<TimetableDay> {
    val meetings = courses.flatMap { course -> course.meetings.map { course to it } }
        .filter { (_, meeting) -> meeting.startMinute < lastMinute && meeting.endMinute > firstMinute }
        .groupBy { (_, meeting) -> meeting.day }
    return weekdaysInGrid.map { day ->
        val laneEnds = mutableListOf<Int>()
        val entries = meetings[day].orEmpty()
            .sortedWith(compareBy({ it.second.startMinute }, { it.second.endMinute }, { it.first.id }))
            .map { (course, meeting) ->
                val freeLane = laneEnds.indexOfFirst { it <= meeting.startMinute }
                val lane = if (freeLane >= 0) {
                    laneEnds[freeLane] = meeting.endMinute
                    freeLane
                } else {
                    laneEnds.add(meeting.endMinute)
                    laneEnds.lastIndex
                }
                WeeklyTimetableMeeting(course, meeting, lane)
            }
        TimetableDay(day, laneEnds.size.coerceAtLeast(1), entries)
    }
}

@Composable
internal fun WeeklyTimetable(
    courses: List<Course>,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    colorSlots: Map<String, Int> = remember(courses) { assignCourseColorSlots(courses.map { it.id }) },
    onCourseClick: (String) -> Unit,
) {
    val days = remember(courses) { layoutWeeklyTimetable(courses) }
    val colors = MaterialTheme.colorScheme
    val shape = MaterialTheme.shapes.medium
    val density = LocalDensity.current
    val fontScale = density.fontScale.coerceAtLeast(1f)
    val axisWidth = 48.dp * fontScale
    Column(modifier.fillMaxWidth().heightIn(max = 640.dp).testTag("weekly-timetable-grid")
        .clip(shape).border(1.dp, colors.outlineVariant, shape)) {
        Row(Modifier.fillMaxWidth().background(colors.surfaceContainerHighest)) {
            Spacer(Modifier.width(axisWidth))
            days.forEach { day ->
                val label = weekdayLabel(day.day)
                Box(
                    Modifier.weight(1f).heightIn(min = 34.dp).semantics {
                        heading()
                        contentDescription = label
                    },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(label.take(1), Modifier.clearAndSetSemantics {}, style = MaterialTheme.typography.labelLarge)
                }
            }
        }
        BoxWithConstraints(Modifier.fillMaxWidth().weight(1f).background(colors.surface)) {
            val labelHeight = minOf(20.dp * fontScale, maxHeight / timetableHours.count())
            val hourHeight = (maxHeight - labelHeight) / (timetableHours.last - timetableHours.first)
            val plotTop = labelHeight / 2
            val labelStyle = MaterialTheme.typography.labelSmall
            val axisStyle = with(density) {
                labelStyle.copy(
                    fontSize = minOf(labelStyle.fontSize.toDp(), labelHeight * .75f).toSp(),
                    lineHeight = labelHeight.toSp(),
                )
            }
            Row(Modifier.fillMaxWidth().fillMaxHeight()) {
                Box(Modifier.width(axisWidth).fillMaxHeight()) {
                    for (hour in timetableHours) {
                        Text(
                            timeLabel(hour * 60),
                            modifier = Modifier.align(Alignment.TopEnd)
                                .offset(y = hourHeight * (hour - timetableHours.first)).height(labelHeight)
                                .wrapContentHeight().padding(end = 7.dp),
                            style = axisStyle,
                            maxLines = 1, softWrap = false, color = colors.onSurfaceVariant,
                        )
                    }
                }
                days.forEach { day ->
                    BoxWithConstraints(Modifier.weight(1f).fillMaxHeight().clipToBounds()) {
                        val laneWidth = maxWidth / day.laneCount
                        Canvas(Modifier.matchParentSize()) {
                            drawLine(colors.outlineVariant, Offset.Zero, Offset(0f, size.height), 1.dp.toPx())
                            for (hour in timetableHours) {
                                val y = plotTop.toPx() + hourHeight.toPx() * (hour - timetableHours.first)
                                drawLine(colors.outlineVariant, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
                            }
                        }
                        day.meetings.forEach { entry ->
                            val start = entry.meeting.startMinute.coerceAtLeast(firstMinute)
                            val end = entry.meeting.endMinute.coerceAtMost(lastMinute)
                            val height = hourHeight * ((end - start) / 60f)
                            TimetableBlock(
                                entry, height, fontScale, wide = laneWidth >= 88.dp * fontScale,
                                colors = courseColors(colorSlots.getValue(entry.course.id)),
                                enabled = enabled, onClick = { onCourseClick(entry.course.id) },
                                modifier = Modifier.offset(
                                    x = laneWidth * entry.lane,
                                    y = plotTop + hourHeight * ((start - firstMinute) / 60f),
                                ).width(laneWidth).height(height).padding(horizontal = 1.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TimetableBlock(
    entry: WeeklyTimetableMeeting,
    height: Dp,
    fontScale: Float,
    wide: Boolean,
    colors: CourseColors,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = MaterialTheme.shapes.extraSmall
    val course = entry.course
    val meeting = entry.meeting
    val start = timeLabel(meeting.startMinute)
    val time = "$start–${timeLabel(meeting.endMinute)}"
    val place = meetingPlaceLabel(meeting)
    Box(
        modifier = modifier
            .testTag("weekly-timetable-meeting-${course.id}-${meeting.day}-${meeting.startMinute}")
            .clickable(enabled = enabled, role = Role.Button, onClickLabel = "수업 수정", onClick = onClick)
            .semantics { contentDescription = "${course.name}, ${weekdayLabel(meeting.day)} $time, $place" }
            .padding(vertical = if (height >= 8.dp) 1.dp else 0.dp)
            .clip(shape).background(colors.fill).border(1.dp, colors.outline, shape),
    ) {
        if (height >= 19.dp * fontScale) {
            Column(Modifier.padding(horizontal = 3.dp, vertical = 2.dp).clearAndSetSemantics {}) {
                Text(
                    course.name,
                    color = colors.ink,
                    style = MaterialTheme.typography.labelMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (height >= 34.dp * fontScale) {
                    Text(
                        if (wide) time else start,
                        color = colors.ink,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (height >= 50.dp * fontScale && (meeting.place.isNotBlank() || meeting.floor != null)) {
                    Text(
                        place,
                        color = colors.ink,
                        style = MaterialTheme.typography.labelSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
