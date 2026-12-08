package com.cau.lift

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.cau.lift.data.model.Favorite
import com.cau.lift.ui.favorites.FavoritesScreen
import com.cau.lift.viewmodel.FavoritesState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class FavoritesLogoutFooterTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun emptyListShowsLogoutNearBottomWithoutScrolling() {
        var logoutCalls = 0
        showFavorites(emptyList()) { logoutCalls++ }

        compose.onNodeWithText("저장된 즐겨찾기가 없습니다.").assertIsDisplayed()
        compose.onNodeWithText("이메일로 문의하기").assertIsDisplayed()
        compose.onNodeWithText("비밀번호 복구 코드 관리").assertIsDisplayed()
        val listBounds = compose.onNodeWithTag("favorites-viewport").fetchSemanticsNode().boundsInRoot
        val logout = compose.onNodeWithText("로그아웃").assertIsDisplayed()
        val buttonBounds = logout.fetchSemanticsNode().boundsInRoot
        assertTrue(buttonBounds.bottom >= listBounds.bottom - listBounds.height * 0.2f)
        logout.performClick()

        compose.runOnIdle { assertEquals(1, logoutCalls) }
    }

    @Test
    fun longListRevealsLogoutAfterScrollingToFooter() {
        val items = List(24) { index -> Favorite("test-elevator-$index", "테스트 메모 $index") }
        var logoutCalls = 0
        showFavorites(items) { logoutCalls++ }

        compose.onNodeWithText("로그아웃").assertIsNotDisplayed()
        compose.onNode(hasScrollAction()).performScrollToNode(hasText("로그아웃"))
        compose.onNodeWithText("로그아웃").assertIsDisplayed().performClick()

        compose.runOnIdle { assertEquals(1, logoutCalls) }
    }

    private fun showFavorites(items: List<Favorite>, onLogout: () -> Unit) {
        compose.setContent {
            MaterialTheme {
                Box(Modifier.size(width = 320.dp, height = 480.dp).testTag("favorites-viewport")) {
                    FavoritesScreen(
                        state = FavoritesState(items = items, loaded = true),
                        elevators = emptyList(),
                        onOpen = {},
                        onRefresh = {},
                        onUpdateLabel = { _, _ -> },
                        onDelete = {},
                        logoutBusy = false,
                        logoutMessage = null,
                        onLogout = onLogout,
                        onManageRecoveryCode = {},
                    )
                }
            }
        }
    }
}
