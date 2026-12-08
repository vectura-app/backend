package com.github.vectura.backend.database.types

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

@Serializable
data class Shape(
    val shapeId: String,
    val cityName: String,
    val geometry: JsonObject
)
