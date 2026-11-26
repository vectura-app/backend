package com.github.vectura.backend.parser.types

import kotlinx.datetime.LocalDate

data class Calendar(
    val id: String,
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
