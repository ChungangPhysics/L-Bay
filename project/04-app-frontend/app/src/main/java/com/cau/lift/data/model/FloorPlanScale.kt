package com.cau.lift.data.model

import androidx.compose.ui.geometry.Size

internal const val FLOOR_PLAN_ASPECT_RATIO = 3f / 4f

internal fun floorPlanPageSize(availableWidth: Float, availableHeight: Float): Size {
    val width = minOf(availableWidth, availableHeight * FLOOR_PLAN_ASPECT_RATIO)
    return Size(width, width / FLOOR_PLAN_ASPECT_RATIO)
}

internal fun fitFloorPlan(
    imageWidth: Float,
    imageHeight: Float,
    availableWidth: Float,
    availableHeight: Float,
): Size {
    val page = floorPlanPageSize(availableWidth, availableHeight)
    val fit = minOf(page.width / imageWidth, page.height / imageHeight)
    return Size(imageWidth * fit, imageHeight * fit)
}
