package com.cau.lift.ui.home

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.cau.lift.data.model.Direction
import com.cau.lift.data.model.Elevator
import com.cau.lift.data.model.OperationStatus
import com.cau.lift.data.model.floorLabel

@Composable
fun ElevatorCard(
    elevator: Elevator,
    selected: Boolean,
    enabled: Boolean,
    recommendationLabel: String?,
    missesSelectedFloor: Boolean,
    zoneName: String?,
    onShowOnMap: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val accent = if (enabled) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.onSurfaceVariant
    val highlighted = enabled && (selected || elevator.direction == Direction.IDLE)

    Card(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.semantics { this.selected = selected },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = when {
                selected -> MaterialTheme.colorScheme.primaryContainer
                else -> MaterialTheme.colorScheme.surface
            },
            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
            disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        ),
        border = BorderStroke(
            width = if (highlighted) 2.dp else 1.dp,
            color = if (highlighted) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.outline,
        ),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Surface(
                color = accent,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(10.dp),
            ) {
                Box(
                    modifier = Modifier.size(48.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    if (enabled && elevator.direction != Direction.IDLE) {
                        val up = elevator.direction == Direction.UP
                        val offset by rememberInfiniteTransition(label = "운행 방향").animateFloat(
                            initialValue = 0f,
                            targetValue = if (up) -5f else 5f,
                            animationSpec = infiniteRepeatable(tween(550), RepeatMode.Reverse),
                            label = "방향 표시",
                        )
                        Text(if (up) "↑" else "↓", modifier = Modifier.offset {
                            IntOffset(x = 0, y = offset.dp.roundToPx())
                        },
                            style = MaterialTheme.typography.titleLarge)
                    } else {
                        Text("▯▯", style = MaterialTheme.typography.titleLarge)
                    }
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "호기 ID: ${elevator.id}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = elevator.currentFloor.floorLabel(),
                    style = MaterialTheme.typography.headlineLarge,
                    fontWeight = FontWeight.Bold,
                    color = accent,
                )
                Text(
                    text = when (elevator.direction) {
                        Direction.UP -> "↑ 상승 중"
                        Direction.DOWN -> "↓ 하강 중"
                        Direction.IDLE -> "— 대기 중"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = accent,
                )
                Text(
                    text = when (elevator.operationStatus) {
                        OperationStatus.NORMAL -> "정상 운행"
                        OperationStatus.MAINTENANCE -> "점검 중"
                        OperationStatus.OUT_OF_SERVICE -> "운행 중지"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                val boardingLabel = when {
                    recommendationLabel != null -> recommendationLabel
                    elevator.operationStatus == OperationStatus.NORMAL && elevator.isFull -> "만차"
                    missesSelectedFloor -> "선택한 층에 정차하지 않음"
                    else -> null
                }
                if (boardingLabel != null) {
                    Text(
                        boardingLabel,
                        color = accent,
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
                if (zoneName != null) {
                    Text(
                        "$zoneName · 모의 위치",
                        style = MaterialTheme.typography.labelLarge,
                    )
                    TextButton(onClick = onShowOnMap) { Text("도면에서 보기") }
                }
            }
        }
    }
}
