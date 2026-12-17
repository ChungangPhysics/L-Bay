package com.cau.lift.viewmodel

import android.content.SharedPreferences
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cau.lift.data.repository.BackendConfig
import com.cau.lift.data.repository.HttpElevatorRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

internal data class ServerDraft(
    val input: String,
    val checking: Boolean = false,
    val count: Int? = null,
    val error: String? = null,
    val offline: Boolean = false,
) {
    val origin = BackendConfig.normalize(input)
    val canSave = !checking && (offline || (origin != null && (origin == BackendConfig.BASE_URL || count != null)))
}

internal class ServerSettingsViewModel(private val preferences: SharedPreferences) : ViewModel() {
    val offline = preferences.getBoolean("offline", false)
    val active = preferences.getString("origin", null)?.let(BackendConfig::normalize)
        ?: BackendConfig.BASE_URL
    private val mutableDraft = MutableStateFlow<ServerDraft?>(null)
    val draft = mutableDraft.asStateFlow()
    private var probe: Job? = null

    fun open() {
        mutableDraft.value = ServerDraft(active, offline = offline)
    }

    fun selectOffline(selected: Boolean) {
        val value = draft.value ?: return
        if (value.offline == selected) return
        probe?.cancel()
        mutableDraft.value = ServerDraft(value.input, offline = selected)
    }

    fun hasChanges(value: ServerDraft) = value.offline != offline ||
        (!value.offline && value.origin != active)

    fun dismiss() {
        probe?.cancel()
        mutableDraft.value = null
    }

    fun edit(input: String) {
        probe?.cancel()
        mutableDraft.value = ServerDraft(input)
    }

    fun permissionDenied() {
        val value = draft.value ?: return
        if (value.offline) return
        mutableDraft.value = ServerDraft(value.input,
            error = "내부망에 연결하려면 앱 권한에서 주변 기기 접근을 허용하세요. USB 기본 연결은 그대로 사용할 수 있습니다.")
    }

    fun checkConnection() {
        val value = draft.value ?: return
        val origin = value.origin ?: return
        if (value.checking || value.offline) return
        mutableDraft.value = ServerDraft(value.input, checking = true)
        probe = viewModelScope.launch {
            try {
                // 별도 세션에서 로그인 없이 실제 운행 조회와 동일한 응답을 검증한다.
                val count = HttpElevatorRepository(origin = origin).testConnection()
                mutableDraft.value = ServerDraft(value.input, count = count)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                mutableDraft.value = ServerDraft(value.input,
                    error = "모의 운행 정보를 받지 못했습니다. 주소와 서버 상태를 확인하세요.")
            }
        }
    }

    fun save(): Boolean {
        val value = draft.value ?: return false
        if (!value.canSave || !hasChanges(value)) return false
        val editor = preferences.edit().putBoolean("offline", value.offline)
        if (!value.offline) editor.putString("origin", checkNotNull(value.origin))
        editor.apply()
        dismiss()
        return true
    }
}
