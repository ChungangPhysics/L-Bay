package com.cau.lift

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.cau.lift.ui.home.HomeOverflowMenu
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class HomeOverflowMenuTest {
    @get:Rule val compose = createComposeRule()

    @Test fun guestCanOpenSettingsAndLogin() {
        var settings = 0
        var logins = 0
        compose.setContent {
            MaterialTheme {
                HomeOverflowMenu(true, false, null, { settings++ }, { logins++ }, { error("logout") })
            }
        }
        compose.onNodeWithContentDescription("더보기").performClick()
        compose.onNodeWithText("로그아웃").assertDoesNotExist()
        compose.onNodeWithText("서버 설정").performClick()
        compose.onNodeWithContentDescription("더보기").performClick()
        compose.onNodeWithText("로그인").performClick()
        compose.runOnIdle {
            assertEquals(1, settings)
            assertEquals(1, logins)
        }
    }

    @Test fun logoutRequiresConfirmationAndSettingsCanBeHidden() {
        var logouts = 0
        compose.setContent {
            MaterialTheme {
                HomeOverflowMenu(false, false, null, null, { error("login") }, { logouts++ })
            }
        }
        repeat(2) { attempt ->
            compose.onNodeWithContentDescription("더보기").performClick()
            compose.onNodeWithText("서버 설정").assertDoesNotExist()
            compose.onNodeWithText("로그아웃").performClick()
            compose.onNodeWithText("로그아웃할까요?").assertIsDisplayed()
            compose.runOnIdle { assertEquals(0, logouts) }
            compose.onNodeWithText(if (attempt == 0) "취소" else "로그아웃").performClick()
        }
        compose.runOnIdle { assertEquals(1, logouts) }
    }
}
