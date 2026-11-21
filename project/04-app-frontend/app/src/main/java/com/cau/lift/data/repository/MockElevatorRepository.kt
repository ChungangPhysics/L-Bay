package com.cau.lift.data.repository

import com.cau.lift.data.model.Direction
import com.cau.lift.data.model.DoorStatus
import com.cau.lift.data.model.Elevator
import com.cau.lift.data.model.OperationStatus
import com.cau.lift.data.model.building310Floors
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow

/** 실제 건물과 무관한 가상 운행층 및 문 동작 확인용 데이터. API는 사용하지 않는다. */
class MockElevatorRepository : ElevatorRepository {
    override fun getElevators(): List<Elevator> = listOf(
        Elevator(
            id = "mock-elevator-1",
            servedFloors = building310Floors,
            currentFloor = 1,
            direction = Direction.IDLE,
            doorStatus = DoorStatus.OPEN,
            operationStatus = OperationStatus.NORMAL,
            loadPercent = 0,
            destinationFloors = emptyList(),
        ),
        Elevator(
            id = "mock-elevator-2",
            servedFloors = listOf(-3, -2, -1, 1, 3, 5, 9, 12),
            currentFloor = 3,
            direction = Direction.UP,
            doorStatus = DoorStatus.CLOSED,
            operationStatus = OperationStatus.NORMAL,
            loadPercent = 45,
            destinationFloors = listOf(5, 9),
        ),
        Elevator(
            id = "mock-elevator-3",
            servedFloors = listOf(1, 3, 4, 7, 8),
            currentFloor = 7,
            direction = Direction.DOWN,
            doorStatus = DoorStatus.CLOSED,
            operationStatus = OperationStatus.NORMAL,
            loadPercent = 70,
            destinationFloors = listOf(4, 1),
        ),
        Elevator(
            id = "mock-elevator-4",
            servedFloors = listOf(1, 2, 5, 6, 9),
            currentFloor = 5,
            direction = Direction.IDLE,
            doorStatus = DoorStatus.OPENING,
            operationStatus = OperationStatus.NORMAL,
            loadPercent = 20,
            destinationFloors = emptyList(),
        ),
        Elevator(
            id = "mock-elevator-5",
            servedFloors = (1..9).toList(),
            currentFloor = 1,
            direction = Direction.IDLE,
            doorStatus = DoorStatus.CLOSED,
            operationStatus = OperationStatus.MAINTENANCE,
            loadPercent = null,
            destinationFloors = emptyList(),
        ),
        Elevator(
            id = "mock-elevator-6",
            servedFloors = listOf(1, 3, 5, 9),
            currentFloor = 1,
            direction = Direction.IDLE,
            doorStatus = DoorStatus.CLOSED,
            operationStatus = OperationStatus.OUT_OF_SERVICE,
            loadPercent = null,
            destinationFloors = emptyList(),
        ),
    )

    // 위 servedFloors는 필터 검증을 위해 가정한 운행층이며 실제 310관 정보가 아니다.
    // 화면과 독립된 공급부의 순차 상태 갱신. 점검·운행 중지 호기는 고정한다.
    override fun observeElevators(): Flow<List<Elevator>> = flow {
        var elevators = getElevators().map { elevator ->
            if (elevator.operationStatus == OperationStatus.NORMAL) {
                elevator.copy(direction = Direction.IDLE, doorStatus = DoorStatus.CLOSED,
                    destinationFloors = emptyList())
            } else elevator
        }
        suspend fun updateNormal(transform: (Elevator) -> Elevator) {
            elevators = elevators.map { elevator ->
                if (elevator.operationStatus == OperationStatus.NORMAL) transform(elevator)
                else elevator
            }
            emit(elevators)
        }
        emit(elevators)
        while (true) {
            delay(1500) // 정차
            updateNormal { it.copy(doorStatus = DoorStatus.OPENING) }
            delay(1000)
            updateNormal { it.copy(doorStatus = DoorStatus.OPEN) }
            delay(2500) // 열린 상태로 대기
            updateNormal { it.copy(doorStatus = DoorStatus.CLOSING) }
            delay(1000)
            updateNormal { it.copy(doorStatus = DoorStatus.CLOSED) }
            delay(1000) // 문 닫힘을 확인한 뒤 이동
            updateNormal { elevator ->
                val next = elevator.servedFloors.firstOrNull { it > elevator.currentFloor }
                    ?: elevator.servedFloors.first()
                elevator.copy(
                    direction = if (next > elevator.currentFloor) Direction.UP else Direction.DOWN,
                    destinationFloors = listOf(next),
                )
            }
            delay(2500)
            updateNormal { elevator ->
                elevator.copy(currentFloor = elevator.destinationFloors.first(),
                    direction = Direction.IDLE, destinationFloors = emptyList())
            }
        }
    }
}
