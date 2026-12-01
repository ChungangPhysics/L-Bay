package com.cau.lift.ui.mypage

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.Button
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun MyPageScreen(
    username: String,
    logoutBusy: Boolean,
    message: String?,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("내 정보", style = MaterialTheme.typography.headlineSmall)
        Text("아이디: $username")
        message?.let { Text(it) }
        Button(onClick = onLogout, enabled = !logoutBusy) {
            Text(if (logoutBusy) "로그아웃 중…" else "로그아웃")
        }
    }
}
