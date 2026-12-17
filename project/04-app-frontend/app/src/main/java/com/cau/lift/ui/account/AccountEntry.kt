package com.cau.lift.ui.account

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.cau.lift.data.repository.SessionPhase
import com.cau.lift.data.repository.FirstClassDepartureStore
import com.cau.lift.data.repository.BackendConfig
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.remember
import com.cau.lift.ui.CauLiftApp
import com.cau.lift.viewmodel.AccountViewModel
import com.cau.lift.viewmodel.ElevatorViewModel
import com.cau.lift.viewmodel.FavoritesViewModel
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.cau.lift.ui.MainTab
import com.cau.lift.viewmodel.TimetableViewModel
import com.cau.lift.viewmodel.RecoveryAction

@Composable
fun AccountEntry(account: AccountViewModel, elevator: ElevatorViewModel, favorites: FavoritesViewModel,
    timetable: TimetableViewModel, onServerSettings: (() -> Unit)? = null) {
    var confirmDemo by remember { mutableStateOf(false) }
    val session by account.session.collectAsState()
    val form by account.form.collectAsState()
    var loginOpen by rememberSaveable(session.phase) { mutableStateOf(false) }
    var returnTab by rememberSaveable { mutableStateOf(MainTab.HOME) }
    val guest = session.phase != SessionPhase.SIGNED_IN

    if (confirmDemo && guest && onServerSettings != null) {
        AlertDialog(
            onDismissRequest = { confirmDemo = false },
            title = { Text("HTTP 로그인 보안 안내") },
            text = {
                Text("${account.repository.origin}\n\n비밀번호와 로그인 토큰이 암호화되지 않아 " +
                    "네트워크에서 노출될 수 있습니다. 신뢰하는 환경에서 테스트 계정만 사용하세요.\n\n" +
                    "로그아웃하거나 서버를 바꾸거나 앱을 다시 시작하면 허용이 해제됩니다.")
            },
            dismissButton = {
                TextButton(onClick = { confirmDemo = false }) { Text("취소") }
            },
            confirmButton = {
                TextButton(onClick = {
                    account.repository.allowDemoLogin()
                    confirmDemo = false
                    loginOpen = true
                }) { Text("이번만 허용") }
            },
        )
    }

    if (session.phase == SessionPhase.CHECKING) {
        Surface(Modifier.fillMaxSize()) {
            Text("저장된 세션 확인 중…", Modifier.safeDrawingPadding().padding(24.dp))
        }
    } else if ((!guest || loginOpen) && (form.recoveryAction != null || form.issuedCode != null)) {
        RecoveryScreen(form, guest, account::resetPassword, account::replaceRecoveryCode, account::closeRecovery)
    } else if (guest && loginOpen && account.repository.accountsEnabled) {
        AccountScreen(form, account::authenticate, account::showRegistration,
            offlineDemo = account.repository.offlineDemo,
            server = account.repository.origin.takeUnless { it == BackendConfig.BASE_URL },
            onBackToApp = {
                account.repository.cancelDemoLogin()
                loginOpen = false
            },
            onFindPassword = { username -> account.openRecovery(RecoveryAction.RESET_PASSWORD, username) },
            onRetrySession = if (session.phase == SessionPhase.RETRY) account::retrySession else null)
    } else key(session.sessionId) {
        FirstClassDepartureStore.setOwner(session.username?.let { username ->
            if (account.repository.offlineDemo) username
            else "${BackendConfig.sessionFile(account.repository.origin)}:$username"
        })
        CauLiftApp(
            viewModel = elevator, favorites = favorites, timetable = timetable, guest = guest,
            initialTab = returnTab,
            onServerSettings = onServerSettings,
            onSignIn = { tab ->
                returnTab = tab
                account.showRegistration(false)
                if (account.repository.accountsEnabled) loginOpen = true
                else if (onServerSettings != null) confirmDemo = true
            },
            logoutBusy = form.busy, accountMessage = form.message,
            onLogout = { returnTab = MainTab.HOME; account.logout() },
            offlineUsername = session.username.takeIf { account.repository.offlineDemo },
            onManageRecoveryCode = if (account.repository.offlineDemo) null else ({
                returnTab = MainTab.FAVORITES
                account.openRecovery(RecoveryAction.REPLACE_CODE)
            }),
        )
    }
}

