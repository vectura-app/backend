package com.github.vectura.backend.database.types

import kotlinx.serialization.Serializable

@Serializable
data class Stop(
    val stopId: String,
    val city: String,
    val code: String?,
    val name: String,
    val description: String?,
    val link: String?,
    val point: String,
    val zoneId: String?,
    val type: Int?,
    val parentStation: String?,
    val wheelchairBoarding: Int?,
    val platformCode: String?
)
