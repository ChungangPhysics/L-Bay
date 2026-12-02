package com.cau.lift.data.model

data class RegistrationErrors(val username: String? = null, val password: String? = null) {
    val hasErrors: Boolean get() = username != null || password != null
}

fun validateRegistration(username: String, password: String): RegistrationErrors {
    val usernameError = when {
        username.length < 3 -> "아이디는 3자 이상이어야 합니다"
        username.length > 32 -> "아이디는 32자 이하여야 합니다"
        !username.matches(Regex("[A-Za-z0-9_.-]+")) ->
            "아이디는 영문, 숫자, _, ., -만 사용할 수 있습니다"
        else -> null
    }
    val passwordLength = password.codePointCount(0, password.length)
    val passwordError = when {
        passwordLength < 8 -> "비밀번호는 8자 이상이어야 합니다"
        passwordLength > 128 -> "비밀번호는 128자 이하여야 합니다"
        else -> null
    }
    return RegistrationErrors(usernameError, passwordError)
}
