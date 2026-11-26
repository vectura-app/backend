package com.github.vectura.backend.parser.types

data class Trip(
    val id: String,
    val routeId: String,
    val serviceId: String,
    val headsign: String?,
    val name: String?,
    val block: String?,
    val shapeId: String?,
    val wheelchairAccessible: Int?,
    val bikeAccessible: Int?,
)
