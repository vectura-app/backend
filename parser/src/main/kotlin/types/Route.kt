package com.github.vectura.backend.parser.types

data class Route(
    val id: String,
    val agency: String?,
    val longName: String?,
    val shortName: String?,
    val description: String?,
    val type: Int,
    val link: String?,
    val color: String?,
    val textColor: String?,
)
