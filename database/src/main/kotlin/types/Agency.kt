package com.github.vectura.backend.database.types

import kotlinx.serialization.Serializable

@Serializable
data class Agency(
    val agencyId: String,
    val city: String,
    val name: String,
    val url: String,
    val timezone: String,
    val lang: String?,
    val phone: String?,
    val fareUrl: String?,
    val email: String?
)
