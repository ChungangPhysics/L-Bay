package com.cau.lift.data.repository

import com.cau.lift.data.model.Elevator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

interface ElevatorRepository {
    fun observationNowMillis(): Long? = null
    val connectionStatus: Flow<String> get() = flowOf("모의 데이터 · 오프라인 데모")
    fun getElevators(): List<Elevator>

    fun observeElevators(): Flow<List<Elevator>> = flowOf(getElevators())
}
