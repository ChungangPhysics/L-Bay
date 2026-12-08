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
private const val SupportSubject = "[L-Bay] 앱 이용 문의"

internal fun supportEmailIntent(): Intent {
    val uri = "mailto:$SupportAddress?subject=${Uri.encode(SupportSubject)}".toUri()
    return Intent(Intent.ACTION_SENDTO, uri)
        .putExtra(Intent.EXTRA_EMAIL, arrayOf(SupportAddress))
        .putExtra(Intent.EXTRA_SUBJECT, SupportSubject)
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
            text = { Text("이 기기에서 메일 앱을 열 수 없습니다. 아래 주소로 문의해 주세요.\n\n$SupportAddress") },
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
