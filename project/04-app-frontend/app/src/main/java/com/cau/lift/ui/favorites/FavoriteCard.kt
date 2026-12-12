package com.cau.lift.ui.favorites

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun FavoriteCard(
    favorite: Favorite,
    elevator: Elevator?,
    actionsEnabled: Boolean,
    onOpen: () -> Unit,
    onEditMemo: () -> Unit,
    onDelete: () -> Unit,
) {
    Card(
        onClick = onOpen,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier.padding(start = 16.dp, top = 14.dp, end = 16.dp, bottom = 4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(favoriteElevatorName(favorite.elevatorId), style = MaterialTheme.typography.titleMedium)
            favorite.label?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
            Text(
                if (elevator == null) "운행 정보 없음"
                else "모의 데이터 · ${elevator.currentFloor.floorLabel()} · ${elevator.direction.displayLabel}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            HorizontalDivider(
                modifier = Modifier.padding(top = 6.dp),
                color = MaterialTheme.colorScheme.outlineVariant,
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(onClick = onEditMemo, enabled = actionsEnabled) {
                    Text(if (favorite.label == null) "메모 추가" else "메모 수정")
                }
                TextButton(onClick = onDelete, enabled = actionsEnabled) { Text("즐겨찾기 삭제") }
            }
        }
    }
}
