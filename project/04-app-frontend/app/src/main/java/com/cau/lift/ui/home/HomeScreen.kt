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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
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
    val selectedZoneId by viewModel.selectedZoneId.collectAsState()
    // 실제 구역 정보가 없어 두 대씩 묶은 UI용 임시 구역이다.
    val zones = elevators.chunked(2).mapIndexed { index, zone ->
        "mock-zone-${index + 1}" to zone
    }.toMap()
    val zoneIndex = zones.keys.indexOf(selectedZoneId)
    val selectedZone = zones[selectedZoneId].orEmpty()
    val matchingElevators = selectedZone.filter { elevator ->
        elevator.servesRoute(departureFloor, destinationFloor)
    }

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
                            floors = mockFloors, onFloorSelected = viewModel::setDepartureFloor,
                            modifier = Modifier.weight(1f),
                        )
                        FloorSelector(
                            label = "목적층", selectedFloor = destinationFloor,
                            floors = mockFloors, onFloorSelected = viewModel::setDestinationFloor,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Text("Mock 데이터 · 가상 선택 범위 1~9층",
                        modifier = Modifier.padding(horizontal = 16.dp),
                        style = MaterialTheme.typography.labelSmall)
                }
                item {
                    BuildingMapPlaceholder(
                        zones = zones, selectedZoneId = selectedZoneId,
                        onZoneClick = viewModel::selectZone,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
                item {
                    Column(modifier = Modifier.padding(horizontal = 16.dp)) {
                        Text(if (zoneIndex >= 0) "가상 구역 ${zoneIndex + 1}" else "구역을 선택해 주세요",
                            style = MaterialTheme.typography.titleMedium)
                        val departure = departureFloor?.let { "${it}층" } ?: "출발층 미선택"
                        val destination = destinationFloor?.let { "${it}층" } ?: "목적층 미선택"
                        Text("$departure → $destination · 해당 호기 ${matchingElevators.size}대",
                            style = MaterialTheme.typography.bodySmall)
                        if (departureFloor == null || destinationFloor == null) {
                            Text("두 층을 모두 선택하면 정차 가능한 호기를 확인할 수 있습니다.",
                                style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
                if (matchingElevators.isEmpty()) {
                    item {
                        Text("선택한 구역에 해당 층 조건으로 이용 가능한 호기가 없습니다.",
                            modifier = Modifier.padding(horizontal = 16.dp))
                    }
                }
                items(items = matchingElevators, key = { it.id }) { elevator ->
                    ElevatorCard(
                        elevator = elevator, selected = elevator.id == selectedElevatorId,
                        onClick = {
                            viewModel.selectElevator(elevator.id)
                            onElevatorClick(elevator.id)
                        },
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    )
                }
            }
        }
    }
}

private val mockFloors = (1..9).toList()

