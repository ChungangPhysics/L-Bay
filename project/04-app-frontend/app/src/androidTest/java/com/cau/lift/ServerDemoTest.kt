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

    @Test fun probeRejectsEmptyOrNonSimulationResponses() {
        val empty = """{"buildingId":"cau-310","source":"simulation","simulated":true,"elevators":[]}"""
        assertTrue(runCatching { parseElevators(empty) }.isFailure)
        val other = """{"buildingId":"cau-310","source":"other","simulated":false,"elevators":[{}]}"""
        assertTrue(runCatching { parseElevators(other) }.exceptionOrNull() is IllegalArgumentException)
    }
}
