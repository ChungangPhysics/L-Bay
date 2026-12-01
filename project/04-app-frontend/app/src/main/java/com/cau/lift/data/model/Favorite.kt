package com.cau.lift.data.model

data class Favorite(val elevatorId: String, val label: String?)

fun favoriteElevatorName(elevatorId: String): String {
    val plan = planElevators.values.firstOrNull { it.mockId == elevatorId }
    return plan?.emergencyLabel?.let { "$it 엘리베이터" } ?: plan?.displayName ?: elevatorId
}

fun isValidFavoriteLabel(label: String): Boolean = label.codePointCount(0, label.length) in 1..40
