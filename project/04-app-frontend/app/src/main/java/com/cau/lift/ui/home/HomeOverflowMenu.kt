package com.cau.lift.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

@Composable
internal fun HomeOverflowMenu(
    guest: Boolean,
    busy: Boolean,
    message: String?,
    onSettings: (() -> Unit)?,
    onLogin: () -> Unit,
    onLogout: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    var confirmLogout by remember { mutableStateOf(false) }
    Box {
        IconButton(
            onClick = { expanded = true },
            modifier = Modifier.semantics { contentDescription = "더보기" },
        ) {
            Canvas(Modifier.size(24.dp)) {
                for (i in -1..1) {
                    drawCircle(Color.White, 2.dp.toPx(), center + Offset(0f, i * 7.dp.toPx()))
                }
            }
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            if (onSettings != null) {
                DropdownMenuItem(text = { Text("서버 설정") }, enabled = !busy, onClick = {
                    expanded = false
                    onSettings()
                })
            }
            DropdownMenuItem(
                text = { Text(if (guest) "로그인" else "로그아웃") },
                enabled = !busy,
                onClick = {
                    expanded = false
                    if (guest) onLogin() else confirmLogout = true
                },
            )
        }
    }
    if (confirmLogout && !guest) {
        AlertDialog(
            onDismissRequest = { if (!busy) confirmLogout = false },
            title = { Text("로그아웃할까요?") },
            text = { Text(message ?: "로그아웃하면 게스트 화면으로 돌아갑니다.") },
            dismissButton = {
                TextButton(enabled = !busy, onClick = { confirmLogout = false }) { Text("취소") }
            },
            confirmButton = {
                TextButton(enabled = !busy, onClick = onLogout) {
                    Text(if (busy) "로그아웃 중…" else "로그아웃")
                }
            },
        )
    }
}
