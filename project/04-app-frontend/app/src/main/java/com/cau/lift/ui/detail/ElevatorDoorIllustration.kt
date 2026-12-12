package com.cau.lift.ui.detail

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import com.cau.lift.R
import com.cau.lift.data.model.Direction
import com.cau.lift.data.model.DoorStatus
import com.cau.lift.data.model.Elevator
import com.cau.lift.data.model.floorLabel

@Composable
fun ElevatorDoorIllustration(
    elevatorName: String,
    elevator: Elevator,
    modifier: Modifier = Modifier,
) {
    val door = elevator.doorStatus
    val opening = remember(elevator.id) {
        Animatable(if (door == DoorStatus.OPEN || door == DoorStatus.CLOSING) 1f else 0f)
    }
    LaunchedEffect(elevator.id, door) {
        when (door) {
            DoorStatus.OPEN -> opening.snapTo(1f)
            DoorStatus.CLOSED -> opening.snapTo(0f)
            DoorStatus.OPENING -> opening.animateTo(1f, tween(930, easing = FastOutSlowInEasing))
            DoorStatus.CLOSING -> opening.animateTo(0f, tween(930, easing = FastOutSlowInEasing))
        }
    }
    val direction = elevator.direction
    val arrowPhase = if (direction == Direction.IDLE) null else
        rememberInfiniteTransition(label = "층 표시기").animateFloat(
            initialValue = 0f, targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(650), RepeatMode.Reverse),
            label = "방향 표시등",
        )
    val floor = elevator.currentFloor
    val floorDisplay = if (floor < 0) "B${-floor}" else floor.toString()
    val textMeasurer = rememberTextMeasurer()
    val description = "$elevatorName, ${floor.floorLabel()}, ${direction.displayLabel}, 문 ${door.displayLabel}"

    Box(modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Image(
            painter = painterResource(R.drawable.elevator_lobby),
            contentDescription = null,
            modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth().aspectRatio(360f / 242f)
                .clip(RoundedCornerShape(14.dp))
                .semantics { contentDescription = description }
                .drawWithCache {
                    // Door and sign coordinates share the 360 × 242 viewport of elevator_lobby.
                    val metal = Brush.horizontalGradient(
                        0f to Color(0xFF8E9A94), .18f to Color(0xFFB8C1B9),
                        .40f to Color(0xFFD5DBD1), .65f to Color(0xFFB7C0B8),
                        1f to Color(0xFF97A39C), startX = 0f, endX = 87f,
                    )
                    val shade = Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = .14f), .15f to Color.Transparent,
                        .75f to Color.Transparent, 1f to Color.Black.copy(alpha = .08f),
                        startY = 48f, endY = 213f,
                    )
                    val led = Color(0xFFACF1C4)
                    val floorText = textMeasurer.measure(
                        floorDisplay, TextStyle(
                            fontFamily = FontFamily.Monospace, fontWeight = FontWeight.Bold,
                            fontSize = 15f.toSp(), color = led,
                        ),
                    )
                    onDrawWithContent {
                        drawContent()
                        scale(size.width / 360f, size.height / 242f, Offset.Zero) {
                            clipRect(80f, 48f, 254f, 213f) {
                                val shift = opening.value * 87f
                                fun drawPanel(left: Float, edge: Float) = translate(left, 0f) {
                                    drawRect(metal, Offset(0f, 48f), Size(87f, 165f))
                                    drawRect(shade, Offset(0f, 48f), Size(87f, 165f))
                                    drawLine(Color(0xFF626E66), Offset(edge, 48f), Offset(edge, 213f), 1.3f)
                                }
                                drawPanel(80f - shift, 86.5f)
                                drawPanel(167f + shift, .5f)
                            }
                            drawText(floorText, topLeft = Offset(157f, 19f - floorText.size.height / 2f))
                            if (direction == Direction.IDLE) {
                                drawCircle(led, 1.6f, Offset(185f, 19f))
                            } else {
                                val sign = if (direction == Direction.UP) -1f else 1f
                                val phase = arrowPhase?.value ?: 0f
                                for (index in 0..1) {
                                    val intensity = if (index == 0) phase else 1f - phase
                                    val color = led.copy(alpha = .40f + .60f * intensity)
                                    val y = 19f + (index - .5f) * 5f * sign
                                    val tip = Offset(185f, y + 2f * sign)
                                    drawLine(color, Offset(182f, y - sign), tip, 1.7f, StrokeCap.Round)
                                    drawLine(color, tip, Offset(188f, y - sign), 1.7f, StrokeCap.Round)
                                }
                            }
                        }
                    }
                },
        )
    }
}
