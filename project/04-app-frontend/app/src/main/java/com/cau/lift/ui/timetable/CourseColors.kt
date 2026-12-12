package com.cau.lift.ui.timetable

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

internal data class CourseColors(val fill: Color, val ink: Color, val outline: Color)

// 파랑, 장미, 초록, 보라, 노랑, 청록, 자홍, 연두, 남보라, 주황.
private val courseHues = intArrayOf(211, 349, 143, 270, 46, 181, 314, 82, 237, 19)

@Composable
internal fun courseColors(slot: Int): CourseColors {
    val dark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    return remember(slot, dark) {
        val cycle = slot / courseHues.size
        val baseHue = courseHues[slot % courseHues.size]
        // 열 과목을 넘기면 기존 색을 그대로 반복하지 않도록 색조와 명도를 조정한다.
        val hue = ((baseHue + cycle * 13.75) % 360.0).toFloat()
        val alternate = (slot % 2 + cycle % 2) % 2 == 1
        if (dark) {
            CourseColors(
                Color.hsl(hue, 0.47f, if (alternate) 0.26f else 0.21f),
                Color.hsl(hue, 0.42f, 0.96f),
                Color.hsl(hue, 0.67f, 0.70f),
            )
        } else {
            CourseColors(
                Color.hsl(hue, 0.77f, if (alternate) 0.86f else 0.80f),
                Color.hsl(hue, 0.52f, 0.15f),
                Color.hsl(hue, 0.61f, 0.32f),
            )
        }
    }
}
