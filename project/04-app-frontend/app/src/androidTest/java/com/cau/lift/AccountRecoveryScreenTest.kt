package com.cau.lift

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.cau.lift.ui.account.RecoveryScreen
import com.cau.lift.viewmodel.AccountFormState
import com.cau.lift.viewmodel.RecoveryAction
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class AccountRecoveryScreenTest {
    @get:Rule val compose = createComposeRule()
    private val issuedCode = "ABCD-1234-ABCD-1234-ABCD-1234-ABCD-1234"

    @Test fun registrationCodeDisappearsAfterAcknowledgment() {
        compose.setContent {
            var issued by remember { mutableStateOf(true) }
            if (issued) RecoveryScreen(
                form = AccountFormState(issuedCode = issuedCode, message = "가입이 완료되었습니다. 로그인해 주세요."),
                guest = true, onReset = { _, _, _, _ -> }, onReplaceCode = {}, onClose = { issued = false },
            )
        }
        compose.onNodeWithText(issuedCode).assertIsDisplayed()
        compose.onNodeWithText("저장했어요 · 로그인으로").performScrollTo().performClick()
        compose.onNodeWithText(issuedCode).assertDoesNotExist()
    }

    @Test fun recoveryFormPassesUsernameCodeAndBothPasswords() {
        var submitted: List<String>? = null
        compose.setContent {
            RecoveryScreen(
                form = AccountFormState(recoveryAction = RecoveryAction.RESET_PASSWORD), guest = true,
                onReset = { username, code, password, confirmation ->
                    submitted = listOf(username, code, password, confirmation)
                }, onReplaceCode = {}, onClose = {},
            )
        }
        fun enter(label: String, text: String) = compose.onNodeWithText(label).performScrollTo().performTextInput(text)
        enter("아이디", "student")
        enter("복구 코드", issuedCode)
        enter("새 비밀번호 (8~128자)", "new-password")
        enter("새 비밀번호 확인", "new-password")
        compose.onNodeWithText("비밀번호 재설정").performScrollTo().performClick()
        compose.runOnIdle {
            assertEquals(listOf("student", issuedCode, "new-password", "new-password"), submitted)
        }
    }
}
