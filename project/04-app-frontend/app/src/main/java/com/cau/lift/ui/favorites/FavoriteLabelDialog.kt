package com.cau.lift.ui.favorites

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.cau.lift.data.model.Favorite
import com.cau.lift.data.model.isValidFavoriteLabel
import com.cau.lift.data.model.favoriteElevatorName

@Composable
fun FavoriteLabelDialog(favorite: Favorite, onSave: (String?) -> Unit, onDismiss: () -> Unit) {
    var label by remember(favorite) { mutableStateOf(favorite.label.orEmpty()) }
    var submitted by remember { mutableStateOf(false) }
    val invalid = submitted && label.isNotEmpty() && !isValidFavoriteLabel(label)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${if (favorite.label == null) "메모 추가" else "메모 수정"} · ${favoriteElevatorName(favorite.elevatorId)}") },
        text = {
            OutlinedTextField(
                value = label, onValueChange = { label = it }, label = { Text("메모") },
                singleLine = true, isError = invalid,
                supportingText = { Text(if (invalid) "메모는 40자 이내로 입력해 주세요." else "최대 40자 · 비워서 저장하면 메모 삭제") },
            )
        },
        confirmButton = {
            TextButton(onClick = {
                submitted = true
                if (label.isEmpty() || isValidFavoriteLabel(label)) onSave(label.takeIf { it.isNotEmpty() })
            }) { Text("저장") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("취소") } },
    )
}
