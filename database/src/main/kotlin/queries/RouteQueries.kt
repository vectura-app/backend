package com.github.vectura.backend.database.queries

import com.github.vectura.backend.database.config.DatabaseConfig
import com.github.vectura.backend.database.tables.AgencyTable
import com.github.vectura.backend.database.tables.RouteTable
import org.jetbrains.exposed.v1.core.JoinType
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction

fun getRoutesByCity(cityName: String, db: Database = DatabaseConfig.connect()): List<ResultRow> =
    transaction(db) {
        RouteTable
            .join(
                AgencyTable,
                JoinType.INNER,
                additionalConstraint = {
                    (RouteTable.cityName eq AgencyTable.cityName) and
                            (RouteTable.agencyId eq AgencyTable.agencyId)
                }
            )
            .selectAll()
            .where { RouteTable.cityName eq cityName }
            .toList()
    }
