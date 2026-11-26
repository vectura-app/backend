package com.github.vectura.backend.parser.types

data class Shape(
    val id: String,
    val latitude: Double,
    val longitude: Double,
    val sequence: Int,
    val distanceTraveled: Float?,
)
