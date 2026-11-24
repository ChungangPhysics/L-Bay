package com.cau.lift.data.model

// B1–B3 use the same marker positions on their 2244 × 2804 plans.
private val upperBasementMarkers = listOf(
    marker(8, 1152.5f, 850.5f, 76, scale = 2),
    marker(9, 1250f, 850.5f, 76, scale = 2),
    marker(5, 1566.5f, 1184f, 76, scale = 2),
    marker(6, 1660.5f, 1184f, 76, scale = 2),
    marker(7, 1566.5f, 1303.5f, 76, scale = 2),
    marker(1, 1232.5f, 1575.5f, 76, scale = 2),
    marker(2, 1186.5f, 1690f, 76, scale = 2),
    marker(3, 1278.5f, 1690f, 76, scale = 2),
)

internal val basementPlanMarkers: Map<Int, List<PlanMarker>> = mapOf(
    -6 to listOf(
        marker(1, 884f, 237.5f, 90),
        marker(2, 815.5f, 392.5f, 74),
        marker(3, 902.5f, 392.5f, 74),
    ),
    -5 to listOf(
        marker(1, 882.5f, 231f, 77),
        marker(2, 801f, 397.5f, 74),
        marker(3, 898.5f, 397.5f, 74),
        marker(13, 257f, 737f, 35),
    ),
    -4 to listOf(
        marker(1, 767f, 1049f, 61),
        marker(2, 640.5f, 986.5f, 60),
        marker(3, 640.5f, 1055f, 61),
    ),
    -3 to upperBasementMarkers,
    -2 to upperBasementMarkers,
    -1 to upperBasementMarkers,
)

private fun marker(number: Int, x: Float, y: Float, size: Int, scale: Int = 1): PlanMarker =
    PlanMarker(number, x / (1122f * scale), y / (1402f * scale), size / (1122f * scale))
