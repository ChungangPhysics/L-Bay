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
import com.cau.lift.data.model.Elevator
import com.cau.lift.data.model.floorLabel
import com.cau.lift.data.model.formatStopFloors
import com.cau.lift.data.model.planElevators
import com.cau.lift.ui.home.MapScreenTheme

@Composable
fun ElevatorDetailScreen(
    elevator: Elevator?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    nowMillis: Long = System.currentTimeMillis(),
    favoriteContent: @Composable () -> Unit = {},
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
                Text("모의 운행 정보",
                    modifier = Modifier.padding(horizontal = 16.dp),
                    style = MaterialTheme.typography.labelMedium)
                favoriteContent()
                Surface(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(20.dp),
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) details@{
                        if (elevator == null) {
                            Text("선택한 엘리베이터 정보를 찾을 수 없습니다.")
                        } else {
                            val plan = planElevators.values.firstOrNull { it.mockId == elevator.id }
                            val name = plan?.displayName ?: elevator.id
                            Text(name, style = MaterialTheme.typography.titleLarge)
                            if (plan?.emergencyLabel != null) {
                                Text("안내 ${plan.number}번 · 도면상 비상용. 일반 탑승 가능 여부 확인 전")
                            }
                            val observedNow = maxOf(nowMillis, System.currentTimeMillis())
                            Text(elevator.observationLabel(observedNow), style = MaterialTheme.typography.labelMedium)
                            if (!elevator.hasFreshObservation(observedNow)) {
                                DetailInfoRow("정차층", formatStopFloors(elevator.servedFloors).ifEmpty { "정보 없음" })
                                return@details
                            }
                            ElevatorDoorIllustration(name, elevator)
                            Text("현재층", style = MaterialTheme.typography.labelLarge)
                            Text(elevator.currentFloor.floorLabel(),
                                style = MaterialTheme.typography.displayLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary)
                            Text(elevator.direction.displayLabel, style = MaterialTheme.typography.headlineSmall)
                            DetailInfoRow("운행 상태", elevator.operationStatus.displayLabel)
                            HorizontalDivider()
                            DetailInfoRow("문 상태", elevator.doorStatus.displayLabel)
                            HorizontalDivider()
                            DetailInfoRow("현재 하중", "정보 없음")
                            HorizontalDivider()
                            DetailInfoRow("정격하중", "정보 없음")
                            HorizontalDivider()
                            DetailInfoRow("적재율", elevator.loadPercent?.let { "$it%" } ?: "정보 없음")
                            Text("현재·정격하중의 kg 정보는 제공되지 않았습니다.",
                                style = MaterialTheme.typography.bodySmall)
                            HorizontalDivider()
                            DetailInfoRow("정차층", formatStopFloors(elevator.servedFloors).ifEmpty { "정보 없음" })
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
