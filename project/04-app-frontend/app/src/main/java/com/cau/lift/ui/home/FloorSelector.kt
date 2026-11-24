package com.cau.lift.ui.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.cau.lift.data.model.floorLabel

@Composable
fun FloorSelector(
    label: String,
    selectedFloor: Int?,
    floors: List<Int>,
    onFloorSelected: (Int?) -> Unit,
    modifier: Modifier = Modifier,
    allowClear: Boolean = true,
) {
    var expanded by rememberSaveable { mutableStateOf(false) }

    Column(modifier = modifier) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 4.dp),
        )
        Box {
            OutlinedButton(
                onClick = { expanded = true },
                modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
                shape = RoundedCornerShape(10.dp),
            ) {
                Text(text = selectedFloor?.let { "${it.floorLabel()} ▾" } ?: "선택 ▾")
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false },
                modifier = Modifier.heightIn(max = 320.dp),
            ) {
                if (allowClear) {
                    DropdownMenuItem(
                        text = { Text("선택 해제") },
                        onClick = {
                            onFloorSelected(null)
                            expanded = false
                        },
                    )
                }
                floors.forEach { floor ->
                    DropdownMenuItem(
                        text = { Text(floor.floorLabel()) },
                        onClick = {
                            onFloorSelected(floor)
                            expanded = false
                        },
                    )
                }
            }
        }
    }
}
