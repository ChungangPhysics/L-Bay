package com.cau.lift.ui.home

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import com.cau.lift.ui.components.PrimaryActionButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.structuralEqualityPolicy
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.cau.lift.data.model.Course
import com.cau.lift.data.model.DoorStatus
import com.cau.lift.data.model.ElevatorRecommendation
import com.cau.lift.data.model.RecommendationBlock
import com.cau.lift.data.model.canRecommend
import com.cau.lift.data.model.recommendationBlock
import com.cau.lift.data.model.recommendTransfer
import com.cau.lift.data.model.building310Floors
import com.cau.lift.data.model.floorLabel
import com.cau.lift.data.model.floorPlanMarkers
import com.cau.lift.data.model.nextClassRoute
import com.cau.lift.data.model.planElevators
import com.cau.lift.data.model.recommendElevators
import com.cau.lift.ui.timetable.NextClassCard
import com.cau.lift.ui.timetable.rememberCampusMinute
import com.cau.lift.viewmodel.ElevatorViewModel
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    viewModel: ElevatorViewModel,
    modifier: Modifier = Modifier,
    onElevatorClick: (String) -> Unit = {},
    favoriteContent: @Composable (String) -> Unit = {},
    courses: List<Course> = emptyList(),
    onOpenTimetable: () -> Unit = {},
    headerActions: @Composable () -> Unit = {},
) {
    val elevators by viewModel.elevators.collectAsState()
    val route by viewModel.route.collectAsState()
    val departureFloor = route.departureFloor
    val destinationFloor = route.destinationFloor
    val manualDepartureFloor by viewModel.manualDepartureFloor.collectAsState()
    val campusMinute = if (courses.isEmpty()) null else rememberCampusMinute()
    val nextClass = remember(courses, campusMinute) { campusMinute?.let { nextClassRoute(courses, it) } }
    val gridState = rememberLazyGridState()
    val scope = rememberCoroutineScope()
    var appliedClassDestination by rememberSaveable { mutableStateOf<Int?>(null) }
    val appliedTimetableFloor = destinationFloor?.takeIf { it == appliedClassDestination }
    // 수신 시각은 카드에 그대로 표시한다. 시계만 바뀔 때는 신선도 경계에서만 화면을 갱신한다.
    val tick = viewModel.nowMillis.collectAsState()
    val freshness by remember(viewModel, elevators) {
        derivedStateOf(structuralEqualityPolicy()) {
            // 새 응답이 두 시계 틱 사이에 도착할 수 있으므로 현재 서버 기준 시각으로 검사한다.
            val now = tick.value.let { viewModel.observationNowMillis() }
            elevators.map { it.hasFreshObservation(now) }
        }
    }
    val nowMillis = remember(viewModel, elevators, freshness) { viewModel.observationNowMillis() }
    val selectedElevatorId by viewModel.selectedElevatorId.collectAsState()
    val sameFloor = departureFloor != null && departureFloor == destinationFloor
    val servingElevators = remember(elevators, route) {
        elevators.filter { it.servesRoute(departureFloor, destinationFloor) }
    }
    val recommendations = remember(servingElevators, route, freshness) {
        departureFloor?.let {
            recommendElevators(servingElevators, it, destinationFloor, nowMillis)
        }.orEmpty()
    }
    val firstChoice = recommendations.firstOrNull()
    val change = remember(elevators, route, freshness) {
        if (firstChoice == null && departureFloor != null && destinationFloor != null && !sameFloor) {
            recommendTransfer(elevators, departureFloor, destinationFloor, nowMillis)
        } else null
    }
    val transfer = change?.let {
        val first = planElevators.values.firstOrNull { p -> p.mockId == it.first.elevator.id }
        val second = planElevators.values.firstOrNull { p -> p.mockId == it.second.id }
        if (first != null && second != null) TransferMapRoute(first.number, it.transferFloor, second.number) else null
    }
    val cardElevators = remember(change, recommendations, servingElevators) {
        // 환승 경로에서는 두 호기가 전체 구간을 운행하지 않으므로 탑승 순서대로 따로 표시한다.
        if (change != null) {
            listOf(change.first.elevator, change.second)
        } else {
            val ranked = recommendations.map { it.elevator }
            ranked + servingElevators.filterNot { it in ranked }
        }
    }
    val mapFloor = departureFloor ?: 1
    var planTab by rememberSaveable(departureFloor, destinationFloor) { mutableIntStateOf(0) }
    val previewFloor = when (planTab) {
        1 -> transfer?.floor ?: mapFloor
        2 -> destinationFloor ?: mapFloor
        else -> mapFloor
    }
    // The preview can scroll off screen while the recommendation cards are visible.
    var openedPlanFloor by rememberSaveable(departureFloor, destinationFloor) { mutableStateOf<Int?>(null) }
    var focusedElevatorNumber by rememberSaveable(departureFloor) { mutableStateOf<Int?>(null) }
    var openedTransfer by rememberSaveable(departureFloor, destinationFloor) { mutableStateOf<TransferMapRoute?>(null) }
    var infoElevatorNumber by rememberSaveable { mutableStateOf<Int?>(null) }
    var detailLeg by rememberSaveable { mutableStateOf<String?>(null) }
    fun openDetails(number: Int, via: TransferMapRoute?) {
        detailLeg = when (number) {
            via?.first -> departureFloor?.let { "${it.floorLabel()} 탑승 → ${via.floor.floorLabel()} 하차" }
            via?.second -> destinationFloor?.let { "${via.floor.floorLabel()} 환승 탑승 → ${it.floorLabel()} 하차" }
            else -> null
        }
        infoElevatorNumber = number
    }
    fun openMap(floor: Int, focus: Int?) {
        focusedElevatorNumber = focus
        openedTransfer = transfer
        openedPlanFloor = floor
    }

    MapScreenTheme {
        Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            val windowWidth = LocalWindowInfo.current.containerSize.width
            LazyVerticalGrid(
                columns = GridCells.Fixed(if (LocalDensity.current.fontScale > 1.3f ||
                    windowWidth < with(LocalDensity.current) { 340.dp.roundToPx() }) 1 else 2),
                state = gridState,
                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    HomeHeader(headerActions)
                }
                if (nextClass != null && campusMinute != null) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        NextClassCard(
                            next = nextClass, campusMinute = campusMinute, manualDepartureFloor = manualDepartureFloor,
                            onApplyRoute = { floor ->
                                viewModel.applyClassRoute(floor, nextClass.departureFloor)
                                appliedClassDestination = floor
                                // The two preceding items are the heading and this next-class card.
                                scope.launch { gridState.scrollToItem(2) }
                            },
                            onOpenTimetable = onOpenTimetable,
                        )
                    }
                }
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column(
                        modifier = Modifier.padding(horizontal = 4.dp),
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            FloorSelector(
                                label = "현재층 (출발층)", selectedFloor = departureFloor,
                                floors = building310Floors, onFloorSelected = viewModel::setDepartureFloor,
                                modifier = Modifier.weight(1f),
                            )
                            FloorSelector(
                                label = "목적층", selectedFloor = destinationFloor,
                                floors = building310Floors,
                                onFloorSelected = {
                                    appliedClassDestination = null
                                    viewModel.setDestinationFloor(it)
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (appliedTimetableFloor != null) {
                            Text(
                                "수업 목적층 ${appliedTimetableFloor.floorLabel()} 적용",
                                Modifier.padding(top = 8.dp).semantics { liveRegion = LiveRegionMode.Polite },
                                style = MaterialTheme.typography.titleSmall,
                            )
                        }
                        // 직접 선택과 시간표 적용 모두 도면 위에서 같은 추천 결과를 보여 준다.
                        Surface(
                            modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                        ) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("추천 엘리베이터", style = MaterialTheme.typography.titleMedium)
                                when {
                                    departureFloor == null -> Text("추천을 보려면 현재층을 선택해 주세요.")
                                    sameFloor -> Text("출발층과 목적층이 같습니다.")
                                    elevators.isEmpty() -> Text("모의 운행 응답 대기 중입니다. 서버 연결을 확인해 주세요.")
                                    firstChoice != null -> {
                                        val elevatorId = firstChoice.elevator.id
                                        val name = planElevators.values.firstOrNull { it.mockId == elevatorId }
                                            ?.displayName ?: elevatorId
                                        Text(
                                            if (destinationFloor == null) "모의 우선 추천 · $name"
                                            else "모의 직행 · $name",
                                            style = MaterialTheme.typography.titleLarge,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                        Text(firstChoice.pickupLabel(), style = MaterialTheme.typography.bodyMedium)
                                        PrimaryActionButton(text = "추천 호기 상세", onClick = {
                                            viewModel.selectElevator(elevatorId)
                                            onElevatorClick(elevatorId)
                                        })
                                    }
                                    transfer != null -> {
                                        Text("모의 환승 · ${transfer.floor.floorLabel()}에서 1회 환승")
                                        Text("${transfer.first}번 → ${transfer.second}번 엘리베이터",
                                            style = MaterialTheme.typography.titleLarge,
                                            color = MaterialTheme.colorScheme.primary)
                                    }
                                    elevators.none { it.hasFreshObservation(nowMillis) } -> Text("운행 정보 갱신 대기 중입니다.")
                                    destinationFloor == null -> Text("현재층에서 이용 가능한 엘리베이터가 없습니다.")
                                    else -> Text("현재 이용 가능한 직행 또는 1회 환승 경로가 없습니다.")
                                }
                            }
                        }
                    }
                }
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column {
                        TextButton(onClick = {
                            appliedClassDestination = null
                            viewModel.swapRoute()
                        }, enabled = route.isComplete) {
                            Text("층 바꾸기 ⇄")
                        }
                        if (transfer != null && departureFloor != null && destinationFloor != null) {
                            TransferRecommendationPanel(
                                departureFloor, destinationFloor, transfer,
                                onShowMap = { openMap(transfer.floor, null) },
                                onShowDetails = { openDetails(it, transfer) },
                            )
                        }
                    }
                }
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = planTab == 0 || planTab == 1 && transfer == null,
                                onClick = { planTab = 0 },
                                label = { Text("출발층 도면") },
                                modifier = Modifier.weight(1f),
                            )
                            if (transfer != null) {
                                FilterChip(selected = planTab == 1, onClick = { planTab = 1 },
                                    label = { Text("환승층 도면") }, modifier = Modifier.weight(1f))
                            }
                            FilterChip(
                                selected = planTab == 2,
                                onClick = { planTab = 2 },
                                label = { Text("목적층 도면") },
                                enabled = destinationFloor != null,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        BuildingFloorPlan(
                            floor = previewFloor,
                            departureFloor = departureFloor,
                            destinationFloor = destinationFloor,
                            onExpand = { openMap(previewFloor, null) },
                            onNumberClick = { openDetails(it, transfer) },
                            transfer = transfer,
                        )
                    }
                }
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column(modifier = Modifier.padding(horizontal = 4.dp)) {
                        Text(
                            if (change != null) "추천 엘리베이터 · 환승 1회" else "엘리베이터 운행 정보",
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text("모의 운행 · 번호는 앱의 도면 안내용입니다.",
                            style = MaterialTheme.typography.bodySmall)
                        Text(
                            when {
                                sameFloor -> "출발층과 목적층이 같습니다."
                                elevators.isEmpty() -> "첫 운행 응답 대기 중입니다."
                                elevators.none { it.hasFreshObservation(nowMillis) } ->
                                    "운행 정보 갱신 지연 · 재조회 대기 중입니다."
                                change != null -> "${change.transferFloor.floorLabel()}에서 갈아타세요. 탑승 순서대로 표시합니다."
                                route.isComplete && recommendations.isEmpty() && transfer == null ->
                                    "현재 이용 가능한 직행 또는 1회 환승 경로가 없습니다."
                                servingElevators.isEmpty() -> "두 층을 잇는 직행 호기가 없습니다."
                                departureFloor == null -> "출발층을 선택하면 모의 호기를 추천합니다."
                                recommendations.isEmpty() -> "선택한 층에서 이용 가능한 모의 호기가 없습니다."
                                else -> "이용 가능 ${recommendations.size}대 · 모의 탑승 순서"
                            },
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
                items(
                    items = cardElevators,
                    key = { it.id },
                ) { elevator ->
                    val firstLeg = change?.first?.elevator?.id == elevator.id
                    val secondLeg = change?.second?.id == elevator.id
                    val board = if (secondLeg) change?.transferFloor else departureFloor
                    val exit = if (firstLeg) change?.transferFloor else destinationFloor
                    val blocked = elevator.recommendationBlock(board, exit, nowMillis)
                    val enabled = blocked == null
                    val recommendationLabel = when {
                        blocked != null -> blocked.displayReason()
                        change != null && board != null && exit != null -> {
                            val action = if (firstLeg) "첫 탑승" else "환승"
                            "$action · ${board.floorLabel()} → ${exit.floorLabel()}"
                        }
                        firstChoice != null && firstChoice.elevator.id == elevator.id ->
                            "우선 추천 · ${firstChoice.pickupLabel()}"
                        firstChoice != null -> "이용 가능"
                        else -> null
                    }
                    val number = elevator.id.removePrefix("mock-elevator-").toIntOrNull()
                    ElevatorCard(
                        elevator = elevator, selected = elevator.id == selectedElevatorId,
                        enabled = enabled, nowMillis = nowMillis,
                        recommendationLabel = recommendationLabel,
                        number = number,
                        showMapButton = number != null && board != null &&
                            floorPlanMarkers.getValue(board).any { it.number == number },
                        onShowOnMap = { openMap(board ?: mapFloor, number) },
                        onClick = {
                            viewModel.selectElevator(elevator.id)
                            onElevatorClick(elevator.id)
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
        openedPlanFloor?.let { initialFloor ->
            val activeTransfer = openedTransfer?.takeIf { t ->
                elevators.any { it.id == planElevators.getValue(t.first).mockId && it.canRecommend(departureFloor, t.floor, nowMillis) } &&
                    elevators.any { it.id == planElevators.getValue(t.second).mockId && it.canRecommend(t.floor, destinationFloor, nowMillis) }
            }
            FloorPlanViewer(
                initialFloor = initialFloor,
                departureFloor = departureFloor,
                destinationFloor = destinationFloor,
                focusNumber = focusedElevatorNumber,
                onNumberClick = { openDetails(it, activeTransfer) },
                onClose = { openedPlanFloor = null },
                transfer = activeTransfer,
                routeUnavailable = openedTransfer != null && activeTransfer == null,
            )
        }
        infoElevatorNumber?.let { number ->
            val plan = planElevators.getValue(number)
            PlanElevatorDetails(
                elevator = plan,
                status = elevators.firstOrNull { it.id == plan.mockId },
                nowMillis = nowMillis,
                transferLeg = detailLeg,
                servesSelectedTrip = plan.servesTrip(departureFloor, destinationFloor),
                onClose = { infoElevatorNumber = null },
                favoriteContent = {
                    elevators.firstOrNull { it.id == plan.mockId }?.let { favoriteContent(it.id) }
                },
            )
        }
    }
}

private fun ElevatorRecommendation.pickupLabel(): String = when {
    floorSteps > 0 -> "출발층까지 ${floorSteps}개 층 구간" +
        if (stopsBeforePickup > 0) " · 중간 정차 ${stopsBeforePickup}회" else ""
    elevator.doorStatus == DoorStatus.OPEN -> "출발층에서 문 열림"
    elevator.doorStatus == DoorStatus.OPENING -> "출발층에서 문 열리는 중"
    else -> "출발층에 있음"
}

private fun RecommendationBlock.displayReason(): String = when (this) {
    RecommendationBlock.EMERGENCY_ACCESS_UNCONFIRMED -> "일반 탑승 가능 여부 확인 전"
    RecommendationBlock.STOP_FLOORS_UNKNOWN -> "정차층 확인 중"
    RecommendationBlock.UNSERVED_ROUTE -> "선택한 층에 미정차"
    RecommendationBlock.STALE_OBSERVATION -> "운행 정보 갱신 대기"
    RecommendationBlock.MAINTENANCE -> "점검 중 · 추천 제외"
    RecommendationBlock.OUT_OF_SERVICE -> "운행 중지"
    RecommendationBlock.FULL -> "만차 · 추천 제외"
    RecommendationBlock.SAME_FLOOR -> "출발층과 목적층이 같음"
}

