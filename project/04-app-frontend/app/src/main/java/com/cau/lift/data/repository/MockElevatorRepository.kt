package com.cau.lift.data.repository

import com.cau.lift.data.model.Direction
import com.cau.lift.data.model.DoorStatus
import com.cau.lift.data.model.Elevator
import com.cau.lift.data.model.OperationStatus

/** 실제 건물 상태와 무관한 고정 가상 데이터. API 연동 및 실시간 갱신은 수행하지 않는다. */
class MockElevatorRepository : ElevatorRepository {
    override fun getElevators(): List<Elevator> = listOf(
        Elevator(
            id = "mock-elevator-1",
            currentFloor = 1,
            direction = Direction.IDLE,
            doorStatus = DoorStatus.OPEN,
            operationStatus = OperationStatus.NORMAL,
            loadPercent = 0,
            destinationFloors = emptyList(),
        ),
        Elevator(
            id = "mock-elevator-2",
            currentFloor = 3,
            direction = Direction.UP,
            doorStatus = DoorStatus.CLOSED,
            operationStatus = OperationStatus.NORMAL,
            loadPercent = 45,
            destinationFloors = listOf(5, 8),
        ),
        Elevator(
            id = "mock-elevator-3",
            currentFloor = 7,
            direction = Direction.DOWN,
            doorStatus = DoorStatus.CLOSED,
            operationStatus = OperationStatus.NORMAL,
            loadPercent = 70,
            destinationFloors = listOf(4, 1),
        ),
        Elevator(
            id = "mock-elevator-4",
            currentFloor = 5,
            direction = Direction.IDLE,
            doorStatus = DoorStatus.OPENING,
            operationStatus = OperationStatus.NORMAL,
            loadPercent = 20,
            destinationFloors = emptyList(),
        ),
        Elevator(
            id = "mock-elevator-5",
            currentFloor = 1,
            direction = Direction.IDLE,
            doorStatus = DoorStatus.CLOSED,
            operationStatus = OperationStatus.MAINTENANCE,
            loadPercent = null,
            destinationFloors = emptyList(),
        ),
        Elevator(
            id = "mock-elevator-6",
            currentFloor = 1,
            direction = Direction.IDLE,
            doorStatus = DoorStatus.CLOSED,
            operationStatus = OperationStatus.OUT_OF_SERVICE,
            loadPercent = null,
            destinationFloors = emptyList(),
        ),
    )
}
