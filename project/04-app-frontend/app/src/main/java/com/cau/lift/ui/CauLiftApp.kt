package com.cau.lift.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Arrangement
import com.cau.lift.ui.components.PrimaryActionButton
import com.cau.lift.ui.components.SupportEmailButton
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
import androidx.compose.ui.unit.dp
import com.cau.lift.ui.detail.ElevatorDetailScreen
import com.cau.lift.ui.favorites.FavoritesScreen
import com.cau.lift.ui.home.HomeScreen
import com.cau.lift.viewmodel.ElevatorViewModel
import com.cau.lift.viewmodel.FavoritesViewModel
import com.cau.lift.ui.favorites.FavoriteToggle
import androidx.compose.material3.TextButton
import androidx.compose.material3.MaterialTheme
import com.cau.lift.ui.timetable.TimetableScreen
import com.cau.lift.viewmodel.TimetableViewModel

internal enum class MainTab(val label: String, val symbol: String) {
    HOME("엘리베이터", "▯▯"),
    TIMETABLE("시간표", "▦"),
    FAVORITES("즐겨찾기", "☆"),
}

@Composable
internal fun CauLiftApp(
    viewModel: ElevatorViewModel,
    favorites: FavoritesViewModel,
    timetable: TimetableViewModel,
    guest: Boolean,
    initialTab: MainTab,
    onSignIn: (MainTab) -> Unit,
    logoutBusy: Boolean,
    accountMessage: String?,
    onLogout: () -> Unit,
    onManageRecoveryCode: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedTab by rememberSaveable { mutableStateOf(initialTab) }
    var detailElevatorId by rememberSaveable { mutableStateOf<String?>(null) }
    val elevators by viewModel.elevators.collectAsState()
    val connectionStatus by viewModel.connectionStatus.collectAsState()
    val favoriteSnapshot by favorites.state.collectAsState()
    val favoriteState = favorites.forCurrentSession(favoriteSnapshot)
    val scheduleSnapshot by timetable.state.collectAsState()
    val schedule = timetable.forCurrentSession(scheduleSnapshot)
    val favoriteAction: @Composable (String) -> Unit = { id ->
        if (guest) {
            TextButton(onClick = { onSignIn(MainTab.FAVORITES) }) { Text("로그인하고 즐겨찾기 저장") }
        } else FavoriteToggle(id, favorites)
    }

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
                    favoriteContent = { favoriteAction(elevatorId) },
                )
            } else when (selectedTab) {
                MainTab.HOME -> {
                    HomeScreen(
                        viewModel = viewModel,
                        onElevatorClick = { detailElevatorId = it },
                        favoriteContent = favoriteAction,
                        courses = schedule.courses,
                        onOpenTimetable = { selectedTab = MainTab.TIMETABLE },
                    )
                }
                MainTab.TIMETABLE -> TimetableScreen(
                    courses = schedule.courses, busy = schedule.busy, message = schedule.message,
                    canImport = schedule.canImport, onImport = timetable::importGuest,
                    onSave = timetable::save, onDelete = timetable::delete, onRefresh = timetable::refresh,
                    guest = guest, onSignIn = { onSignIn(MainTab.TIMETABLE) },
                    loaded = schedule.loaded,
                    colorSlots = schedule.colorSlots,
                    timeConflict = schedule.timeConflict,
                    onDismissTimeConflict = timetable::dismissTimeConflict,
                )
                MainTab.FAVORITES -> if (guest) {
                    Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("즐겨찾기", style = MaterialTheme.typography.headlineSmall)
                        Text("로그인하면 자주 쓰는 호기와 메모를 저장할 수 있습니다.")
                        PrimaryActionButton(text = "로그인", onClick = { onSignIn(MainTab.FAVORITES) })
                        SupportEmailButton()
                    }
                } else FavoritesScreen(
                    state = favoriteState, elevators = elevators,
                    onOpen = { detailElevatorId = it }, onRefresh = favorites::refresh,
                    onUpdateLabel = favorites::updateLabel, onDelete = favorites::delete,
                    logoutBusy = logoutBusy, logoutMessage = accountMessage, onLogout = onLogout,
                    onManageRecoveryCode = onManageRecoveryCode,
                )
            }
        }
    }
}
