package com.cau.lift.ui.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.cau.lift.data.model.Direction
import com.cau.lift.data.model.DoorStatus
import com.cau.lift.data.model.Elevator
import com.cau.lift.data.model.OperationStatus
import com.cau.lift.data.model.floorLabel
import com.cau.lift.ui.home.MapScreenTheme

@Composable
fun ElevatorDetailScreen(
    elevator: Elevator?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    MapScreenTheme {
        Surface(modifier = modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Surface(color = MaterialTheme.colorScheme.primary) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        TextButton(onClick = onBack) {
                            Text("← 뒤로", color = MaterialTheme.colorScheme.onPrimary)
                        }
                        Text("엘리베이터 상세", style = MaterialTheme.typography.titleLarge)
                    }
                }
                Text("Mock 데이터 · 실제 운행 정보가 아닙니다",
                    modifier = Modifier.padding(horizontal = 16.dp),
                    style = MaterialTheme.typography.labelMedium)
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(20.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        if (elevator == null) {
                            Text("선택한 엘리베이터 정보를 찾을 수 없습니다.")
                        } else {
                            Text("호기 ID: ${elevator.id}", style = MaterialTheme.typography.titleLarge)
                            ElevatorDoorIllustration(elevator.id, elevator.doorStatus)
                            Text("현재층", style = MaterialTheme.typography.labelLarge)
                            Text(elevator.currentFloor.floorLabel(),
                                style = MaterialTheme.typography.displayLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary)
                            val direction = when (elevator.direction) {
                                Direction.UP -> "↑ 상승 중"
                                Direction.DOWN -> "↓ 하강 중"
                                Direction.IDLE -> "— 대기 중"
                            }
                            Text(direction, style = MaterialTheme.typography.headlineSmall)
                            val operation = when (elevator.operationStatus) {
                                OperationStatus.NORMAL -> "정상 운행"
                                OperationStatus.MAINTENANCE -> "점검 중"
                                OperationStatus.OUT_OF_SERVICE -> "운행 중지"
                            }
                            DetailInfoRow("운행 상태", operation)
                            HorizontalDivider()
                            val door = when (elevator.doorStatus) {
                                DoorStatus.OPEN -> "열림"
                                DoorStatus.CLOSED -> "닫힘"
                                DoorStatus.OPENING -> "열리는 중"
                                DoorStatus.CLOSING -> "닫히는 중"
                            }
                            DetailInfoRow("문 상태", door)
                            HorizontalDivider()
                            DetailInfoRow("현재 하중", "정보 없음")
                            HorizontalDivider()
                            DetailInfoRow("정격하중", "정보 없음")
                            HorizontalDivider()
                            DetailInfoRow("적재율", elevator.loadPercent?.let { "$it%" } ?: "정보 없음")
                            Text("현재·정격하중의 kg 정보는 제공되지 않았습니다.",
                                style = MaterialTheme.typography.bodySmall)
                            HorizontalDivider()
                            DetailInfoRow("정차 가능 층 (가정)",
                                elevator.servedFloors.joinToString(" · ") { it.floorLabel() }
                                    .ifEmpty { "정보 없음" })
                            Text("예정 정차층 (Mock 목적층)", style = MaterialTheme.typography.labelLarge)
                            Text(elevator.destinationFloors.joinToString(" · ") { it.floorLabel() }
                                .ifEmpty { "없음" })
                        }
                    }
                }
            }
        }
    }
}
