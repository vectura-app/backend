package com.github.vectura.backend.database.queries

import com.github.vectura.backend.database.config.DatabaseConfig
import com.github.vectura.backend.database.tables.CityTable
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import kotlin.collections.get

fun getAllCities(db: Database = DatabaseConfig.connect()): List<ResultRow> =
    transaction(db) {
        CityTable.selectAll().toList()
    }