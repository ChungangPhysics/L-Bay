package com.cau.lift.data.repository

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject

enum class SessionPhase { CHECKING, SIGNED_OUT, SIGNED_IN, RETRY }
data class AccountSession(val phase: SessionPhase, val username: String? = null,
    val sessionId: String? = null)
class AccountRequestException(val statusCode: Int, val error: JSONObject? = null) : IOException("계정 요청 실패: HTTP $statusCode")

class AccountRepository(
    private val tokenStore: EncryptedTokenStore,
    val offlineDemo: Boolean = false,
) {
    private val demoAccounts = if (offlineDemo) OfflineDemoAccounts(tokenStore.localAccountsStore()) else null
    private var demoData: OfflineDemoAccounts.Data? = null

    @Synchronized
    internal fun <T : Any> withDemoData(expectedToken: String, action: (OfflineDemoAccounts.Data) -> T): T? {
        if (!offlineDemo) return null
        if (token != expectedToken) throw CancellationException("계정이 변경되었습니다.")
        return checkNotNull(demoAccounts).transact(checkNotNull(demoData), action)
    }

    val origin = tokenStore.origin
    val isHttpDemo = BackendConfig.needsDemoConsent(origin)
    @Volatile private var demoConsent = false
    val accountsEnabled get() = !isHttpDemo || demoConsent

    // 사용자 지정 HTTP는 현재 서버의 데모 로그인 동안에만 허용한다.
    fun allowDemoLogin() {
        check(isHttpDemo && BackendConfig.normalize(origin) == origin)
        demoConsent = true
    }

    fun cancelDemoLogin() {
        if (isHttpDemo && token == null) demoConsent = false
    }
    private val mutableSession = MutableStateFlow(AccountSession(SessionPhase.CHECKING))
    val session = mutableSession.asStateFlow()
    @Volatile private var token: String? = null
    fun accessToken(): String? = token

    suspend fun restoreSession() = withContext(Dispatchers.IO) {
        if (offlineDemo) {
            if (token == null) mutableSession.value = AccountSession(SessionPhase.SIGNED_OUT)
            return@withContext
        }
        mutableSession.value = AccountSession(SessionPhase.CHECKING)
        try {
            if (!isHttpDemo && token == null) token = tokenStore.read()
            if (token.isNullOrBlank()) {
                mutableSession.value = AccountSession(SessionPhase.SIGNED_OUT)
            } else {
                mutableSession.value = AccountSession(SessionPhase.SIGNED_IN,
                    fetchUsername(token), java.util.UUID.randomUUID().toString())
            }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: AccountRequestException) {
            if (error.statusCode == 401) invalidateSession()
            else mutableSession.value = AccountSession(SessionPhase.RETRY)
        } catch (_: IOException) {
            // 연결 실패 시 저장된 세션을 삭제하지 않는다.
            mutableSession.value = AccountSession(SessionPhase.RETRY)
        } catch (_: Exception) {
            // 파싱·저장소 오류도 로그인 성공으로 취급하지 않는다.
            mutableSession.value = AccountSession(SessionPhase.RETRY)
        }
    }

    suspend fun register(username: String, password: String) = withContext(Dispatchers.IO) {
        if (demoAccounts != null) {
            demoAccounts.register(username, password)
            return@withContext null
        }
        request("/api/v1/auth/register", "POST", credentials(username, password))
            .optString("recoveryCode").takeIf { it.isNotBlank() }
    }

    suspend fun resetPassword(username: String, recoveryCode: String, newPassword: String) = withContext(Dispatchers.IO) {
        val body = JSONObject().put("username", username).put("recoveryCode", recoveryCode)
            .put("newPassword", newPassword)
        request("/api/v1/auth/password-reset", "POST", body).getString("recoveryCode")
    }

    suspend fun replaceRecoveryCode(password: String): String {
        val bearer = accessToken() ?: throw AccountRequestException(401)
        val result = authenticatedRequest("/api/v1/auth/recovery-code", "POST", bearer,
            JSONObject().put("password", password))
        if (bearer != accessToken()) throw CancellationException("세션이 변경되었습니다.")
        return result.getString("recoveryCode")
    }

    suspend fun login(username: String, password: String) = withContext(Dispatchers.IO) {
        if (demoAccounts != null) {
            val data = demoAccounts.authenticate(username, password)
            synchronized(this@AccountRepository) {
                demoData = data
                token = java.util.UUID.randomUUID().toString()
                mutableSession.value = AccountSession(SessionPhase.SIGNED_IN, username,
                    java.util.UUID.randomUUID().toString())
            }
            return@withContext
        }
        val response = request("/api/v1/auth/login", "POST", credentials(username, password))
        val newToken = response.getString("accessToken").also { require(it.isNotBlank()) }
        // /me 확인까지 성공해야 홈 접근을 허용한다.
        val confirmedUsername = fetchUsername(newToken)
        synchronized(this@AccountRepository) {
            if (isHttpDemo) check(demoConsent) else tokenStore.write(newToken)
            token = newToken
            mutableSession.value = AccountSession(SessionPhase.SIGNED_IN, confirmedUsername,
                java.util.UUID.randomUUID().toString())
        }
    }

    suspend fun logout() = withContext(Dispatchers.IO) {
        if (offlineDemo) return@withContext invalidateSession()
        try {
            request("/api/v1/auth/logout", "POST", bearer = token)
        } catch (error: AccountRequestException) {
            if (error.statusCode != 401) throw error
        }
        invalidateSession()
    }

    @Synchronized
    fun invalidateSession() {
        token = null
        demoData = null
        if (isHttpDemo) demoConsent = false else if (!offlineDemo) tokenStore.clear()
        mutableSession.value = AccountSession(SessionPhase.SIGNED_OUT)
    }

    @Synchronized
    private fun invalidateIfCurrent(expectedToken: String) {
        if (token == expectedToken) invalidateSession()
    }

    suspend fun authenticatedRequest(path: String, method: String, expectedToken: String,
        body: JSONObject? = null): JSONObject = withContext(Dispatchers.IO) {
        if (token != expectedToken) throw CancellationException("세션이 변경되었습니다.")
        request(path, method, body, expectedToken)
    }

    private fun credentials(username: String, password: String) = JSONObject()
        .put("username", username).put("password", password)

    private fun fetchUsername(bearer: String?): String =
        request("/api/v1/me", "GET", bearer = bearer).getJSONObject("user").getString("username")

    private fun request(path: String, method: String, body: JSONObject? = null,
        bearer: String? = null): JSONObject {
        check(!offlineDemo && accountsEnabled)
        val connection = URL(tokenStore.origin + path).openConnection() as HttpURLConnection
        try {
            connection.requestMethod = method
            connection.connectTimeout = 5_000
            connection.readTimeout = 5_000
            connection.instanceFollowRedirects = false
            connection.useCaches = false
            connection.setRequestProperty("Accept", "application/json")
            bearer?.let { connection.setRequestProperty("Authorization", "Bearer $it") }
            if (body != null) {
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            }
            val code = connection.responseCode
            if (code !in 200..299) {
                if (code == 401 && bearer != null) invalidateIfCurrent(bearer)
                val error = if (code == 409) try {
                    connection.errorStream?.bufferedReader(Charsets.UTF_8)?.use {
                        JSONObject(it.readText()).optJSONObject("error")
                    }
                } catch (_: org.json.JSONException) {
                    null
                } else null
                throw AccountRequestException(code, error)
            }
            if (code == 204) return JSONObject()
            val text = connection.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            return if (text.isBlank()) JSONObject() else JSONObject(text)
        } finally {
            connection.disconnect()
        }
    }
}

