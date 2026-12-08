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
    fun opensDraftWithRecipientSubjectAndInquiryTemplate() {
        var draft: Intent? = null
        showButton { draft = it }
        compose.onNodeWithText("이메일로 문의하기").performClick()
        compose.runOnIdle {
            val intent = requireNotNull(draft)
            assertEquals(Intent.ACTION_SENDTO, intent.action)
            val mail = MailTo.parse(intent.dataString)
            assertEquals("ooooo123@cau.ac.kr", mail.to)
            assertEquals("CAU Lift 문의사항", mail.subject)
            val expectedBody = "[문의 내용]\r\n\r\n\r\n" +
                "[관련 화면 또는 기능 (선택)]\r\n\r\n\r\n" +
                "[오류 재현 방법 (선택)]\r\n"
            assertEquals(expectedBody, mail.body)
            assertEquals(expectedBody, intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString())
            assertEquals(listOf(mail.to), intent.getStringArrayExtra(Intent.EXTRA_EMAIL)?.toList())
            assertEquals(mail.subject, intent.getStringExtra(Intent.EXTRA_SUBJECT))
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
