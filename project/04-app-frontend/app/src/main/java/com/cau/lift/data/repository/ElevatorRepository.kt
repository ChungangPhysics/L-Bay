package com.cau.lift.data.repository

import com.cau.lift.data.model.Elevator
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

interface ElevatorRepository {
    fun getElevators(): List<Elevator>

    fun observeElevators(): Flow<List<Elevator>> = flowOf(getElevators())
}
