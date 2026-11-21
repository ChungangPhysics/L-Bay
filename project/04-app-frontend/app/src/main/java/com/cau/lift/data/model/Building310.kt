package com.cau.lift.data.model

val building310Floors = (-6..-1).toList() + (1..12)

fun Int.floorLabel(): String = if (this < 0) "B${-this}" else "${this}층"
