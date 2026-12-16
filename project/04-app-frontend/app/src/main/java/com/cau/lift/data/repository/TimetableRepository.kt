package com.cau.lift.data.repository

import android.content.SharedPreferences
import com.cau.lift.data.model.ClassMeeting
import com.cau.lift.data.model.Course
import com.cau.lift.data.model.CourseTimeConflict
import com.cau.lift.data.model.assignCourseColorSlots
import com.cau.lift.data.model.findCourseTimeConflict
import java.io.IOException
import java.security.MessageDigest
import java.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

internal class TimetableRepository(
    private val account: AccountRepository,
    private val guestPrefs: SharedPreferences,
) {
    private companion object {
        // 같은 기기에 열린 두 화면도 최신 시간표를 읽고 검증한 뒤 한 번에 기록한다.
        val guestStorage = Mutex()
    }

    fun colorSlots(
        username: String?,
        courses: List<Course>,
        previous: Map<String, Int>,
    ): Map<String, Int> {
        if (account.offlineDemo && username != null) {
            return assignCourseColorSlots(courses.map { it.id }, previous)
        }
        val key = if (username == null) "courseColors:guest" else {
            val digest = MessageDigest.getInstance("SHA-256").digest(username.toByteArray(Charsets.UTF_8))
            "courseColors:account:" + Base64.getEncoder().encodeToString(digest)
        }
        val cached = try {
            val json = JSONObject(guestPrefs.getString(key, null) ?: "{}")
            json.keys().asSequence().associateWith { json.getInt(it) }
        } catch (_: Exception) {
            emptyMap()
        }
        val assigned = assignCourseColorSlots(courses.map { it.id }, cached + previous)
        if (assigned != cached) {
            try {
                guestPrefs.edit().putString(key, JSONObject(assigned).toString()).apply()
            } catch (_: RuntimeException) {
                // 색상 캐시를 기록할 수 없어도 이번 시간표의 배정은 사용한다.
            }
        }
        return assigned
    }

    suspend fun guestCourses(): List<Course> = withContext(Dispatchers.IO) {
        guestStorage.withLock { readGuestCourses() }
    }

    private fun readGuestCourses(): List<Course> =
        guestPrefs.getString("courses", null)?.let { parseCourses(JSONArray(it)) }.orEmpty()

    suspend fun updateGuestCourses(change: (List<Course>) -> List<Course>): List<Course> = withContext(Dispatchers.IO) {
        guestStorage.withLock {
            val courses = change(readGuestCourses())
            val json = JSONArray()
            courses.forEach { json.put(it.toBody().put("id", it.id)) }
            if (!guestPrefs.edit().putString("courses", json.toString()).commit()) {
                throw IOException("기기 시간표를 저장할 수 없습니다.")
            }
            courses
        }
    }

    suspend fun list(token: String): List<Course> =
        account.withDemoData(token) { it.courses.values.toList() }
            ?: parseCourses(account.authenticatedRequest("/api/v1/courses", "GET", token).getJSONArray("courses"))

    suspend fun save(token: String, course: Course): Course =
        saveCourse(token, course, "")

    suspend fun importIfMissing(token: String, course: Course): Course? =
        try {
            saveCourse(token, course, "?createOnly=true")
        } catch (error: AccountRequestException) {
            if (error.statusCode == 409 && error.error?.optString("code") == "course_exists") null else throw error
        }

    suspend fun delete(token: String, id: String) {
        account.withDemoData(token) { it.courses.remove(id) != null }?.let { return }
        account.authenticatedRequest("/api/v1/courses/$id", "DELETE", token)
    }

    private suspend fun saveCourse(token: String, course: Course, query: String): Course {
        try {
            account.withDemoData(token) { data ->
                if (query == "?createOnly=true" && course.id in data.courses) {
                    throw AccountRequestException(409, JSONObject().put("code", "course_exists"))
                }
                val saved = course.trimmed()
                require(saved.validationError() == null)
                findCourseTimeConflict(saved, data.courses.values)?.let { throw CourseConflictException(it) }
                data.courses[saved.id] = saved
                saved
            }?.let { return it }
            return account.authenticatedRequest("/api/v1/courses/${course.id}$query", "PUT", token, course.toBody())
                .getJSONObject("course").toCourse().also { require(it.id == course.id) }
        } catch (error: AccountRequestException) {
            error.courseTimeConflict()?.let { throw CourseConflictException(it) }
            throw error
        }
    }
}

internal class CourseConflictException(val conflict: CourseTimeConflict) : IOException()

internal fun AccountRequestException.courseTimeConflict(): CourseTimeConflict? {
    val detail = error ?: return null
    if (statusCode != 409 || detail.optString("code") != "course_time_conflict") return null
    val conflict = detail.optJSONObject("conflict") ?: return null
    val name = conflict.opt("courseName") as? String ?: return null
    val day = conflict.optInt("day", -1)
    val start = conflict.optInt("startMinute", -1)
    val end = conflict.optInt("endMinute", -1)
    if (name.isBlank() || day !in 1..7 || start !in 0..1439 || end !in (start + 1)..1440) return null
    return CourseTimeConflict(name, day, start, end)
}

private fun parseCourses(array: JSONArray): List<Course> =
    List(array.length()) { array.getJSONObject(it).toCourse() }.also { courses ->
        require(courses.distinctBy { it.id }.size == courses.size)
    }

internal fun JSONObject.toCourse(): Course {
    val meetings = getJSONArray("meetings")
    return Course(
        id = get("id") as String,
        name = get("name") as String,
        professor = get("professor") as String,
        meetings = List(meetings.length()) { index ->
            val meeting = meetings.getJSONObject(index)
            ClassMeeting(
                day = meeting.get("day") as Int,
                startMinute = meeting.get("startMinute") as Int,
                endMinute = meeting.get("endMinute") as Int,
                place = meeting.get("place") as String,
                floor = meeting.get("floor").let { if (it == JSONObject.NULL) null else it as Int },
            )
        },
    ).also { require(it.validationError() == null) }
}

internal fun Course.trimmed(): Course = copy(
    name = name.trim(),
    professor = professor.trim(),
    meetings = meetings.map { it.copy(place = it.place.trim()) },
)

internal fun Course.toBody(): JSONObject {
    val course = trimmed()
    val meetings = JSONArray()
    course.meetings.forEach {
        meetings.put(JSONObject().put("day", it.day).put("startMinute", it.startMinute)
            .put("endMinute", it.endMinute).put("place", it.place).put("floor", it.floor ?: JSONObject.NULL))
    }
    return JSONObject().put("name", course.name).put("professor", course.professor).put("meetings", meetings)
}

