package com.cau.lift.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cau.lift.data.model.Elevator
import com.cau.lift.data.repository.ElevatorRepository
import com.cau.lift.data.repository.MockElevatorRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.collect

/** 기본 데이터 소스는 Mock이며 층과 호기는 선택 전까지 null이다. */
class ElevatorViewModel(
    repository: ElevatorRepository = MockElevatorRepository(),
) : ViewModel() {
    private val _elevators = MutableStateFlow(repository.getElevators())
    val elevators: StateFlow<List<Elevator>> = _elevators.asStateFlow()

    init {
        viewModelScope.launch {
            repository.observeElevators().collect { _elevators.value = it }
        }
    }

    private val _departureFloor = MutableStateFlow<Int?>(null)
    val departureFloor: StateFlow<Int?> = _departureFloor.asStateFlow()

    private val _destinationFloor = MutableStateFlow<Int?>(null)
    val destinationFloor: StateFlow<Int?> = _destinationFloor.asStateFlow()

    private val _selectedElevatorId = MutableStateFlow<String?>(null)
    val selectedElevatorId: StateFlow<String?> = _selectedElevatorId.asStateFlow()

    // UI용 가상 구역 ID. 상세 화면에서 선택한 호기와 독립적으로 유지한다.
    private val _selectedZoneId = MutableStateFlow("mock-zone-1")
    val selectedZoneId: StateFlow<String> = _selectedZoneId.asStateFlow()

    fun selectZone(zoneId: String) {
        _selectedZoneId.value = zoneId
    }

    fun setDepartureFloor(floor: Int?) {
        _departureFloor.value = floor
    }

    fun setDestinationFloor(floor: Int?) {
        _destinationFloor.value = floor
    }

    fun selectElevator(elevatorId: String?) {
        require(elevatorId == null || _elevators.value.any { it.id == elevatorId }) {
            "목록에 존재하는 엘리베이터 ID만 선택할 수 있습니다."
        }
        _selectedElevatorId.value = elevatorId
    }
}
