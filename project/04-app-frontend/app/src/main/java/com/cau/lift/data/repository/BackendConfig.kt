package com.cau.lift.data.repository

import java.net.URI
import java.security.MessageDigest

object BackendConfig {
    /** adb reverse tcp:8000 tcp:8000 */
    const val BASE_URL = "http://127.0.0.1:8000"

    // IP만 입력하면 로컬 시연 서버의 기본 포트, 도메인만 입력하면 HTTPS를 사용한다.
    fun normalize(input: String): String? {
        val raw = input.trim().removeSuffix("/")
        if (raw.isEmpty() || raw.length > 300) return null
        val value = when {
            "://" in raw -> raw
            raw.substringBefore(':').matches(Regex("[0-9.]+")) ->
                "http://" + raw + if (':' in raw) "" else ":8000"
            else -> "https://$raw"
        }
        val uri = runCatching { URI(value) }.getOrNull() ?: return null
        val host = uri.host?.lowercase() ?: return null
        if (uri.rawUserInfo != null || uri.rawQuery != null || uri.rawFragment != null ||
            !uri.rawPath.isNullOrEmpty() || uri.rawAuthority.endsWith(':') ||
            host.endsWith('.') || host.startsWith('[') || host.length > 253) return null
        val port = uri.port
        if (port != -1 && port !in 1..65535) return null
        val scheme = uri.scheme?.lowercase() ?: return null
        if (scheme != "https" && !(scheme == "http" && localIp(host))) return null
        return "$scheme://$host" + when {
            port == -1 || (scheme == "https" && port == 443) || (scheme == "http" && port == 80) -> ""
            else -> ":$port"
        }
    }

    private fun localIp(host: String): Boolean {
        val parts = host.split('.')
        if (parts.size != 4) return false
        val n = parts.map {
            val byte = it.toIntOrNull() ?: return false
            if (byte !in 0..255 || byte.toString() != it) return false
            byte
        }
        return host == "127.0.0.1" || n[0] == 10 ||
            (n[0] == 172 && n[1] in 16..31) || (n[0] == 192 && n[1] == 168)
    }

    fun isLocalNetwork(origin: String): Boolean {
        val host = URI(origin).host
        return host != "127.0.0.1" && (localIp(host) || host.endsWith(".local"))
    }

    fun needsDemoConsent(origin: String) = origin != BASE_URL && origin.startsWith("http://")

    // 기존 USB 세션은 유지하고, 다른 서버의 토큰을 읽거나 덮어쓰지 않는다.
    fun sessionFile(origin: String): String {
        if (origin == BASE_URL) return "account-session"
        val digest = MessageDigest.getInstance("SHA-256").digest(origin.toByteArray())
        return "account-session-" + digest.joinToString("") { "%02x".format(it) }
    }
}
