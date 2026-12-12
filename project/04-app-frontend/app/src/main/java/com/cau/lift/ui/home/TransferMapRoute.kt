package com.cau.lift.ui.home

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.cau.lift.data.model.floorLabel
import com.cau.lift.data.model.floorPlanMarkers
import com.cau.lift.data.model.planElevators
import java.io.Serializable

internal data class TransferMapRoute(val first: Int, val floor: Int, val second: Int) : Serializable {
    val changeLabel get() = "${floor.floorLabel()} · ${planElevators.getValue(first).displayName} 하차 → " +
        "${planElevators.getValue(second).displayName} 탑승"

    fun role(number: Int, shownFloor: Int, departure: Int?, destination: Int?): String? = when {
        number == first && shownFloor == departure -> "출발층 탑승"
        number == first && shownFloor == floor -> "환승층 하차"
        number == second && shownFloor == floor -> "환승층 탑승"
        number == second && shownFloor == destination -> "목적층 하차"
        else -> null
    }
}

// A schematic connection between two shafts. The drawings contain no surveyed walking paths.
internal fun DrawScope.drawTransferConnection(route: TransferMapRoute, imageSize: Size, origin: Offset) {
    val markers = floorPlanMarkers.getValue(route.floor)
    fun point(number: Int): Offset? = markers.firstOrNull { it.number == number }?.let {
        origin + Offset(it.xFraction * imageSize.width, it.yFraction * imageSize.height)
    }
    val from = point(route.first) ?: return
    val to = point(route.second) ?: return
    val length = (to - from).getDistance()
    if (length < 1f) return
    val direction = (to - from) / length
    val normal = Offset(-direction.y, direction.x)
    val green = Color(0xFF086540)
    val stroke = 2.5.dp.toPx()
    val dash = PathEffect.dashPathEffect(floatArrayOf(stroke * 2, stroke * 1.5f))
    val midpoint = from + direction * (length * .55f)
    val glyphs = floorPlanGlyphRegions.getValue(route.floor)
    fun glyphSize(number: Int): Float = glyphs.getValue(number).let {
        maxOf(it.width * imageSize.width, it.height * imageSize.height)
    }
    val firstSize = glyphSize(route.first)
    val secondSize = glyphSize(route.second)
    fun markerCovers(point: Offset): Boolean {
        val relative = point - origin
        return glyphs.values.any {
            relative.x / imageSize.width in it.left..it.right &&
                relative.y / imageSize.height in it.top..it.bottom
        }
    }
    val offset = if (markerCovers(midpoint) || length < (firstSize + secondSize) / 2f + stroke * 3f) {
        // Neighboring icon masks can erase the entire straight segment.
        val bend = normal * (maxOf(firstSize, secondSize) * .8f + stroke * 2f)
        fun staysInDrawing(point: Offset): Boolean =
            point.x in origin.x..origin.x + imageSize.width &&
                point.y in origin.y..origin.y + imageSize.height
        val bends = listOf(bend, bend * -1f, bend * 1.75f, bend * -1.75f)
        bends.firstOrNull {
            staysInDrawing(from + it) && staysInDrawing(to + it) && !markerCovers(midpoint + it)
        } ?: bend
    } else Offset.Zero
    val path = Path().apply {
        moveTo(from.x, from.y)
        if (offset != Offset.Zero) {
            lineTo(from.x + offset.x, from.y + offset.y)
            lineTo(to.x + offset.x, to.y + offset.y)
        }
        lineTo(to.x, to.y)
    }
    drawPath(
        path, Color.White,
        style = Stroke(stroke * 1.9f, cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = dash),
    )
    drawPath(
        path, green,
        style = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round, pathEffect = dash),
    )
    val tip = midpoint + offset
    val arrow = minOf(9.dp.toPx(), length * .18f)
    for (side in listOf(-1, 1)) {
        val end = tip - direction * arrow + normal * (arrow * .62f * side)
        drawLine(Color.White, end, tip, stroke * 1.9f, StrokeCap.Round)
        drawLine(green, end, tip, stroke, StrokeCap.Round)
    }
}
