package com.cau.lift

import com.cau.lift.data.repository.BackendConfig
import com.cau.lift.viewmodel.ServerDraft
import org.junit.Assert.*
import org.junit.Test

class ServerSettingsTest {
    @Test fun usbDefaultAndPrivateAddresses() {
        assertEquals(BackendConfig.BASE_URL, BackendConfig.normalize(" 127.0.0.1 "))
        assertEquals("http://10.0.2.2:8001", BackendConfig.normalize("10.0.2.2:8001"))
        assertEquals("http://192.168.0.5:8000", BackendConfig.normalize("192.168.0.5"))
        assertEquals("http://172.31.9.7", BackendConfig.normalize("http://172.31.9.7:80/"))
    }

    @Test fun hostedUrlsUseHttps() {
        assertEquals("https://demo.example.org", BackendConfig.normalize("Demo.Example.org"))
        assertEquals("https://demo.example.org", BackendConfig.normalize("HTTPS://Demo.Example.org:443/"))
        assertEquals("https://demo.example.org:8443", BackendConfig.normalize("demo.example.org:8443"))
    }

    @Test fun invalidAddressesAndPublicCleartextAreRejected() {
        listOf("", "  ", "file:///tmp/data", "ftp://demo.example.org", "http://demo.example.org",
            "http://8.8.8.8:8000", "172.32.1.1", "192.168.2.255:0", "127.0.0.1:65536",
            "192.168.1.1:-1", "10.1.1.1:", "10.0.0.001", "10.1.1.999", "10.1.1",
            "https://demo.example.org/api", "https://demo.example.org?a=b", "https://user@demo.example.org",
            "https://example.org#id", "https://no spaces.org").forEach {
                assertNull(it, BackendConfig.normalize(it))
            }
    }

    @Test fun requestLanPermissionOnlyForLocalNetwork() {
        assertFalse(BackendConfig.isLocalNetwork(BackendConfig.BASE_URL))
        assertFalse(BackendConfig.isLocalNetwork("http://127.0.0.1:8001"))
        assertFalse(BackendConfig.isLocalNetwork("https://demo.example.org"))
        assertTrue(BackendConfig.isLocalNetwork("http://10.0.2.2:8001"))
        assertTrue(BackendConfig.isLocalNetwork("https://192.168.1.7"))
        assertTrue(BackendConfig.isLocalNetwork("https://lift.local"))
    }

    @Test fun consentOnlyAppliesToAdditionalHttpServers() {
        assertFalse(BackendConfig.needsDemoConsent(BackendConfig.BASE_URL))
        assertFalse(BackendConfig.needsDemoConsent("https://demo.example.org"))
        assertTrue(BackendConfig.needsDemoConsent("http://192.168.0.10:8000"))
        assertTrue(BackendConfig.needsDemoConsent("http://127.0.0.1:8001"))
    }

    @Test fun loginStorageIsSeparatedByOrigin() {
        assertEquals("account-session", BackendConfig.sessionFile(BackendConfig.BASE_URL))
        val files = listOf(BackendConfig.BASE_URL, "https://demo.example.org",
            "https://demo.example.org:8443", "https://other.example.org").map(BackendConfig::sessionFile)
        assertEquals(files.size, files.distinct().size)
    }

    @Test fun offlineModeWorksWithoutAnAddressOrSuccessfulProbe() {
        assertTrue(ServerDraft("", offline = true).canSave)
        assertTrue(ServerDraft("bad address", offline = true).canSave)
        assertFalse(ServerDraft("", offline = false).canSave)
    }

    @Test fun saveRequiresSuccessfulTestExceptUsbFallback() {
        val custom = "10.0.2.2:8000"
        assertFalse(ServerDraft(custom).canSave)
        assertFalse(ServerDraft(custom, checking = true).canSave)
        assertFalse(ServerDraft(custom, error = "연결 실패").canSave)
        assertTrue(ServerDraft(custom, count = 12).canSave)
        assertTrue(ServerDraft(BackendConfig.BASE_URL).canSave)
        assertFalse(ServerDraft("invalid address", count = 12).canSave)
    }
}
