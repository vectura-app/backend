package com.github.vectura.backend.parser.types

data class Agency(
    val id: String?,
    val name: String,
    val url: String,
    val timezone: String,
    val lang: String?,
    val phone: String?,
    val fareUrl: String?,
    val email: String?,
)
