package com.github.vectura.backend.parser.types

import kotlinx.datetime.LocalDate

data class CalendarDate(
    val id: String,
    val date: LocalDate,
    val type: Int
)
