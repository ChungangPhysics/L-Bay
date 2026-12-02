package com.cau.lift.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.cau.lift.ui.detail.ElevatorDetailScreen
import com.cau.lift.ui.favorites.FavoritesScreen
import com.cau.lift.ui.home.HomeScreen
import com.cau.lift.ui.mypage.MyPageScreen
import com.cau.lift.viewmodel.ElevatorViewModel
import com.cau.lift.viewmodel.FavoritesViewModel
import com.cau.lift.ui.favorites.FavoriteToggle

private enum class MainTab(val label: String, val symbol: String) {
    HOME("엘리베이터", "▯▯"),
    FAVORITES("즐겨찾기", "☆"),
    MY_PAGE("내 정보", "○"),
}

@Composable
fun CauLiftApp(
    viewModel: ElevatorViewModel,
    favorites: FavoritesViewModel,
    username: String,
    logoutBusy: Boolean,
    accountMessage: String?,
    onLogout: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedTab by rememberSaveable { mutableStateOf(MainTab.HOME) }
    var detailElevatorId by rememberSaveable { mutableStateOf<String?>(null) }
    val elevators by viewModel.elevators.collectAsState()
    val connectionStatus by viewModel.connectionStatus.collectAsState()
    val favoriteSnapshot by favorites.state.collectAsState()
    val favoriteState = favorites.forCurrentSession(favoriteSnapshot)

    BackHandler(enabled = detailElevatorId != null || selectedTab != MainTab.HOME) {
        if (detailElevatorId != null) {
            detailElevatorId = null
        } else {
            selectedTab = MainTab.HOME
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        bottomBar = {
            Column {
                Text(connectionStatus)
                NavigationBar {
                    MainTab.values().forEach { tab ->
                        NavigationBarItem(
                            selected = selectedTab == tab,
                            onClick = {
                                selectedTab = tab
                                detailElevatorId = null
                            },
                            icon = { Text(tab.symbol) },
                            label = { Text(tab.label) },
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier.fillMaxSize()
                .padding(innerPadding)
                .consumeWindowInsets(innerPadding),
        ) {
            val elevatorId = detailElevatorId
            if (elevatorId != null) {
                ElevatorDetailScreen(
                    elevator = elevators.firstOrNull { it.id == elevatorId },
                    nowMillis = viewModel.nowMillis.collectAsState().value.let { viewModel.observationNowMillis() },
                    onBack = { detailElevatorId = null },
                    favoriteContent = { FavoriteToggle(elevatorId, favorites) },
                )
            } else when (selectedTab) {
                MainTab.HOME -> {
                    HomeScreen(
                        viewModel = viewModel,
                        onElevatorClick = { detailElevatorId = it },
                        favoriteContent = { FavoriteToggle(it, favorites) },
                    )
                }
                MainTab.FAVORITES -> FavoritesScreen(
                    state = favoriteState, elevators = elevators,
                    onOpen = { detailElevatorId = it }, onRefresh = favorites::refresh,
                    onUpdateLabel = favorites::updateLabel, onDelete = favorites::delete,
                )
                MainTab.MY_PAGE -> MyPageScreen(username, logoutBusy, accountMessage, onLogout)
            }
        }
    }
}
