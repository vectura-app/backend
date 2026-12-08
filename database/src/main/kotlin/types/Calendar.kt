package com.github.vectura.backend.database.types

import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable

@Serializable
data class Calendar(
    val serviceId: String,
    val city: String,
    val monday: Int,
    val tuesday: Int,
    val wednesday: Int,
    val thursday: Int,
    val friday: Int,
    val saturday: Int,
    val sunday: Int,
    val startDate: LocalDate,
    val endDate: LocalDate
)
