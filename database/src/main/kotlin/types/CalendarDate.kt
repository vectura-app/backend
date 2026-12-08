package com.github.vectura.backend.database.types

import kotlinx.datetime.LocalDate
import kotlinx.serialization.Serializable

@Serializable
data class CalendarDate(
    val serviceId: String,
    val city: String,
    val date: LocalDate,
    val exceptionType: Int
)
