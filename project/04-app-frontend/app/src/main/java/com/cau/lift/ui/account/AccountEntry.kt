package com.cau.lift.ui.account

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Button
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.cau.lift.data.repository.SessionPhase
import com.cau.lift.ui.CauLiftApp
import com.cau.lift.viewmodel.AccountViewModel
import com.cau.lift.viewmodel.ElevatorViewModel
import com.cau.lift.viewmodel.FavoritesViewModel
import androidx.compose.runtime.key

@Composable
fun AccountEntry(account: AccountViewModel, elevator: ElevatorViewModel, favorites: FavoritesViewModel) {
    val session by account.session.collectAsState()
    val form by account.form.collectAsState()
    when (session.phase) {
        SessionPhase.SIGNED_IN -> key(session.sessionId) { CauLiftApp(
            viewModel = elevator, favorites = favorites, username = session.username.orEmpty(),
            logoutBusy = form.busy, accountMessage = form.message, onLogout = account::logout,
        ) }
        SessionPhase.SIGNED_OUT -> AccountScreen(form, account::authenticate, account::showRegistration)
        SessionPhase.CHECKING, SessionPhase.RETRY -> Surface {
            Column(
                modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Text(if (session.phase == SessionPhase.CHECKING) "저장된 세션 확인 중…"
                    else "세션을 확인할 수 없습니다. 연결을 확인하고 다시 시도해 주세요.")
                if (session.phase == SessionPhase.RETRY) {
                    Button(onClick = { account.retrySession() }, enabled = !form.busy) { Text("재시도") }
                }
            }
        }
    }
}
