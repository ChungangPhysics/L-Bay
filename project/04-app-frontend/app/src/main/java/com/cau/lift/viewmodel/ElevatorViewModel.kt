package com.cau.lift.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cau.lift.data.model.Elevator
import com.cau.lift.data.model.TripRoute
import com.cau.lift.data.model.building310Floors
import com.cau.lift.data.repository.ElevatorRepository
import com.cau.lift.data.repository.MockElevatorRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job

/** 기본 데이터 소스는 Mock이며 층과 호기는 선택 전까지 null이다. */
class ElevatorViewModel(
    private val repository: ElevatorRepository = MockElevatorRepository(),
    private val clock: () -> Long = { repository.observationNowMillis() ?: System.currentTimeMillis() },
) : ViewModel() {
    private val _elevators = MutableStateFlow(repository.getElevators())
    val elevators: StateFlow<List<Elevator>> = _elevators.asStateFlow()

    fun observationNowMillis(): Long = clock()

    val nowMillis: StateFlow<Long> = flow {
        while (true) {
            emit(clock())
            delay(1_000)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(), clock())

    val connectionStatus = repository.connectionStatus.stateIn(
        viewModelScope, SharingStarted.Eagerly, "모의 데이터 · 첫 응답 대기",
    )
    private var observationJob: Job? = null

    fun setActive(active: Boolean) {
        if (!active) {
            observationJob?.cancel()
            observationJob = null
        } else if (observationJob == null) {
            observationJob = viewModelScope.launch {
                repository.observeElevators().collect { _elevators.value = it }
            }
        }
    }

    fun clearSession() {
        setActive(false)
        _elevators.value = emptyList()
        _selectedElevatorId.value = null
        _manualDepartureFloor.value = null
        _route.value = TripRoute()
    }

    private val _route = MutableStateFlow(TripRoute())
    val route: StateFlow<TripRoute> = _route.asStateFlow()

    private val _manualDepartureFloor = MutableStateFlow<Int?>(null)
    val manualDepartureFloor: StateFlow<Int?> = _manualDepartureFloor.asStateFlow()

    private val _selectedElevatorId = MutableStateFlow<String?>(null)
    val selectedElevatorId: StateFlow<String?> = _selectedElevatorId.asStateFlow()

    fun setDepartureFloor(floor: Int?) {
        if (floor == null || floor in building310Floors) {
            _manualDepartureFloor.value = floor
            _route.update { it.copy(departureFloor = floor) }
        }
    }

    fun confirmTransferArrival(
        floor: Int,
        expectedDeparture: Int?,
        expectedDestination: Int?,
    ) {
        val current = _route.value
        if (expectedDeparture == null || expectedDestination == null ||
            current.departureFloor != expectedDeparture || current.destinationFloor != expectedDestination ||
            floor !in building310Floors || floor == expectedDeparture || floor == expectedDestination) return
        selectElevator(null)
        setDepartureFloor(floor)
    }

    fun applyClassRoute(destinationFloor: Int, previousClassFloor: Int?) {
        if (destinationFloor !in building310Floors) return
        val departureFloor = _manualDepartureFloor.value ?: previousClassFloor?.takeIf { it in building310Floors }
        _selectedElevatorId.value = null
        _route.value = TripRoute(departureFloor, destinationFloor)
    }

    fun setDestinationFloor(floor: Int?) {
        if (floor == null || floor in building310Floors) {
            _route.update { it.copy(destinationFloor = floor) }
        }
    }

    fun swapRoute() {
        val current = _route.value
        if (current.isComplete) {
            _manualDepartureFloor.value = current.destinationFloor
            _route.value = TripRoute(current.destinationFloor, current.departureFloor)
        }
    }

    fun selectElevator(elevatorId: String?) {
        require(elevatorId == null || _elevators.value.any { it.id == elevatorId }) {
            "목록에 존재하는 엘리베이터 ID만 선택할 수 있습니다."
        }
        _selectedElevatorId.value = elevatorId
    }
}
