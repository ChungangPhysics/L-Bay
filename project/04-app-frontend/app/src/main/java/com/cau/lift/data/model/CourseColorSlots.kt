package com.cau.lift.data.model

internal fun assignCourseColorSlots(
    ids: List<String>,
    previous: Map<String, Int> = emptyMap(),
): Map<String, Int> {
    val sortedIds = ids.toSortedSet()
    val slots = mutableMapOf<String, Int>()
    val used = mutableSetOf<Int>()
    for (id in sortedIds) {
        val slot = previous[id] ?: continue
        if (slot >= 0 && used.add(slot)) slots[id] = slot
    }
    var next = 0
    for (id in sortedIds) {
        if (id in slots) continue
        while (next in used) next++
        slots[id] = next++
    }
    return slots
}
