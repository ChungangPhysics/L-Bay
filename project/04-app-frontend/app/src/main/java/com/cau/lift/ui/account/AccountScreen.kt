package com.cau.lift.ui.account

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import com.cau.lift.ui.components.PrimaryActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.cau.lift.viewmodel.AccountFormState

@Composable
fun AccountScreen(
    form: AccountFormState,
    onSubmit: (String, String) -> Unit,
    onRegistration: (Boolean) -> Unit,
    onBackToApp: () -> Unit,
    onRetrySession: (() -> Unit)? = null,
) {
    var username by remember(form.registering, form.username) { mutableStateOf(form.username) }
    // 비밀번호는 saved state 및 ViewModel에 보관하지 않는다.
    var password by remember(form.registering) { mutableStateOf("") }
    BackHandler {
        if (!form.busy) {
            if (form.registering) onRegistration(false) else onBackToApp()
        }
    }
    Surface {
        Column(
            modifier = Modifier.fillMaxSize().safeDrawingPadding().imePadding()
                .verticalScroll(rememberScrollState()).padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text("CAU lift", style = MaterialTheme.typography.headlineLarge)
            Text(if (form.registering) "회원가입" else "로그인",
                style = MaterialTheme.typography.headlineSmall)
            OutlinedTextField(
                value = username, onValueChange = { username = it },
                label = { Text("아이디") }, singleLine = true,
                isError = form.registering && form.usernameError != null,
                supportingText = if (form.registering) {
                    {
                        Column {
                            Text("3~32자 · 영문, 숫자, _, ., - 사용 가능")
                            form.usernameError?.let { Text(it) }
                        }
                    }
                } else null,
                enabled = !form.busy, modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = password, onValueChange = { password = it },
                label = { Text("비밀번호") }, singleLine = true,
                isError = form.registering && form.passwordError != null,
                supportingText = if (form.registering) {
                    {
                        Column {
                            Text("8~128자")
                            form.passwordError?.let { Text(it) }
                        }
                    }
                } else null,
                enabled = !form.busy, modifier = Modifier.fillMaxWidth(),
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
            )
            form.message?.let { Text(it) }
            PrimaryActionButton(
                text = if (form.busy) "처리 중…" else if (form.registering) "가입하기" else "로그인",
                onClick = { onSubmit(username, password) },
                enabled = !form.busy,
                modifier = Modifier.fillMaxWidth(),
            )
            TextButton(onClick = { onRegistration(!form.registering) }, enabled = !form.busy) {
                Text(if (form.registering) "로그인으로 돌아가기" else "회원가입")
            }
            if (onRetrySession != null) {
                TextButton(onClick = onRetrySession, enabled = !form.busy) { Text("기존 계정 연결 다시 시도") }
            }
            TextButton(onClick = onBackToApp, enabled = !form.busy) { Text("로그인 없이 돌아가기") }
        }
    }
}
