package com.cau.lift.ui.detail

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.cau.lift.data.model.DoorStatus

@Composable
fun ElevatorDoorIllustration(
    elevatorId: String,
    doorStatus: DoorStatus,
    modifier: Modifier = Modifier,
) {
    val opening = remember(elevatorId) {
        Animatable(if (doorStatus == DoorStatus.OPEN || doorStatus == DoorStatus.CLOSING) 1f else 0f)
    }
    LaunchedEffect(elevatorId, doorStatus) {
        when (doorStatus) {
            DoorStatus.OPEN, DoorStatus.OPENING -> opening.animateTo(1f, tween(900))
            DoorStatus.CLOSED, DoorStatus.CLOSING -> opening.animateTo(0f, tween(900))
        }
    }
    val description = when (doorStatus) {
        DoorStatus.OPEN -> "문 열림"
        DoorStatus.CLOSED -> "문 닫힘"
        DoorStatus.OPENING -> "문 열리는 중"
        DoorStatus.CLOSING -> "문 닫히는 중"
    }
    val frame = MaterialTheme.colorScheme.primary
    Canvas(
        modifier = modifier.fillMaxWidth().height(220.dp)
            .semantics { contentDescription = "$elevatorId 엘리베이터 정면, $description" },
    ) {
        val left = size.width * 0.18f
        val width = size.width * 0.64f
        val top = 12.dp.toPx()
        val height = size.height - top
        drawRect(frame, Offset(left, 0f), Size(width, size.height))
        val inset = 12.dp.toPx()
        val innerLeft = left + inset
        val innerWidth = width - inset * 2
        val bottom = height - inset
        drawRect(Color(0xFF263445), Offset(innerLeft, top), Size(innerWidth, bottom))
        clipRect(innerLeft, top, innerLeft + innerWidth, top + bottom) {
            val half = innerWidth / 2
            val shift = half * opening.value
            drawRect(Color(0xFFB8C7D8), Offset(innerLeft - shift, top), Size(half, bottom))
            drawRect(Color(0xFFD6DFE9), Offset(innerLeft + half + shift, top), Size(half, bottom))
            drawLine(frame, Offset(innerLeft + half - shift, top),
                Offset(innerLeft + half - shift, top + bottom), 2.dp.toPx())
        }
    }
}
