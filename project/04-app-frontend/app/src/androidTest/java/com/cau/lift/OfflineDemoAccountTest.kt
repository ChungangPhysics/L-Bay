package com.cau.lift

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.cau.lift.data.model.ClassMeeting
import com.cau.lift.data.model.Course
import com.cau.lift.data.repository.AccountRepository
import com.cau.lift.data.repository.AccountRequestException
import com.cau.lift.data.repository.EncryptedTokenStore
import com.cau.lift.data.repository.FavoritesRepository
import com.cau.lift.data.repository.SessionPhase
import com.cau.lift.data.repository.TimetableRepository
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.After
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class OfflineDemoAccountTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext
    private val store by lazy { EncryptedTokenStore(context, "local-account-test-" + UUID.randomUUID()) }
    private fun demo() = AccountRepository(store, offlineDemo = true)

    @After fun clean() {
        store.localAccountsStore().clear()
    }

    @Test fun registrationAndAuthenticationSurviveRepositoryRecreation() = runBlocking {
        val account = demo()
        account.restoreSession()
        assertEquals(SessionPhase.SIGNED_OUT, account.session.value.phase)
        val password = UUID.randomUUID().toString()
        assertNull(account.register("guest1", password))
        val duplicate = runCatching { account.register("guest1", password) }.exceptionOrNull()
        assertEquals(409, (duplicate as AccountRequestException).statusCode)
        val wrong = runCatching { account.login("guest1", password + "x") }.exceptionOrNull()
        assertEquals(401, (wrong as AccountRequestException).statusCode)
        assertNull(account.accessToken())
        account.login("guest1", password)
        assertEquals(SessionPhase.SIGNED_IN, account.session.value.phase)
        assertEquals("guest1", account.session.value.username)
        account.logout()
        assertNull(account.accessToken())
        val reopened = demo()
        reopened.restoreSession()
        assertEquals(SessionPhase.SIGNED_OUT, reopened.session.value.phase)
        reopened.login("guest1", password)
        assertEquals("guest1", reopened.session.value.username)
        assertEquals(SessionPhase.SIGNED_IN, reopened.session.value.phase)
        val stored = requireNotNull(store.localAccountsStore().read())
        assertFalse(stored.contains(password))
        assertTrue(stored.contains("verifier"))
    }

    @Test fun favoritesAndCoursesAreSeparatePerAccountAndSurviveLogout() = runBlocking {
        val account = demo()
        val password = UUID.randomUUID().toString()
        val favorites = FavoritesRepository(account)
        val prefs = context.getSharedPreferences("demo-" + UUID.randomUUID(), Context.MODE_PRIVATE)
        val timetable = TimetableRepository(account, prefs)
        val course = Course(UUID.randomUUID().toString(), "물리학", "",
            listOf(ClassMeeting(1, 540, 600, "310관 1203호", 12)))
        account.register("guest1", password)
        account.login("guest1", password)
        val first = checkNotNull(account.accessToken())
        favorites.add(first, "mock-elevator-2")
        val favorite = favorites.update(first, "mock-elevator-2", "출발")
        timetable.save(first, course)
        assertNull(timetable.importIfMissing(first, course))
        account.logout()
        account.register("guest2", password)
        account.login("guest2", password)
        val second = checkNotNull(account.accessToken())
        assertTrue(favorites.list(second).isEmpty())
        assertTrue(timetable.list(second).isEmpty())
        assertTrue(runCatching { favorites.list(first) }.exceptionOrNull() is CancellationException)
        account.logout()
        val reopened = demo()
        reopened.login("guest1", password)
        val current = checkNotNull(reopened.accessToken())
        val restoredFavorites = FavoritesRepository(reopened)
        val restoredTimetable = TimetableRepository(reopened, prefs)
        assertNotEquals(first, current)
        assertEquals(listOf(favorite), restoredFavorites.list(current))
        assertEquals(listOf(course), restoredTimetable.list(current))
        restoredFavorites.delete(current, favorite.elevatorId)
        restoredTimetable.delete(current, course.id)
        reopened.logout()
        val another = demo()
        another.login("guest1", password)
        val afterDelete = checkNotNull(another.accessToken())
        assertTrue(FavoritesRepository(another).list(afterDelete).isEmpty())
        assertTrue(TimetableRepository(another, prefs).list(afterDelete).isEmpty())
        assertTrue(prefs.all.isEmpty())
    }
}

