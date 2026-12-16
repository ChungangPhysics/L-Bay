package com.cau.lift.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.cau.lift.data.model.Elevator
import com.cau.lift.data.model.PlanElevator
import com.cau.lift.data.model.floorLabel
import com.cau.lift.data.model.formatStopFloors
import com.cau.lift.ui.detail.UpcomingStops
import com.cau.lift.ui.detail.DetailInfoRow
import com.cau.lift.ui.detail.ElevatorDoorIllustration
import com.cau.lift.ui.detail.displayLabel
import com.cau.lift.ui.detail.observationLabel

@Composable
internal fun PlanElevatorDetails(
    elevator: PlanElevator,
    status: Elevator?,
    nowMillis: Long,
    transferLeg: String?,
    servesSelectedTrip: Boolean,
    onClose: () -> Unit,
    favoriteContent: @Composable () -> Unit = {},
) {
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(elevator.displayName) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    if (elevator.emergencyLabel != null)
                        "안내 ${elevator.number}번 · 도면상 비상용. 일반 탑승 가능 여부 확인 전"
                    else "제공 도면 메모 기준 · 앱 안내 번호",
                    style = MaterialTheme.typography.labelMedium,
                )
                transferLeg?.let { Text(it, style = MaterialTheme.typography.titleSmall) }
                Text("정차층", style = MaterialTheme.typography.titleSmall)
                Text(formatStopFloors(elevator.stops.orEmpty()).ifEmpty { "정차층 확인 중" })
                if (servesSelectedTrip) {
                    Text("선택한 두 층에 모두 정차", style = MaterialTheme.typography.bodyMedium)
                }
                Text("운행 정보", style = MaterialTheme.typography.titleSmall)
                favoriteContent()
                if (status == null) {
                    Text("운행 정보를 불러오는 중입니다.")
                } else if (!status.hasFreshObservation(nowMillis)) {
                    Text(status.observationLabel(nowMillis))
                } else {
                    ElevatorDoorIllustration(elevator.displayName, status)
                    DetailInfoRow("현재층", status.currentFloor.floorLabel())
                    DetailInfoRow("운행 방향", status.direction.displayLabel)
                    DetailInfoRow("운행 상태", status.operationStatus.displayLabel)
                    DetailInfoRow("문 상태", status.doorStatus.displayLabel)
                    DetailInfoRow("적재율", status.loadPercent?.let { "$it%" } ?: "정보 없음")
                    Text("예정 정차층", style = MaterialTheme.typography.titleSmall)
                    UpcomingStops(status)
                }
            }
        },
        confirmButton = { TextButton(onClick = onClose) { Text("닫기") } },
    )
}
