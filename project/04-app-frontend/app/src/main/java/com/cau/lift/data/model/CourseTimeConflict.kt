package com.cau.lift.data.model

data class CourseTimeConflict(val courseName: String, val day: Int, val startMinute: Int, val endMinute: Int)

private fun overlap(courseName: String, first: ClassMeeting, second: ClassMeeting): CourseTimeConflict? {
    if (first.day != second.day) return null
    val start = maxOf(first.startMinute, second.startMinute)
    val end = minOf(first.endMinute, second.endMinute)
    return if (start < end) CourseTimeConflict(courseName, first.day, start, end) else null
}

fun Course.internalTimeConflict(): CourseTimeConflict? {
    for (index in meetings.indices) {
        for (other in index + 1 until meetings.size) {
            overlap(name, meetings[index], meetings[other])?.let { return it }
        }
    }
    return null
}

fun findCourseTimeConflict(candidate: Course, courses: Collection<Course>): CourseTimeConflict? {
    val previous = courses.firstOrNull { it.id == candidate.id }
    for (meeting in candidate.meetings) {
        // 기존에 겹쳐 있던 시간표도 과목명이나 호수는 수정할 수 있다.
        if (previous?.meetings.orEmpty().any {
                it.day == meeting.day && it.startMinute == meeting.startMinute && it.endMinute == meeting.endMinute
            }) continue
        for (course in courses) {
            if (course.id == candidate.id) continue
            for (other in course.meetings) {
                overlap(course.name, meeting, other)?.let { return it }
            }
        }
    }
    return null
}
