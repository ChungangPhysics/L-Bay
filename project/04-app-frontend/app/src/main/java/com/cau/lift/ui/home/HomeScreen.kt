package com.cau.lift.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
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

    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Color(0xFF0062EF),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFE2EFFF),
            onPrimaryContainer = Color(0xFF003E91),
            background = Color(0xFFFAFCFF),
            surface = Color.White,
            onSurface = Color(0xFF101B44),
            onSurfaceVariant = Color(0xFF596C86),
            surfaceVariant = Color(0xFFEDF3F9),
            outline = Color(0xFFCDDAEA),
        ),
        typography = MaterialTheme.typography,
    ) {
        Scaffold(modifier = modifier.fillMaxSize()) { innerPadding ->
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentPadding = PaddingValues(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "엘리베이터",
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "310관",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "Mock 데이터 · 실제 운행 정보가 아닙니다",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                item {
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(16.dp),
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                                FloorSelector(
                                    label = "출발층",
                                    selectedFloor = departureFloor,
                                    floors = mockFloors,
                                    onFloorSelected = viewModel::setDepartureFloor,
                                    modifier = Modifier.weight(1f),
                                )
                                FloorSelector(
                                    label = "목적층",
                                    selectedFloor = destinationFloor,
                                    floors = mockFloors,
                                    onFloorSelected = viewModel::setDestinationFloor,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            Text(
                                text = "가상 선택 범위: 1~9층",
                                modifier = Modifier.padding(top = 8.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                items(items = elevators, key = { it.id }) { elevator ->
                    ElevatorCard(
                        elevator = elevator,
                        selected = elevator.id == selectedElevatorId,
                        onClick = {
                            viewModel.selectElevator(elevator.id)
                            onElevatorClick(elevator.id)
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

// 실제 건물의 층 정보가 확정되기 전까지 사용하는 UI용 가상 범위.
private val mockFloors = (1..9).toList()
