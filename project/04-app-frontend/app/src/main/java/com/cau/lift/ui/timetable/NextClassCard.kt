package com.cau.lift.ui.timetable

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import com.cau.lift.ui.components.PrimaryActionButton
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.cau.lift.data.model.NextClassRoute
import com.cau.lift.data.model.floorLabel
import com.cau.lift.data.model.routeFloor
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlinx.coroutines.delay

private val campusZone = ZoneId.of("Asia/Seoul")

@Composable
internal fun rememberCampusMinute(): LocalDateTime = produceState(
    LocalDateTime.now(campusZone).truncatedTo(ChronoUnit.MINUTES),
) {
    while (true) {
        val now = Instant.now()
        value = LocalDateTime.ofInstant(now, campusZone).truncatedTo(ChronoUnit.MINUTES)
        delay(60_000L - Math.floorMod(now.toEpochMilli(), 60_000L))
    }
}.value

@Composable
internal fun NextClassCard(
    next: NextClassRoute,
    campusMinute: LocalDateTime,
    manualDepartureFloor: Int?,
    onApplyRoute: (Int) -> Unit,
    onOpenTimetable: () -> Unit,
) {
    val meeting = next.meeting
    val date = next.date
    val currentMinute = campusMinute.hour * 60 + campusMinute.minute
    val ongoing = date == campusMinute.toLocalDate() && currentMinute in meeting.startMinute until meeting.endMinute
    val destination = meeting.routeFloor
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(if (ongoing) "진행 중인 수업" else "다음 수업", style = MaterialTheme.typography.labelLarge)
            Text(next.course.name, style = MaterialTheme.typography.titleMedium)
            Text(
                "${date.monthValue}월 ${date.dayOfMonth}일 ${weekdayLabel(date.dayOfWeek.value)} · " +
                    "${timeLabel(meeting.startMinute)}–${timeLabel(meeting.endMinute)}",
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                meetingPlaceLabel(meeting),
                style = MaterialTheme.typography.bodyMedium,
            )
            if (destination == null) {
                TextButton(onClick = onOpenTimetable) { Text("시간표에서 호수 입력") }
            } else {
                val suggested = next.departureFloor
                val departureLabel = when {
                    next.usesConfiguredFirstDeparture && suggested != null -> "첫 수업 출발층 · ${suggested.floorLabel()}"
                    suggested != null -> "연강 출발층 · ${suggested.floorLabel()}"
                    manualDepartureFloor != null -> "선택한 현재층 · ${manualDepartureFloor.floorLabel()}"
                    else -> null
                }
                departureLabel?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                PrimaryActionButton(
                    text = "수업 경로 적용",
                    onClick = { onApplyRoute(destination) },
                )
            }
        }
    }
}
