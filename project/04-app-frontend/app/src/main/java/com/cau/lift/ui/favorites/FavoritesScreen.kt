package com.cau.lift.ui.favorites

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.cau.lift.data.model.Elevator
import com.cau.lift.data.model.Favorite
import com.cau.lift.viewmodel.FavoritesState
import com.cau.lift.ui.components.SupportEmailButton

// 짧은 목록에서는 마지막 항목을 화면 아래에 놓고, 긴 목록에서는 함께 스크롤한다.
private object FavoritesListArrangement : Arrangement.Vertical {
    override val spacing = 12.dp

    override fun Density.arrange(totalSize: Int, sizes: IntArray, outPositions: IntArray) {
        with(Arrangement.spacedBy(spacing)) { arrange(totalSize, sizes, outPositions) }
        if (sizes.isNotEmpty()) outPositions[sizes.lastIndex] = totalSize - sizes.last()
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritesScreen(
    state: FavoritesState,
    elevators: List<Elevator>,
    onOpen: (String) -> Unit,
    onRefresh: () -> Unit,
    onUpdateLabel: (String, String?) -> Unit,
    onDelete: (String) -> Unit,
    logoutBusy: Boolean,
    logoutMessage: String?,
    onLogout: () -> Unit,
    onManageRecoveryCode: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var favoriteBeingEdited by remember { mutableStateOf<Favorite?>(null) }
    val enabled = !state.loading && !state.busy
    PullToRefreshBox(
        isRefreshing = state.loading,
        onRefresh = { if (enabled) onRefresh() },
        modifier = modifier.fillMaxSize(),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(20.dp),
            verticalArrangement = FavoritesListArrangement,
        ) {
            item {
                Text("즐겨찾기", style = MaterialTheme.typography.headlineSmall)
                if (!state.loaded && state.error != null) {
                    TextButton(onClick = onRefresh, enabled = enabled) { Text("다시 시도") }
                }
                state.error?.let { Text(it) }
                if (state.loaded && state.items.isEmpty())
                    Text("저장된 즐겨찾기가 없습니다.")
                if (!state.loaded && !state.loading && state.error == null)
                    Text("즐겨찾기 조회 대기 중…")
            }

            items(state.items, key = { it.elevatorId }) { favorite ->
                val elevator = elevators.firstOrNull { it.id == favorite.elevatorId }

                FavoriteCard(
                    favorite = favorite,
                    elevator = elevator,
                    actionsEnabled = enabled,
                    onOpen = { onOpen(favorite.elevatorId) },
                    onEditMemo = { favoriteBeingEdited = favorite },
                    onDelete = { onDelete(favorite.elevatorId) },
                )
            }
            item(key = "logout") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SupportEmailButton(Modifier.fillMaxWidth())
                    TextButton(onClick = onManageRecoveryCode, enabled = !logoutBusy, modifier = Modifier.fillMaxWidth()) {
                        Text("비밀번호 복구 코드 관리")
                    }
                    logoutMessage?.let { Text(it) }
                    OutlinedButton(onClick = onLogout, enabled = !logoutBusy, modifier = Modifier.fillMaxWidth()) {
                        Text(if (logoutBusy) "로그아웃 중…" else "로그아웃")
                    }
                }
            }
        }
    }
    favoriteBeingEdited?.let { favorite ->
        FavoriteLabelDialog(favorite, onSave = {
            onUpdateLabel(favorite.elevatorId, it)
            favoriteBeingEdited = null
        }, onDismiss = { favoriteBeingEdited = null })
    }
}
