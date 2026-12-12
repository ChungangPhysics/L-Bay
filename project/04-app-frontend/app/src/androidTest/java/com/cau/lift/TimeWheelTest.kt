package com.cau.lift

import android.widget.NumberPicker
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.espresso.Espresso.onView
import androidx.test.espresso.action.GeneralLocation
import androidx.test.espresso.action.GeneralSwipeAction
import androidx.test.espresso.action.Press
import androidx.test.espresso.action.Swipe
import androidx.test.espresso.matcher.RootMatchers.withDecorView
import androidx.test.espresso.matcher.ViewMatchers.hasDescendant
import androidx.test.espresso.matcher.ViewMatchers.isAssignableFrom
import androidx.test.espresso.matcher.ViewMatchers.withContentDescription
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.cau.lift.ui.timetable.TimeWheelDialog
import java.util.concurrent.atomic.AtomicInteger
import org.hamcrest.CoreMatchers.allOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TimeWheelTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun minuteWheelScrollsInFiveMinuteStepsAndPreservesSavedMinuteUntilConfirmed() {
        var visible by mutableStateOf(true)
        var selected by mutableStateOf(9 * 60 + 7)
        compose.setContent {
            MaterialTheme {
                TextButton(onClick = { visible = true }) { Text("시간 열기") }
                if (visible) {
                    TimeWheelDialog("시작 시간", selected, false, {
                        selected = it
                        visible = false
                    }, { visible = false })
                }
            }
        }

        compose.onNode(SemanticsMatcher.expectValue(SemanticsProperties.PaneTitle, "시작 시간"))
            .assertExists()
        compose.onNodeWithText("시작 시간").assertDoesNotExist()
        verifyWheel("시") { assertEquals("09", displayedValues[value]) }
        verifyWheel("분") {
            assertEquals("07", displayedValues[value])
            assertEquals(listOf("00", "05", "07", "10"), displayedValues.take(4))
        }
        compose.onNodeWithText("확인").performClick()
        compose.runOnIdle { assertEquals(9 * 60 + 7, selected) }

        compose.onNodeWithText("시간 열기").performClick()
        assertEquals(0, scrollMinuteWheel() % 5)
        compose.onNodeWithText("취소").performClick()
        compose.runOnIdle { assertEquals(9 * 60 + 7, selected) }

        compose.onNodeWithText("시간 열기").performClick()
        verifyWheel("분") { assertEquals("07", displayedValues[value]) }
        val minute = scrollMinuteWheel()
        assertTrue(minute in 0..59)
        assertEquals(0, minute % 5)
        compose.onNodeWithText("확인").performClick()
        compose.runOnIdle { assertEquals(9 * 60 + minute, selected) }

        compose.onNodeWithText("시간 열기").performClick()
        verifyWheel("분") {
            assertEquals(listOf("00", "05", "10", "15", "20", "25", "30", "35", "40", "45", "50", "55"),
                displayedValues.toList())
        }
    }

    @Test
    fun endTimeKeepsMidnightAndStartTimeCannotSelectIt() {
        var allowEnd by mutableStateOf(true)
        var chosen: Int? = null
        compose.setContent {
            MaterialTheme {
                TimeWheelDialog(if (allowEnd) "종료 시간" else "시작 시간", 1_440, allowEnd, {
                    chosen = it
                }, {})
            }
        }

        verifyWheel("시") {
            assertEquals("24", displayedValues[value])
            assertEquals("24", displayedValues.last())
        }
        verifyWheel("분") {
            assertEquals("00", displayedValues[value])
            assertFalse(isEnabled)
        }
        compose.onNodeWithText("확인").performClick()
        compose.runOnIdle {
            assertEquals(1_440, chosen)
            allowEnd = false
        }
        verifyWheel("시") {
            assertEquals("23", displayedValues[value])
            assertEquals("23", displayedValues.last())
        }
        verifyWheel("분") {
            assertEquals("59", displayedValues[value])
            assertTrue(isEnabled)
        }
    }

    private fun scrollMinuteWheel(): Int {
        val idle = NumberPicker.OnScrollListener.SCROLL_STATE_IDLE
        val scrollState = AtomicInteger(idle)
        verifyWheel("분") { setOnScrollListener { _, state -> scrollState.set(state) } }
        wheel("분").perform(GeneralSwipeAction(
            Swipe.SLOW, GeneralLocation.BOTTOM_CENTER, GeneralLocation.TOP_CENTER, Press.FINGER,
        ))
        compose.waitUntil(5_000) { scrollState.get() == idle }
        var selected = -1
        verifyWheel("분") { selected = displayedValues[value].toInt() }
        return selected
    }

    private fun verifyWheel(label: String, assertion: NumberPicker.() -> Unit) {
        wheel(label).check { view, failure ->
            if (failure != null) throw failure
            (view as NumberPicker).assertion()
        }
    }

    private fun wheel(label: String): androidx.test.espresso.ViewInteraction {
        val matcher = allOf(isAssignableFrom(NumberPicker::class.java), withContentDescription(label))
        return onView(matcher).inRoot(withDecorView(hasDescendant(matcher)))
    }
}
