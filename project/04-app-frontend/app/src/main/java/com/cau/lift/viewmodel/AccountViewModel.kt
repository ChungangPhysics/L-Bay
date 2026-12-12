package com.cau.lift.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cau.lift.data.repository.AccountRepository
import com.cau.lift.data.repository.AccountRequestException
import com.cau.lift.data.model.validateRegistration
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.IOException

enum class RecoveryAction { RESET_PASSWORD, REPLACE_CODE }

data class AccountFormState(
    val registering: Boolean = false,
    val username: String = "",
    val busy: Boolean = false,
    val message: String? = null,
    val usernameError: String? = null,
    val passwordError: String? = null,
    val recoveryAction: RecoveryAction? = null,
    val issuedCode: String? = null,
)

class AccountViewModel(val repository: AccountRepository) : ViewModel() {
    val session = repository.session
    private val mutableForm = MutableStateFlow(AccountFormState())
    val form = mutableForm.asStateFlow()
    init { retrySession() }

    fun showRegistration(show: Boolean) {
        if (!form.value.busy) mutableForm.value = AccountFormState(registering = show, username = form.value.username)
    }

    fun openRecovery(action: RecoveryAction, username: String = "") {
        if (!form.value.busy) mutableForm.value = AccountFormState(recoveryAction = action, username = username)
    }

    fun closeRecovery() {
        if (form.value.busy) return
        val state = form.value
        mutableForm.value = AccountFormState(username = state.username,
            message = state.message.takeIf { state.issuedCode != null })
    }

    fun resetPassword(username: String, code: String, newPassword: String, confirmation: String) {
        if (form.value.busy) return
        val name = username.trim()
        val errors = validateRegistration(name, newPassword)
        val compactCode = code.filterNot { it == '-' || it == ' ' }
        val error = when {
            errors.username != null -> errors.username
            !compactCode.matches(Regex("[a-fA-F0-9]{32}")) -> "32자리 복구 코드를 입력해 주세요."
            errors.password != null -> errors.password
            newPassword != confirmation -> "새 비밀번호가 서로 다릅니다."
            else -> null
        }
        if (error != null) {
            mutableForm.value = form.value.copy(message = error)
            return
        }
        submit {
            val nextCode = repository.resetPassword(name, compactCode, newPassword)
            mutableForm.value = form.value.copy(username = name, issuedCode = nextCode,
                message = "비밀번호를 변경했습니다. 새 비밀번호로 로그인해 주세요.")
        }
    }

    fun replaceRecoveryCode(password: String) {
        if (password.isEmpty()) {
            mutableForm.value = form.value.copy(message = "현재 비밀번호를 입력해 주세요.")
            return
        }
        submit {
            val nextCode = repository.replaceRecoveryCode(password)
            mutableForm.value = form.value.copy(issuedCode = nextCode, message = "복구 코드를 발급했습니다.")
        }
    }

    fun retrySession() = submit { repository.restoreSession() }

    fun authenticate(username: String, password: String) {
        if (form.value.busy) return
        val registering = form.value.registering
        if (!validateInput(username, password, registering)) return
        submit {
            if (registering) {
                val recoveryCode = repository.register(username.trim(), password)
                mutableForm.value = form.value.copy(registering = false, username = username.trim(),
                    issuedCode = recoveryCode, message = "가입이 완료되었습니다. 로그인해 주세요.")
            } else {
                repository.login(username.trim(), password)
            }
        }
    }

    private fun validateInput(username: String, password: String, registering: Boolean): Boolean {
        if (registering) {
            val errors = validateRegistration(username, password)
            mutableForm.value = form.value.copy(usernameError = errors.username,
                passwordError = errors.password, message = null)
            return !errors.hasErrors
        } else if (username.isBlank() || password.isBlank()) {
            mutableForm.value = form.value.copy(message = "아이디와 비밀번호를 입력해 주세요.")
            return false
        }
        return true
    }

    fun logout() = submit { repository.logout() }

    private fun submit(action: suspend () -> Unit) {
        if (form.value.busy) return
        mutableForm.value = form.value.copy(busy = true, message = null)
        viewModelScope.launch {
            try {
                action()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: AccountRequestException) {
                if (form.value.registering && error.statusCode == 409) {
                    mutableForm.value = form.value.copy(usernameError = "이미 사용 중인 아이디입니다.",
                        message = null)
                } else {
                    mutableForm.value = form.value.copy(message = when (error.statusCode) {
                        400, 422 -> if (form.value.recoveryAction == RecoveryAction.RESET_PASSWORD)
                            "아이디와 복구 코드를 확인해 주세요. 가장 최근에 발급된 코드만 사용할 수 있습니다."
                            else "입력 형식을 확인해 주세요."
                        403 -> if (form.value.recoveryAction == RecoveryAction.REPLACE_CODE)
                            "현재 비밀번호가 올바르지 않습니다." else "요청 권한을 확인해 주세요."
                        429 -> "요청이 너무 많습니다. 잠시 후 다시 시도해 주세요."
                        409 -> "이미 사용 중인 아이디입니다."
                        401 -> "아이디 또는 비밀번호가 올바르지 않거나 인증이 만료되었습니다."
                        else -> "서버 요청을 처리하지 못했습니다. 잠시 후 다시 시도해 주세요."
                    })
                }
            } catch (_: IOException) {
                mutableForm.value = form.value.copy(message = "서버에 연결할 수 없습니다. 다시 시도해 주세요.")
            } catch (_: Exception) {
                mutableForm.value = form.value.copy(message = "응답 또는 보안 저장소를 확인할 수 없습니다. 다시 시도해 주세요.")
            } finally {
                mutableForm.value = form.value.copy(busy = false)
            }
        }
    }
}
