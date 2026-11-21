package com.cau.lift.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.cau.lift.R
import com.cau.lift.data.model.MockElevatorZone
import com.cau.lift.data.model.floorLabel
import kotlin.math.abs
import kotlin.math.roundToInt

private const val FOCUSED_ZOOM = 3f

private val floorPlans = mapOf(
    -6 to R.drawable.floor_plan_b6, -5 to R.drawable.floor_plan_b5,
    -4 to R.drawable.floor_plan_b4, -3 to R.drawable.floor_plan_b3,
    -2 to R.drawable.floor_plan_b2, -1 to R.drawable.floor_plan_b1,
    1 to R.drawable.floor_plan_1, 2 to R.drawable.floor_plan_2,
    3 to R.drawable.floor_plan_3, 4 to R.drawable.floor_plan_4,
    5 to R.drawable.floor_plan_5, 6 to R.drawable.floor_plan_6,
    7 to R.drawable.floor_plan_7, 8 to R.drawable.floor_plan_8,
    9 to R.drawable.floor_plan_9, 10 to R.drawable.floor_plan_10,
    11 to R.drawable.floor_plan_11, 12 to R.drawable.floor_plan_12,
)

@Composable
fun BuildingFloorPlan(floor: Int, onExpand: () -> Unit, modifier: Modifier = Modifier) {
    val painter = painterResource(floorPlans.getValue(floor))
    val title = "310관 ${floor.floorLabel()} 안내도"
    Surface(
        onClick = onExpand,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text("크게 보기", color = MaterialTheme.colorScheme.primary)
            }
            Image(
                painter = painter,
                contentDescription = title,
                modifier = Modifier.fillMaxWidth().height(220.dp),
                contentScale = ContentScale.Fit,
            )
        }
    }
}

@Composable
fun FloorPlanViewer(floor: Int, focusZone: MockElevatorZone?, onClose: () -> Unit) {
    val painter = painterResource(floorPlans.getValue(floor))
    val title = "310관 ${floor.floorLabel()} 안내도"
    val pin = focusZone?.let { Offset(it.xFraction - 0.5f, it.yFraction - 0.5f) }
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        var scale by remember(floor, focusZone) {
            mutableFloatStateOf(if (pin == null) 1f else FOCUSED_ZOOM)
        }
        // Store the center relative to the image so the focus survives a viewport resize.
        var center by remember(floor, focusZone) { mutableStateOf(pin ?: Offset.Zero) }
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(Modifier.fillMaxSize().safeDrawingPadding().padding(12.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(title, style = MaterialTheme.typography.titleMedium)
                        if (focusZone != null) {
                            Text(
                                "${focusZone.name} · 모의 위치",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                    TextButton(onClick = onClose) { Text("닫기") }
                }
                BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
                    val viewportWidth = constraints.maxWidth
                    val viewportHeight = constraints.maxHeight
                    val imageSize = painter.intrinsicSize
                    val fitScale = minOf(
                        viewportWidth / imageSize.width,
                        viewportHeight / imageSize.height,
                    )
                    if (fitScale <= 0f) return@BoxWithConstraints
                    val fitWidth = imageSize.width * fitScale
                    val fitHeight = imageSize.height * fitScale

                    fun clampTranslation(value: Offset, zoom: Float): Offset {
                        // Allow margin around wide floor plans when centering the selected pin.
                        val focusMargin = (pin ?: Offset.Zero) * zoom *
                            ((zoom - 1f) / (FOCUSED_ZOOM - 1f)).coerceIn(0f, 1f)
                        val limitX = maxOf((fitWidth * zoom - viewportWidth) / 2, abs(focusMargin.x) * fitWidth)
                        val limitY = maxOf((fitHeight * zoom - viewportHeight) / 2, abs(focusMargin.y) * fitHeight)
                        return Offset(value.x.coerceIn(-limitX, limitX), value.y.coerceIn(-limitY, limitY))
                    }

                    fun translation(zoom: Float) = clampTranslation(
                        Offset(-center.x * fitWidth * zoom, -center.y * fitHeight * zoom),
                        zoom,
                    )

                    val transform = rememberTransformableState { zoomChange, panChange, _ ->
                        val next = (scale * zoomChange).coerceIn(1f, 5f)
                        val pan = clampTranslation(translation(scale) * (next / scale) + panChange, next)
                        center = Offset(-pan.x / (fitWidth * next), -pan.y / (fitHeight * next))
                        scale = next
                    }
                    Box(Modifier.fillMaxSize().clipToBounds().transformable(transform)) {
                        Image(
                            painter = painter,
                            contentDescription = title,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize().graphicsLayer {
                                val pan = translation(scale)
                                scaleX = scale
                                scaleY = scale
                                translationX = pan.x
                                translationY = pan.y
                            },
                        )
                        if (pin != null) {
                            FloorPlanPin(
                                name = focusZone.name,
                                modifier = Modifier.align(Alignment.Center)
                                    .absoluteOffset {
                                        val pan = translation(scale)
                                        IntOffset(
                                            (pin.x * fitWidth * scale + pan.x).roundToInt(),
                                            (pin.y * fitHeight * scale + pan.y).roundToInt(),
                                        )
                                    },
                            )
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    TextButton(enabled = scale > 1f, onClick = {
                        scale = (scale / 1.5f).coerceAtLeast(1f)
                    }) { Text("축소") }
                    TextButton(enabled = scale < 5f, onClick = {
                        scale = (scale * 1.5f).coerceAtMost(5f)
                    }) { Text("확대") }
                }
            }
        }
    }
}

@Composable
private fun FloorPlanPin(name: String, modifier: Modifier = Modifier) {
    val color = MaterialTheme.colorScheme.primary
    Column(
        modifier = modifier.layout { measurable, constraints ->
            val pin = measurable.measure(constraints)
            // Point the tip at the image coordinate without scaling the label.
            layout(pin.width, pin.height) { pin.place(0, -pin.height / 2) }
        },
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = color,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.onPrimary),
        ) {
            Text(name, Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
        }
        Canvas(Modifier.size(width = 12.dp, height = 7.dp)) {
            drawPath(Path().apply {
                lineTo(size.width, 0f)
                lineTo(size.width / 2, size.height)
                close()
            }, color)
        }
    }
}
