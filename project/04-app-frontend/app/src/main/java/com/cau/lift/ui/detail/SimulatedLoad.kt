package com.cau.lift.ui.detail

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.cau.lift.data.model.Elevator

@Composable
internal fun SimulatedLoad(elevator: Elevator) {
    DetailInfoRow("적재율", elevator.loadPercent?.let { "$it%" } ?: "정보 없음")
    val current = elevator.loadKg
    val rated = elevator.ratedLoadKg
    if (current != null && rated != null) {
        DetailInfoRow("현재 / 정격하중", "$current / $rated kg")
        Text("시뮬레이션 기준값 · 실제 설비의 측정값이 아닙니다.",
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    } else {
        Text("서버에서 하중(kg)을 제공하지 않습니다.", style = MaterialTheme.typography.bodySmall)
    }
}
