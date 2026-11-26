package com.github.vectura.backend.parser.types

data class StopTime(
    val tripId: String,
    val arrivalTime: String,
    val departureTime: String,
    val stopId: String,
    val stopSequence: Int,
    val stopHeadsign: String?,
    val pickupType: Int?,
    val dropOffType: Int?,
    val shapeDistanceTraveled: Float?,
    val timepoint: Int?,
)
