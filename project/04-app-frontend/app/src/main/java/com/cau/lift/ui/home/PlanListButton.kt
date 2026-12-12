package com.cau.lift.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.cau.lift.data.model.floorLabel
import com.cau.lift.data.model.floorPlanMarkers
import com.cau.lift.data.model.planElevators

@Composable
internal fun PlanListButton(
    floor: Int,
    departureFloor: Int?,
    destinationFloor: Int?,
    transfer: TransferMapRoute?,
    onNumberClick: (Int) -> Unit,
) {
    var showList by rememberSaveable(floor) { mutableStateOf(false) }
    TextButton(onClick = { showList = true }) { Text("호기 목록") }
    if (!showList) return

    val selectedFloors = listOfNotNull(departureFloor, destinationFloor).distinct()
    AlertDialog(
        onDismissRequest = { showList = false },
        title = { Text("${floor.floorLabel()} 호기 목록") },
        text = {
            Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
                floorPlanMarkers.getValue(floor).sortedBy { it.number }.forEach { marker ->
                    val elevator = planElevators.getValue(marker.number)
                    val stops = elevator.stops
                    val transferRole = transfer?.role(marker.number, floor, departureFloor, destinationFloor)
                    val stopLabel = when {
                        stops.isNullOrEmpty() -> "정차층 확인 중"
                        transferRole != null || selectedFloors.isEmpty() -> null
                        !selectedFloors.all { it in stops } -> "선택한 경로에 정차하지 않는 층이 있음"
                        selectedFloors.size == 2 -> "선택한 두 층에 모두 정차"
                        else -> "선택한 층에 정차"
                    }
                    val details = listOfNotNull(
                        transferRole,
                        "일반 탑승 가능 여부 확인 전".takeIf { elevator.emergencyLabel != null },
                        stopLabel,
                    ).joinToString(" · ")
                    Column(
                        modifier = Modifier.fillMaxWidth()
                            .heightIn(min = 56.dp)
                            .clickable(role = Role.Button) {
                                showList = false
                                onNumberClick(marker.number)
                            }
                            .padding(vertical = 8.dp),
                    ) {
                        Text(elevator.displayName, style = MaterialTheme.typography.titleLarge)
                        if (details.isNotEmpty()) {
                            Text(details, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { showList = false }) { Text("닫기") } },
    )
}
