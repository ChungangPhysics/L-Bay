package com.cau.lift

import android.content.ActivityNotFoundException
import android.content.ContextWrapper
import android.content.Intent
import android.net.MailTo
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.cau.lift.ui.components.SupportEmailButton
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class SupportEmailTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun opensDraftForSupport() {
        var draft: Intent? = null
        showButton { draft = it }
        compose.onNodeWithText("이메일로 문의하기").performClick()
        compose.runOnIdle {
            val intent = requireNotNull(draft)
            assertEquals(Intent.ACTION_SENDTO, intent.action)
            val mail = MailTo.parse(intent.dataString)
            assertEquals("ooooo123@cau.ac.kr", mail.to)
            assertEquals("[L-Bay] 앱 이용 문의", mail.subject)
        }
    }

    @Test
    fun offersAddressWhenEmailAppIsUnavailable() {
        showButton { throw ActivityNotFoundException() }
        compose.onNodeWithText("이메일로 문의하기").performClick()
        compose.onNodeWithText("ooooo123@cau.ac.kr", substring = true).assertIsDisplayed()
        compose.onNodeWithText("주소 복사").assertIsDisplayed()
    }

    private fun showButton(open: (Intent) -> Unit) {
        compose.setContent {
            val base = LocalContext.current
            val context = remember(base) {
                object : ContextWrapper(base) {
                    override fun startActivity(intent: Intent) = open(intent)
                }
            }
            CompositionLocalProvider(LocalContext provides context) { SupportEmailButton() }
        }
    }
}
