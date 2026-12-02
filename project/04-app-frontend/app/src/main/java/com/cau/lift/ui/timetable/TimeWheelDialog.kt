package com.cau.lift.ui.timetable

import android.view.ContextThemeWrapper
import android.view.ViewGroup
import android.widget.NumberPicker
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog

private val timeWheelInk = Color(0xFF242424)
private val timeWheelAction = Color(0xFFBE3027)

@Composable
internal fun TimeWheelDialog(
    title: String,
    initialMinute: Int,
    allowEndOfDay: Boolean,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val lastMinute = if (allowEndOfDay) 1_440 else 1_439
    val initial = initialMinute.coerceIn(0, lastMinute)
    val initialMinuteOfHour = initial % 60
    var hour by rememberSaveable(initial) { mutableIntStateOf(initial / 60) }
    var minute by rememberSaveable(initial) { mutableIntStateOf(initialMinuteOfHour) }
    val hourValues = remember(allowEndOfDay) {
        val maximum = if (allowEndOfDay) 24 else 23
        (0..maximum).toList()
    }
    val minuteValues = remember(initialMinuteOfHour) {
        ((0..55 step 5) + initialMinuteOfHour).distinct().sorted()
    }
    val minuteEnabled = hour != 24
    val selected = hour * 60 + if (minuteEnabled) minute else 0

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            modifier = Modifier.fillMaxWidth().semantics { paneTitle = title },
            color = Color.White,
            contentColor = timeWheelInk,
        ) {
            Column(
                modifier = Modifier.padding(top = 12.dp, bottom = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    NumberWheel("시", hour, hourValues) { hour = it }
                    Text(":", color = Color.Gray, style = MaterialTheme.typography.bodyMedium)
                    NumberWheel("분", if (minuteEnabled) minute else 0, minuteValues, minuteEnabled) {
                        if (hour != 24) minute = it
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp, end = 12.dp),
                    horizontalArrangement = Arrangement.End,
                ) {
                    val colors = ButtonDefaults.textButtonColors(contentColor = timeWheelAction)
                    TextButton(onClick = onDismiss, colors = colors) { Text("취소") }
                    TextButton(onClick = { onConfirm(selected) }, colors = colors) { Text("확인") }
                }
            }
        }
    }
}

@Composable
private fun NumberWheel(
    label: String,
    value: Int,
    values: List<Int>,
    enabled: Boolean = true,
    onChange: (Int) -> Unit,
) {
    val currentOnChange by rememberUpdatedState(onChange)
    key(values) {
        AndroidView(
            factory = { context ->
                val lightContext = ContextThemeWrapper(context, android.R.style.Theme_Material_Light)
                NumberPicker(lightContext).apply {
                    minValue = 0
                    maxValue = values.lastIndex
                    displayedValues = values.map { it.toString().padStart(2, '0') }.toTypedArray()
                    wrapSelectorWheel = true
                    descendantFocusability = ViewGroup.FOCUS_BLOCK_DESCENDANTS
                    contentDescription = label
                    setOnValueChangedListener { _, _, next -> currentOnChange(values[next]) }
                }
            },
            update = { picker ->
                picker.isEnabled = enabled
                val index = values.indexOf(value)
                if (picker.value != index) picker.value = index
            },
            modifier = Modifier.width(58.dp).height(152.dp),
        )
    }
}
