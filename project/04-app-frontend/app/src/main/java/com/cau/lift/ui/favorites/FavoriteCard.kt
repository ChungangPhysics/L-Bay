package com.cau.lift.ui.favorites

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.cau.lift.data.model.Elevator
import com.cau.lift.data.model.Favorite
import com.cau.lift.data.model.favoriteElevatorName
import com.cau.lift.data.model.floorLabel
import com.cau.lift.ui.detail.displayLabel

@Composable
internal fun FavoriteCard(
    favorite: Favorite,
    elevator: Elevator?,
    actionsEnabled: Boolean,
    onOpen: () -> Unit,
    onEditMemo: () -> Unit,
    onDelete: () -> Unit,
) {
    Card(onClick = onOpen, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(favoriteElevatorName(favorite.elevatorId), style = MaterialTheme.typography.titleMedium)
            favorite.label?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
            Text(
                if (elevator == null) "운행 정보 없음"
                else "모의 데이터 · ${elevator.currentFloor.floorLabel()} · ${elevator.direction.displayLabel}"
            )
            TextButton(onClick = onEditMemo, enabled = actionsEnabled) {
                Text(if (favorite.label == null) "메모 추가" else "메모 수정")
            }
            TextButton(onClick = onDelete, enabled = actionsEnabled) { Text("즐겨찾기 삭제") }
        }
    }
}
