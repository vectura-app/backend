package com.github.vectura.backend.database.types

import kotlinx.serialization.Serializable

@Serializable
data class Route(
    val routeId: String,
    val city: String,
    val shortName: String?,
    val longName: String?,
    val description: String?,
    val type: Int,
    val link: String?,
    val color: String?,
    val textColor: String?,
    val agency: String?
)
