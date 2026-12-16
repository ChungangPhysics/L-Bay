package com.cau.lift.ui

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.cau.lift.R
import com.cau.lift.ui.detail.ElevatorDetailScreen
import com.cau.lift.ui.favorites.FavoritesScreen
import com.cau.lift.ui.favorites.GuestFavoritesScreen
import com.cau.lift.ui.favorites.GuestTimetableScreen
import com.cau.lift.ui.home.HomeScreen
import com.cau.lift.ui.home.HomeOverflowMenu
import com.cau.lift.viewmodel.ElevatorViewModel
import com.cau.lift.viewmodel.FavoritesViewModel
import com.cau.lift.ui.favorites.FavoriteToggle
import androidx.compose.material3.TextButton
import androidx.compose.material3.MaterialTheme
import com.cau.lift.ui.timetable.TimetableScreen
import com.cau.lift.viewmodel.TimetableViewModel

internal enum class MainTab(val label: String, @DrawableRes val iconRes: Int) {
    HOME("엘리베이터", R.drawable.ic_tab_elevator),
    TIMETABLE("시간표", R.drawable.ic_tab_calendar),
    FAVORITES("즐겨찾기", R.drawable.ic_tab_favorite),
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
    onManageRecoveryCode: (() -> Unit)?,
    offlineUsername: String? = null,
    modifier: Modifier = Modifier,
    onServerSettings: (() -> Unit)? = null,
) {
    var selectedTab by rememberSaveable { mutableStateOf(initialTab) }
    var detailElevatorId by rememberSaveable { mutableStateOf<String?>(null) }
    val tabState = rememberSaveableStateHolder()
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
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ) {
                    Text(
                        text = if (offlineUsername == null) connectionStatus
                            else "$connectionStatus · 계정 $offlineUsername",
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    MainTab.values().forEach { tab ->
                        NavigationBarItem(
                            selected = selectedTab == tab,
                            onClick = {
                                selectedTab = tab
                                detailElevatorId = null
                            },
                            icon = { Icon(painterResource(tab.iconRes), contentDescription = null) },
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
                val elevators by viewModel.elevators.collectAsState()
                ElevatorDetailScreen(
                    elevator = elevators.firstOrNull { it.id == elevatorId },
                    nowMillis = viewModel.nowMillis.collectAsState().value.let { viewModel.observationNowMillis() },
                    onBack = { detailElevatorId = null },
                    favoriteContent = { favoriteAction(elevatorId) },
                )
            } else tabState.SaveableStateProvider(selectedTab.name) {
                when (selectedTab) {
                    MainTab.HOME -> {
                        HomeScreen(
                            viewModel = viewModel,
                            onElevatorClick = { detailElevatorId = it },
                            favoriteContent = favoriteAction,
                            courses = if (guest) emptyList() else schedule.courses,
                            onOpenTimetable = { selectedTab = MainTab.TIMETABLE },
                            headerActions = {
                                HomeOverflowMenu(
                                    guest = guest, busy = logoutBusy, message = accountMessage,
                                    onSettings = onServerSettings, onLogin = { onSignIn(MainTab.HOME) },
                                    onLogout = onLogout,
                                )
                            },
                        )
                    }
                    MainTab.TIMETABLE -> if (guest) {
                        GuestTimetableScreen(onSignIn = { onSignIn(MainTab.TIMETABLE) })
                    } else TimetableScreen(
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
                        GuestFavoritesScreen(onSignIn = { onSignIn(MainTab.FAVORITES) })
                    } else FavoritesScreen(
                        state = favoriteState, elevators = viewModel.elevators.collectAsState().value,
                        onOpen = { detailElevatorId = it }, onRefresh = favorites::refresh,
                        onUpdateLabel = favorites::updateLabel, onDelete = favorites::delete,
                        logoutBusy = logoutBusy, logoutMessage = accountMessage, onLogout = onLogout,
                        onManageRecoveryCode = onManageRecoveryCode,
                    )
                }
            }
        }
    }
}

