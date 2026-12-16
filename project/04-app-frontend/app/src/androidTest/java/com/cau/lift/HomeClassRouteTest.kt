package com.cau.lift

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.cau.lift.data.model.ClassMeeting
import com.cau.lift.data.model.Course
import com.cau.lift.data.model.Direction
import com.cau.lift.data.model.DoorStatus
import com.cau.lift.data.model.Elevator
import com.cau.lift.data.model.OperationStatus
import com.cau.lift.data.model.TripRoute
import com.cau.lift.data.model.nextClassRoute
import com.cau.lift.data.repository.ElevatorRepository
import com.cau.lift.ui.home.HomeScreen
import com.cau.lift.viewmodel.ElevatorViewModel
import java.time.LocalDate
import java.time.ZoneId
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class HomeClassRouteTest {
    @get:Rule
    val compose = createComposeRule()

    private val store = ViewModelStore()
    private val observationTime = 1_000_000L
    @Volatile private var currentTime = observationTime

    @After
    fun clearViewModel() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync { store.clear() }
    }

    @Test
    fun classRouteUsesPreviousClassWithoutKeepingItAsManualDeparture() {
        val monday = LocalDate.of(2026, 11, 30)
        val previous = course("1", ClassMeeting(1, 9 * 60, 10 * 60 + 30, "", -1))
        val next = course("2", ClassMeeting(1, 11 * 60, 12 * 60, "", 3))
        val candidate = requireNotNull(nextClassRoute(listOf(previous, next), monday.atTime(10, 30)))
        val model = createViewModel()
        val instrumentation = InstrumentationRegistry.getInstrumentation()

        instrumentation.runOnMainSync {
            model.applyClassRoute(requireNotNull(candidate.meeting.floor), candidate.departureFloor)
        }
        assertEquals(TripRoute(-1, 3), model.route.value)
        assertNull(model.manualDepartureFloor.value)

        instrumentation.runOnMainSync { model.applyClassRoute(7, null) }
        assertEquals(TripRoute(null, 7), model.route.value)
        instrumentation.runOnMainSync {
            model.setDepartureFloor(2)
            model.applyClassRoute(3, candidate.departureFloor)
        }
        assertEquals(TripRoute(2, 3), model.route.value)

        instrumentation.runOnMainSync {
            model.setDepartureFloor(null)
            model.applyClassRoute(3, candidate.departureFloor)
        }
        assertEquals(TripRoute(-1, 3), model.route.value)
    }

    @Test
    fun initialScreenDoesNotShowEmptyRecommendation() {
        val model = createViewModel()
        compose.setContent { MaterialTheme { HomeScreen(viewModel = model) } }
        compose.onNodeWithText("추천을 보려면 현재층을 선택해 주세요.").assertDoesNotExist()
        compose.onNodeWithText("추천 엘리베이터").assertDoesNotExist()
    }

    @Test
    fun directRouteShowsRecommendationOnlyOnClickableCard() {
        val model = createViewModel(listOf(car("mock-elevator-2", -3, listOf(-6, -3, -2))))
        var openedId: String? = null
        compose.setContent {
            MaterialTheme { HomeScreen(viewModel = model, onElevatorClick = { openedId = it }) }
        }
        compose.runOnIdle {
            model.setDepartureFloor(-6)
            model.setDestinationFloor(-2)
        }
        compose.onNodeWithText("모의 직행 · 2번 엘리베이터").assertDoesNotExist()
        compose.onNodeWithText("추천 호기 상세").assertDoesNotExist()
        val grid = compose.onNode(hasScrollToIndexAction())
        val label = "★ 추천  2번"
        grid.performScrollToNode(hasText(label, substring = true))
        compose.onNodeWithText(label, substring = true).assertIsDisplayed().performClick()
        compose.runOnIdle {
            assertEquals("mock-elevator-2", openedId)
            model.setDestinationFloor(-6)
        }
        compose.onNodeWithText(label, substring = true).assertDoesNotExist()
    }

    @Test
    fun manualTransferShowsBothBoardingCardsBelowMapWithoutADirectElevator() {
        val model = createViewModel(
            listOf(
                car("mock-elevator-2", -6, listOf(-6, -3)),
                car("mock-elevator-5", -3, listOf(-3, 12)),
            ),
        )
        compose.setContent { MaterialTheme { HomeScreen(viewModel = model) } }
        compose.runOnIdle {
            model.setDepartureFloor(-6)
            model.setDestinationFloor(12)
        }
        compose.onNodeWithText("추천 경로 · 환승 1회").assertIsDisplayed()
        val grid = compose.onNode(hasScrollToIndexAction())
        for (label in listOf("① 탑승 · B6 → B3", "② 환승 · B3 → 12층")) {
            grid.performScrollToNode(hasText(label))
            compose.onNodeWithText(label).assertIsDisplayed()
        }
        compose.onNodeWithText("선택한 층에 미정차").assertDoesNotExist()
        compose.onNodeWithText("두 층을 잇는 직행 호기가 없습니다.").assertDoesNotExist()
    }

    @Test
    fun confirmingTransferArrivalRecommendsForRemainingRoute() {
        val model = createViewModel(listOf(
            car("mock-elevator-2", -6, listOf(-6, -3)),
            car("mock-elevator-5", -3, listOf(-3, 12)),
        ))
        compose.setContent { MaterialTheme { HomeScreen(viewModel = model) } }
        compose.runOnIdle {
            model.setDepartureFloor(-6)
            model.setDestinationFloor(12)
            model.selectElevator("mock-elevator-2")
        }
        val grid = compose.onNode(hasScrollToIndexAction())
        val arrivalLabel = "B3 도착 · 다음 호기 추천"
        grid.performScrollToNode(hasText(arrivalLabel))
        compose.onNodeWithText(arrivalLabel).assertIsDisplayed().performClick()
        compose.runOnIdle {
            assertEquals(TripRoute(-3, 12), model.route.value)
            assertEquals(-3, model.manualDepartureFloor.value)
            assertNull(model.selectedElevatorId.value)
            // An old tap cannot overwrite the current route.
            model.confirmTransferArrival(-2, -6, 12)
            assertEquals(TripRoute(-3, 12), model.route.value)
        }
        grid.performScrollToNode(hasText("★ 추천  5번"))
        compose.onNodeWithText("★ 추천  5번").assertIsDisplayed()
        compose.onNodeWithText(arrivalLabel).assertDoesNotExist()
    }

    @Test
    fun homeHidesTomorrowClassAndShowsFreshTransferFromManualRoute() {
        val tomorrow = LocalDate.now(ZoneId.of("Asia/Seoul")).plusDays(1)
        val next = course("3", ClassMeeting(tomorrow.dayOfWeek.value, 9 * 60, 10 * 60, "310관 1203호", null))
        val model = createViewModel(
            listOf(
                car("mock-elevator-2", -6, listOf(-6, -3)),
                car("mock-elevator-5", -3, listOf(-3, 12)),
            ),
        )
        InstrumentationRegistry.getInstrumentation().runOnMainSync { model.setDepartureFloor(-6) }
        compose.setContent { MaterialTheme { HomeScreen(viewModel = model, courses = listOf(next)) } }

        compose.onNodeWithText("${tomorrow.monthValue}월 ${tomorrow.dayOfMonth}일", substring = true)
            .assertDoesNotExist()
        compose.onNodeWithText("수업 경로 적용").assertDoesNotExist()
        compose.runOnIdle { model.setDestinationFloor(12) }
        compose.onNodeWithText("수업 목적층 12층 적용").assertDoesNotExist()
        compose.onNodeWithText("추천 경로 · 환승 1회").assertIsDisplayed()
        compose.runOnIdle { assertEquals(TripRoute(-6, 12), model.route.value) }

        // 새 운행 정보가 없어도 10초를 넘기면 기존 환승 추천이 사라져야 한다.
        currentTime = observationTime + 10_001L
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText("운행 정보 갱신 대기 중입니다.").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithText("추천 경로 · 환승 1회").assertDoesNotExist()
    }

    private fun createViewModel(elevators: List<Elevator> = emptyList()): ElevatorViewModel {
        lateinit var model: ElevatorViewModel
        InstrumentationRegistry.getInstrumentation().runOnMainSync {
            model = ViewModelProvider(store, object : ViewModelProvider.Factory {
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    val repository = object : ElevatorRepository {
                        override fun getElevators(): List<Elevator> = elevators
                    }
                    @Suppress("UNCHECKED_CAST")
                    return ElevatorViewModel(repository) { currentTime } as T
                }
            })[ElevatorViewModel::class.java]
        }
        return model
    }

    private fun course(number: String, meeting: ClassMeeting): Course =
        Course("00000000-0000-0000-0000-00000000000$number", "과목 $number", "", listOf(meeting))

    private fun car(id: String, floor: Int, stops: List<Int>): Elevator =
        Elevator(id, floor, Direction.IDLE, DoorStatus.CLOSED, OperationStatus.NORMAL, 10, emptyList(),
            servedFloors = stops, observedAtMillis = observationTime)
}
