package com.cau.lift

import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import com.cau.lift.ui.account.AccountScreen
import com.cau.lift.viewmodel.AccountFormState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

class AccountLoginScreenTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun loginRequiresMatchingConfirmation() {
        val submissions = mutableListOf<Pair<String, String>>()
        showForm { username, password -> submissions.add(username to password) }
        compose.onNodeWithText("아이디").performScrollTo().performTextInput("student")
        compose.onNodeWithText("비밀번호").performScrollTo().performTextInput("course-pass")
        val login = compose.onNode(hasClickAction() and hasText("로그인"))
        val confirmation = compose.onNodeWithText("비밀번호 확인")

        login.performScrollTo().performClick()
        compose.onNodeWithText("비밀번호 확인을 입력해 주세요.").assertExists()
        compose.runOnIdle { assertTrue(submissions.isEmpty()) }
        confirmation.performScrollTo().performTextInput("different-pass")
        login.performScrollTo().performClick()
        compose.onNodeWithText("비밀번호가 일치하지 않습니다.").assertExists()
        compose.runOnIdle { assertTrue(submissions.isEmpty()) }
        confirmation.performScrollTo().performTextReplacement("course-pass")
        login.performScrollTo().performClick()
        compose.runOnIdle { assertEquals(listOf("student" to "course-pass"), submissions) }
    }

    @Test
    fun supportEmailAppearsBelowGuestAndRetryActions() {
        showForm()
        compose.onNodeWithText("로그인 없이 돌아가기").performScrollTo()
        val emailTop = compose.onNodeWithText("이메일로 문의하기")
            .getUnclippedBoundsInRoot().top
        for (label in listOf("기존 계정 연결 다시 시도", "로그인 없이 돌아가기")) {
            assertTrue(compose.onNodeWithText(label).getUnclippedBoundsInRoot().bottom <= emailTop)
        }
    }

    @Test
    fun registrationDoesNotRequireLoginConfirmation() {
        showForm(registering = true)
        compose.onNodeWithText("비밀번호 확인").assertDoesNotExist()
    }

    private fun showForm(registering: Boolean = false, onSubmit: (String, String) -> Unit = { _, _ -> }) {
        compose.setContent {
            AccountScreen(
                form = AccountFormState(registering = registering), onSubmit = onSubmit,
                onRegistration = {}, onBackToApp = {}, onFindPassword = {}, onRetrySession = {},
            )
        }
    }
}
