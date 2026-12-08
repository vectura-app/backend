package com.github.vectura.backend.database.types

import kotlinx.serialization.Serializable

@Serializable
data class Trip(
    val tripId: String,
    val city: String,
    val routeId: String,
    val serviceId: String,
    val headsign: String?,
    val name: String?,
    val block: String?,
    val shapeId: String?,
    val wheelchairAccessible: Int?,
    val bikeAccessible: Int?,
    val route: Route?,
    val shape: Shape?,
    val stopTimes: List<StopTime> = emptyList()
)
