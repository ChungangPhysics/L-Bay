package com.cau.lift.ui.favorites

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.cau.lift.R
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

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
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
    onManageRecoveryCode: (() -> Unit)?,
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
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 20.dp),
            verticalArrangement = FavoritesListArrangement,
        ) {
            item {
                Text("즐겨찾기", style = MaterialTheme.typography.headlineSmall)
                if (!state.loaded && state.error != null) {
                    TextButton(onClick = onRefresh, enabled = enabled) { Text("다시 시도") }
                }
                state.error?.let { Text(it) }
                if (state.loaded && state.items.isEmpty()) {
                    Surface(
                        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
                        shape = MaterialTheme.shapes.large,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.ic_tab_favorite),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                "저장된 즐겨찾기가 없습니다.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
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
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            SupportEmailButton()
                            if (onManageRecoveryCode != null) {
                                TextButton(onClick = onManageRecoveryCode, enabled = !logoutBusy) {
                                    Text("비밀번호 복구 코드 관리")
                                }
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        logoutMessage?.let {
                            Text(
                                it,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        OutlinedButton(onClick = onLogout, enabled = !logoutBusy, modifier = Modifier.fillMaxWidth()) {
                            Text(if (logoutBusy) "로그아웃 중…" else "로그아웃")
                        }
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
