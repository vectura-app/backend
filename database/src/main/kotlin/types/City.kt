package com.github.vectura.backend.database.types

import kotlinx.serialization.Serializable

@Serializable
data class City(
    val id: Int,
    val name: String,
    val importedAt: String
)
