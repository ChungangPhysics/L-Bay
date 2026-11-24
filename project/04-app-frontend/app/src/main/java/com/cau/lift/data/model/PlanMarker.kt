package com.cau.lift.data.model

data class PlanMarker(
    val number: Int,
    val xFraction: Float,
    val yFraction: Float,
    val sizeFraction: Float,
)

val floorPlanMarkers: Map<Int, List<PlanMarker>> = basementPlanMarkers + aboveGroundPlanMarkers
