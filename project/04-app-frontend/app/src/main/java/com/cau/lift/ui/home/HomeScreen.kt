package com.cau.lift.ui.home

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import com.cau.lift.data.model.OperationStatus
import com.cau.lift.data.model.building310Floors
import com.cau.lift.data.model.floorLabel
import com.cau.lift.data.model.mockZoneOn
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
    val recommendations = departureFloor?.let { recommendElevators(elevators, it, destinationFloor) }.orEmpty()
    val firstChoice = recommendations.firstOrNull()
    val availableElevators = if (firstChoice != null) {
        recommendations.map { it.elevator }
    } else {
        elevators.filter { it.canBoard(departureFloor, destinationFloor) }
    }
    val mapFloor = departureFloor ?: 1
    // The preview can scroll off screen while the recommendation cards are visible.
    var showFloorPlan by rememberSaveable(departureFloor) { mutableStateOf(false) }
    var focusedElevatorId by rememberSaveable(departureFloor) { mutableStateOf<String?>(null) }

    MapScreenTheme {
        Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            LazyColumn(
                contentPadding = PaddingValues(bottom = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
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
                item {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        FloorSelector(
                            label = "이용층 (출발층)", selectedFloor = departureFloor,
                            floors = building310Floors, onFloorSelected = viewModel::setDepartureFloor,
                            modifier = Modifier.weight(1f),
                        )
                        FloorSelector(
                            label = "목적층", selectedFloor = destinationFloor,
                            floors = building310Floors, onFloorSelected = viewModel::setDestinationFloor,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                item {
                    BuildingFloorPlan(
                        floor = mapFloor,
                        onExpand = {
                            focusedElevatorId = null
                            showFloorPlan = true
                        },
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
                item {
                    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                        Text("엘리베이터 운행 시연", style = MaterialTheme.typography.titleMedium)
                        Text("모의 운행 · 추천 구역은 시연용 위치입니다.",
                            style = MaterialTheme.typography.bodySmall)
                        Text(
                            when {
                                departureFloor == null -> "출발층을 선택하면 모의 호기를 추천합니다."
                                sameFloor -> "출발층과 목적층이 같습니다."
                                recommendations.isEmpty() -> "선택한 층에서 이용 가능한 모의 호기가 없습니다."
                                else -> "이용 가능 ${recommendations.size}대 · 모의 탑승 순서"
                            },
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
                items(
                    items = (availableElevators + elevators.filterNot {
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
                    val zone = if (recommendationLabel != null) elevator.mockZoneOn(mapFloor) else null
                    ElevatorCard(
                        elevator = elevator, selected = elevator.id == selectedElevatorId,
                        enabled = enabled, recommendationLabel = recommendationLabel,
                        missesSelectedFloor = !elevator.servesRoute(departureFloor, destinationFloor) &&
                            elevator.operationStatus == OperationStatus.NORMAL,
                        zoneName = zone?.name,
                        onShowOnMap = {
                            focusedElevatorId = elevator.id
                            showFloorPlan = true
                        },
                        onClick = {
                            viewModel.selectElevator(elevator.id)
                            onElevatorClick(elevator.id)
                        },
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    )
                }
            }
        }
        if (showFloorPlan) {
            FloorPlanViewer(
                floor = mapFloor,
                focusZone = elevators.firstOrNull { it.id == focusedElevatorId }?.mockZoneOn(mapFloor),
                onClose = { showFloorPlan = false },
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

