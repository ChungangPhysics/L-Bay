package com.cau.lift.data.model

val building310Floors = (-6..-1).toList() + (1..12)

fun Int.floorLabel(): String = if (this < 0) "B${-this}" else "${this}층"

fun formatStopFloors(floors: Collection<Int>): String {
    val stops = floors.toSet()
    val labels = mutableListOf<String>()
    var index = 0
    while (index < building310Floors.size) {
        val first = building310Floors[index++]
        if (first !in stops) continue
        var last = first
        while (index < building310Floors.size && building310Floors[index] in stops) {
            last = building310Floors[index++]
        }
        labels += if (first == last) first.floorLabel()
            else "${first.floorLabel()}~${last.floorLabel()}"
    }
    return labels.joinToString(" · ")
}
