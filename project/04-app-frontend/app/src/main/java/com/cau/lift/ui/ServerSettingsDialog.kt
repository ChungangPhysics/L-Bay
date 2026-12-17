package com.cau.lift.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.cau.lift.data.repository.BackendConfig
import com.cau.lift.viewmodel.ServerSettingsViewModel

@Composable
internal fun ServerSettingsDialog(settings: ServerSettingsViewModel, onChanged: () -> Unit) {
    val draft = settings.draft.collectAsState().value ?: return
    val origin = draft.origin
    val focus = LocalFocusManager.current
    val context = LocalContext.current
    val requestNetwork = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { allowed ->
        if (allowed) settings.checkConnection() else settings.permissionDenied()
    }
    val colors = MaterialTheme.colorScheme
    val type = MaterialTheme.typography
    AlertDialog(
        onDismissRequest = settings::dismiss,
        title = { Text("서버 설정") },
        text = {
            Column(
                Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text("시뮬레이션 방식", style = type.labelLarge, color = colors.primary)
                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    listOf("서버 연결", "오프라인 데모").forEachIndexed { index, label ->
                        SegmentedButton(
                            selected = draft.offline == (index == 1),
                            shape = SegmentedButtonDefaults.itemShape(index, 2),
                            onClick = {
                                focus.clearFocus()
                                settings.selectOffline(index == 1)
                            },
                        ) { Text(label, style = type.labelMedium) }
                    }
                }
                if (draft.offline) {
                    Text("서버 없이 이 기기에서 엘리베이터 운행을 시뮬레이션합니다.",
                        style = type.bodyMedium)
                    Text("계정과 시간표, 즐겨찾기는 기기에 저장되며 서버와 동기화되지 않습니다.",
                        style = type.bodySmall, color = colors.onSurfaceVariant)
                    Text("서버 연결로 돌아가면 이전 주소를 다시 사용할 수 있습니다.",
                        style = type.bodySmall, color = colors.onSurfaceVariant)
                    return@Column
                }
                Text("모의 운행 서버에서 데이터를 받습니다. 계정과 시간표, 즐겨찾기는 서버별로 관리됩니다.",
                    style = type.bodySmall)
                OutlinedTextField(
                    value = draft.input,
                    onValueChange = settings::edit,
                    label = { Text("서버 주소") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    isError = origin == null && draft.input.isNotBlank(),
                    trailingIcon = {
                        if (draft.input.isNotEmpty()) {
                            TextButton(onClick = { settings.edit("") }) { Text("지우기") }
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    when {
                        origin == null -> "HTTPS 주소 또는 내부 IP와 포트를 입력하세요. 예) 192.168.0.5:8000"
                        origin == BackendConfig.BASE_URL -> "USB 기본 연결 · adb reverse 사용"
                        BackendConfig.needsDemoConsent(origin) -> "$origin\nHTTP 데모 로그인은 로그인할 때 별도로 허용합니다."
                        else -> "$origin\n신뢰하는 서버를 사용하세요. 로그인은 서버별로 분리됩니다."
                    },
                    style = type.bodySmall, color = colors.onSurfaceVariant,
                )
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    OutlinedButton(
                        onClick = {
                            focus.clearFocus()
                            if (origin != null && Build.VERSION.SDK_INT >= 37 &&
                                BackendConfig.isLocalNetwork(origin) &&
                                context.checkSelfPermission(Manifest.permission.ACCESS_LOCAL_NETWORK) !=
                                    PackageManager.PERMISSION_GRANTED) {
                                requestNetwork.launch(Manifest.permission.ACCESS_LOCAL_NETWORK)
                            } else settings.checkConnection()
                        },
                        enabled = origin != null && !draft.checking,
                    ) { Text("연결 테스트") }
                    TextButton(onClick = { focus.clearFocus(); settings.edit(BackendConfig.BASE_URL) }) {
                        Text("기본값 복원")
                    }
                }
                when {
                    draft.checking -> LinearProgressIndicator(Modifier.fillMaxWidth())
                    draft.error != null -> Text(draft.error, color = colors.error)
                    draft.count != null -> Text("연결 성공 · 모의 운행 ${draft.count}대", color = colors.primary)
                }
                Text("직접 입력한 주소는 연결 테스트 후 저장하세요. 저장하면 홈으로 돌아갑니다.",
                    style = type.bodySmall, color = colors.onSurfaceVariant)
            }
        },
        dismissButton = { TextButton(onClick = settings::dismiss) { Text("취소") } },
        confirmButton = {
            Button(
                onClick = { if (settings.save()) onChanged() },
                enabled = draft.canSave && settings.hasChanges(draft),
            ) { Text("저장") }
        },
    )
}
