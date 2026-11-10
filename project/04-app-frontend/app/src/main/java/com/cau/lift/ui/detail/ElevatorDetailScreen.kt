package com.cau.lift.ui.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.cau.lift.data.model.Direction
import com.cau.lift.data.model.DoorStatus
import com.cau.lift.data.model.Elevator
import com.cau.lift.data.model.OperationStatus

@Composable
fun ElevatorDetailScreen(
    elevator: Elevator?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        TextButton(onClick = onBack) { Text("← 뒤로 가기") }
        Text("엘리베이터 상세", style = MaterialTheme.typography.headlineSmall)
        Text("Mock 데이터 · 실제 운행 정보가 아닙니다")
        if (elevator == null) {
            Text("선택한 엘리베이터 정보를 찾을 수 없습니다.")
        } else {
            Text("호기 ID: ${elevator.id}")
            Text("현재층: ${elevator.currentFloor}층")
            val direction = when (elevator.direction) {
                Direction.UP -> "상승 중"
                Direction.DOWN -> "하강 중"
                Direction.IDLE -> "대기 중"
            }
            Text("운행 방향: $direction")
            val doorStatus = when (elevator.doorStatus) {
                DoorStatus.OPEN -> "열림"
                DoorStatus.CLOSED -> "닫힘"
                DoorStatus.OPENING -> "열리는 중"
                DoorStatus.CLOSING -> "닫히는 중"
            }
            Text("문 상태: $doorStatus")
            val operationStatus = when (elevator.operationStatus) {
                OperationStatus.NORMAL -> "정상 운행"
                OperationStatus.MAINTENANCE -> "점검 중"
                OperationStatus.OUT_OF_SERVICE -> "운행 중지"
            }
            Text("운행 상태: $operationStatus")
            Text("탑승 부하: ${elevator.loadPercent?.let { "$it%" } ?: "정보 없음"}")
            val destinations = elevator.destinationFloors.joinToString(" · ") { "${it}층" }
            Text("목적층: ${destinations.ifEmpty { "없음" }}")
        }
    }
}
