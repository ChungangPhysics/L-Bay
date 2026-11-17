package com.cau.lift.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.cau.lift.data.model.Direction
import com.cau.lift.data.model.Elevator
import com.cau.lift.data.model.OperationStatus

/** 실제 도면 및 좌표와 무관한 임시 영역. 마커는 목록 순서로 배치한다. */
@Composable
fun BuildingMapPlaceholder(
    zones: Map<String, List<Elevator>>,
    selectedZoneId: String,
    onZoneClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("310관 도면 영역", style = MaterialTheme.typography.titleMedium)
            Text("도면 Placeholder · 실제 이미지 적용 예정")
            Text("가상 구역·마커는 실제 위치와 무관합니다.",
                style = MaterialTheme.typography.bodySmall)
            zones.entries.forEachIndexed { zoneIndex, (zoneId, zone) ->
                val isSelected = zoneId == selectedZoneId
                Surface(
                    onClick = { onZoneClick(zoneId) },
                    modifier = Modifier.fillMaxWidth().semantics { selected = isSelected },
                    shape = RoundedCornerShape(8.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surface,
                    border = BorderStroke(if (isSelected) 2.dp else 1.dp,
                        if (isSelected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outline),
                ) {
                    Column(modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("가상 구역 ${zoneIndex + 1}", style = MaterialTheme.typography.labelMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            zone.forEach { elevator ->
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                ) {
                                    Column(modifier = Modifier.padding(10.dp)) {
                                        Text(elevator.id, style = MaterialTheme.typography.labelSmall)
                                        val direction = when (elevator.direction) {
                                            Direction.UP -> "↑"
                                            Direction.DOWN -> "↓"
                                            Direction.IDLE -> "—"
                                        }
                                        Text("${elevator.currentFloor}층 $direction")
                                        Text(
                                            when (elevator.operationStatus) {
                                                OperationStatus.NORMAL -> "정상 운행"
                                                OperationStatus.MAINTENANCE -> "점검 중"
                                                OperationStatus.OUT_OF_SERVICE -> "운행 중지"
                                            },
                                            style = MaterialTheme.typography.labelSmall,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

