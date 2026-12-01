package com.cau.lift.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cau.lift.data.model.Favorite
import com.cau.lift.data.model.isValidFavoriteLabel
import com.cau.lift.data.repository.AccountRepository
import com.cau.lift.data.repository.AccountRequestException
import com.cau.lift.data.repository.FavoritesRepository
import com.cau.lift.data.repository.SessionPhase
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

data class FavoritesState(
    val sessionId: String? = null,
    val items: List<Favorite> = emptyList(),
    val loaded: Boolean = false,
    val loading: Boolean = false,
    val busy: Boolean = false,
    val error: String? = null,
)

class FavoritesViewModel(private val account: AccountRepository) : ViewModel() {
    private val repository = FavoritesRepository(account)
    private val mutableState = MutableStateFlow(FavoritesState())
    val state = mutableState.asStateFlow()
    private var sessionGeneration = 0L
    private var operation: Job? = null

    init {
        viewModelScope.launch {
            account.session.collect { session ->
                sessionGeneration++
                operation?.cancel()
                operation = null
                mutableState.value = FavoritesState(sessionId = session.sessionId)
                if (session.phase == SessionPhase.SIGNED_IN) refresh()
            }
        }
    }

    // Compose가 세션 변경을 먼저 관찰해도 이전 계정의 목록을 한 프레임도 노출하지 않는다.
    fun forCurrentSession(snapshot: FavoritesState): FavoritesState =
        if (account.session.value.phase == SessionPhase.SIGNED_IN &&
            snapshot.sessionId == account.session.value.sessionId) snapshot
        else FavoritesState(loading = true)

    fun refresh() = perform(loading = true) { token -> repository.list(token) }

    fun toggle(elevatorId: String) {
        if (!state.value.loaded) return
        perform { token ->
            if (state.value.items.any { it.elevatorId == elevatorId }) {
                repository.delete(token, elevatorId)
                state.value.items.filterNot { it.elevatorId == elevatorId }
            } else {
                state.value.items + repository.add(token, elevatorId)
            }
        }
    }

    fun updateLabel(elevatorId: String, label: String?) {
        if (state.value.loading || state.value.busy) return
        val memo = label?.takeIf { it.isNotEmpty() }
        if (memo != null && !isValidFavoriteLabel(memo)) {
            mutableState.value = state.value.copy(error = "메모는 40자 이내로 입력해 주세요. 비워서 저장하면 메모가 삭제됩니다.")
            return
        }
        perform { token ->
            val updated = repository.update(token, elevatorId, memo)
            state.value.items.map { if (it.elevatorId == elevatorId) updated else it }
        }
    }

    fun delete(elevatorId: String) = perform { token ->
        repository.delete(token, elevatorId)
        state.value.items.filterNot { it.elevatorId == elevatorId }
    }

    private fun perform(loading: Boolean = false, action: suspend (String) -> List<Favorite>) {
        if (state.value.loading || state.value.busy || account.session.value.phase != SessionPhase.SIGNED_IN) return
        val token = account.accessToken() ?: return
        val requestGeneration = sessionGeneration
        val requestSessionId = account.session.value.sessionId
        fun isCurrentRequest() = sessionGeneration == requestGeneration && account.accessToken() == token &&
            account.session.value.phase == SessionPhase.SIGNED_IN &&
            account.session.value.sessionId == requestSessionId
        mutableState.value = state.value.copy(loading = loading, busy = !loading, error = null)
        operation = viewModelScope.launch {
            try {
                val result = action(token)
                if (isCurrentRequest()) mutableState.value = state.value.copy(items = result, loaded = true)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                if (isCurrentRequest()) mutableState.value = state.value.copy(error = requestErrorMessage(error))
            } finally {
                if (isCurrentRequest()) mutableState.value = state.value.copy(loading = false, busy = false)
            }
        }
    }

    private fun requestErrorMessage(error: Exception): String = when {
        error is AccountRequestException && error.statusCode == 409 ->
            "이미 즐겨찾기에 등록된 호기입니다. 목록을 새로고침해 주세요."
        error is AccountRequestException && error.statusCode in listOf(400, 422) ->
            "메모 또는 호기 ID를 확인해 주세요."
        else -> "즐겨찾기 요청에 실패했습니다. 연결을 확인하고 다시 시도해 주세요."
    }
}
