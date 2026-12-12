package com.cau.lift.ui.favorites

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.cau.lift.viewmodel.FavoritesViewModel

@Composable
fun FavoriteToggle(elevatorId: String, viewModel: FavoritesViewModel) {
    val snapshot by viewModel.state.collectAsState()
    val state = viewModel.forCurrentSession(snapshot)
    Column {
        TextButton(
            onClick = { if (state.loaded) viewModel.toggle(elevatorId) else viewModel.refresh() },
            enabled = !state.busy && !state.loading,
        ) {
            Text(when {
                state.loading -> "즐겨찾기 조회 중…"
                !state.loaded -> "즐겨찾기 조회 재시도"
                state.busy -> "즐겨찾기 처리 중…"
                state.items.any { it.elevatorId == elevatorId } -> "★ 즐겨찾기 해제"
                else -> "☆ 즐겨찾기 추가"
            })
        }
        state.error?.let { Text(it) }
    }
}
