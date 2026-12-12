package com.cau.lift.ui.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cau.lift.data.model.floorPlanMarkers
import com.cau.lift.data.model.planElevators
import kotlin.math.roundToInt

@Composable
internal fun BoxScope.FloorPlanNumbers(
    floor: Int,
    departureFloor: Int?,
    destinationFloor: Int?,
    imageWidth: Float,
    imageHeight: Float,
    onNumberClick: (Int) -> Unit,
    translation: Offset = Offset.Zero,
    transfer: TransferMapRoute? = null,
) {
    val markers = floorPlanMarkers.getValue(floor)
    val glyphs = floorPlanGlyphRegions.getValue(floor)
    val density = LocalDensity.current
    val desiredMax = with(density) { 36.dp.toPx() }
    val positions = markers.map {
        Offset((it.xFraction - 0.5f) * imageWidth, (it.yFraction - 0.5f) * imageHeight)
    }

    // Clear each printed icon inside its measured bounds, keeping the surrounding lines visible.
    Canvas(Modifier.matchParentSize()) {
        fun clearGlyph(glyph: Rect) {
            val topLeft = center + translation + Offset(
                (glyph.left - 0.5f) * imageWidth, (glyph.top - 0.5f) * imageHeight,
            )
            drawRect(Color.White, topLeft, Size(glyph.width * imageWidth, glyph.height * imageHeight))
        }
        glyphs.values.forEach(::clearGlyph)
        floorPlanGlyphFringe[floor]?.let(::clearGlyph)
    }
    markers.forEachIndexed { index, marker ->
        val position = positions[index]
        val nearest = positions.indices.filter { it != index }
            .minOfOrNull { (positions[it] - position).getDistance() } ?: Float.MAX_VALUE
        val glyph = glyphs.getValue(marker.number)
        val safeRadius = minOf(
            (marker.xFraction - glyph.left) * imageWidth,
            (glyph.right - marker.xFraction) * imageWidth,
            (marker.yFraction - glyph.top) * imageHeight,
            (glyph.bottom - marker.yFraction) * imageHeight,
        )
        // Leave one screen pixel per edge for rounding the centered button's layout position.
        val side = minOf(
            safeRadius * 2f - 2f,
            desiredMax,
            nearest * 0.88f,
        )
        if (side < 1f) return@forEachIndexed
        val size = with(density) { side.toDp() }
        val numberFontSize = (size.value * 0.60f / density.fontScale).coerceAtMost(18f).sp
        val elevator = planElevators.getValue(marker.number)
        val available = elevator.servesTrip(departureFloor, destinationFloor)
        val shape = RoundedCornerShape(4.dp)
        val transferRole = transfer?.role(marker.number, floor, departureFloor, destinationFloor)
        val active = available || transferRole != null
        val color = if (active) Color(0xFF137047) else Color(0xFFE7E7E7)
        val numberColor = if (active) Color.White else Color(0xFF242424)
        val label = when {
            transferRole != null -> "${elevator.displayName}, $transferRole"
            available -> "${elevator.displayName}, 두 층에 정차"
            departureFloor == null || destinationFloor == null -> elevator.displayName
            else -> "${elevator.displayName}, 경로 확인 필요"
        }
        Box(
            modifier = Modifier.align(Alignment.Center)
                .absoluteOffset {
                    val point = position + translation
                    IntOffset(point.x.roundToInt(), point.y.roundToInt())
                }
                .size(size)
                .clip(shape)
                .background(color)
                .border(1.dp, numberColor.copy(alpha = 0.65f), shape)
                .drawWithContent {
                    drawContent()
                    if (transferRole != null) {
                        val inset = minOf(2.5.dp.toPx(), this.size.minDimension * .10f)
                        drawRoundRect(Color.White, Offset(inset, inset),
                            Size(this.size.width - inset * 2, this.size.height - inset * 2),
                            CornerRadius(inset), style = Stroke(inset * .65f))
                    }
                }
                .clickable(role = Role.Button) { onNumberClick(marker.number) }
                .semantics { contentDescription = label },
            contentAlignment = Alignment.Center,
        ) {
            Text(
                elevator.displayLabel,
                color = numberColor,
                maxLines = 1,
                fontWeight = FontWeight.Bold,
                fontSize = numberFontSize,
                lineHeight = numberFontSize,
            )
        }
    }
}
