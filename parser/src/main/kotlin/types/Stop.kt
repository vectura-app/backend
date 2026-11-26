package com.github.vectura.backend.parser.types

data class Stop(
    val id: String,
    val code: String?,
    val name: String,
    val description: String?,
    val link: String?,
    val lat: Double,
    val long: Double,
    val zoneId: String?,
    val type: Int?,
    val parentStation: String?,
    val wheelchairBoarding: Int?,
    val platformCode: String?
)
