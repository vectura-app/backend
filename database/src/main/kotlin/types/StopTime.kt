package com.github.vectura.backend.database.types

import kotlinx.serialization.Serializable

@Serializable
data class StopTime(
    val tripId: String,
    val city: String,
    val stopSequence: Int,
    val arrivalTime: String,
    val departureTime: String,
    val stopId: String,
    val stopHeadsign: String?,
    val pickupType: Int?,
    val dropOffType: Int?,
    val shapeDistanceTraveled: Float?,
    val timepoint: Int?
)
