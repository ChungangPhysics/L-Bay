package com.cau.lift.ui.home

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.cau.lift.data.model.building310Floors
import com.cau.lift.data.model.floorLabel
import com.cau.lift.R
import com.cau.lift.data.model.FLOOR_PLAN_ASPECT_RATIO
import com.cau.lift.data.model.fitFloorPlan
import com.cau.lift.data.model.floorPlanPageSize
import com.cau.lift.data.model.floorPlanMarkers
import com.cau.lift.data.model.planElevators
import kotlin.math.abs

private const val FOCUSED_ZOOM = 3f
private val grayscale = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })

private fun planColorFilter(departure: Int?, destination: Int?): ColorFilter? =
    if (departure != null && destination != null) grayscale else null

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
private fun BoxScope.FloorPlanDrawing(
    painter: Painter,
    floor: Int,
    departureFloor: Int?,
    destinationFloor: Int?,
    onNumberClick: (Int) -> Unit,
    imageSize: Size,
    modifier: Modifier = Modifier,
    pan: Offset = Offset.Zero,
    zoom: Float = 1f,
) {
    val filter = planColorFilter(departureFloor, destinationFloor)
    val title = "310관 ${floor.floorLabel()} 안내도"
    Canvas(modifier.matchParentSize().semantics { contentDescription = title }) {
        val page = floorPlanPageSize(size.width, size.height) * zoom
        drawRect(Color.White, center - page.center + pan, page)
        val origin = center - imageSize.center + pan
        translate(origin.x, origin.y) {
            with(painter) { draw(imageSize, colorFilter = filter) }
        }
    }
    FloorPlanNumbers(
        floor, departureFloor, destinationFloor, imageSize.width, imageSize.height, onNumberClick, pan,
    )
}

@Composable
fun BuildingFloorPlan(
    floor: Int,
    departureFloor: Int?,
    destinationFloor: Int?,
    onExpand: () -> Unit,
    onNumberClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val painter = painterResource(floorPlans.getValue(floor))
    val title = "310관 ${floor.floorLabel()} 안내도"
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    ) {
        Column {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = onExpand) { Text("크게 보기") }
            }
            BoxWithConstraints(
                modifier = Modifier.fillMaxWidth()
                    .aspectRatio(FLOOR_PLAN_ASPECT_RATIO)
                    .clipToBounds(),
            ) {
                FloorPlanDrawing(
                    painter, floor, departureFloor, destinationFloor, onNumberClick,
                    fitFloorPlan(painter.intrinsicSize.width, painter.intrinsicSize.height,
                        constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat()),
                    modifier = Modifier.clickable(onClick = onExpand),
                )
            }
            Text(
                if (departureFloor == null || destinationFloor == null)
                    "현재층과 목적층을 고르면 두 층에 모두 정차하는 엘리베이터가 강조됩니다."
                else "초록색으로 표시된 엘리베이터는 선택한 두 층에 모두 정차합니다.",
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

@Composable
fun FloorPlanViewer(
    initialFloor: Int,
    departureFloor: Int?,
    destinationFloor: Int?,
    focusNumber: Int?,
    onNumberClick: (Int) -> Unit,
    onClose: () -> Unit,
) {
    val departureMapFloor = departureFloor ?: 1
    // Browsing a different drawing keeps the trip selection on the home screen intact.
    var floor by rememberSaveable(initialFloor) { mutableIntStateOf(initialFloor) }
    val painter = painterResource(floorPlans.getValue(floor))
    val title = "310관 ${floor.floorLabel()} 안내도"
    val focusMarker = if (floor == departureMapFloor) {
        floorPlanMarkers.getValue(floor).firstOrNull { it.number == focusNumber }
    } else null
    val pin = focusMarker?.let { Offset(it.xFraction - 0.5f, it.yFraction - 0.5f) }
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        var scale by rememberSaveable(initialFloor, focusNumber) {
            mutableFloatStateOf(if (pin == null) 1f else FOCUSED_ZOOM)
        }
        // Store the center relative to the image so the focus survives a viewport resize.
        var center by remember(floor, focusMarker) { mutableStateOf(pin ?: Offset.Zero) }
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(Modifier.fillMaxSize().safeDrawingPadding().padding(12.dp)) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(title, style = MaterialTheme.typography.titleMedium)
                        if (focusMarker != null) {
                            Text(
                                planElevators.getValue(focusMarker.number).displayName,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                    TextButton(onClick = onClose) { Text("닫기") }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FloorSelector(
                        label = "도면 층",
                        selectedFloor = floor,
                        floors = building310Floors,
                        onFloorSelected = { if (it != null) floor = it },
                        modifier = Modifier.weight(1f),
                        allowClear = false,
                    )
                    if (destinationFloor != null && destinationFloor != departureMapFloor) {
                        val showDestination = floor != destinationFloor
                        val target = if (showDestination) destinationFloor else departureMapFloor
                        TextButton(
                            onClick = { floor = target },
                            modifier = Modifier.weight(1f),
                        ) {
                            val floorLabel = target.floorLabel()
                            Text(when {
                                showDestination -> "목적층 $floorLabel 보기"
                                departureFloor != null -> "출발층 $floorLabel 보기"
                                else -> "$floorLabel 도면 보기"
                            })
                        }
                    }
                }
                BoxWithConstraints(Modifier.fillMaxWidth().weight(1f)) {
                    val viewportWidth = constraints.maxWidth
                    val viewportHeight = constraints.maxHeight
                    val fitted = fitFloorPlan(painter.intrinsicSize.width, painter.intrinsicSize.height,
                        viewportWidth.toFloat(), viewportHeight.toFloat())
                    val fitWidth = fitted.width
                    val fitHeight = fitted.height
                    if (fitWidth <= 0f || fitHeight <= 0f) return@BoxWithConstraints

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
                        FloorPlanDrawing(
                            painter, floor, departureFloor, destinationFloor, onNumberClick,
                            fitted * scale, pan = translation(scale), zoom = scale,
                        )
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
