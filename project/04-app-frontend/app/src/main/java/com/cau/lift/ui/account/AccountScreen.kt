package com.cau.lift.ui.account

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import com.cau.lift.ui.components.PrimaryActionButton
import com.cau.lift.ui.components.SupportEmailButton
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.cau.lift.viewmodel.AccountFormState
import com.cau.lift.data.model.validateRegistration

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AccountScreen(
    form: AccountFormState,
    onSubmit: (String, String) -> Unit,
    onRegistration: (Boolean) -> Unit,
    onBackToApp: () -> Unit,
    onFindPassword: (String) -> Unit,
    onRetrySession: (() -> Unit)? = null,
    server: String? = null,
    offlineDemo: Boolean = false,
) {
    var username by remember(form.registering, form.username) { mutableStateOf(form.username) }
    // 비밀번호는 saved state 및 ViewModel에 보관하지 않는다.
    var password by remember(form.registering) { mutableStateOf("") }
    var confirmation by remember(form.registering) { mutableStateOf("") }
    var registrationAttempted by remember(form.registering) { mutableStateOf(false) }
    // Display the same validation used on submission while the user types.
    val passwordError = if (form.registering) livePasswordError(password, registrationAttempted) else null
    val confirmationError = when {
        !form.registering -> null
        confirmation.isEmpty() -> "비밀번호 확인을 입력해 주세요."
        confirmation != password -> "비밀번호가 일치하지 않습니다."
        else -> null
    }
    BackHandler {
        if (!form.busy) {
            if (form.registering) onRegistration(false) else onBackToApp()
        }
    }
    Surface(color = MaterialTheme.colorScheme.surface) {
        Column(Modifier.fillMaxSize().safeDrawingPadding().imePadding()) {
            Column(
                modifier = Modifier.weight(1f).fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                AccountHeader(if (form.registering) "회원가입" else "로그인")
                if (offlineDemo) {
                    Text("오프라인 계정 · 이 기기에만 저장됩니다.", style = MaterialTheme.typography.bodySmall)
                } else if (server != null) {
                    Text("접속 서버  $server", style = MaterialTheme.typography.bodySmall)
                    if (server.startsWith("http://")) {
                        Text("HTTP 평문 전송 · 테스트 계정만 사용하세요.", color = MaterialTheme.colorScheme.error)
                    }
                } else {
                    Text("서버 계정 · USB 기본 연결", style = MaterialTheme.typography.bodySmall)
                }
                OutlinedTextField(
                    value = username, onValueChange = { username = it },
                    label = { Text("아이디") }, singleLine = true,
                    shape = RoundedCornerShape(14.dp),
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
                    shape = RoundedCornerShape(14.dp),
                    isError = passwordError != null,
                    supportingText = if (form.registering) {
                        {
                            Column {
                                Text("8~128자")
                                passwordError?.let { Text(it) }
                            }
                        }
                    } else null,
                    enabled = !form.busy, modifier = Modifier.fillMaxWidth(),
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password,
                        imeAction = if (form.registering) ImeAction.Next else ImeAction.Done),
                )
                if (form.registering) {
                    val error = confirmationError.takeIf { registrationAttempted || confirmation.isNotEmpty() }
                    OutlinedTextField(
                        value = confirmation, onValueChange = { confirmation = it },
                        label = { Text("비밀번호 확인") }, singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        isError = error != null,
                        supportingText = error?.let { { Text(it) } },
                        enabled = !form.busy, modifier = Modifier.fillMaxWidth(),
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                    )
                }
                form.message?.let { Text(it) }
                PrimaryActionButton(
                    text = if (form.busy) "처리 중…" else if (form.registering) "가입하기" else "로그인",
                    onClick = {
                        registrationAttempted = form.registering
                        if (confirmationError == null) onSubmit(username, password)
                    },
                    enabled = !form.busy,
                    modifier = Modifier.fillMaxWidth(),
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                ) {
                    TextButton(onClick = { onRegistration(!form.registering) }, enabled = !form.busy) {
                        Text(if (form.registering) "로그인으로 돌아가기" else "회원가입")
                    }
                    if (!form.registering && !offlineDemo) {
                        TextButton(onClick = { onFindPassword(username) }, enabled = !form.busy) { Text("비밀번호 찾기") }
                    }
                }
                if (onRetrySession != null) {
                    TextButton(onClick = onRetrySession, enabled = !form.busy) { Text("기존 계정 연결 다시 시도") }
                }
                TextButton(
                    onClick = onBackToApp,
                    enabled = !form.busy,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                ) { Text("로그인 없이 돌아가기") }
            }
            if (!form.registering) {
                SupportEmailButton(Modifier.align(Alignment.CenterHorizontally).padding(bottom = 8.dp))
            }
        }
    }
}


private fun livePasswordError(password: String, registrationAttempted: Boolean): String? =
    if (password.isNotEmpty() || registrationAttempted) validateRegistration("", password).password else null
