package com.cau.lift.ui.components

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
import android.net.Uri
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.net.toUri

private const val SupportAddress = "ooooo123@cau.ac.kr"
private const val SupportSubject = "CAU Lift 문의사항"
private const val SupportBody = "[문의 내용]\r\n\r\n\r\n" +
    "[관련 화면 또는 기능 (선택)]\r\n\r\n\r\n" +
    "[오류 재현 방법 (선택)]\r\n"

internal fun supportEmailIntent(): Intent {
    val uri = "mailto:$SupportAddress?subject=${Uri.encode(SupportSubject)}&body=${Uri.encode(SupportBody)}"
    return Intent(Intent.ACTION_SENDTO, uri.toUri())
        .putExtra(Intent.EXTRA_EMAIL, arrayOf(SupportAddress))
        .putExtra(Intent.EXTRA_SUBJECT, SupportSubject)
        .putExtra(Intent.EXTRA_TEXT, SupportBody)
}

@Composable
internal fun SupportEmailButton(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var showAddress by remember { mutableStateOf(false) }
    TextButton(modifier = modifier, onClick = {
        try {
            context.startActivity(supportEmailIntent())
        } catch (_: ActivityNotFoundException) {
            showAddress = true
        }
    }) { Text("이메일로 문의하기") }
    if (showAddress) {
        AlertDialog(
            onDismissRequest = { showAddress = false },
            title = { Text("문의 이메일 주소") },
            text = { Text("메일 앱을 열 수 없습니다. 아래 주소를 복사해 사용 중인 웹메일에서 문의를 보내 주세요.\n\n$SupportAddress") },
            confirmButton = {
                TextButton(onClick = {
                    context.getSystemService(ClipboardManager::class.java)
                        ?.setPrimaryClip(ClipData.newPlainText("L-Bay 문의 이메일", SupportAddress))
                    showAddress = false
                }) { Text("주소 복사") }
            },
            dismissButton = { TextButton(onClick = { showAddress = false }) { Text("닫기") } },
        )
    }
}
