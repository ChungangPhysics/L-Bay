package com.cau.lift.ui.home

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.cau.lift.data.model.Direction
import com.cau.lift.data.model.Elevator
import com.cau.lift.data.model.OperationStatus
import com.cau.lift.data.model.floorLabel
import com.cau.lift.data.model.planElevators
import com.cau.lift.ui.detail.observationLabel

@Composable
fun ElevatorCard(
    elevator: Elevator,
    selected: Boolean,
    enabled: Boolean,
    nowMillis: Long,
    recommendationLabel: String?,
    number: Int?,
    showMapButton: Boolean,
    onShowOnMap: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    recommended: Boolean = false,
) {
    val accent = if (enabled) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.onSurfaceVariant

    Card(
        onClick = onClick,
        modifier = modifier
            .height((200f * LocalDensity.current.fontScale.coerceAtLeast(1f)).dp)
            .semantics { this.selected = selected },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = when {
                !enabled -> MaterialTheme.colorScheme.surfaceVariant
                selected -> MaterialTheme.colorScheme.secondaryContainer
                else -> MaterialTheme.colorScheme.surface
            },
        ),
        border = BorderStroke(
            width = if (recommended) 2.dp else 1.dp,
            color = if (recommended) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
        ),
    ) {
        Column(
            modifier = Modifier.fillMaxHeight().padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = if (recommended && number != null) "★ 추천  ${number}번"
                    else number?.let { planElevators[it]?.displayName } ?: elevator.id,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
            )
            val fresh = elevator.hasFreshObservation(nowMillis)
            if (fresh) {
                ElevatorMovement(elevator, enabled, accent)
            }
            if (!fresh) Text(elevator.observationLabel(nowMillis), style = MaterialTheme.typography.bodySmall)
            val boardingLabel = when {
                recommendationLabel == "추천" -> null
                recommendationLabel != null -> recommendationLabel
                fresh && elevator.operationStatus == OperationStatus.NORMAL && elevator.isFull -> "만차"
                else -> null
            }
            if (boardingLabel != null) {
                Text(boardingLabel, color = accent, style = MaterialTheme.typography.labelMedium)
            }
            Spacer(Modifier.weight(1f))
            if (showMapButton) {
                TextButton(onClick = onShowOnMap) { Text("도면에서 보기") }
            }
        }
    }
}

@Composable
private fun ElevatorMovement(elevator: Elevator, enabled: Boolean, accent: Color) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = elevator.currentFloor.floorLabel(),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = accent,
        )
        val directionModifier = if (enabled && elevator.direction != Direction.IDLE) {
            val offset by rememberInfiniteTransition(label = "운행 방향").animateFloat(
                initialValue = 0f,
                targetValue = if (elevator.direction == Direction.UP) -3f else 3f,
                animationSpec = infiniteRepeatable(tween(550), RepeatMode.Reverse),
                label = "방향 표시",
            )
            Modifier.offset { IntOffset(x = 0, y = offset.dp.roundToPx()) }
        } else Modifier
        Text(
            text = when (elevator.direction) {
                Direction.UP -> "↑ 상승"
                Direction.DOWN -> "↓ 하강"
                Direction.IDLE -> "대기 중"
            },
            style = MaterialTheme.typography.labelMedium,
            color = accent,
            modifier = directionModifier,
        )
    }
    Text(
        text = when (elevator.operationStatus) {
            OperationStatus.NORMAL -> "정상 운행"
            OperationStatus.MAINTENANCE -> "점검 중"
            OperationStatus.OUT_OF_SERVICE -> "운행 중지"
        },
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}
