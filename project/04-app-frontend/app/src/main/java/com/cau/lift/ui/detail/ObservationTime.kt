package com.cau.lift.ui.detail

import com.cau.lift.data.model.Elevator
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val clockTime = DateTimeFormatter.ofPattern("HH:mm:ss")

internal fun Elevator.observationLabel(nowMillis: Long): String {
    val timestamp = observedAtMillis ?: return "모의 관측 시각 미확인"
    val time = Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault()).format(clockTime)
    return if (hasFreshObservation(nowMillis)) "모의 관측 $time"
        else "모의 관측 $time · 갱신 대기"
}
