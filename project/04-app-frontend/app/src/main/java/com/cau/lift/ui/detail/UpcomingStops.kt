package com.cau.lift.ui.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.cau.lift.data.model.Elevator
import com.cau.lift.data.model.floorLabel

@Composable
internal fun UpcomingStops(elevator: Elevator) {
    val stops = elevator.destinationFloors
    if (stops.isEmpty()) {
        Text("없음")
        return
    }
    val groups = mutableListOf<Pair<Int, MutableList<Int>>>()
    var previous = elevator.currentFloor
    var active = 0
    val pending = mutableListOf<Int>()
    for (floor in stops) {
        val step = floor.compareTo(previous)
        if (step == 0) {
            if (groups.isEmpty()) pending.add(floor)
            else groups.last().second.add(floor)
        } else if (step == active && groups.isNotEmpty()) {
            groups.last().second.add(floor)
        } else {
            groups.add(step to (pending + floor).toMutableList())
            pending.clear()
            active = step
        }
        previous = floor
    }
    if (groups.isEmpty()) groups.add(0 to pending)
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        for ((index, group) in groups.take(2).withIndex()) {
            val (direction, floors) = group
            if (index > 0) HorizontalDivider()
            val label = if (index == 0) "이번 운행" else "다음 운행"
            when (direction) {
                1 -> Text("↑ $label · 상승", color = Color(0xFF16803C))
                -1 -> Text("↓ $label · 하강", color = Color(0xFF2563EB))
                else -> Text("$label · 현재층 정차")
            }
            Text(buildAnnotatedString {
                floors.forEachIndexed { i, floor ->
                    if (i > 0) append(" → ")
                    if (index == 0 && i == 0) {
                        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
                            append(floor.floorLabel())
                        }
                    } else append(floor.floorLabel())
                }
            })
        }
    }
}
