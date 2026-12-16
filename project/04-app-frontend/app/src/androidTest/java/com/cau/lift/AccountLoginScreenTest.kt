package com.cau.lift

import androidx.compose.runtime.mutableStateOf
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
    fun passwordLengthUpdatesBeforeRegistrationIsSubmitted() {
        showForm(registering = true)
        val field = compose.onNodeWithText("비밀번호")
        val tooShort = compose.onNodeWithText("비밀번호는 8자 이상이어야 합니다")
        val tooLong = compose.onNodeWithText("비밀번호는 128자 이하여야 합니다")
        tooShort.assertDoesNotExist()
        field.performScrollTo().performTextInput("short")
        tooShort.assertExists()
        field.performTextReplacement("password")
        tooShort.assertDoesNotExist()
        field.performTextReplacement("a".repeat(129))
        tooLong.assertExists()
        field.performTextReplacement("a".repeat(128))
        tooLong.assertDoesNotExist()
    }

    @Test
    fun confirmationMismatchUpdatesAsEitherPasswordChanges() {
        showForm(registering = true)
        val password = compose.onNodeWithText("비밀번호")
        val confirmation = compose.onNodeWithText("비밀번호 확인")
        val mismatch = compose.onNodeWithText("비밀번호가 일치하지 않습니다.")
        password.performScrollTo().performTextInput("password")
        mismatch.assertDoesNotExist()
        confirmation.performScrollTo().performTextInput("passw0rd")
        mismatch.assertExists()
        confirmation.performTextReplacement("password")
        mismatch.assertDoesNotExist()
        password.performTextReplacement("password2")
        mismatch.assertExists()
    }

    @Test
    fun registrationRequiresMatchingConfirmation() {
        val submissions = mutableListOf<Pair<String, String>>()
        showForm(registering = true) { username, password -> submissions.add(username to password) }
        compose.onNodeWithText("아이디").performScrollTo().performTextInput("student")
        compose.onNodeWithText("비밀번호").performScrollTo().performTextInput("course-pass")
        val register = compose.onNodeWithText("가입하기")
        val confirmation = compose.onNodeWithText("비밀번호 확인")

        register.performScrollTo().performClick()
        compose.onNodeWithText("비밀번호 확인을 입력해 주세요.").assertExists()
        compose.runOnIdle { assertTrue(submissions.isEmpty()) }
        confirmation.performScrollTo().performTextInput("different-pass")
        register.performScrollTo().performClick()
        compose.onNodeWithText("비밀번호가 일치하지 않습니다.").assertExists()
        compose.runOnIdle { assertTrue(submissions.isEmpty()) }
        confirmation.performScrollTo().performTextReplacement("course-pass")
        register.performScrollTo().performClick()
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
    fun loginSubmitsWithoutConfirmation() {
        val submissions = mutableListOf<Pair<String, String>>()
        showForm { username, password -> submissions.add(username to password) }
        compose.onNodeWithText("비밀번호 확인").assertDoesNotExist()
        compose.onNodeWithText("아이디").performScrollTo().performTextInput("student")
        compose.onNodeWithText("비밀번호").performScrollTo().performTextInput("course-pass")
        compose.onNode(hasClickAction() and hasText("로그인")).performScrollTo().performClick()
        compose.runOnIdle { assertEquals(listOf("student" to "course-pass"), submissions) }
    }

    @Test
    fun switchingModesClearsConfirmationAndError() {
        showForm(registering = true)
        val register = compose.onNodeWithText("가입하기")
        val mismatch = compose.onNodeWithText("비밀번호가 일치하지 않습니다.")
        compose.onNodeWithText("비밀번호 확인").performScrollTo().performTextInput("different-pass")
        register.performScrollTo().performClick()
        mismatch.assertExists()
        compose.onNodeWithText("로그인으로 돌아가기").performScrollTo().performClick()
        compose.onNodeWithText("비밀번호 확인").assertDoesNotExist()
        mismatch.assertDoesNotExist()
        compose.onNodeWithText("회원가입").performScrollTo().performClick()
        mismatch.assertDoesNotExist()
        val required = compose.onNodeWithText("비밀번호 확인을 입력해 주세요.")
        required.assertDoesNotExist()
        register.performScrollTo().performClick()
        required.assertExists()
    }

    private fun showForm(registering: Boolean = false, onSubmit: (String, String) -> Unit = { _, _ -> }) {
        val mode = mutableStateOf(registering)
        compose.setContent {
            AccountScreen(
                form = AccountFormState(registering = mode.value), onSubmit = onSubmit,
                onRegistration = { mode.value = it }, onBackToApp = {}, onFindPassword = {}, onRetrySession = {},
            )
        }
    }
}
