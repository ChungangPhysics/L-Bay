package com.cau.lift

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.cau.lift.data.repository.AccountRepository
import com.cau.lift.data.repository.BackendConfig
import com.cau.lift.data.repository.EncryptedTokenStore
import com.cau.lift.data.repository.SessionPhase
import com.cau.lift.data.repository.parseElevators
import com.cau.lift.viewmodel.ServerSettingsViewModel
import java.util.UUID
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ServerDemoTest {
    private val context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test fun httpConsentIsLimitedToOneSessionAndOneServer() = runBlocking {
        fun account(port: Int) = AccountRepository(
            EncryptedTokenStore(context, "http://127.0.0.1:$port"))
        val first = account(18001)
        first.restoreSession()
        assertFalse(first.accountsEnabled)
        assertEquals(SessionPhase.SIGNED_OUT, first.session.value.phase)
        first.allowDemoLogin()
        assertTrue(first.accountsEnabled)
        assertFalse(account(18002).accountsEnabled)
        assertFalse(account(18001).accountsEnabled)
        first.cancelDemoLogin()
        assertFalse(first.accountsEnabled)
        first.allowDemoLogin()
        first.invalidateSession()
        assertFalse(first.accountsEnabled)
        assertNull(first.accessToken())
    }

    @Test fun cancellingOrEditingDoesNotReplaceTheActiveOrigin() {
        val name = "test-server-" + UUID.randomUUID()
        val prefs = context.getSharedPreferences(name, Context.MODE_PRIVATE)
        try {
            prefs.edit().putString("origin", "https://demo.example.org").apply()
            val settings = ServerSettingsViewModel(prefs)
            settings.open()
            settings.edit("192.168.0.2:8000")
            assertFalse(settings.save())
            settings.dismiss()
            assertEquals("https://demo.example.org", ServerSettingsViewModel(prefs).active)
            settings.open()
            settings.edit(BackendConfig.BASE_URL)
            assertTrue(settings.save())
            assertEquals(BackendConfig.BASE_URL, ServerSettingsViewModel(prefs).active)
        } finally {
            context.deleteSharedPreferences(name)
        }
    }

    @Test fun switchingModesPreservesTheLastVerifiedServerAndCancelsEdits() {
        val name = "test-mode-" + UUID.randomUUID()
        val prefs = context.getSharedPreferences(name, Context.MODE_PRIVATE)
        try {
            val address = "http://192.168.0.8:8000"
            prefs.edit().putString("origin", address).apply()
            val settings = ServerSettingsViewModel(prefs)
            assertFalse(settings.offline)
            settings.open()
            settings.edit("invalid")
            settings.selectOffline(true)
            assertTrue(settings.save())
            val offline = ServerSettingsViewModel(prefs)
            assertTrue(offline.offline)
            assertEquals(address, offline.active)
            offline.open()
            offline.selectOffline(false)
            offline.edit("10.0.2.2:8000")
            assertFalse(offline.save())
            offline.dismiss()
            assertTrue(ServerSettingsViewModel(prefs).offline)
            offline.open()
            offline.selectOffline(false)
            offline.edit(BackendConfig.BASE_URL)
            assertTrue(offline.save())
            assertFalse(ServerSettingsViewModel(prefs).offline)
        } finally {
            context.deleteSharedPreferences(name)
        }
    }

    @Test fun parseWeightAndKeepItUnknownForLegacyServers() {
        fun car(extra: String) = parseElevators("""
            {"buildingId":"cau-310","source":"simulation","simulated":true,"elevators":[
              {"id":"mock-elevator-2","currentFloor":-6,"direction":"IDLE","doorStatus":"OPEN",
               "operationStatus":"NORMAL","destinationFloors":[-3],"servedFloors":[-6,-3],
               "observedAtMillis":1234,"loadPercent":45$extra}]}
        """).single()
        val current = car(""","loadKg":675,"ratedLoadKg":1500""")
        assertEquals(45, current.loadPercent)
        assertEquals(675, current.loadKg)
        assertEquals(1500, current.ratedLoadKg)
        val old = car("")
        assertEquals(45, old.loadPercent)
        assertNull(old.loadKg)
        assertNull(old.ratedLoadKg)
        assertNull(car(""","loadKg":-1""").loadKg)
    }

    @Test fun probeRejectsEmptyOrNonSimulationResponses() {
        val empty = """{"buildingId":"cau-310","source":"simulation","simulated":true,"elevators":[]}"""
        assertTrue(runCatching { parseElevators(empty) }.isFailure)
        val other = """{"buildingId":"cau-310","source":"other","simulated":false,"elevators":[{}]}"""
        assertTrue(runCatching { parseElevators(other) }.exceptionOrNull() is IllegalArgumentException)
    }
}
