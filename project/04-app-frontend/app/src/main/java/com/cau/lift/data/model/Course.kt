package com.cau.lift.data.model

import java.time.LocalDate
import java.time.LocalDateTime
import java.util.Locale

data class Course(
    val id: String,
    val name: String,
    val professor: String,
    val meetings: List<ClassMeeting>,
) {
    fun validationError(checkTimeConflicts: Boolean = true): String? = when {
        !id.matches(courseIdPattern) -> "과목 ID가 올바르지 않습니다."
        name.isBlank() || name.trim().characterCount() > 80 -> "과목명은 1~80자로 입력해 주세요."
        professor.trim().characterCount() > 80 -> "교수명은 80자 이내로 입력해 주세요."
        meetings.size !in 1..16 -> "과목마다 수업 시간을 1~16개 입력해 주세요."
        meetings.any { it.day !in 1..7 } -> "수업 요일을 확인해 주세요."
        meetings.any { it.startMinute !in 0..1439 || it.endMinute !in (it.startMinute + 1)..1440 } ->
            "수업 종료 시간은 같은 날의 시작 시간보다 늦어야 합니다."
        meetings.any { it.place.trim().characterCount() > 120 } -> "강의실은 120자 이내로 입력해 주세요."
        meetings.any { it.floor != null && it.floor !in building310Floors } ->
            "310관 운행층에 해당하는 호수를 입력해 주세요."
        checkTimeConflicts && internalTimeConflict() != null -> "같은 과목의 수업 시간이 겹칩니다."
        else -> null
    }
}

data class ClassMeeting(
    val day: Int,
    val startMinute: Int,
    val endMinute: Int,
    val place: String,
    val floor: Int?,
)

private val roomNumber = Regex("""(B?)([0-9]{3,4})(?:-[0-9]+)?""")
private val roomSuffix = Regex("""\s*호(?:실)?$""")

internal fun normalized310Room(room: String): String =
    room.trim().replace(roomSuffix, "").uppercase(Locale.ROOT)

internal fun floorFor310Room(room: String): Int? {
    val match = roomNumber.matchEntire(normalized310Room(room)) ?: return null
    val (basement, digits) = match.destructured
    if (basement.isNotEmpty() && digits.length != 3) return null
    val number = digits.dropLast(2).toInt()
    val floor = if (basement.isEmpty()) number else -number
    return floor.takeIf { it in building310Floors }
}

internal fun legacy310Room(place: String): String? {
    val room = normalized310Room(place.trim().removePrefix("310관"))
    return room.takeIf { floorFor310Room(it) != null }
}

internal val ClassMeeting.routeFloor: Int?
    get() = floor ?: floorFor310Room(place.trim().removePrefix("310관"))

data class NextClassRoute(
    val course: Course,
    val meeting: ClassMeeting,
    val date: LocalDate,
    val departureFloor: Int?,
    val usesConfiguredFirstDeparture: Boolean = false,
)

fun nextClassRoute(courses: List<Course>, now: LocalDateTime): NextClassRoute? {
    val meetingsByDay = courses.flatMap { course -> course.meetings.map { course to it } }
        .groupBy { (_, meeting) -> meeting.day }
    val currentMinute = now.hour * 60 + now.minute
    for (offset in 0L..7L) {
        val date = now.toLocalDate().plusDays(offset)
        val meetings = meetingsByDay[date.dayOfWeek.value].orEmpty()
        val (course, meeting) = meetings
            .filter { (_, meeting) -> offset > 0 || meeting.endMinute > currentMinute }
            .minWithOrNull(compareBy({ it.second.startMinute }, { it.second.endMinute }, { it.first.id }))
            ?: continue

        val departureFloor = if (offset == 0L) {
            val ended = meetings.map { it.second }.filter { it.endMinute <= currentMinute }
            val latestEnd = ended.maxOfOrNull { it.endMinute }
            // A short gap can be treated as a consecutive class; a longer break needs a current floor.
            if (latestEnd != null && meeting.startMinute - latestEnd in 0..40) {
                ended.filter { it.endMinute == latestEnd }.map { it.routeFloor }.distinct().singleOrNull()
            } else null
        } else null
        return NextClassRoute(course, meeting, date, departureFloor)
    }
    return null
}

/** First class is decided by the earliest start time on the requested weekday. */
fun firstClassStart(courses: List<Course>, day: Int): Int? =
    courses.asSequence().flatMap { it.meetings.asSequence() }
        .filter { it.day == day }.minOfOrNull { it.startMinute }

fun nextClassRouteWithFirstDeparture(
    courses: List<Course>,
    now: LocalDateTime,
    firstDeparture: (Int) -> Int?,
): NextClassRoute? {
    if (now.hour < 8) return null
    val next = nextClassRoute(courses, now) ?: return null
    if (next.date != now.toLocalDate()) return null
    val meeting = next.meeting
    if (firstClassStart(courses, meeting.day) != meeting.startMinute) return next
    val floor = firstDeparture(meeting.day)?.takeIf { it in building310Floors } ?: return next
    return next.copy(departureFloor = floor, usesConfiguredFirstDeparture = true)
}

private val courseIdPattern = Regex("[0-9a-f]{8}(?:-[0-9a-f]{4}){3}-[0-9a-f]{12}")
private fun String.characterCount(): Int = codePointCount(0, length)
