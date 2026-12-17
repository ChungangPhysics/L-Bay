package com.cau.lift

import android.content.Context
import android.content.ContextWrapper
import android.content.SharedPreferences
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.cau.lift.data.model.ClassMeeting
import com.cau.lift.data.model.Course
import com.cau.lift.data.model.CourseTimeConflict
import com.cau.lift.data.repository.AccountRepository
import com.cau.lift.data.repository.AccountRequestException
import com.cau.lift.data.repository.AccountSession
import com.cau.lift.data.repository.EncryptedTokenStore
import com.cau.lift.data.repository.SessionPhase
import com.cau.lift.data.repository.TimetableRepository
import com.cau.lift.data.repository.courseTimeConflict
import com.cau.lift.viewmodel.TimetableState
import com.cau.lift.viewmodel.TimetableViewModel
import java.io.File
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.json.JSONObject
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TimetableGuestPersistenceTest {
    @Test
    fun serverConflictUsesTheOverlappingTimeAndDistinguishesAnExistingCourseId() {
        val conflict = JSONObject().put("courseName", "선형대수").put("day", 3)
            .put("startMinute", 570).put("endMinute", 600)
        val error = JSONObject().put("code", "course_time_conflict").put("conflict", conflict)
        assertEquals(CourseTimeConflict("선형대수", 3, 570, 600), AccountRequestException(409, error).courseTimeConflict())
        assertNull(AccountRequestException(409, JSONObject().put("code", "course_exists")).courseTimeConflict())
        conflict.put("endMinute", 570)
        assertNull(AccountRequestException(409, error).courseTimeConflict())
    }

    @Test
    fun colorAssignmentsAreRestoredPerAccountAndSeparatelyForTheDeviceGuest() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val prefsName = "timetable-colors-test-${UUID.randomUUID()}"
        val prefs = context.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
        val account = AccountRepository(EncryptedTokenStore(context))
        val courseA = Course("00000000-0000-0000-0000-000000000001", "역학", "", emptyList())
        val courseB = courseA.copy(id = "00000000-0000-0000-0000-000000000002", name = "미적분")
        val courseC = courseA.copy(id = "00000000-0000-0000-0000-000000000003", name = "광학")
        try {
            val repo = TimetableRepository(account, prefs)
            repo.colorSlots(null, listOf(courseC), emptyMap())
            repo.colorSlots("student-a", listOf(courseB), emptyMap())
            repo.colorSlots("student-b", listOf(courseA), emptyMap())
            val guest = mapOf(courseC.id to 0, courseA.id to 1, courseB.id to 2)
            val first = mapOf(courseB.id to 0, courseA.id to 1, courseC.id to 2)
            val second = mapOf(courseA.id to 0, courseB.id to 1, courseC.id to 2)
            val courses = listOf(courseA, courseB, courseC)
            val restored = TimetableRepository(account, prefs)
            assertEquals(guest, restored.colorSlots(null, courses, emptyMap()))
            assertEquals(first, restored.colorSlots("student-a", courses, emptyMap()))
            assertEquals(second, restored.colorSlots("student-b", courses, emptyMap()))
            assertEquals(mapOf(courseA.id to 1), restored.colorSlots(null, listOf(courseA), emptyMap()))
            assertEquals(first, restored.colorSlots("student-a", courses, emptyMap()))
        } finally {
            context.deleteSharedPreferences(prefsName)
        }
    }

    @Test
    fun retryIsolatedGuestCanReadSaveAndDeleteWithoutTouchingStoredSession() = runBlocking {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        val testName = "timetable-test-${UUID.randomUUID()}"
        val isolatedDirectory = File(context.cacheDir, testName).apply { check(mkdir()) }
        val isolatedContext = object : ContextWrapper(context) {
            // EncryptedTokenStore는 applicationContext에서 저장 경로를 찾는다.
            override fun getApplicationContext(): Context = this
            override fun getNoBackupFilesDir(): File = isolatedDirectory
        }
        val unreadableSession = File(isolatedDirectory, "account-session")
        val original = byteArrayOf(1)
        unreadableSession.writeBytes(original)
        val account = AccountRepository(EncryptedTokenStore(isolatedContext))
        val prefs = context.getSharedPreferences(testName, Context.MODE_PRIVATE)
        val store = ViewModelStore()
        val existing = Course(UUID.randomUUID().toString(), "기존 과목", "",
            listOf(ClassMeeting(1, 540, 600, "", 2)))
        val newCourse = existing.copy(id = UUID.randomUUID().toString(), name = "새 과목",
            meetings = listOf(ClassMeeting(1, 600, 660, "", 2)))
        val stored = """[{"id":"${existing.id}","name":"기존 과목","professor":"","meetings":[{"day":1,"startMinute":540,"endMinute":600,"place":"","floor":2}]}]"""
        try {
            check(prefs.edit().putString("courses", stored).commit())
            account.restoreSession()
            assertEquals(SessionPhase.RETRY, account.session.value.phase)
            val model = createModel(store, account, prefs)
            val initial = model.awaitState { it.courses == listOf(existing) }
            assertFalse(initial.canImport)
            val previousAccountState = TimetableState(
                courses = listOf(newCourse),
                owner = AccountSession(SessionPhase.SIGNED_IN, "test-user", "other-session"),
            )
            assertTrue(model.forCurrentSession(previousAccountState).courses.isEmpty())

            instrumentation.runOnMainSync { model.save(newCourse.copy(name = "")) }
            assertEquals(listOf(existing), model.awaitState { it.message != null }.courses)
            instrumentation.runOnMainSync { model.save(newCourse.copy(meetings = existing.meetings)) }
            val blocked = model.awaitState { it.timeConflict != null }
            assertEquals(CourseTimeConflict(existing.name, 1, 540, 600), blocked.timeConflict)
            assertEquals(listOf(existing), blocked.courses)
            assertEquals(stored, prefs.getString("courses", null))
            instrumentation.runOnMainSync { model.dismissTimeConflict() }
            model.awaitState { it.timeConflict == null }
            instrumentation.runOnMainSync { model.save(newCourse) }
            model.awaitState { it.courses == listOf(existing, newCourse) }

            instrumentation.runOnMainSync { store.clear() }
            val restored = createModel(store, account, prefs)
            restored.awaitState { it.courses == listOf(existing, newCourse) }
            instrumentation.runOnMainSync { restored.delete(existing.id) }
            restored.awaitState { it.courses == listOf(newCourse) }
            assertArrayEquals(original, unreadableSession.readBytes())
        } finally {
            instrumentation.runOnMainSync { store.clear() }
            context.deleteSharedPreferences(testName)
            unreadableSession.delete()
            isolatedDirectory.delete()
        }
    }

    private fun createModel(
        store: ViewModelStore, account: AccountRepository, prefs: SharedPreferences,
    ): TimetableViewModel {
        lateinit var model: TimetableViewModel
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            model = ViewModelProvider(store, object : ViewModelProvider.Factory {
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    @Suppress("UNCHECKED_CAST")
                    return TimetableViewModel(account, prefs) as T
                }
            })[TimetableViewModel::class.java]
        }
        return model
    }

    private suspend fun TimetableViewModel.awaitState(predicate: (TimetableState) -> Boolean): TimetableState =
        withTimeout(5_000) { state.first { !it.busy && predicate(it) } }
}
