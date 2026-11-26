package com.github.vectura.backend.database.queries

import com.github.vectura.backend.database.config.DatabaseConfig
import com.github.vectura.backend.database.tables.AgencyTable
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction

fun getAgenciesByCity(cityName: String, db: Database = DatabaseConfig.connect()): List<ResultRow> =
    transaction(db) {
        AgencyTable
            .selectAll()
            .where { AgencyTable.cityName eq cityName }
            .toList()
    }