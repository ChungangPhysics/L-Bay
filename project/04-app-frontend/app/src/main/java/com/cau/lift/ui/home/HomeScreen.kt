package com.cau.lift.ui.home

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.cau.lift.data.model.DoorStatus
import com.cau.lift.data.model.ElevatorRecommendation
import com.cau.lift.data.model.building310Floors
import com.cau.lift.data.model.floorLabel
import com.cau.lift.data.model.floorPlanMarkers
import com.cau.lift.data.model.planElevators
import com.cau.lift.data.model.recommendElevators
import com.cau.lift.viewmodel.ElevatorViewModel

@Composable
fun HomeScreen(
    viewModel: ElevatorViewModel,
    modifier: Modifier = Modifier,
    onElevatorClick: (String) -> Unit = {},
) {
    val elevators by viewModel.elevators.collectAsState()
    val departureFloor by viewModel.departureFloor.collectAsState()
    val destinationFloor by viewModel.destinationFloor.collectAsState()
    val selectedElevatorId by viewModel.selectedElevatorId.collectAsState()
    val sameFloor = departureFloor != null && departureFloor == destinationFloor
    val servingElevators = elevators.filter { it.servesRoute(departureFloor, destinationFloor) }
    val recommendations = departureFloor?.let {
        recommendElevators(servingElevators, it, destinationFloor)
    }.orEmpty()
    val firstChoice = recommendations.firstOrNull()
    val availableElevators = if (firstChoice != null) {
        recommendations.map { it.elevator }
    } else {
        servingElevators.filter { it.canBoard(departureFloor, destinationFloor) }
    }
    val mapFloor = departureFloor ?: 1
    var showDestinationPlan by rememberSaveable { mutableStateOf(false) }
    val previewingDestination = showDestinationPlan && destinationFloor != null
    val previewFloor = if (previewingDestination) destinationFloor ?: mapFloor else mapFloor
    // The preview can scroll off screen while the recommendation cards are visible.
    var openedPlanFloor by rememberSaveable(departureFloor) { mutableStateOf<Int?>(null) }
    var focusedElevatorNumber by rememberSaveable(departureFloor) { mutableStateOf<Int?>(null) }
    var infoElevatorNumber by rememberSaveable { mutableStateOf<Int?>(null) }

    MapScreenTheme {
        Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(start = 8.dp, end = 8.dp, bottom = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Surface(color = MaterialTheme.colorScheme.primary) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Text("CAU lift", style = MaterialTheme.typography.headlineMedium)
                            Text("310관", style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Row(
                        modifier = Modifier.padding(horizontal = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        FloorSelector(
                            label = "현재층 (출발층)", selectedFloor = departureFloor,
                            floors = building310Floors, onFloorSelected = viewModel::setDepartureFloor,
                            modifier = Modifier.weight(1f),
                        )
                        FloorSelector(
                            label = "목적층", selectedFloor = destinationFloor,
                            floors = building310Floors,
                            onFloorSelected = {
                                if (it == null) showDestinationPlan = false
                                viewModel.setDestinationFloor(it)
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = !previewingDestination,
                                onClick = { showDestinationPlan = false },
                                label = { Text("출발층 도면") },
                                modifier = Modifier.weight(1f),
                            )
                            FilterChip(
                                selected = previewingDestination,
                                onClick = { showDestinationPlan = true },
                                label = { Text("목적층 도면") },
                                enabled = destinationFloor != null,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        BuildingFloorPlan(
                            floor = previewFloor,
                            departureFloor = departureFloor,
                            destinationFloor = destinationFloor,
                            onExpand = {
                                focusedElevatorNumber = null
                                openedPlanFloor = previewFloor
                            },
                            onNumberClick = { infoElevatorNumber = it },
                        )
                    }
                }
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column(modifier = Modifier.padding(horizontal = 4.dp)) {
                        Text("엘리베이터 운행 시연", style = MaterialTheme.typography.titleMedium)
                        Text("모의 운행 · 번호는 앱의 도면 안내용입니다.",
                            style = MaterialTheme.typography.bodySmall)
                        Text(
                            when {
                                sameFloor -> "출발층과 목적층이 같습니다."
                                servingElevators.isEmpty() -> "선택한 층에 정차하는 모의 호기가 없습니다."
                                departureFloor == null -> "출발층을 선택하면 모의 호기를 추천합니다."
                                recommendations.isEmpty() -> "선택한 층에서 이용 가능한 모의 호기가 없습니다."
                                else -> "이용 가능 ${recommendations.size}대 · 모의 탑승 순서"
                            },
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
                items(
                    items = (availableElevators + servingElevators.filterNot {
                        it.canBoard(departureFloor, destinationFloor)
                    }),
                    key = { it.id },
                ) { elevator ->
                    val enabled = elevator.canBoard(departureFloor, destinationFloor)
                    val recommendationLabel = when {
                        firstChoice != null && firstChoice.elevator.id == elevator.id ->
                            "우선 추천 · ${firstChoice.pickupLabel()}"
                        enabled && firstChoice != null -> "이용 가능"
                        else -> null
                    }
                    val number = elevator.id.removePrefix("mock-elevator-").toIntOrNull()
                    ElevatorCard(
                        elevator = elevator, selected = elevator.id == selectedElevatorId,
                        enabled = enabled, recommendationLabel = recommendationLabel,
                        number = number,
                        showMapButton = number != null && departureFloor != null &&
                            floorPlanMarkers.getValue(mapFloor).any { it.number == number },
                        onShowOnMap = {
                            focusedElevatorNumber = number
                            openedPlanFloor = mapFloor
                        },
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
            FloorPlanViewer(
                initialFloor = initialFloor,
                departureFloor = departureFloor,
                destinationFloor = destinationFloor,
                focusNumber = focusedElevatorNumber,
                onNumberClick = { infoElevatorNumber = it },
                onClose = { openedPlanFloor = null },
            )
        }
        infoElevatorNumber?.let { number ->
            val plan = planElevators.getValue(number)
            PlanElevatorDetails(
                elevator = plan,
                status = elevators.firstOrNull { it.id == plan.mockId },
                servesSelectedTrip = plan.servesTrip(departureFloor, destinationFloor),
                onClose = { infoElevatorNumber = null },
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

