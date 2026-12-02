package com.cau.lift.viewmodel

import android.content.SharedPreferences
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cau.lift.data.model.Course
import com.cau.lift.data.model.CourseTimeConflict
import com.cau.lift.data.model.findCourseTimeConflict
import com.cau.lift.data.model.internalTimeConflict
import com.cau.lift.data.repository.AccountRepository
import com.cau.lift.data.repository.AccountSession
import com.cau.lift.data.repository.CourseConflictException
import com.cau.lift.data.repository.SessionPhase
import com.cau.lift.data.repository.TimetableRepository
import com.cau.lift.data.repository.trimmed
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

data class TimetableState(
    val courses: List<Course> = emptyList(),
    val busy: Boolean = false,
    val message: String? = null,
    val canImport: Boolean = false,
    internal val owner: AccountSession? = null,
    internal val loaded: Boolean = false,
    val colorSlots: Map<String, Int> = emptyMap(),
    val timeConflict: CourseTimeConflict? = null,
)

class TimetableViewModel(
    private val account: AccountRepository,
    guestPrefs: SharedPreferences,
) : ViewModel() {
    private val repository = TimetableRepository(account, guestPrefs)
    private val mutableState = MutableStateFlow(TimetableState())
    val state = mutableState.asStateFlow()
    private var generation = 0L
    private var operation: Job? = null

    init {
        viewModelScope.launch {
            account.session.collect { current ->
                generation++
                operation?.cancel()
                operation = null
                mutableState.value = TimetableState(owner = current)
                refresh()
            }
        }
    }

    // 화면이 세션 변경을 먼저 수신해도 이전 계정이나 게스트 시간표를 숨긴다.
    fun forCurrentSession(snapshot: TimetableState): TimetableState =
        if (snapshot.owner == account.session.value) snapshot else TimetableState(busy = true)

    fun dismissTimeConflict() {
        mutableState.value = mutableState.value.copy(timeConflict = null)
    }

    fun refresh() = perform(requireLoaded = false) { token, _ ->
        val courses = if (token == null) repository.guestCourses() else repository.list(token)
        courses to null
    }

    fun save(course: Course) = perform { token, courses ->
        val error = course.validationError(checkTimeConflicts = false)
        if (error != null) return@perform courses to error
        course.internalTimeConflict()?.let { throw CourseConflictException(it) }
        if (token == null) {
            repository.updateGuestCourses { latest ->
                findCourseTimeConflict(course, latest)?.let { throw CourseConflictException(it) }
                latest.withSaved(course.trimmed())
            } to null
        } else {
            findCourseTimeConflict(course, courses)?.let { throw CourseConflictException(it) }
            courses.withSaved(repository.save(token, course)) to null
        }
    }

    fun delete(id: String) = perform { token, courses ->
        if (token == null) {
            repository.updateGuestCourses { latest -> latest.filterNot { it.id == id } } to null
        } else {
            repository.delete(token, id)
            courses.filterNot { it.id == id } to null
        }
    }

    fun importGuest() = perform { token, courses ->
        if (token == null) return@perform courses to null
        val guest = repository.guestCourses()
        val known = repository.list(token).associateBy { it.id }.toMutableMap()
        var refreshNeeded = false
        var imported = 0
        var failed = false
        val skipped = mutableListOf<String>()
        for (course in guest.filterNot { it.id in known }) {
            try {
                val saved = repository.importIfMissing(token, course)
                if (saved == null) {
                    refreshNeeded = true
                } else {
                    known[saved.id] = saved
                    imported++
                }
            } catch (error: CourseConflictException) {
                skipped += "${course.name} (${error.conflict.courseName} 수업과 겹침)"
                refreshNeeded = true
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                failed = true
                break
            }
        }
        val importedCourses = if (refreshNeeded) {
            try {
                repository.list(token)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                failed = true
                known.values.toList()
            }
        } else known.values.toList()
        val message = buildList {
            if (imported > 0 || skipped.isNotEmpty() || failed) add("${imported}개 과목을 가져왔습니다.")
            if (skipped.isNotEmpty()) add("시간이 겹쳐 ${skipped.joinToString()} 과목을 제외했습니다.")
            if (failed) add("연결을 확인한 뒤 남은 과목을 다시 가져올 수 있습니다.")
            if (isEmpty()) add("추가할 게스트 과목이 없습니다.")
        }
        importedCourses to message.joinToString(" ")
    }

    private fun perform(
        requireLoaded: Boolean = true,
        action: suspend (String?, List<Course>) -> Pair<List<Course>, String?>,
    ) {
        val owner = account.session.value
        val before = state.value
        if (before.owner != owner || before.busy || (requireLoaded && !before.loaded)) return
        val token = when (owner.phase) {
            // RETRY can retain a token that the server has not verified yet.
            SessionPhase.SIGNED_OUT, SessionPhase.RETRY -> null
            SessionPhase.SIGNED_IN -> account.accessToken() ?: return
            SessionPhase.CHECKING -> return
        }
        val requestGeneration = generation
        fun isCurrent() = generation == requestGeneration && account.session.value == owner &&
            (token == null || account.accessToken() == token)

        mutableState.value = before.copy(busy = true, message = null, timeConflict = null)
        operation = viewModelScope.launch {
            try {
                val (courses, message) = action(token, before.courses)
                val canImport = token != null && hasGuestCoursesToImport(courses)
                if (isCurrent()) {
                    val slots = repository.colorSlots(owner.username.takeIf { token != null }, courses, before.colorSlots)
                    mutableState.value = TimetableState(courses, message = message,
                        canImport = canImport, owner = owner, loaded = true, colorSlots = slots)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: CourseConflictException) {
                if (isCurrent()) {
                    mutableState.value = before.copy(busy = false, message = null, timeConflict = error.conflict)
                }
            } catch (_: Exception) {
                if (isCurrent()) {
                    mutableState.value = before.copy(
                        busy = false,
                        timeConflict = null,
                        message = if (token == null) "기기 시간표를 읽거나 저장하지 못했습니다. 다시 시도해 주세요."
                        else "시간표 요청에 실패했습니다. 연결을 확인하고 다시 시도해 주세요.",
                    )
                }
            } finally {
                if (isCurrent() && state.value.busy) mutableState.value = state.value.copy(busy = false)
            }
        }
    }

    private suspend fun hasGuestCoursesToImport(courses: List<Course>): Boolean {
        val knownIds = courses.mapTo(mutableSetOf()) { it.id }
        return try {
            repository.guestCourses().any { it.id !in knownIds }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            false
        }
    }
}

private fun List<Course>.withSaved(course: Course): List<Course> =
    if (none { it.id == course.id }) this + course else map { if (it.id == course.id) course else it }
