package com.cau.lift.ui.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.cau.lift.data.model.Direction
import com.cau.lift.data.model.DoorStatus
import com.cau.lift.data.model.OperationStatus

internal val Direction.displayLabel: String get() = when (this) {
    Direction.UP -> "↑ 상승 중"
    Direction.DOWN -> "↓ 하강 중"
    Direction.IDLE -> "— 대기 중"
}

internal val OperationStatus.displayLabel: String get() = when (this) {
    OperationStatus.NORMAL -> "정상 운행"
    OperationStatus.MAINTENANCE -> "점검 중"
    OperationStatus.OUT_OF_SERVICE -> "운행 중지"
}

internal val DoorStatus.displayLabel: String get() = when (this) {
    DoorStatus.OPEN -> "열림"
    DoorStatus.CLOSED -> "닫힘"
    DoorStatus.OPENING -> "열리는 중"
    DoorStatus.CLOSING -> "닫히는 중"
}

@Composable
fun DetailInfoRow(label: String, value: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(label, modifier = Modifier.weight(1f))
        Text(value, modifier = Modifier.weight(1f))
    }
}
