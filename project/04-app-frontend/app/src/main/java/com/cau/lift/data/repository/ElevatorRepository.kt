package com.cau.lift.data.repository

import com.cau.lift.data.model.Elevator

interface ElevatorRepository {
    fun getElevators(): List<Elevator>
}
