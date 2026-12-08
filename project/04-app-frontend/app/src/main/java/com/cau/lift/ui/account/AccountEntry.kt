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
fun AccountEntry(account: AccountViewModel, elevator: ElevatorViewModel, favorites: FavoritesViewModel, timetable: TimetableViewModel) {
    val session by account.session.collectAsState()
    val form by account.form.collectAsState()
    var loginOpen by rememberSaveable(session.phase) { mutableStateOf(false) }
    var returnTab by rememberSaveable { mutableStateOf(MainTab.HOME) }
    val guest = session.phase != SessionPhase.SIGNED_IN

    if (session.phase == SessionPhase.CHECKING) {
        Surface(Modifier.fillMaxSize()) {
            Text("저장된 세션 확인 중…", Modifier.safeDrawingPadding().padding(24.dp))
        }
    } else if ((!guest || loginOpen) && (form.recoveryAction != null || form.issuedCode != null)) {
        RecoveryScreen(form, guest, account::resetPassword, account::replaceRecoveryCode, account::closeRecovery)
    } else if (guest && loginOpen) {
        AccountScreen(form, account::authenticate, account::showRegistration,
            onBackToApp = { loginOpen = false },
            onFindPassword = { username -> account.openRecovery(RecoveryAction.RESET_PASSWORD, username) },
            onRetrySession = if (session.phase == SessionPhase.RETRY) account::retrySession else null)
    } else key(session.sessionId) {
        CauLiftApp(
            viewModel = elevator, favorites = favorites, timetable = timetable, guest = guest,
            initialTab = returnTab,
            onSignIn = { tab ->
                returnTab = tab
                account.showRegistration(false)
                loginOpen = true
            },
            logoutBusy = form.busy, accountMessage = form.message,
            onLogout = { returnTab = MainTab.HOME; account.logout() },
            onManageRecoveryCode = {
                returnTab = MainTab.FAVORITES
                account.openRecovery(RecoveryAction.REPLACE_CODE)
            },
        )
    }
}
