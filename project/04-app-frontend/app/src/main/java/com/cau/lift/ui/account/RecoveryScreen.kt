package com.cau.lift.ui.account

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.PersistableBundle
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.cau.lift.ui.components.PrimaryActionButton
import com.cau.lift.viewmodel.AccountFormState
import com.cau.lift.viewmodel.RecoveryAction

@Composable
internal fun RecoveryScreen(
    form: AccountFormState,
    guest: Boolean,
    onReset: (String, String, String, String) -> Unit,
    onReplaceCode: (String) -> Unit,
    onClose: () -> Unit,
) {
    val issuedCode = form.issuedCode
    val resetting = form.recoveryAction == RecoveryAction.RESET_PASSWORD
    val showingPasswordReset = resetting && issuedCode == null
    BackHandler { if (!form.busy) onClose() }
    Surface {
        Column(
            modifier = Modifier.fillMaxSize().safeDrawingPadding().imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = if (showingPasswordReset) 20.dp else 24.dp),
            verticalArrangement = Arrangement.spacedBy(if (showingPasswordReset) 12.dp else 16.dp),
        ) {
            if (showingPasswordReset) {
                AccountHeader("비밀번호 찾기")
            } else {
                Text(
                    if (issuedCode != null) "복구 코드 저장" else "복구 코드 관리",
                    style = MaterialTheme.typography.headlineSmall,
                )
            }
            if (issuedCode != null) {
                form.message?.let { Text(it) }
                IssuedRecoveryCode(issuedCode)
                PrimaryActionButton(
                    text = if (guest) "저장했어요 · 로그인으로" else "저장했어요 · 즐겨찾기로",
                    onClick = onClose, enabled = !form.busy, modifier = Modifier.fillMaxWidth(),
                )
            } else {
                var username by remember { mutableStateOf(form.username) }
                var recoveryCode by remember { mutableStateOf("") }
                var password by remember { mutableStateOf("") }
                var confirmation by remember { mutableStateOf("") }
                if (resetting) {
                    val fieldShape = RoundedCornerShape(14.dp)
                    Text(
                        text = "가입할 때 또는 즐겨찾기에서 발급받은 복구 코드로 새 비밀번호를 설정하세요.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = username, onValueChange = { username = it },
                        label = { Text("아이디") }, singleLine = true,
                        shape = fieldShape,
                        enabled = !form.busy, modifier = Modifier.fillMaxWidth(),
                    )
                    SecretField("복구 코드", recoveryCode, !form.busy, shape = fieldShape) { recoveryCode = it }
                    SecretField("새 비밀번호 (8~128자)", password, !form.busy, shape = fieldShape) { password = it }
                    SecretField("새 비밀번호 확인", confirmation, !form.busy, shape = fieldShape) { confirmation = it }
                } else {
                    Text("현재 비밀번호를 입력하면 새 복구 코드가 발급됩니다. 발급과 동시에 이전 코드는 만료됩니다.")
                    SecretField("현재 비밀번호", password, !form.busy) { password = it }
                }
                form.message?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                PrimaryActionButton(
                    text = if (form.busy) "처리 중…" else if (resetting) "비밀번호 재설정" else "새 복구 코드 발급",
                    onClick = {
                        if (resetting) onReset(username, recoveryCode, password, confirmation)
                        else onReplaceCode(password)
                    },
                    enabled = !form.busy, modifier = Modifier.fillMaxWidth(),
                )
                TextButton(
                    onClick = onClose,
                    enabled = !form.busy,
                    modifier = if (showingPasswordReset) Modifier.align(Alignment.CenterHorizontally) else Modifier,
                ) {
                    Text(if (guest) "로그인으로 돌아가기" else "즐겨찾기로 돌아가기")
                }
            }
        }
    }
}

@Composable
private fun SecretField(
    label: String,
    value: String,
    enabled: Boolean,
    shape: Shape = OutlinedTextFieldDefaults.shape,
    onChange: (String) -> Unit,
) {
    OutlinedTextField(
        value = value, onValueChange = onChange, label = { Text(label) },
        singleLine = true, enabled = enabled, modifier = Modifier.fillMaxWidth(),
        shape = shape,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        visualTransformation = PasswordVisualTransformation(),
    )
}

@Composable
private fun IssuedRecoveryCode(code: String) {
    val context = LocalContext.current
    var copied by remember(code) { mutableStateOf(false) }
    Text("이 코드는 한 번만 표시됩니다. 비밀번호를 잊었을 때 사용할 수 있도록 비밀번호 관리자 등 안전한 곳에 보관하세요.")
    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceVariant) {
        Text(code, modifier = Modifier.fillMaxWidth().padding(16.dp),
            style = MaterialTheme.typography.titleMedium.copy(fontFamily = FontFamily.Monospace))
    }
    TextButton(onClick = {
        val clip = ClipData.newPlainText("L-Bay 복구 코드", code)
        // API 26에서도 신규 기기와 같은 민감 정보 표시 키를 사용한다.
        clip.description.extras = PersistableBundle().apply { putBoolean("android.content.extra.IS_SENSITIVE", true) }
        (context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(clip)
        copied = true
    }) { Text(if (copied) "복사됨" else "코드 복사") }
}
